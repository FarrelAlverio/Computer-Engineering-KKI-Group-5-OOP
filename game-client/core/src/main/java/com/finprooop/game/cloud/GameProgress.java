package com.finprooop.game.cloud;

/** The concert dock checkpoint, or the completed run recorded after the boss. */
public final class GameProgress {
    public int playerCount = 1;
    public int[] characters = {0};
    public boolean[] collected = new boolean[7];
    public boolean completed;
    public long finishedMillis;
}
