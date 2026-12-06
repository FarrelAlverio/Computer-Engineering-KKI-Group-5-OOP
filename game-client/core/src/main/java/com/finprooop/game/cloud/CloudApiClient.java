package com.finprooop.game.cloud;

import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;

import java.util.function.Consumer;

/** Small asynchronous HTTP client for the Vercel API; it never persists credentials locally. */
public final class CloudApiClient {
    private static final int TIMEOUT_MS = 10_000;
    private final String baseUrl;
    private final java.util.ArrayDeque<Runnable> requests = new java.util.ArrayDeque<>();

    public CloudApiClient() {
        this(System.getProperty("yeezki.api.baseUrl",
            "https://yezkii-backend.vercel.app/api"));
    }

    public CloudApiClient(String baseUrl) {
        if (baseUrl == null || !baseUrl.matches("https://[^/\\s]+.*|http://(?:localhost|127\\.0\\.0\\.1)(?::[0-9]+)?/.*"))
            throw new IllegalArgumentException("Use HTTPS for the cloud API");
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

    void wallet(String token, String body, Consumer<Result<String>> callback) {
        submit(body == null ? "GET" : "POST", "/wallet", token, body, callback);
    }

    public void loadTimes(String mode, Consumer<Result<String>> callback) {
        submit("GET", "/scores?mode=" + mode, null, null, callback);
    }

    private String progressJson(GameProgress progress) {
        return progress.encode();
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
            callback.accept(Result.success(GameProgress.read(data)));
        } catch (RuntimeException error) { callback.accept(Result.failure("The server returned invalid saved progress")); }
    }

    private void submit(String method, String path, String token, String body, Consumer<Result<String>> callback) {
        boolean idle = requests.isEmpty();
        requests.add(() -> {
            var request = new com.badlogic.gdx.Net.HttpRequest(method);
            request.setUrl(baseUrl + path);
            request.setTimeOut(TIMEOUT_MS);
            request.setHeader("Accept", "application/json");
            if (token != null) request.setHeader("Authorization", "Bearer " + token);
            if (body != null) {
                request.setHeader("Content-Type", "application/json; charset=utf-8");
                request.setContent(body);
            }
            com.badlogic.gdx.Gdx.net.sendHttpRequest(request, new com.badlogic.gdx.Net.HttpResponseListener() {
                public void handleHttpResponse(com.badlogic.gdx.Net.HttpResponse response) {
                    int status = response.getStatus().getStatusCode();
                    String data = response.getResultAsString();
                    complete(status >= 200 && status < 300 ? Result.success(data) : Result.failure(errorMessage(data, status)));
                }
                public void failed(Throwable error) { complete(Result.failure("Could not reach the cloud service")); }
                public void cancelled() { complete(Result.failure("Cloud request cancelled")); }
                private void complete(Result<String> result) {
                    com.badlogic.gdx.Gdx.app.postRunnable(() -> {
                        try { callback.accept(result); }
                        finally {
                            requests.remove();
                            if (!requests.isEmpty()) requests.element().run();
                        }
                    });
                }
            });
        });
        if (idle) requests.element().run();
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
