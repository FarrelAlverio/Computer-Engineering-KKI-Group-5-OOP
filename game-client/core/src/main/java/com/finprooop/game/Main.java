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

    private static final int MAX_HEALTH = 5;
    private static final float DAMAGE_COOLDOWN = 1f;

    private final Rectangle playerBounds = new Rectangle();
    private final Rectangle hazard = new Rectangle(254, 48, 28, 14);

    private FitViewport viewport;
    private ShapeRenderer shapes;
    private SpriteBatch batch;

    private TextureRegion coinSprite;
    private TextureRegion eggSprite;

    private Hud hud;
    private Map map;
    private Player player;

    private Collectible[] collectibles;

    private int health = MAX_HEALTH;
    private int coins = 0;
    private int eggs = 0;

    private float invulnerability;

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
        player = new Player();

        initializeCollectibles();
    }

    private void initializeCollectibles() {
        collectibles = new Collectible[] {
            new Collectible(COIN, 106, 54, 14, 14),
            new Collectible(COIN, 155, 54, 14, 14),
            new Collectible(COIN, 225, 101, 14, 14),
            new Collectible(COIN, 304, 54, 14, 14),
            new Collectible(COIN, 416, 54, 14, 14),

            new Collectible(EASTER_EGG, 181, 113, 15, 18),
            new Collectible(EASTER_EGG, 378, 114, 15, 18)
        };
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    @Override
    public void render() {
        ScreenUtils.clear(0.15f, 0.15f, 0.20f, 1f);

        float delta = Math.min(
            Gdx.graphics.getDeltaTime(), 0.033f
        );

        update(delta);

        viewport.apply();

        shapes.setProjectionMatrix(
            viewport.getCamera().combined
        );

        shapes.begin(ShapeRenderer.ShapeType.Filled);

        map.render(shapes);
        renderHazard();
        player.render(shapes);

        shapes.end();

        batch.setProjectionMatrix(
            viewport.getCamera().combined
        );

        batch.begin();

        for (Collectible item : collectibles) {
            item.render(batch, coinSprite, eggSprite);
        }

        hud.render(
            batch,
            coinSprite,
            eggSprite,
            health,
            MAX_HEALTH,
            coins,
            eggs
        );

        if (health == 0) {
            hud.renderGameOver(batch);
        }

        batch.end();
    }

    private void update(float delta) {

        if (health == 0) {

            if (Gdx.input.isKeyJustPressed(Input.Keys.R)) {

                health = MAX_HEALTH;
                invulnerability = 0f;

                coins = 0;
                eggs = 0;

                player.respawn(map.getFloor());

                initializeCollectibles();
            }

            return;
        }

        invulnerability = Math.max(
            0f, invulnerability - delta
        );

        player.update(delta, map.getFloor());
        player.writeBounds(playerBounds);

        // Player damage detection

        if (invulnerability == 0f
            && playerBounds.overlaps(hazard)) {

            health--;
            invulnerability = DAMAGE_COOLDOWN;

            return;
        }

        // Collectible collision detection

        for (Collectible item : collectibles) {

            Collectible.Kind collected =
                item.tryCollect(playerBounds);

            if (collected == COIN) {

                coins++;

                System.out.println(
                    "Coins collected: " + coins
                );

            } else if (collected == EASTER_EGG) {

                eggs++;

                System.out.println(
                    "Easter Eggs collected: " + eggs
                );
            }
        }
    }

    private void renderHazard() {

        shapes.setColor(0.95f, 0.33f, 0.39f, 1f);

        float spikeWidth = hazard.width / 2;

        for (int spike = 0; spike < 2; spike++) {

            float left = hazard.x + spike * spikeWidth;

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

    @Override
    public void dispose() {

        shapes.dispose();
        batch.dispose();

        coinSprite.getTexture().dispose();
        eggSprite.getTexture().dispose();

        hud.dispose();
    }
}
