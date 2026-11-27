package com.finprooop.game.powerups;

import com.finprooop.game.systems.GameWorld;

public class SpeedBooster implements PowerUp {
    private final float multiplier;
    private final float seconds;

    public SpeedBooster(float multiplier, float seconds) {
        this.multiplier = multiplier;
        this.seconds = seconds;
    }

    @Override
    public void apply(GameWorld world) {
        world.boostSpeed(multiplier, seconds);
    }
}
