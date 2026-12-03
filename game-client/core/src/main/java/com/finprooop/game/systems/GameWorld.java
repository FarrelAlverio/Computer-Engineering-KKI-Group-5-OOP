package com.finprooop.game.systems;

import com.finprooop.game.weapons.Instrument;
import com.finprooop.game.powerups.PowerUp;

public class GameWorld {
    private Instrument currentInstrument;
    private float speedMultiplier = 1f;
    private float speedTimer = 0f;
    private float playerVy = 0f;

    public void setInstrument(Instrument instrument) {
        this.currentInstrument = instrument;
    }

    public Instrument getCurrentInstrument() {
        return currentInstrument;
    }

    public void useInstrument() {
        if (currentInstrument == null) {
            return;
        }
        currentInstrument.use(this);
    }

    public void applyPowerUp(PowerUp powerUp) {
        if (powerUp == null) {
            return;
        }
        powerUp.apply(this);
    }

    public void fireNote() {
        // spawn note projectiles
    }

    public void hitMelee() {
        // melee attack
    }

    public void playPiano() {

    }

    public void boostSpeed(float multiplier, float seconds) {
        if (multiplier <= 0f || seconds <= 0f) {
            return;
        }
        this.speedMultiplier = multiplier;
        this.speedTimer = seconds;
    }

    public void springJump(float impulse) {
        this.playerVy = impulse;
    }

    public void update(float delta) {
        if (delta <= 0f || speedTimer <= 0f) {
            return;
        }
        speedTimer -= delta;
        if (speedTimer <= 0f) {
            speedTimer = 0f;
            speedMultiplier = 1f;
        }
    }

    public float getSpeedMultiplier() {
        return speedMultiplier;
    }

    public float getPlayerVy() {
        return playerVy;
    }

    public float getSpeedTimer() {
        return speedTimer;
    }

    public boolean isSpeedBoosted() {
        return speedTimer > 0f;
    }
}
