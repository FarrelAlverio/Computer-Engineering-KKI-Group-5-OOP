package com.finprooop.game;

public final class StageTheme {

    private StageTheme() {}

    public static final int TOTAL_STAGES = 5;

    // Static background fallback
    public static final String[] STAGE_BACKGROUNDS = {
        "backgrounds/stage_01.png",
        "backgrounds/stage_02.png",
        "backgrounds/stage_03.png",
        "backgrounds/stage_04.png",
        "backgrounds/stage_05.png"
    };

    // Animated background folders
    public static final String[] ANIMATED_BACKGROUNDS = {
        "stage_animated/stage_01",
        "stage_animated/stage_02",
        "stage_animated/stage_03",
        "stage_animated/stage_04",
        "stage_animated/stage_05"
    };

    public static final String[] STAGE_NAMES = {
        "Neon Music Arena",
        "Music Festival",
        "Night Concert",
        "Hidden Ruins",
        "The Final World"
    };

    public static final String GAMEPLAY_MUSIC =
        "opening/audio/yeezki_title_theme.wav";

    public static final int MIN_EGGS = 5;
    public static final int MAX_EGGS = 10;
    public static final int MAX_HEALTH = 5;

    private static int getIndex(int stage) {
        return Math.max(
            0,
            Math.min(stage - 1, TOTAL_STAGES - 1)
        );
    }

    public static String getBackground(int stage) {
        return STAGE_BACKGROUNDS[getIndex(stage)];
    }

    public static String getAnimatedBackground(int stage) {
        return ANIMATED_BACKGROUNDS[getIndex(stage)];
    }

    public static String getStageName(int stage) {
        return STAGE_NAMES[getIndex(stage)];
    }

    public static boolean isFinalStage(int stage) {
        return stage == TOTAL_STAGES;
    }
}
