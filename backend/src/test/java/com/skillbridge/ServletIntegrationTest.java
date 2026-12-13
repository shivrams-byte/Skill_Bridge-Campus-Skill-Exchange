package com.skillbridge;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.skillbridge.dao.DatabaseManager;
import com.skillbridge.security.AuthFilter;
import com.skillbridge.servlet.AuthAndUserServlet;
import com.skillbridge.servlet.SessionAndWalletServlet;
import com.skillbridge.servlet.SkillAndMatchServlet;
import com.skillbridge.util.AppBootstrap.DatabaseSeeder;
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

        Tomcat.addServlet(ctx, "AuthAndUserServlet", new AuthAndUserServlet());
        ctx.addServletMappingDecoded("/api/health", "AuthAndUserServlet");
        ctx.addServletMappingDecoded("/api/auth/*", "AuthAndUserServlet");
        ctx.addServletMappingDecoded("/api/users/*", "AuthAndUserServlet");

        Tomcat.addServlet(ctx, "SkillAndMatchServlet", new SkillAndMatchServlet());
        ctx.addServletMappingDecoded("/api/skills", "SkillAndMatchServlet");
        ctx.addServletMappingDecoded("/api/skills/*", "SkillAndMatchServlet");
        ctx.addServletMappingDecoded("/api/user-skills", "SkillAndMatchServlet");
        ctx.addServletMappingDecoded("/api/user-skills/*", "SkillAndMatchServlet");
        ctx.addServletMappingDecoded("/api/matches", "SkillAndMatchServlet");

        Tomcat.addServlet(ctx, "SessionAndWalletServlet", new SessionAndWalletServlet());
        ctx.addServletMappingDecoded("/api/requests", "SessionAndWalletServlet");
        ctx.addServletMappingDecoded("/api/requests/*", "SessionAndWalletServlet");
        ctx.addServletMappingDecoded("/api/sessions", "SessionAndWalletServlet");
        ctx.addServletMappingDecoded("/api/sessions/*", "SessionAndWalletServlet");
        ctx.addServletMappingDecoded("/api/wallet/*", "SessionAndWalletServlet");
        ctx.addServletMappingDecoded("/api/analytics/*", "SessionAndWalletServlet");

        tomcat.start();
        baseUrl = "http://127.0.0.1:" + tomcat.getConnector().getLocalPort();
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
        HttpResponse<String> health = get("/api/health", null);
        assertEquals(200, health.statusCode());
        assertEquals(6, JsonParser.parseString(health.body()).getAsJsonObject()
                .getAsJsonObject("data").get("registeredStudents").getAsInt());

        assertEquals(401, get("/api/matches", null).statusCode());

        HttpResponse<String> loginResp = post("/api/auth/login",
                "{\"email\":\"shivrams@campus.edu\",\"password\":\"Student@123\"}", null);
        assertEquals(200, loginResp.statusCode());
        JsonObject loginData = JsonParser.parseString(loginResp.body()).getAsJsonObject().getAsJsonObject("data");
        String demoToken = loginData.get("token").getAsString();
        int demoId = loginData.getAsJsonObject("user").get("id").getAsInt();

        HttpResponse<String> regResp = post("/api/auth/register",
                "{\"fullName\":\"Nikhil Joshi\",\"email\":\"nikhil@campus.edu\",\"usn\":\"1DS24CS999\","
                + "\"department\":\"CSE\",\"semester\":4,\"password\":\"Campus@123\",\"bio\":\"Android dev\"}", null);
        assertEquals(201, regResp.statusCode());
        JsonObject regData = JsonParser.parseString(regResp.body()).getAsJsonObject().getAsJsonObject("data");
        String nikhilToken = regData.get("token").getAsString();
        int nikhilId = regData.getAsJsonObject("user").get("id").getAsInt();
        assertEquals(60, regData.getAsJsonObject("wallet").get("balance").getAsInt());

        HttpResponse<String> matchesResp = get("/api/matches?q=Core%20Java", nikhilToken);
        assertEquals(200, matchesResp.statusCode());
        assertTrue(JsonParser.parseString(matchesResp.body()).getAsJsonObject().getAsJsonArray("data").size() >= 1);

        assertEquals(200, get("/api/wallet/" + nikhilId, nikhilToken).statusCode());
        assertEquals(200, get("/api/analytics/" + demoId, demoToken).statusCode());

        assertEquals(200, post("/api/auth/logout", "{}", nikhilToken).statusCode());
        assertEquals(401, get("/api/wallet/" + nikhilId, nikhilToken).statusCode());
    }

    private HttpResponse<String> get(String path, String token) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder().uri(URI.create(baseUrl + path)).GET();
        if (token != null) b.header("Authorization", "Bearer " + token);
        return http.send(b.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String path, String json, String token) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder().uri(URI.create(baseUrl + path))
                .header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(json));
        if (token != null) b.header("Authorization", "Bearer " + token);
        return http.send(b.build(), HttpResponse.BodyHandlers.ofString());
    }
}
