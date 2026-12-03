package com.finprooop.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import java.util.List;

public class Player {

    private float x = 50;
    private float y = 48;

    private final float width = 24;
    private final float height = 32;
    private final float speed = 180;

    private float velocityY = 0;
    private final float gravity = -900;
    private final float jumpForce = 400;

    private boolean grounded = true;

    private static final int MAX_HEALTH = 5;
    private int health = MAX_HEALTH;

    private final int leftKey;
    private final int rightKey;
    private final int jumpKey;

    private final float spawnX;

    // Default player constructor
    public Player() {
        this(
            50, 48,
            Input.Keys.A,
            Input.Keys.D,
            Input.Keys.SPACE
        );
    }

    // Multiplayer constructor
    public Player(float x, float y,
                  int leftKey, int rightKey, int jumpKey) {

        this.x = x;
        this.y = y;
        this.spawnX = x;

        this.leftKey = leftKey;
        this.rightKey = rightKey;
        this.jumpKey = jumpKey;
    }

    // Player movement
    public void update(float delta, Rectangle floor) {

        if (Gdx.input.isKeyPressed(leftKey)) {
            x -= speed * delta;
        }

        if (Gdx.input.isKeyPressed(rightKey)) {
            x += speed * delta;
        }

        if (Gdx.input.isKeyJustPressed(jumpKey)
            && grounded) {

            velocityY = jumpForce;
            grounded = false;
        }

        velocityY += gravity * delta;
        y += velocityY * delta;

        if (y <= floor.y + floor.height
            && velocityY <= 0) {

            y = floor.y + floor.height;
            velocityY = 0;
            grounded = true;
        }

        x = Math.max(0, Math.min(x, 480 - width));
    }

    // Player movement with multiple platforms
    public void updateWithPlatforms(
        float delta, List<Rectangle> platforms
    ) {

        if (Gdx.input.isKeyPressed(leftKey)) {
            x -= speed * delta;
        }

        if (Gdx.input.isKeyPressed(rightKey)) {
            x += speed * delta;
        }

        if (Gdx.input.isKeyJustPressed(jumpKey)
            && grounded) {

            velocityY = jumpForce;
            grounded = false;
        }

        float previousY = y;

        velocityY += gravity * delta;
        y += velocityY * delta;

        grounded = false;

        if (velocityY <= 0) {

            for (Rectangle platform : platforms) {

                boolean horizontalOverlap =
                    x + width > platform.x &&
                        x < platform.x + platform.width;

                boolean landingOnPlatform =
                    previousY >= platform.y + platform.height &&
                        y <= platform.y + platform.height;

                if (horizontalOverlap && landingOnPlatform) {

                    y = platform.y + platform.height;
                    velocityY = 0;
                    grounded = true;

                    break;
                }
            }
        }

        x = Math.max(0, Math.min(x, 480 - width));
    }

    // Render player
    public void render(ShapeRenderer shapes) {

        if (leftKey == Input.Keys.A) {

            // Player 1 color
            shapes.setColor(1f, 0.85f, 0.2f, 1f);

        } else {

            // Player 2 color
            shapes.setColor(0.3f, 0.65f, 1f, 1f);
        }

        shapes.rect(x, y, width, height);
    }

    // Health getter
    public int getHealth() {
        return health;
    }

    // Maximum health getter
    public int getMaxHealth() {
        return MAX_HEALTH;
    }

    // Reduce player health
    public void takeDamage(int damage) {

        health = Math.max(
            0, health - Math.max(0, damage)
        );
    }

    // Check player condition
    public boolean isAlive() {
        return health > 0;
    }

    // Player collision boundary
    public void writeBounds(Rectangle bounds) {
        bounds.set(x, y, width, height);
    }

    // Reset player condition
    public void respawn(Rectangle floor) {

        x = spawnX;
        y = floor.y + floor.height;

        velocityY = 0;
        grounded = true;

        health = MAX_HEALTH;
    }
}
