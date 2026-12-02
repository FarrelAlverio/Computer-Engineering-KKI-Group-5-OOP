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
    private Arena arena;
    private Map map;
    private Player player;
    private Collectible[] collectibles;
    private int health = MAX_HEALTH;
    private int coins;
    private int eggs;
    private float invulnerability;

    @Override
    public void create() {
        viewport = new FitViewport(480, 270);
        shapes = new ShapeRenderer();
        batch = new SpriteBatch();
        coinSprite = new TextureRegion(new Texture("collectibles/coin.png"));
        eggSprite = new TextureRegion(new Texture("collectibles/easter_egg.png"));
        hud = new Hud();
        arena = new Arena();
        map = new Map();
        player = new Player();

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
        for (Arena.Shot shot : arena.shots) shapes.rect(shot.x, shot.y, shot.width, shot.height);
        if (arena.trumpet != null) {
            shapes.setColor(.2f, 1f, .3f, 1f);
            shapes.rect(arena.trumpet.x, arena.trumpet.y, arena.trumpet.width, arena.trumpet.height);
        }
        player.render(shapes);
        shapes.end();

        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        for (Collectible item : collectibles) {
            item.render(batch, coinSprite, eggSprite);
        }
        hud.render(batch, coinSprite, eggSprite, health, MAX_HEALTH, coins, eggs);
        if (health == 0) {
            hud.renderGameOver(batch);
        }
        batch.end();
    }

    private void update(float delta) {
        if (arena.won) {
            Gdx.graphics.setTitle("FinproOOP - Boss defeated! Press R to restart");
            if (Gdx.input.isKeyJustPressed(Input.Keys.R)) {
                dispose();
                create();
                resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
                health = MAX_HEALTH;
                coins = eggs = 0;
                invulnerability = 0f;
                Gdx.graphics.setTitle("FinproOOP");
            }
            return;
        }
        if (health == 0) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.R)) {
                arena = new Arena();
                health = MAX_HEALTH;
                invulnerability = 0f;
                player.respawn(map.getFloor());
            }
            return;
        }

        invulnerability = Math.max(0f, invulnerability - delta);
        player.updateWithPlatforms(delta, map.getPlatforms());
        player.writeBounds(playerBounds);
        arena.step(delta, playerBounds);
        boolean enemyHit = arena.hits(playerBounds);
        if (invulnerability == 0f && (enemyHit || playerBounds.overlaps(hazard))) {
            health--;
            invulnerability = DAMAGE_COOLDOWN;
            return;
        }

        for (Collectible item : collectibles) {
            Collectible.Kind collected = item.tryCollect(playerBounds);
            if (collected == COIN) {
                coins++;
            } else if (collected == EASTER_EGG) {
                eggs++;
            }
        }
    }

    private void renderHazard() {
        shapes.setColor(0.95f, 0.33f, 0.39f, 1f);
        float spikeWidth = hazard.width / 2;
        for (int spike = 0; spike < 2; spike++) {
            float left = hazard.x + spike * spikeWidth;
            shapes.triangle(left, hazard.y, left + spikeWidth, hazard.y,
                left + spikeWidth / 2, hazard.y + hazard.height);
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
