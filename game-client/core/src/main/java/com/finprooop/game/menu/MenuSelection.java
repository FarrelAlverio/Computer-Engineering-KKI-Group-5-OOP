package com.finprooop.game.menu;

/** Stores the independent choices for both local players. */
public final class MenuSelection {
    private static final String[] IDS = {"striped_jacket", "red_suit", "stunt_suit", "shutter_shades", "yeezus_mask"};
    private static final String[] CHARACTERS = {
        "characters/06_striped_jacket.png", "characters/07_red_suit.png",
        "characters/08_stunt_suit.png", "characters/09_shutter_shades.png", "characters/10_yeezus_mask.png"
    };
    private static final String[] CHARACTER_NAMES = {"Striped Jacket", "Red Suit", "Stunt Suit", "Shutter Shades", "Yeezus Mask"};
    private static final int[] PRICES = {0, 0, 30, 60, 90};

    public static String skinId(int index) { return IDS[index]; }
    public static int price(int index) { return PRICES[index]; }
    public static int savedSkin(com.finprooop.game.cloud.GameProgress progress, int player) {
        int index = 0;
        if (progress.skinIds != null && player < progress.skinIds.length) {
            for (int i = 0; i < IDS.length; i++) if (IDS[i].equals(progress.skinIds[player])) index = i;
        } else if (progress.characters != null && player < progress.characters.length) {
            int old = progress.characters[player];
            if (old >= 5 && old <= 9) index = old - 5;
        }
        return price(index) == 0 || com.finprooop.game.cloud.CloudAccountService.get().owns(skinId(index)) ? index : 0;
    }

    private static final String[] WEAPONS = {
        "weapons/guitar.png", "weapons/saxophone.png", "weapons/mic.png"
    };
    private static final String[] WEAPON_NAMES = {"Guitar", "Saxophone", "Microphone"};
    private int playerCount = 2;
    public int playerCount() { return playerCount; }
    public void setPlayerCount(int count) { if (count != 1 && count != 2) throw new IllegalArgumentException("player count"); playerCount = count; }
    private final int[] character = {0, 1};
    private final int[] weapon = {0, 1};
    private final boolean[] characterSet = new boolean[2];
    private final boolean[] weaponSet = new boolean[2];

    public void reset() {
        for (int p = 0; p < 2; p++) {
            character[p] = p; weapon[p] = p;
            characterSet[p] = false; weaponSet[p] = false;
        }
    }
    public int characterIndex(int p) { return character[p]; }
    public int weaponIndex(int p) { return weapon[p]; }
    public static int characterCount() { return CHARACTERS.length; }
    public static String characterNameForIndex(int index) { return CHARACTER_NAMES[Math.floorMod(index, CHARACTER_NAMES.length)]; }
    public static String characterAssetForIndex(int index) {
        return CHARACTERS[Math.floorMod(index, CHARACTERS.length)];
    }
    public String characterAsset(int p) { return characterAssetForIndex(character[p]); }
    public String weaponAsset(int p) { return WEAPONS[weapon[p]]; }
    public String characterName(int p) { return CHARACTER_NAMES[character[p]]; }
    public String weaponName(int p) { return WEAPON_NAMES[weapon[p]]; }
    public boolean characterConfirmed(int p) { return characterSet[p]; }
    public boolean ready(int p) { return characterSet[p]; }
    public boolean allReady() { return ready(0) && (playerCount == 1 || ready(1)); }
    public void moveCharacter(int p, int direction) {
        if (!characterSet[p]) character[p] = Math.floorMod(character[p] + direction, CHARACTERS.length);
    }
    public void moveWeapon(int p, int direction) {
        if (characterSet[p] && !weaponSet[p]) weapon[p] = Math.floorMod(weapon[p] + direction, WEAPONS.length);
    }
    public void confirmCharacter(int p) { characterSet[p] = true; }
    public void unlockCharacter(int p) { characterSet[p] = false; weaponSet[p] = false; }
    public void confirmWeapon(int p) { if (characterSet[p]) weaponSet[p] = true; }
    public void unlockWeapon(int p) { weaponSet[p] = false; }
}
