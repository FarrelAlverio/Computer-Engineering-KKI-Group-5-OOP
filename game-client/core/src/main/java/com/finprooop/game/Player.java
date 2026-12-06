package com.finprooop.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;

import java.util.ArrayList;
import java.util.List;

public class Player {
    private static final float PLAYER_WIDTH = 24;
    private static final float PLAYER_HEIGHT = 32;
    private static final float WORLD_WIDTH = Map.WIDTH;

    private final int playerNumber;
    private final float startX;

    private float x;
    private float y = 48;

    private final float width = PLAYER_WIDTH;
    private final float height = PLAYER_HEIGHT;

    private final float speed = 180;
    private float stunTime, knockback;
    boolean stunned() { return stunTime > 0; }
    void receiveRoar(float origin) {
        float offset = x+width/2-origin;
        float direction = offset == 0 ? (playerNumber == 1 ? -1 : 1) : Math.signum(offset);
        knockback = direction*250;
        velocityY = 210;
        grounded = false;
        footing = jumpSource = null;
        dashTimer = attackTimer = 0;
        stunTime = .6f;
    }
    private float velocityY = 0;
    private final float gravity = -900;
    private final float jumpForce = 400;

    boolean armed;
    boolean hasTrumpet;
    boolean usesTrumpet;
    Rectangle jumpSource;
    private Rectangle footing;

    boolean onPlatform() { return grounded; }
    float verticalSpeed() { return velocityY; }
    /** 0..1 through the current attack, or -1 when not attacking. */
    float attackProgress() { return attackTimer <= 0 ? -1 : 1 - attackTimer / attackDuration; }

    void walkIntoPosition(float stageX, float bossX) {
        x = stageX;
        y = 112;
        facingRight = x+width/2 < bossX;
        velocityY = dashTimer = attackTimer = 0;
        updateBounds();
    }

    void carry(float dx) { x += dx; updateBounds(); }

    void rideStagePlatform(Rectangle platform, float height) {
        if (footing == platform ||
            (height > 0 && grounded && platform.height == 0 && Math.abs(y-platform.y) < .01f &&
             x+width > platform.x && x < platform.x+platform.width)) {
            y = platform.y+height;
            footing = platform;
            updateBounds();
        }
    }

    void limitX(float maximum) {
        x = Math.min(x, maximum - width);
        updateBounds();
    }

    void respawnAt(float newX, float newY) {
        respawn();
        x = newX;
        y = newY;
        updateBounds();
    }

    private boolean grounded = true;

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

    private boolean attackHit = false;

    private final Rectangle bounds = new Rectangle();
    private final Rectangle attackBounds = new Rectangle();

    public Player() {
        this(1, 50);
    }

    public Player(int playerNumber) {
        this(playerNumber, playerNumber == 1 ? 50 : 406);
    }

    // Constructor with individual starting position
    public Player(int playerNumber, float startX) {
        if (playerNumber != 1 && playerNumber != 2) {
            throw new IllegalArgumentException(
                "Player number must be 1 or 2"
            );
        }

        this.playerNumber = playerNumber;
        this.startX = startX;
        this.x = startX;

        // Player 1: WASD, F attack, G dash
        if (playerNumber == 1) {
            facingRight = true;

            leftKey = Input.Keys.A;
            rightKey = Input.Keys.D;
            jumpKey = Input.Keys.W;
            attackKey = Input.Keys.F;
            dashKey = Input.Keys.G;

        } else {
            // Player 2: Arrow Keys, N attack, M dash
            facingRight = false;

            leftKey = Input.Keys.LEFT;
            rightKey = Input.Keys.RIGHT;
            jumpKey = Input.Keys.UP;
            attackKey = Input.Keys.N;
            dashKey = Input.Keys.M;
        }

        updateBounds();
    }

    // Player Movement
    public void update(float delta, Rectangle floor) {
        if (floor == null) {
            return;
        }

        List<Rectangle> platforms = new ArrayList<>();
        platforms.add(floor);

        updateWithPlatforms(delta, platforms);
    }

    // Update player with multiple platforms
    public void updateWithPlatforms(
        float delta,
        List<Rectangle> platforms
    ) {
        if (delta <= 0 || platforms == null || platforms.isEmpty()) {
            return;
        }

        dashCooldown = Math.max(0, dashCooldown - delta);
        attackTimer = Math.max(0, attackTimer - delta);

        boolean canAct = !stunned();
        boolean movingLeft = canAct && Gdx.input.isKeyPressed(leftKey);
        boolean movingRight = canAct && Gdx.input.isKeyPressed(rightKey);

        float direction = 0;

        if (movingLeft && !movingRight) {
            direction = -1;
            facingRight = false;

        } else if (movingRight && !movingLeft) {
            direction = 1;
            facingRight = true;
        }

        // Player Jump
        if (canAct && Gdx.input.isKeyJustPressed(jumpKey) && grounded) {
            jumpSource = footing;
            velocityY = jumpForce;
            grounded = false;
        }

        // Player Dash
        if (
            canAct && Gdx.input.isKeyJustPressed(dashKey)
                && dashCooldown <= 0
        ) {
            dashTimer = dashDuration;
            dashCooldown = dashCooldownTime;
        }

        // Player Attack
        if (canAct && armed && Gdx.input.isKeyJustPressed(attackKey)) {
            attackTimer = attackDuration;
            attackHit = false;
        }

        // Horizontal Movement
        if (!canAct) {
            x = Math.max(Map.SAFE,Math.min(Map.WIDTH-width,x+knockback*(stunTime/.6f)*delta));
            stunTime = Math.max(0,stunTime-delta);
        } else if (dashTimer > 0) {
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

        footing = null;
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
                    footing = platform;
                    jumpSource = null;
                    break;
                }
            }
        }

        // Keep player inside the map
        x = Math.max(
            0,
            Math.min(x, WORLD_WIDTH - width)
        );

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

    public Rectangle getAttackBounds() {
        updateBounds();
        return attackBounds;
    }

    // Check whether attack can damage an enemy
    public boolean canApplyAttack() {
        return attackTimer > 0 && !attackHit;
    }

    // Prevent multiple hits from one attack
    public void markAttackApplied() {
        attackHit = true;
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

    // Respawn player at starting position
    public void respawn() {
        stunTime = knockback = 0;
        x = startX;
        y = 48;

        velocityY = 0;
        grounded = true;

        footing = jumpSource = null;
        facingRight = playerNumber == 1;

        dashTimer = 0;
        dashCooldown = 0;
        attackTimer = 0;
        attackHit = false;

        updateBounds();
    }

    // Respawn player using floor position
    public void respawn(Rectangle floor) {
        respawn();

        if (floor != null) {
            y = floor.y + floor.height;
        }

        updateBounds();
    }

    // Render player
    public void render(ShapeRenderer shapes) {
        updateBounds();

        // Show attack range while attacking
        if (isAttacking() && !usesTrumpet) {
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
