package com.skillbridge.dao;

import org.sqlite.SQLiteConfig;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Central SQLite JDBC connection manager (Java Lab 11).
 * Ensures foreign keys, busy timeout, WAL concurrency, and schema initialization.
 */
public final class DatabaseManager {
    private static volatile String configuredDbPath;

    static {
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException ex) {
            throw new IllegalStateException("SQLite JDBC driver not found on classpath", ex);
        }
    }

    private DatabaseManager() {
    }

    /** Configures an explicit database file path (primarily used by tests and startup scripts). */
    public static synchronized void configureDatabasePath(String dbPath) {
        configuredDbPath = dbPath;
    }

    public static String resolveDatabasePath() {
        if (configuredDbPath != null && !configuredDbPath.isBlank()) {
            return configuredDbPath;
        }
        String sysProp = System.getProperty("skillbridge.db.path");
        if (sysProp != null && !sysProp.isBlank()) {
            return sysProp;
        }
        String envPath = System.getenv("SKILLBRIDGE_DB_PATH");
        if (envPath != null && !envPath.isBlank()) {
            return envPath;
        }
        File workspaceDbDir = new File("Database");
        if (workspaceDbDir.isDirectory()) {
            return new File(workspaceDbDir, "skillbridge.db").getAbsolutePath();
        }
        File parentDbDir = new File("../Database");
        if (parentDbDir.isDirectory()) {
            return new File(parentDbDir, "skillbridge.db").getAbsolutePath();
        }
        return Path.of(System.getProperty("user.home"), ".skillbridge", "skillbridge.db").toString();
    }

    public static Connection getConnection() throws SQLException {
        return getConnection(SQLiteConfig.TransactionMode.DEFERRED);
    }

    /**
     * Returns a connection configured for BEGIN IMMEDIATE write transactions,
     * preventing lock-upgrade races during atomic credit settlement.
     */
    public static Connection getImmediateConnection() throws SQLException {
        return getConnection(SQLiteConfig.TransactionMode.IMMEDIATE);
    }

    private static Connection getConnection(SQLiteConfig.TransactionMode transactionMode) throws SQLException {
        String dbPath = resolveDatabasePath();
        File dbFile = new File(dbPath);
        File parent = dbFile.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }

        SQLiteConfig config = new SQLiteConfig();
        config.enforceForeignKeys(true);
        config.setBusyTimeout(5000);
        config.setTransactionMode(transactionMode);

        String url = "jdbc:sqlite:" + dbFile.getAbsolutePath();
        Connection conn = DriverManager.getConnection(url, config.toProperties());
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("PRAGMA foreign_keys = ON;");
        }
        return conn;
    }

    public static synchronized void initializeSchema() throws SQLException {
        String schemaSql = loadSchemaSql();
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
            stmt.execute("PRAGMA journal_mode = WAL;");
            for (String sqlStatement : splitSqlStatements(schemaSql)) {
                stmt.execute(sqlStatement);
            }
        }
    }

    private static String loadSchemaSql() {
        Path externalSchema = Paths.get("Database", "schema.sql");
        if (Files.isRegularFile(externalSchema)) {
            try {
                return Files.readString(externalSchema, StandardCharsets.UTF_8);
            } catch (IOException ignored) {
                // Fall back to classpath resource
            }
        }
        try (InputStream is = DatabaseManager.class.getResourceAsStream("/schema.sql")) {
            if (is == null) {
                throw new IllegalStateException("Could not locate schema.sql on classpath or Database/schema.sql");
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                return reader.lines().collect(Collectors.joining("\n"));
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Failed reading schema.sql", ex);
        }
    }

    /**
     * Splits SQL script statements while keeping trigger BEGIN ... END; blocks intact.
     */
    static List<String> splitSqlStatements(String script) {
        List<String> statements = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inTriggerBody = false;

        String[] lines = script.split("\\R");
        for (String rawLine : lines) {
            String trimmed = rawLine.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("--")) {
                continue;
            }
            String upper = trimmed.toUpperCase();
            if (!inTriggerBody && upper.startsWith("BEGIN")) {
                inTriggerBody = true;
            }
            current.append(rawLine).append('\n');

            if (inTriggerBody) {
                if (upper.equals("END;") || upper.endsWith(" END;")) {
                    inTriggerBody = false;
                    statements.add(current.toString().trim());
                    current.setLength(0);
                }
            } else if (trimmed.endsWith(";")) {
                statements.add(current.toString().trim());
                current.setLength(0);
            }
        }
        String remaining = current.toString().trim();
        if (!remaining.isEmpty()) {
            statements.add(remaining);
        }
        return statements;
    }
}
