package com.finprooop.game.powerups;

import com.finprooop.game.systems.GameWorld;

public class SpringPowerUp implements PowerUp {
    private final float impulse;

    public SpringPowerUp(float impulse) {
        this.impulse = impulse;
    }

    @Override
    public void apply(GameWorld world) {
        world.springJump(impulse);
    }
}
