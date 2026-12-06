package com.finprooop.game.cloud;

/** The concert dock checkpoint, or the completed run recorded after the boss. */
public final class GameProgress {
    public int playerCount = 1;
    public int[] characters = {0};
    public boolean[] collected = new boolean[30];
    public String runId;
    public String[] skinIds;
    public boolean completed;
    public long finishedMillis;
    public static GameProgress read(com.badlogic.gdx.utils.JsonValue root) {
        GameProgress progress = new GameProgress();
        progress.playerCount = root.getInt("playerCount", 1);
        progress.characters = root.get("characters").asIntArray();
        progress.collected = root.get("collected").asBooleanArray();
        progress.completed = root.getBoolean("completed", false);
        progress.finishedMillis = root.getLong("finishedMillis", 0);
        progress.runId = root.getString("runId", null);
        var ids = root.get("skinIds");
        if (ids != null && !ids.isNull()) progress.skinIds = ids.asStringArray();
        return progress;
    }

    public String encode() {
        var json = new com.badlogic.gdx.utils.Json(com.badlogic.gdx.utils.JsonWriter.OutputType.json);
        return "{\"playerCount\":" + playerCount
            + ",\"characters\":" + json.toJson(characters)
            + ",\"skinIds\":" + json.toJson(skinIds)
            + ",\"collected\":" + json.toJson(collected)
            + ",\"completed\":" + completed
            + ",\"finishedMillis\":" + finishedMillis
            + ",\"runId\":" + json.toJson(runId) + "}";
    }
}