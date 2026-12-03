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

    private final Rectangle player1Bounds = new Rectangle();
    private final Rectangle player2Bounds = new Rectangle();
    private final Rectangle hazard = new Rectangle(254, 48, 28, 14);

    private FitViewport viewport;
    private ShapeRenderer shapes;
    private SpriteBatch batch;
    private TextureRegion coinSprite;
    private TextureRegion eggSprite;
    private Hud hud;
    private Arena arena;
    private Map map;
    private Player player1;
    private Player player2;
    private Collectible[] collectibles;

    private int player1Health = MAX_HEALTH;
    private int player2Health = MAX_HEALTH;
    private int coins;
    private int eggs;

    private float player1Invulnerability;
    private float player2Invulnerability;

    @Override
    public void create() {
        viewport = new FitViewport(480, 270);
        shapes = new ShapeRenderer();
        batch = new SpriteBatch();

        coinSprite = new TextureRegion(new Texture("collectibles/coin.png"));
        eggSprite = new TextureRegion(new Texture("collectibles/easter_egg.png"));

        hud = new Hud();
        map = new Map();

        player1 = new Player(1, 50);
        player2 = new Player(2, 406);

        resetRound();
    }

    private void resetRound() {
        arena = new Arena();

        player1.respawn();
        player2.respawn();

        player1Health = MAX_HEALTH;
        player2Health = MAX_HEALTH;

        player1Invulnerability = 0f;
        player2Invulnerability = 0f;

        coins = 0;
        eggs = 0;

        collectibles = new Collectible[] {
            new Collectible(COIN, 106, 54, 14, 14),
            new Collectible(COIN, 155, 54, 14, 14),
            new Collectible(COIN, 225, 101, 14, 14),
            new Collectible(COIN, 304, 54, 14, 14),
            new Collectible(COIN, 416, 54, 14, 14),
            new Collectible(EASTER_EGG, 181, 113, 15, 18),
            new Collectible(EASTER_EGG, 378, 114, 15, 18)
        };

        Gdx.graphics.setTitle("FinproOOP");
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    @Override
    public void render() {
        ScreenUtils.clear(0.15f, 0.15f, 0.20f, 1f);

        float delta = Math.min(Gdx.graphics.getDeltaTime(), 0.033f);
        update(delta);

        viewport.apply();
        shapes.setProjectionMatrix(viewport.getCamera().combined);

        shapes.begin(ShapeRenderer.ShapeType.Filled);

        map.render(shapes);
        renderHazard();

        for (Arena.Enemy enemy : arena.enemies) {
            shapes.setColor(1f, enemy.shooter ? .55f : .1f, .1f, 1f);
            shapes.rect(enemy.x, enemy.y, enemy.width, enemy.height);
        }

        shapes.setColor(1f, .2f, .2f, 1f);

        for (Arena.Shot shot : arena.shots) {
            shapes.rect(shot.x, shot.y, shot.width, shot.height);
        }

        if (arena.trumpet != null) {
            shapes.setColor(.2f, 1f, .3f, 1f);
            shapes.rect(
                arena.trumpet.x,
                arena.trumpet.y,
                arena.trumpet.width,
                arena.trumpet.height
            );
        }

        if (player1Health > 0) {
            player1.render(shapes);
        }

        if (player2Health > 0) {
            player2.render(shapes);
        }

        shapes.end();

        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();

        for (Collectible item : collectibles) {
            item.render(batch, coinSprite, eggSprite);
        }

        hud.render(
            batch,
            coinSprite,
            eggSprite,
            player1Health,
            player2Health,
            MAX_HEALTH,
            coins,
            eggs
        );

        if (player1Health == 0 && player2Health == 0) {
            hud.renderGameOver(batch);
        }

        batch.end();
    }

    private void update(float delta) {
        if (arena.won) {
            Gdx.graphics.setTitle(
                "FinproOOP - Boss defeated! Press R to restart"
            );

            if (Gdx.input.isKeyJustPressed(Input.Keys.R)) {
                resetRound();
            }

            return;
        }

        if (player1Health == 0 && player2Health == 0) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.R)) {
                resetRound();
            }

            return;
        }

        player1Invulnerability = Math.max(
            0f, player1Invulnerability - delta
        );

        player2Invulnerability = Math.max(
            0f, player2Invulnerability - delta
        );

        if (player1Health > 0) {
            player1.updateWithPlatforms(delta, map.getPlatforms());
            player1.writeBounds(player1Bounds);
        }

        if (player2Health > 0) {
            player2.updateWithPlatforms(delta, map.getPlatforms());
            player2.writeBounds(player2Bounds);
        }

        // Player 1 attack
        if (player1Health > 0 && player1.canApplyAttack()) {
            arena.damageEnemies(player1.getAttackBounds());
            player1.markAttackApplied();
        }

        // Player 2 attack
        if (player2Health > 0 && player2.canApplyAttack()) {
            arena.damageEnemies(player2.getAttackBounds());
            player2.markAttackApplied();
        }

        // Update enemies using living players as targets.
        if (player1Health > 0 && player2Health > 0) {
            arena.step(delta, player1Bounds, player2Bounds);
        } else if (player1Health > 0) {
            arena.step(delta, player1Bounds);
        } else if (player2Health > 0) {
            arena.step(delta, player2Bounds);
        }

        // Player 1 collision and health
        if (player1Health > 0) {
            boolean hit = arena.hits(player1Bounds)
                || player1Bounds.overlaps(hazard);

            if (player1Invulnerability == 0f && hit) {
                player1Health--;
                player1Invulnerability = DAMAGE_COOLDOWN;
            }
        }

        // Player 2 collision and health
        if (player2Health > 0) {
            boolean hit = arena.hits(player2Bounds)
                || player2Bounds.overlaps(hazard);

            if (player2Invulnerability == 0f && hit) {
                player2Health--;
                player2Invulnerability = DAMAGE_COOLDOWN;
            }
        }

        // Collectibles can be collected by either player.
        for (Collectible item : collectibles) {
            if (player1Health > 0) {
                collectItem(item, player1Bounds);
            }

            if (player2Health > 0) {
                collectItem(item, player2Bounds);
            }
        }
    }

    private void collectItem(Collectible item, Rectangle playerBounds) {
        Collectible.Kind collected = item.tryCollect(playerBounds);

        if (collected == COIN) {
            coins++;
        } else if (collected == EASTER_EGG) {
            eggs++;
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
