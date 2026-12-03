package com.finprooop.game;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;

public class Main extends ApplicationAdapter {
    private static final int MAX_HEALTH = 5;
    private static final float DAMAGE_COOLDOWN = 0.55f;

    private FitViewport viewport;
    private ShapeRenderer shapes;
    private Map map;

    private Player player1;
    private Player player2;

    private final Rectangle player1Bounds = new Rectangle();
    private final Rectangle player2Bounds = new Rectangle();

    private final Rectangle player1Attack = new Rectangle();
    private final Rectangle player2Attack = new Rectangle();

    private int player1Health = MAX_HEALTH;
    private int player2Health = MAX_HEALTH;

    private float player1DamageCooldown = 0;
    private float player2DamageCooldown = 0;

    @Override
    public void create() {
        viewport = new FitViewport(480, 270);
        shapes = new ShapeRenderer();

        map = new Map();

        // Create two players with separate controls
        player1 = new Player(1);
        player2 = new Player(2);
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    @Override
    public void render() {
        ScreenUtils.clear(0.15f, 0.15f, 0.20f, 1f);

        float delta = Math.min(
            Gdx.graphics.getDeltaTime(),
            0.033f
        );

        // Update both players
        player1.updateWithPlatforms(delta, map.getPlatforms());
        player2.updateWithPlatforms(delta, map.getPlatforms());

        // Update damage cooldown
        player1DamageCooldown = Math.max(
            0,
            player1DamageCooldown - delta
        );

        player2DamageCooldown = Math.max(
            0,
            player2DamageCooldown - delta
        );

        // Check player attacks
        checkPlayerAttacks();

        viewport.apply();

        shapes.setProjectionMatrix(
            viewport.getCamera().combined
        );

        shapes.begin(ShapeRenderer.ShapeType.Filled);

        // Render map
        map.render(shapes);

        // Render players
        player1.render(shapes);
        player2.render(shapes);

        // Render health bars
        renderHealthBars();

        shapes.end();
    }

    // Check whether one player's attack hits the other player
    private void checkPlayerAttacks() {
        player1.writeBounds(player1Bounds);
        player2.writeBounds(player2Bounds);

        player1.writeAttackBounds(player1Attack);
        player2.writeAttackBounds(player2Attack);

        // Player 1 attacks Player 2
        if (
            player1.isAttacking()
                && player1DamageCooldown <= 0
                && player1Attack.overlaps(player2Bounds)
        ) {
            player2Health = Math.max(
                0,
                player2Health - 1
            );

            player1DamageCooldown = DAMAGE_COOLDOWN;
        }

        // Player 2 attacks Player 1
        if (
            player2.isAttacking()
                && player2DamageCooldown <= 0
                && player2Attack.overlaps(player1Bounds)
        ) {
            player1Health = Math.max(
                0,
                player1Health - 1
            );

            player2DamageCooldown = DAMAGE_COOLDOWN;
        }
    }

    // Display each player's health
    private void renderHealthBars() {
        float barWidth = 100;
        float barHeight = 10;
        float startY = 250;

        // Player 1 health bar
        shapes.setColor(0.25f, 0.15f, 0.15f, 1f);

        shapes.rect(
            20,
            startY,
            barWidth,
            barHeight
        );

        shapes.setColor(0.2f, 0.85f, 0.3f, 1f);

        shapes.rect(
            20,
            startY,
            barWidth * player1Health / MAX_HEALTH,
            barHeight
        );

        // Player 2 health bar
        shapes.setColor(0.25f, 0.15f, 0.15f, 1f);

        shapes.rect(
            360,
            startY,
            barWidth,
            barHeight
        );

        shapes.setColor(0.2f, 0.55f, 1f, 1f);

        shapes.rect(
            360,
            startY,
            barWidth * player2Health / MAX_HEALTH,
            barHeight
        );
    }

    @Override
    public void dispose() {
        shapes.dispose();
    }
}
