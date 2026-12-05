package com.finprooop.game.cloud;

import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/** Small asynchronous HTTP client for the Vercel API; it never persists credentials locally. */
public final class CloudApiClient {
    private static final int TIMEOUT_MS = 10_000;
    private final String baseUrl;
    private final Json json = new Json();
    private final ExecutorService requests = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "yeezki-cloud-api");
        thread.setDaemon(true);
        return thread;
    });

    public CloudApiClient() {
        this(System.getProperty("yeezki.api.baseUrl", "http://localhost:3000/api"));
    }

    public CloudApiClient(String baseUrl) {
        if (baseUrl == null || baseUrl.trim().isEmpty()) throw new IllegalArgumentException("API base URL is required");
        this.baseUrl = baseUrl.replaceAll("/+$", "");
    }

    public void register(String username, String email, String password, Consumer<Result<Session>> callback) {
        String body = "{\"username\":" + json.toJson(username) + ",\"email\":" + json.toJson(email)
            + ",\"password\":" + json.toJson(password) + "}";
        submit("POST", "/auth/register", null, body, response -> sessionResult(response, callback));
    }

    public void login(String email, String password, Consumer<Result<Session>> callback) {
        String body = "{\"email\":" + json.toJson(email) + ",\"password\":" + json.toJson(password) + "}";
        submit("POST", "/auth/login", null, body, response -> sessionResult(response, callback));
    }

    public void saveProgress(String token, GameProgress progress, Consumer<Result<GameProgress>> callback) {
        submit("PUT", "/progress", token, json.toJson(progress), response -> progressResult(response, callback));
    }

    public void loadProgress(String token, Consumer<Result<GameProgress>> callback) {
        submit("GET", "/progress", token, null, response -> progressResult(response, callback));
    }

    private void sessionResult(Result<String> response, Consumer<Result<Session>> callback) {
        if (response.error != null) { callback.accept(Result.failure(response.error)); return; }
        try {
            JsonValue root = new JsonReader().parse(response.value);
            JsonValue user = root.get("user");
            callback.accept(Result.success(new Session(root.getString("token"),
                user == null ? "" : user.getString("username", ""),
                user == null ? "" : user.getString("email", ""))));
        } catch (RuntimeException error) { callback.accept(Result.failure("The server returned an invalid login response")); }
    }

    private void progressResult(Result<String> response, Consumer<Result<GameProgress>> callback) {
        if (response.error != null) { callback.accept(Result.failure(response.error)); return; }
        try {
            JsonValue root = new JsonReader().parse(response.value);
            JsonValue data = root.get("progress");
            if (data == null) { callback.accept(Result.failure("The server response did not include progress")); return; }
            callback.accept(Result.success(json.readValue(GameProgress.class, data)));
        } catch (RuntimeException error) { callback.accept(Result.failure("The server returned invalid saved progress")); }
    }

    private void submit(String method, String path, String token, String body, Consumer<Result<String>> callback) {
        requests.execute(() -> {
            HttpURLConnection connection = null;
            try {
                connection = (HttpURLConnection) new URL(baseUrl + path).openConnection();
                connection.setRequestMethod(method);
                connection.setConnectTimeout(TIMEOUT_MS);
                connection.setReadTimeout(TIMEOUT_MS);
                connection.setRequestProperty("Accept", "application/json");
                if (token != null && !token.isEmpty()) connection.setRequestProperty("Authorization", "Bearer " + token);
                if (body != null) {
                    connection.setDoOutput(true);
                    connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                    byte[] payload = body.getBytes(StandardCharsets.UTF_8);
                    try (OutputStream output = connection.getOutputStream()) { output.write(payload); }
                }
                int status = connection.getResponseCode();
                InputStream stream = status >= 200 && status < 300 ? connection.getInputStream() : connection.getErrorStream();
                String response = stream == null ? "" : readFully(stream);
                if (status < 200 || status >= 300) callback.accept(Result.failure(errorMessage(response, status)));
                else callback.accept(Result.success(response));
            } catch (Exception error) {
                callback.accept(Result.failure("Could not reach the cloud service: " + error.getMessage()));
            } finally {
                if (connection != null) connection.disconnect();
            }
        });
    }

    private String readFully(InputStream stream) throws Exception {
        try (InputStream input = stream; ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[2048];
            int count;
            while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
            return output.toString(StandardCharsets.UTF_8);
        }
    }

    private String errorMessage(String response, int status) {
        try { return new JsonReader().parse(response).getString("error"); }
        catch (RuntimeException error) { return "Cloud service request failed (HTTP " + status + ")"; }
    }

    public static final class Session {
        public final String token;
        public final String username;
        public final String email;
        Session(String token, String username, String email) { this.token = token; this.username = username; this.email = email; }
    }

    public static final class Result<T> {
        public final T value;
        public final String error;
        private Result(T value, String error) { this.value = value; this.error = error; }
        public static <T> Result<T> success(T value) { return new Result<>(value, null); }
        public static <T> Result<T> failure(String error) { return new Result<>(null, error); }
        public boolean succeeded() { return error == null; }
    }
}
