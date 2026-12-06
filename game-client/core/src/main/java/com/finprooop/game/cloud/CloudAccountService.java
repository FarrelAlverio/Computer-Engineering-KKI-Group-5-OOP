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

    private int balance;
    private final java.util.Set<String> skins = new java.util.HashSet<>();
    private boolean walletBusy;
    private long walletRetryAt;

    public int balance() { return balance; }
    public boolean owns(String skin) { return skins.contains(skin); }

    private com.badlogic.gdx.Preferences queue() {
        return Gdx.app.getPreferences("yeezki-coins-" + username.toLowerCase(java.util.Locale.ROOT));
    }

    public void collectCoin(String runId, int coinId) {
        if (!isSignedIn()) return;
        queue().putBoolean(runId + ":" + coinId, true).flush();
        pumpWallet();
    }

    public void pumpWallet() {
        if (!isSignedIn() || walletBusy || System.currentTimeMillis() < walletRetryAt) return;
        var pending = queue().get().keySet().iterator();
        if (!pending.hasNext()) return;
        String key = pending.next();
        String[] parts = key.split(":");
        wallet("{\"runId\":\"" + parts[0] + "\",\"coinId\":" + parts[1] + "}", error -> {
            if (error == null) {
                queue().remove(key);
                queue().flush();
            } else {
                walletRetryAt = System.currentTimeMillis() + 5000;
            }
        });
    }

    public void buySkin(String skin, Consumer<String> done) {
        if (!isSignedIn()) { done.accept("Sign in to unlock skins"); return; }
        if (walletBusy) { done.accept("Wallet syncing. Try again."); return; }
        wallet("{\"skin\":\"" + skin + "\"}", done);
    }

    private void wallet(String body, Consumer<String> done) {
        String session = token;
        walletBusy = true;
        api.wallet(session, body, result -> onUi(() -> {
            if (!session.equals(token)) return;
            walletBusy = false;
            if (!result.succeeded()) { done.accept(result.error); return; }
            try {
                var state = new com.badlogic.gdx.utils.JsonReader().parse(result.value);
                balance = state.getInt("balance");
                skins.clear();
                for (var value : state.get("unlocked")) skins.add(value.asString());
            } catch (RuntimeException error) {
                done.accept("Invalid wallet response");
                return;
            }
            done.accept(null);
        }));
    }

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
        var pending = checkpointPreferences().getString("pending", "");
        if (!pending.isEmpty()) {
            try {
                loadedProgress = GameProgress.read(new com.badlogic.gdx.utils.JsonReader().parse(pending));
            } catch (RuntimeException error) {
                checkpointPreferences().remove("pending");
                checkpointPreferences().flush();
            }
            if (loadedProgress != null) {
                callback.accept(CloudApiClient.Result.success(loadedProgress));
                return;
            }
        }
        api.loadProgress(token, result -> onUi(() -> {
            if (result.succeeded()) loadedProgress = result.value;
            callback.accept(result);
        }));
    }

    public void loadTimes(String mode, Consumer<CloudApiClient.Result<String>> callback) {
        api.loadTimes(mode, result -> onUi(() -> callback.accept(result)));
    }

    private com.badlogic.gdx.Preferences checkpointPreferences() {
        return Gdx.app.getPreferences("yeezki-checkpoint-" + username.toLowerCase(java.util.Locale.ROOT));
    }

    public void saveProgress(GameProgress progress, Consumer<CloudApiClient.Result<GameProgress>> callback) {
        if (token == null || progress == null) return;
        String session = token;
        var checkpoint = checkpointPreferences();
        String snapshot = progress.encode();
        checkpoint.putString("pending", snapshot).flush();
        saveStatus = "CHECKPOINT SAVED ON THIS DEVICE";
        api.saveProgress(session, progress, result -> onUi(() -> {
            if (!session.equals(token)) return;
            if (result.succeeded() && snapshot.equals(checkpoint.getString("pending"))) {
                checkpoint.remove("pending");
                checkpoint.flush();
                saveStatus = "PROGRESS SAVED";
            } else if (!result.succeeded()) {
                saveStatus = "CHECKPOINT SAVED LOCALLY. CLOUD SYNC FAILED";
            }
            callback.accept(result);
        }));
    }

    public void signOut() { token = null; username = null; balance = 0; skins.clear(); walletBusy = false; loadedProgress = null; saveStatus = ""; }

    private void acceptSession(CloudApiClient.Session session) {
        token = session.token;
        username = session.username;
        balance = 0;
        skins.clear();
        walletRetryAt = 0;
        wallet(null, error -> pumpWallet());
        saveStatus = "";
        loadedProgress = null;
    }

    private void onUi(Runnable callback) {
        if (Gdx.app == null) return;
        Gdx.app.postRunnable(callback);
    }
}
