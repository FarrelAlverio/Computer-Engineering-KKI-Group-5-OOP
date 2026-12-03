package com.finprooop.game.selection;

public class SelectionData {

    public final int[] characters = {0, 1};
    public final int[] weapons = {0, 1};

    public final boolean[] characterSet = {
        false, false
    };

    public final boolean[] weaponSet = {
        false, false
    };

    public boolean charactersReady() {
        return characterSet[0] && characterSet[1];
    }

    public boolean weaponsReady() {
        return weaponSet[0] && weaponSet[1];
    }

    public boolean allReady() {
        return charactersReady() && weaponsReady();
    }

    public void reset() {
        characters[0] = 0;
        characters[1] = 1;

        weapons[0] = 0;
        weapons[1] = 1;

        for (int i = 0; i < 2; i++) {
            characterSet[i] = false;
            weaponSet[i] = false;
        }
    }
}
