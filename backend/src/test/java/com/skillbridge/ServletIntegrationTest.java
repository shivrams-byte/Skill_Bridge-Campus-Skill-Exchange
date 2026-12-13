package com.skillbridge;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.skillbridge.dao.DatabaseManager;
import com.skillbridge.security.AuthFilter;
import com.skillbridge.servlet.AnalyticsServlet;
import com.skillbridge.servlet.AuthServlet;
import com.skillbridge.servlet.HealthServlet;
import com.skillbridge.servlet.MatchServlet;
import com.skillbridge.servlet.RequestServlet;
import com.skillbridge.servlet.SessionServlet;
import com.skillbridge.servlet.SkillServlet;
import com.skillbridge.servlet.UserServlet;
import com.skillbridge.servlet.UserSkillServlet;
import com.skillbridge.servlet.WalletServlet;
import com.skillbridge.util.DatabaseSeeder;
import org.apache.catalina.Context;
import org.apache.catalina.startup.Tomcat;
import org.apache.tomcat.util.descriptor.web.FilterDef;
import org.apache.tomcat.util.descriptor.web.FilterMap;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Live HTTP Servlet integration tests running against embedded Apache Tomcat 10.1 (Lab 12).
 */
class ServletIntegrationTest {

    @TempDir
    Path tempDir;

    private Tomcat tomcat;
    private String baseUrl;
    private final HttpClient http = HttpClient.newHttpClient();

    @BeforeEach
    void startServer() throws Exception {
        DatabaseManager.configureDatabasePath(tempDir.resolve("tomcat_test.db").toString());
        DatabaseSeeder.seedIfEmpty();

        tomcat = new Tomcat();
        tomcat.setBaseDir(tempDir.resolve("tomcat-work").toString());
        tomcat.setPort(0);
        tomcat.getConnector();

        Context ctx = tomcat.addContext("", tempDir.toAbsolutePath().toString());

        FilterDef filterDef = new FilterDef();
        filterDef.setFilterName("AuthFilter");
        filterDef.setFilterClass(AuthFilter.class.getName());
        ctx.addFilterDef(filterDef);
        FilterMap filterMap = new FilterMap();
        filterMap.setFilterName("AuthFilter");
        filterMap.addURLPattern("/api/*");
        ctx.addFilterMap(filterMap);

        Tomcat.addServlet(ctx, "HealthServlet", new HealthServlet());
        ctx.addServletMappingDecoded("/api/health", "HealthServlet");

        Tomcat.addServlet(ctx, "AuthServlet", new AuthServlet());
        ctx.addServletMappingDecoded("/api/auth/*", "AuthServlet");

        Tomcat.addServlet(ctx, "UserServlet", new UserServlet());
        ctx.addServletMappingDecoded("/api/users/*", "UserServlet");

        Tomcat.addServlet(ctx, "SkillServlet", new SkillServlet());
        ctx.addServletMappingDecoded("/api/skills", "SkillServlet");
        ctx.addServletMappingDecoded("/api/skills/*", "SkillServlet");

        Tomcat.addServlet(ctx, "UserSkillServlet", new UserSkillServlet());
        ctx.addServletMappingDecoded("/api/user-skills", "UserSkillServlet");
        ctx.addServletMappingDecoded("/api/user-skills/*", "UserSkillServlet");

        Tomcat.addServlet(ctx, "MatchServlet", new MatchServlet());
        ctx.addServletMappingDecoded("/api/matches", "MatchServlet");

        Tomcat.addServlet(ctx, "RequestServlet", new RequestServlet());
        ctx.addServletMappingDecoded("/api/requests", "RequestServlet");
        ctx.addServletMappingDecoded("/api/requests/*", "RequestServlet");

        Tomcat.addServlet(ctx, "SessionServlet", new SessionServlet());
        ctx.addServletMappingDecoded("/api/sessions", "SessionServlet");
        ctx.addServletMappingDecoded("/api/sessions/*", "SessionServlet");

        Tomcat.addServlet(ctx, "WalletServlet", new WalletServlet());
        ctx.addServletMappingDecoded("/api/wallet/*", "WalletServlet");

        Tomcat.addServlet(ctx, "AnalyticsServlet", new AnalyticsServlet());
        ctx.addServletMappingDecoded("/api/analytics/*", "AnalyticsServlet");

        tomcat.start();
        int port = tomcat.getConnector().getLocalPort();
        baseUrl = "http://127.0.0.1:" + port;
    }

    @AfterEach
    void stopServer() throws Exception {
        if (tomcat != null) {
            tomcat.stop();
            tomcat.destroy();
        }
    }

    @Test
    void fullEndToEndRestWorkflowWorksOverHttp() throws Exception {
        // 1. Public health check & skills list
        HttpResponse<String> health = get("/api/health", null);
        assertEquals(200, health.statusCode());
        assertEquals(6, JsonParser.parseString(health.body()).getAsJsonObject()
                .getAsJsonObject("data").get("registeredStudents").getAsInt());

        // 2. Protected route without token returns 401
        HttpResponse<String> unauth = get("/api/matches", null);
        assertEquals(401, unauth.statusCode());

        // 3. Login as seeded student Aarav
        HttpResponse<String> loginResp = post("/api/auth/login",
                "{\"email\":\"shivrams@campus.edu\",\"password\":\"Student@123\"}", null);
        assertEquals(200, loginResp.statusCode());
        JsonObject loginData = JsonParser.parseString(loginResp.body()).getAsJsonObject().getAsJsonObject("data");
        String aaravToken = loginData.get("token").getAsString();
        int aaravId = loginData.getAsJsonObject("user").get("id").getAsInt();

        // 4. Register a brand new student
        HttpResponse<String> regResp = post("/api/auth/register",
                "{\"fullName\":\"Nikhil Joshi\",\"email\":\"nikhil@campus.edu\",\"usn\":\"1DS24CS999\","
                + "\"department\":\"CSE\",\"semester\":4,\"password\":\"Campus@123\",\"bio\":\"Android dev\"}", null);
        assertEquals(201, regResp.statusCode());
        JsonObject regData = JsonParser.parseString(regResp.body()).getAsJsonObject().getAsJsonObject("data");
        String nikhilToken = regData.get("token").getAsString();
        int nikhilId = regData.getAsJsonObject("user").get("id").getAsInt();
        assertEquals(60, regData.getAsJsonObject("wallet").get("balance").getAsInt());

        // 5. Nikhil checks smart matches for "Core Java & OOP"
        HttpResponse<String> matchesResp = get("/api/matches?q=Core%20Java", nikhilToken);
        assertEquals(200, matchesResp.statusCode());
        assertTrue(JsonParser.parseString(matchesResp.body()).getAsJsonObject()
                .getAsJsonArray("data").size() >= 1);

        // 6. Nikhil checks wallet and analytics passport
        HttpResponse<String> walletResp = get("/api/wallet/" + nikhilId, nikhilToken);
        assertEquals(200, walletResp.statusCode());

        HttpResponse<String> passportResp = get("/api/analytics/" + aaravId, aaravToken);
        assertEquals(200, passportResp.statusCode());

        // 7. Logout revokes Nikhil's token immediately
        HttpResponse<String> logoutResp = post("/api/auth/logout", "{}", nikhilToken);
        assertEquals(200, logoutResp.statusCode());
        assertEquals(401, get("/api/wallet/" + nikhilId, nikhilToken).statusCode());
    }

    private HttpResponse<String> get(String path, String token) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder().uri(URI.create(baseUrl + path)).GET();
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        return http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String path, String json, String token) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json));
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        return http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }
}
