package com.finprooop.game.cloud;

import com.badlogic.gdx.Gdx;
import java.util.function.Consumer;

/** Session and progress coordinator. The token stays in memory for this game run only. */
public final class CloudAccountService {
    private static final CloudAccountService INSTANCE = new CloudAccountService();
    private final CloudApiClient api = new CloudApiClient();
    private String token;
    private String username;
    private GameProgress loadedProgress;
    private String saveStatus = "";

    public String getSaveStatus() { return saveStatus; }

    private CloudAccountService() { }
    public static CloudAccountService get() { return INSTANCE; }
    public boolean isSignedIn() { return token != null; }
    public String getUsername() { return username; }
    public GameProgress getLoadedProgress() { return loadedProgress; }
    public GameProgress takeLoadedProgress() {
        GameProgress progress = loadedProgress;
        loadedProgress = null;
        return progress;
    }
    public void clearLoadedProgress() { loadedProgress = null; }

    public void register(String username, String password, Consumer<CloudApiClient.Result<CloudApiClient.Session>> callback) {
        api.register(username, password, result -> onUi(() -> {
            if (result.succeeded()) acceptSession(result.value);
            callback.accept(result);
        }));
    }

    public void login(String username, String password, Consumer<CloudApiClient.Result<CloudApiClient.Session>> callback) {
        api.login(username, password, result -> onUi(() -> {
            if (result.succeeded()) acceptSession(result.value);
            callback.accept(result);
        }));
    }

    public void loadProgress(Consumer<CloudApiClient.Result<GameProgress>> callback) {
        if (token == null) { callback.accept(CloudApiClient.Result.failure("Sign in before loading cloud progress")); return; }
        api.loadProgress(token, result -> onUi(() -> {
            if (result.succeeded()) loadedProgress = result.value;
            callback.accept(result);
        }));
    }

    public void loadTimes(String mode, Consumer<CloudApiClient.Result<String>> callback) {
        api.loadTimes(mode, result -> onUi(() -> callback.accept(result)));
    }

    public void saveProgress(GameProgress progress, Consumer<CloudApiClient.Result<GameProgress>> callback) {
        if (token == null || progress == null) return;
        String session = token;
        saveStatus = "SAVING PROGRESS...";
        api.saveProgress(session, progress, result -> onUi(() -> {
            if (!session.equals(token)) return;
            saveStatus = result.succeeded() ? "PROGRESS SAVED" : "SAVE FAILED: " + result.error;
            callback.accept(result);
        }));
    }

    public void signOut() { token = null; username = null; loadedProgress = null; saveStatus = ""; }

    private void acceptSession(CloudApiClient.Session session) {
        token = session.token;
        username = session.username;
        saveStatus = "";
        loadedProgress = null;
    }

    private void onUi(Runnable callback) {
        if (Gdx.app == null) return;
        Gdx.app.postRunnable(callback);
    }
}
