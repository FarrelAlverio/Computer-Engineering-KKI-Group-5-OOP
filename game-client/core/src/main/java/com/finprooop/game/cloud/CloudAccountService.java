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

    private CloudAccountService() { }
    public static CloudAccountService get() { return INSTANCE; }
    public boolean isSignedIn() { return token != null; }
    public String getUsername() { return username; }
    public GameProgress getLoadedProgress() { return loadedProgress; }
    public void clearLoadedProgress() { loadedProgress = null; }

    public void register(String username, String email, String password, Consumer<CloudApiClient.Result<CloudApiClient.Session>> callback) {
        api.register(username, email, password, result -> onUi(() -> {
            if (result.succeeded()) acceptSession(result.value);
            callback.accept(result);
        }));
    }

    public void login(String email, String password, Consumer<CloudApiClient.Result<CloudApiClient.Session>> callback) {
        api.login(email, password, result -> onUi(() -> {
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

    public void saveProgress(GameProgress progress) {
        if (token == null || progress == null) return;
        api.saveProgress(token, progress, result -> onUi(() -> {
            if (!result.succeeded()) Gdx.app.error("CloudProgress", result.error);
        }));
    }

    public void signOut() { token = null; username = null; loadedProgress = null; }

    private void acceptSession(CloudApiClient.Session session) {
        token = session.token;
        username = session.username;
        loadedProgress = null;
    }

    private void onUi(Runnable callback) {
        if (Gdx.app == null) return;
        Gdx.app.postRunnable(callback);
    }
}
