
package com.finprooop.game;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;

import static com.finprooop.game.Collectible.Kind.COIN;
import static com.finprooop.game.Collectible.Kind.EASTER_EGG;

public class Main extends ApplicationAdapter {

    private static final int MAX_EGGS = 5;
    private static final float DAMAGE_COOLDOWN = 1f;

    private final Rectangle playerBounds = new Rectangle();
    private final Rectangle player2Bounds = new Rectangle();

    private final Rectangle hazard =
        new Rectangle(254, 48, 28, 14);

    private FitViewport viewport;
    private ShapeRenderer shapes;
    private SpriteBatch batch;

    private TextureRegion coinSprite;
    private TextureRegion eggSprite;

    private Hud hud;
    private Map map;

    private Player player;
    private Player player2;

    private Collectible[] collectibles;

    private int coins = 0;
    private int eggs = 0;

    private float invulnerability = 0f;
    private float invulnerabilityP2 = 0f;

    @Override
    public void create() {

        viewport = new FitViewport(480, 270);

        shapes = new ShapeRenderer();
        batch = new SpriteBatch();

        coinSprite = new TextureRegion(
            new Texture("collectibles/coin.png")
        );

        eggSprite = new TextureRegion(
            new Texture("collectibles/easter_egg.png")
        );

        hud = new Hud();
        map = new Map();

        initializePlayers();
        initializeCollectibles();
    }

    // Initialize Player 1 and Player 2

    private void initializePlayers() {

        player = new Player(
            50, 48,
            Input.Keys.A,
            Input.Keys.D,
            Input.Keys.SPACE
        );

        player2 = new Player(
            400, 48,
            Input.Keys.LEFT,
            Input.Keys.RIGHT,
            Input.Keys.UP
        );
    }

    // Initialize coins and Easter Eggs

    private void initializeCollectibles() {

        collectibles = new Collectible[] {

            // Coins

            new Collectible(COIN, 106, 54, 14, 14),
            new Collectible(COIN, 155, 54, 14, 14),
            new Collectible(COIN, 225, 101, 14, 14),
            new Collectible(COIN, 304, 54, 14, 14),
            new Collectible(COIN, 416, 54, 14, 14),

            // Easter Egg mission

            new Collectible(EASTER_EGG, 85, 54, 15, 18),
            new Collectible(EASTER_EGG, 181, 113, 15, 18),
            new Collectible(EASTER_EGG, 280, 54, 15, 18),
            new Collectible(EASTER_EGG, 378, 114, 15, 18),
            new Collectible(EASTER_EGG, 450, 54, 15, 18)
        };
    }

    @Override
    public void resize(int width, int height) {

        viewport.update(width, height, true);
    }

    @Override
    public void render() {

        ScreenUtils.clear(
            0.15f, 0.15f, 0.20f, 1f
        );

        float delta = Math.min(
            Gdx.graphics.getDeltaTime(), 0.033f
        );

        update(delta);

        viewport.apply();

        shapes.setProjectionMatrix(
            viewport.getCamera().combined
        );

        shapes.begin(ShapeRenderer.ShapeType.Filled);

        // Render game environment

        map.render(shapes);

        renderHazard();

        // Render both players

        if (player.isAlive()) {
            player.render(shapes);
        }

        if (player2.isAlive()) {
            player2.render(shapes);
        }

        shapes.end();

        batch.setProjectionMatrix(
            viewport.getCamera().combined
        );

        batch.begin();

        // Render collectibles

        for (Collectible item : collectibles) {

            item.render(
                batch,
                coinSprite,
                eggSprite
            );
        }

        // Multiplayer HUD

        hud.render(
            batch,
            coinSprite,
            eggSprite,
            player.getHealth(),
            player2.getHealth(),
            player.getMaxHealth(),
            coins,
            eggs
        );

        // Game over condition

        if (!player.isAlive() &&
            !player2.isAlive()) {

            hud.renderGameOver(batch);
        }

        batch.end();
    }

    // Main gameplay update

    private void update(float delta) {

        // Restart when both players are defeated

        if (!player.isAlive() &&
            !player2.isAlive()) {

            if (Gdx.input.isKeyJustPressed(Input.Keys.R)) {

                restartGame();
            }

            return;
        }

        // Independent damage cooldown

        invulnerability = Math.max(
            0f,
            invulnerability - delta
        );

        invulnerabilityP2 = Math.max(
            0f,
            invulnerabilityP2 - delta
        );

        // Player 1 movement and damage

        if (player.isAlive()) {

            player.update(delta, map.getFloor());

            player.writeBounds(playerBounds);

            if (invulnerability == 0f &&
                playerBounds.overlaps(hazard)) {

                player.takeDamage(1);

                invulnerability = DAMAGE_COOLDOWN;
            }
        }

        // Player 2 movement and damage

        if (player2.isAlive()) {

            player2.update(delta, map.getFloor());

            player2.writeBounds(player2Bounds);

            if (invulnerabilityP2 == 0f &&
                player2Bounds.overlaps(hazard)) {

                player2.takeDamage(1);

                invulnerabilityP2 = DAMAGE_COOLDOWN;
            }
        }

        // Shared collectible system

        updateCollectibles();
    }

    // Collectible collision detection

    private void updateCollectibles() {

        for (Collectible item : collectibles) {

            Collectible.Kind collected = null;

            // Check Player 1 collision

            if (player.isAlive()) {

                collected = item.tryCollect(
                    playerBounds
                );
            }

            // Check Player 2 collision

            if (collected == null &&
                player2.isAlive()) {

                collected = item.tryCollect(
                    player2Bounds
                );
            }

            // Increase collectible counters

            if (collected == COIN) {

                coins++;

                System.out.println(
                    "Coins collected: " + coins
                );

            } else if (collected == EASTER_EGG) {

                if (eggs < MAX_EGGS) {

                    eggs++;

                    System.out.println(
                        "Easter Eggs: " +
                            eggs + "/" + MAX_EGGS
                    );

                    if (eggs == MAX_EGGS) {

                        System.out.println(
                            "MISSION COMPLETED!"
                        );
                    }
                }
            }
        }
    }

    // Restart gameplay

    private void restartGame() {

        player.respawn(map.getFloor());
        player2.respawn(map.getFloor());

        coins = 0;
        eggs = 0;

        invulnerability = 0f;
        invulnerabilityP2 = 0f;

        initializeCollectibles();
    }

    // Render hazard

    private void renderHazard() {

        shapes.setColor(
            0.95f, 0.33f, 0.39f, 1f
        );

        float spikeWidth = hazard.width / 2;

        for (int spike = 0; spike < 2; spike++) {

            float left =
                hazard.x + spike * spikeWidth;

            shapes.triangle(
                left,
                hazard.y,
                left + spikeWidth,
                hazard.y,
                left + spikeWidth / 2,
                hazard.y + hazard.height
            );
        }
    }

    // Release resources

    @Override
    public void dispose() {

        shapes.dispose();
        batch.dispose();

        coinSprite.getTexture().dispose();
        eggSprite.getTexture().dispose();

        hud.dispose();
    }
}
