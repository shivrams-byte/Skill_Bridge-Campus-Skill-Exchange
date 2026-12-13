#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
DB_FILE="${1:-$ROOT_DIR/Database/skillbridge.db}"

export JAVA_HOME="${JAVA_HOME:-/Users/shivram/Library/Java/JavaVirtualMachines/temurin-21.jdk/Contents/Home}"
export PATH="$HOME/.local/share/skillbridge-tools/apache-maven/bin:$JAVA_HOME/bin:$PATH"

rm -f "$DB_FILE" "${DB_FILE}-wal" "${DB_FILE}-shm"
sqlite3 "$DB_FILE" < "$ROOT_DIR/Database/schema.sql"

echo "Seeding SkillBridge demo data using backend DatabaseSeeder..."
cd "$ROOT_DIR/backend"
mvn -q test-compile exec:java \
  -Dexec.mainClass="com.skillbridge.util.DatabaseSeeder" \
  -Dexec.args="$DB_FILE" 2>/dev/null || {
    # Fallback classpath execution directly from compiled classes + dependency jars
    mvn -q dependency:build-classpath -Dmdep.outputFile=/tmp/sb_cp.txt
    CP="target/classes:$(cat /tmp/sb_cp.txt)"
    java -cp "$CP" com.skillbridge.util.DatabaseSeeder "$DB_FILE"
    rm -f /tmp/sb_cp.txt
}

echo "Database initialized at: $DB_FILE"
sqlite3 "$DB_FILE" "SELECT id, full_name, email, usn, department, semester FROM users;"
