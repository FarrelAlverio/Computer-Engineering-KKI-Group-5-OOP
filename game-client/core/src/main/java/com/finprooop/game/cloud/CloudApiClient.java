package com.finprooop.game.cloud;

import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/** Small asynchronous HTTP client for the Vercel API; it never persists credentials locally. */
public final class CloudApiClient {
    private static final int TIMEOUT_MS = 10_000;
    private final String baseUrl;
    private final ExecutorService requests = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "yeezki-cloud-api");
        thread.setDaemon(true);
        return thread;
    });

    public CloudApiClient() {
        this(System.getProperty("yeezki.api.baseUrl",
            System.getenv().getOrDefault("YEEZKI_API_URL", "https://yezkii-backend.vercel.app/api")));
    }

    public CloudApiClient(String baseUrl) {
        if (baseUrl == null || baseUrl.trim().isEmpty()) throw new IllegalArgumentException("API base URL is required");
        URI uri = URI.create(baseUrl);
        if (!"https".equalsIgnoreCase(uri.getScheme())
            && !("http".equalsIgnoreCase(uri.getScheme()) && ("localhost".equals(uri.getHost()) || "127.0.0.1".equals(uri.getHost())))) {
            throw new IllegalArgumentException("Use HTTPS for the cloud API");
        }
        this.baseUrl = baseUrl.replaceAll("/+$", "");
    }

    public void register(String username, String password, Consumer<Result<Session>> callback) {
        authenticate("/auth/register", username, password, callback);
    }

    public void login(String username, String password, Consumer<Result<Session>> callback) {
        authenticate("/auth/login", username, password, callback);
    }

    private void authenticate(String path, String username, String password, Consumer<Result<Session>> callback) {
        Json json = new Json(JsonWriter.OutputType.json);
        String body = "{\"username\":" + json.toJson(username) + ",\"password\":" + json.toJson(password) + "}";
        submit("POST", path, null, body, response -> sessionResult(response, callback));
    }

    public void saveProgress(String token, GameProgress progress, Consumer<Result<GameProgress>> callback) {
        submit("PUT", "/progress", token, progressJson(progress), response -> progressResult(response, callback));
    }

    public void loadProgress(String token, Consumer<Result<GameProgress>> callback) {
        submit("GET", "/progress", token, null, response -> progressResult(response, callback));
    }

    public void loadTimes(String mode, Consumer<Result<String>> callback) {
        submit("GET", "/scores?mode=" + mode, null, null, callback);
    }

    private String progressJson(GameProgress progress) {
        Json writer = new Json(JsonWriter.OutputType.json);
        writer.setUsePrototypes(false);
        return writer.toJson(progress);
    }

    private void sessionResult(Result<String> response, Consumer<Result<Session>> callback) {
        if (response.error != null) { callback.accept(Result.failure(response.error)); return; }
        try {
            JsonValue root = new JsonReader().parse(response.value);
            JsonValue user = root.get("user");
            callback.accept(Result.success(new Session(root.getString("token"),
                user == null ? "" : user.getString("username", ""))));
        } catch (RuntimeException error) { callback.accept(Result.failure("The server returned an invalid login response")); }
    }

    private void progressResult(Result<String> response, Consumer<Result<GameProgress>> callback) {
        if (response.error != null) { callback.accept(Result.failure(response.error)); return; }
        try {
            JsonValue root = new JsonReader().parse(response.value);
            JsonValue data = root.get("progress");
            if (data == null || data.isNull()) { callback.accept(Result.failure("No saved progress yet")); return; }
            callback.accept(Result.success(new Json().readValue(GameProgress.class, data)));
        } catch (RuntimeException error) { callback.accept(Result.failure("The server returned invalid saved progress")); }
    }

    private void submit(String method, String path, String token, String body, Consumer<Result<String>> callback) {
        requests.execute(() -> {
            HttpURLConnection connection = null;
            try {
                connection = (HttpURLConnection) URI.create(baseUrl + path).toURL().openConnection();
                connection.setInstanceFollowRedirects(false);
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
        Session(String token, String username) { this.token = token; this.username = username; }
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
