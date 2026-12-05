package com.finprooop.game.cloud;

/** Cloud progress payload. Public fields are serialized by LibGDX's Json utility. */
public final class GameProgress {
    public int currentStage = 1;
    public int coins;
    public int eggs;
    public int targetEggs = 5;
    public boolean completed;
    public int playerCount = 1;
    public int[] characters = {0};

    public GameProgress() { }

    public GameProgress(int currentStage, int coins, int eggs, int targetEggs,
                        boolean completed, int playerCount, int[] characters) {
        this.currentStage = currentStage;
        this.coins = coins;
        this.eggs = eggs;
        this.targetEggs = targetEggs;
        this.completed = completed;
        this.playerCount = playerCount;
        this.characters = characters == null ? new int[] {0} : characters.clone();
    }
}
