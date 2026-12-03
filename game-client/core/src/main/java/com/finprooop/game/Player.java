package com.finprooop.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;

import java.util.List;

public class Player {
    private float x;
    private float y = 48;
    private final float width = 24;
    private final float height = 32;
    private final float speed = 180;
    private float velocityY = 0;
    private final float gravity = -900;
    private final float jumpForce = 400;
    private boolean grounded = true;

    private final int playerNumber;
    private final int leftKey;
    private final int rightKey;
    private final int jumpKey;
    private final int attackKey;
    private final int dashKey;

    private boolean facingRight;
    private float dashTimer = 0;
    private float dashCooldown = 0;
    private float attackTimer = 0;

    private final float dashSpeed = 480;
    private final float dashDuration = 0.16f;
    private final float dashCooldownTime = 0.65f;
    private final float attackDuration = 0.18f;
    private final float attackRange = 34;

    private final Rectangle bounds = new Rectangle();
    private final Rectangle attackBounds = new Rectangle();

    public Player() {
        this(1);
    }

    public Player(int playerNumber) {
        if (playerNumber != 1 && playerNumber != 2) {
            throw new IllegalArgumentException("Player number must be 1 or 2");
        }

        this.playerNumber = playerNumber;

        if (playerNumber == 1) {
            x = 50;
            facingRight = true;

            leftKey = Input.Keys.A;
            rightKey = Input.Keys.D;
            jumpKey = Input.Keys.W;
            attackKey = Input.Keys.F;
            dashKey = Input.Keys.G;

        } else {
            x = 480 - 50 - width;
            facingRight = false;

            leftKey = Input.Keys.LEFT;
            rightKey = Input.Keys.RIGHT;
            jumpKey = Input.Keys.UP;
            attackKey = Input.Keys.M;
            dashKey = Input.Keys.N;
        }

        updateBounds();
    }

    // Player Movement
    public void update(float delta, Rectangle floor) {
        java.util.List<Rectangle> platforms = new java.util.ArrayList<>();
        platforms.add(floor);
        updateWithPlatforms(delta, platforms);
    }

    // Update player with multiple platforms
    public void updateWithPlatforms(float delta, List<Rectangle> platforms) {
        if (delta <= 0 || platforms == null || platforms.isEmpty()) {
            return;
        }

        dashCooldown = Math.max(0, dashCooldown - delta);
        attackTimer = Math.max(0, attackTimer - delta);

        boolean movingLeft = Gdx.input.isKeyPressed(leftKey);
        boolean movingRight = Gdx.input.isKeyPressed(rightKey);

        float direction = 0;

        if (movingLeft && !movingRight) {
            direction = -1;
            facingRight = false;

        } else if (movingRight && !movingLeft) {
            direction = 1;
            facingRight = true;
        }

        // Player Jump
        if (Gdx.input.isKeyJustPressed(jumpKey) && grounded) {
            velocityY = jumpForce;
            grounded = false;
        }

        // Player Dash
        if (Gdx.input.isKeyJustPressed(dashKey) && dashCooldown <= 0) {
            dashTimer = dashDuration;
            dashCooldown = dashCooldownTime;

            if (direction != 0) {
                facingRight = direction > 0;
            }
        }

        // Player Attack
        if (Gdx.input.isKeyJustPressed(attackKey)) {
            attackTimer = attackDuration;
        }

        // Horizontal Movement
        if (dashTimer > 0) {
            x += (facingRight ? 1 : -1) * dashSpeed * delta;
            dashTimer = Math.max(0, dashTimer - delta);

        } else {
            x += direction * speed * delta;
        }

        // Gravity and vertical movement
        float previousY = y;

        velocityY += gravity * delta;
        y += velocityY * delta;

        grounded = false;

        // Platform Collision
        if (velocityY <= 0) {
            for (Rectangle platform : platforms) {
                if (platform == null) {
                    continue;
                }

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

        // Keep player inside the map
        x = Math.max(0, Math.min(x, 480 - width));

        updateBounds();
    }

    // Update player collision and attack range
    private void updateBounds() {
        bounds.set(x, y, width, height);

        float attackX;

        if (facingRight) {
            attackX = x + width;
        } else {
            attackX = x - attackRange;
        }

        attackBounds.set(
            attackX,
            y + 5,
            attackRange,
            height - 10
        );
    }

    // Get player collision bounds
    public void writeBounds(Rectangle target) {
        target.set(x, y, width, height);
    }

    // Get attack range
    public void writeAttackBounds(Rectangle target) {
        updateBounds();
        target.set(attackBounds);
    }

    // Check attack state
    public boolean isAttacking() {
        return attackTimer > 0;
    }

    // Check dash state
    public boolean isDashing() {
        return dashTimer > 0;
    }

    // Get player number
    public int getPlayerNumber() {
        return playerNumber;
    }

    // Get facing direction
    public boolean isFacingRight() {
        return facingRight;
    }

    // Render player
    public void render(ShapeRenderer shapes) {
        updateBounds();

        // Show attack range while attacking
        if (isAttacking()) {
            shapes.setColor(1f, 0.35f, 0.2f, 1f);

            shapes.rect(
                attackBounds.x,
                attackBounds.y,
                attackBounds.width,
                attackBounds.height
            );
        }

        // Different color for each player
        if (playerNumber == 1) {
            shapes.setColor(1f, 0.85f, 0.2f, 1f);
        } else {
            shapes.setColor(0.25f, 0.65f, 1f, 1f);
        }

        shapes.rect(x, y, width, height);
    }
}
