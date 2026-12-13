package com.skillbridge.android.network;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.skillbridge.android.model.ApiResponse;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.lang.reflect.Type;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Thread-safe HTTP REST client powered by Java ExecutorService (Java Lab 8)
 * and HttpURLConnection + Gson. Dispatches responses back to the Android UI thread.
 */
public class ApiClient {
    private static final ExecutorService NETWORK_EXECUTOR = Executors.newFixedThreadPool(4);
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());
    private static final Gson GSON = new Gson();
    private static final int TIMEOUT_MS = 10_000;

    private final SessionManager sessionManager;

    public ApiClient(Context context) {
        this.sessionManager = new SessionManager(context);
    }

    public <T> void get(String path, Type dataType, ApiCallback<T> callback) {
        execute("GET", path, null, dataType, callback);
    }

    public <T> void post(String path, Object body, Type dataType, ApiCallback<T> callback) {
        execute("POST", path, body, dataType, callback);
    }

    public <T> void put(String path, Object body, Type dataType, ApiCallback<T> callback) {
        execute("PUT", path, body, dataType, callback);
    }

    public <T> void delete(String path, Type dataType, ApiCallback<T> callback) {
        execute("DELETE", path, null, dataType, callback);
    }

    private <T> void execute(
            String method,
            String path,
            Object body,
            Type dataType,
            ApiCallback<T> callback
    ) {
        NETWORK_EXECUTOR.submit(() -> {
            HttpURLConnection conn = null;
            try {
                String fullUrl = sessionManager.getBaseUrl() + path;
                URL url = new URL(fullUrl);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod(method);
                conn.setConnectTimeout(TIMEOUT_MS);
                conn.setReadTimeout(TIMEOUT_MS);
                conn.setRequestProperty("Accept", "application/json");

                String token = sessionManager.getToken();
                if (token != null && !token.isBlank()) {
                    conn.setRequestProperty("Authorization", "Bearer " + token);
                }

                if (body != null && ("POST".equals(method) || "PUT".equals(method))) {
                    conn.setDoOutput(true);
                    conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                    String jsonPayload = GSON.toJson(body);
                    try (OutputStream os = conn.getOutputStream()) {
                        os.write(jsonPayload.getBytes(StandardCharsets.UTF_8));
                    }
                }

                int status = conn.getResponseCode();
                InputStream stream = (status >= 200 && status < 300)
                        ? conn.getInputStream()
                        : conn.getErrorStream();
                String rawResponse = readAll(stream);

                if (rawResponse.isEmpty()) {
                    if (status >= 200 && status < 300) {
                        postSuccess(callback, null, "Success");
                    } else {
                        postError(callback, "Server returned HTTP " + status, status);
                    }
                    return;
                }

                JsonObject root = JsonParser.parseString(rawResponse).getAsJsonObject();
                boolean success = root.has("success") && root.get("success").getAsBoolean();
                String message = root.has("message") && !root.get("message").isJsonNull()
                        ? root.get("message").getAsString()
                        : (success ? "Success" : "Request failed");

                if (status >= 200 && status < 300 && success) {
                    T parsed = null;
                    if (dataType != null && root.has("data") && !root.get("data").isJsonNull()) {
                        JsonElement dataEl = root.get("data");
                        parsed = GSON.fromJson(dataEl, dataType);
                    }
                    postSuccess(callback, parsed, message);
                } else {
                    postError(callback, message, status);
                }
            } catch (Exception ex) {
                String friendly = "Cannot reach SkillBridge server at " + sessionManager.getBaseUrl()
                        + ". Ensure Apache Tomcat is running (" + ex.getClass().getSimpleName() + ").";
                postError(callback, friendly, 0);
            } finally {
                if (conn != null) {
                    conn.disconnect();
                }
            }
        });
    }

    private String readAll(InputStream stream) throws Exception {
        if (stream == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
        }
        return sb.toString().trim();
    }

    private <T> void postSuccess(ApiCallback<T> callback, T data, String message) {
        MAIN_HANDLER.post(() -> callback.onSuccess(data, message));
    }

    private <T> void postError(ApiCallback<T> callback, String message, int status) {
        MAIN_HANDLER.post(() -> callback.onError(message, status));
    }
}
