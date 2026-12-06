package com.finprooop.game;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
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
    private static final int MIN_EGGS = 5;
    private static final int MAX_EGGS = 10;
    private static final int LAST_STAGE = 5;
    private static final float STAGE_DELAY = 1.25f;

    private final Rectangle player1Bounds = new Rectangle();
    private final Rectangle player2Bounds = new Rectangle();


    private FitViewport viewport;
    private ShapeRenderer shapes;
    private SpriteBatch batch;
    private TextureRegion coinSprite;
    private TextureRegion eggSprite;
    private StageVisuals visuals;
    private StageVisuals concertVisuals;
    private boolean[] dockCollectibles;
    private int dockCoins, dockEggs;
    private boolean dockTrumpet1, dockTrumpet2;
    private float checkpointNotice;
    private float introTime = -1;
    private float entranceCameraX, entranceZoom, entranceX1, entranceX2;
    private static final float WALK_END = .8f, ZOOM_END = 1.5f, LINE_END = 3.5f, INTRO_END = 4.1f;
    private Music gameplayMusic;
    private BitmapFont controlFont;
    private Texture heart, healthFrame, healthFill;
    private final Rectangle pauseButton = new Rectangle(304, 247, 54, 19);
    private final Rectangle restartButton = new Rectangle(360, 247, 65, 19);
    private final Rectangle exitButton = new Rectangle(427, 247, 49, 19);
    private final Vector2 pointer = new Vector2();
    private Texture pauseTexture, resumeTexture, restartTexture, exitTexture;
    private boolean paused, exitPending;
    private Runnable exitToMenu;

    public void setExitToMenu(Runnable callback) {
        exitToMenu = callback;
    }


    private Arena arena;
    private boolean solo;
    private Map map;
    private boolean clear;
    private float victoryTime;
    private final Rectangle guitar1 = new Rectangle(718,75,16,20);
    private final Rectangle guitar2 = new Rectangle(752,75,16,20);
    private Sound click, gold, blue;
    private BitmapFont caption;
    private float cameraX, cameraZoom;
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

        solo = StageVisuals.playerCount == 1;
        visuals = new StageVisuals();
        visuals.loadStage(1);
        concertVisuals = new StageVisuals();
        concertVisuals.loadStage(5);
        controlFont = new BitmapFont(Gdx.files.internal("menu_hd/menu_font.fnt"));
        controlFont.setUseIntegerPositions(false);
        controlFont.getRegion().getTexture().setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        controlFont.getData().setScale(.19f);
        controlFont.setColor(Color.valueOf("FFF7F5"));
        pauseTexture = loadButton("pause");
        resumeTexture = loadButton("resume");
        restartTexture = loadButton("restart");
        exitTexture = loadButton("exit");
        heart = new Texture("hud/heart.png");
        healthFrame = new Texture("hud/health_bar_frame.png");
        healthFill = new Texture("hud/health_bar_fill.png");
        if (Gdx.files.internal("opening_v2/title.mp3").exists()) {
            gameplayMusic = Gdx.audio.newMusic(Gdx.files.internal("opening_v2/title.mp3"));
            gameplayMusic.setLooping(true);
            gameplayMusic.setVolume(.4f);
            gameplayMusic.play();
        }

        map = new Map();

        player1 = new Player(1, 50);
        player2 = new Player(2, 85);

        caption = new BitmapFont();
        caption.getData().setScale(.68f);
        click = sound("click"); gold = sound("gold"); blue = sound("horn");
        resetRound();
    }

    private void resetRound() {
        java.util.Arrays.fill(ownsTrumpet, false);
        java.util.Arrays.fill(equippedTrumpet, false);
        currentStage = 1;
        coins = 0;
        gameCompleted = false;
        loadStage(1, true);
    }

    private void loadStage(int stage, boolean newMission) {
        currentStage = stage;
        arena = new Arena(stage == LAST_STAGE, playerCount);
        map = new Map();
        player1.respawn(map.getFloor());
        player2.respawn(map.getFloor());
        player1.writeBounds(player1Bounds);
        player2.writeBounds(player2Bounds);
        player1Health = MAX_HEALTH;
        player2Health = playerCount == 2 ? MAX_HEALTH : 0;
        player1Invulnerability = 0f;
        player2Invulnerability = 0f;
        eggs = 0;
        transitionTimer = -1f;
        coinsAtStageStart = coins;
        if (newMission) {
            targetEggs = MIN_EGGS + random.nextInt(MAX_EGGS - MIN_EGGS + 1);
        }
        collectibles = createCollectibles();
        visuals.loadStage(stage);
        Gdx.graphics.setTitle("YEEZKI - Stage " + stage + " | Collect " + targetEggs + " eggs");
    }

    private Collectible[] createCollectibles() {
        List<Collectible> items = new ArrayList<>();
        items.add(new Collectible(COIN, 106, 54, 14, 14));
        items.add(new Collectible(COIN, 155, 54, 14, 14));
        items.add(new Collectible(COIN, 225, 101, 14, 14));
        items.add(new Collectible(COIN, 304, 54, 14, 14));
        items.add(new Collectible(COIN, 416, 54, 14, 14));
        // Ground spawn points avoid the spike hazard and stay in the original map.
        float floorY = map.getFloor().y + map.getFloor().height + 1f;
        List<float[]> positions = new ArrayList<>();
        for (int x : new int[]{25, 65, 95, 130, 165, 195, 220, 305, 335, 365, 395, 435}) {
            positions.add(new float[]{x, floorY});
        }
        // Original elevated egg positions are retained as optional spawn points.
        positions.add(new float[]{181, 113});
        positions.add(new float[]{378, 114});
        Collections.shuffle(positions, random);
        for (int i = 0; i < targetEggs; i++) {
            float[] p = positions.get(i);
            items.add(new Collectible(EASTER_EGG, p[0], p[1], 15, 18));
        }
        return items.toArray(new Collectible[0]);
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    @Override
    public void render() {
        ScreenUtils.clear(0.15f, 0.15f, 0.20f, 1f);

        float delta = Math.min(Gdx.graphics.getDeltaTime(), 0.033f);
        boolean controlUsed = handleStageControls();
        if (!paused && !exitPending && !controlUsed) {
            update(delta);
            visuals.update(delta);
            concertVisuals.update(delta);
            if (clear) victoryTime += delta;
        }

        viewport.apply();
        viewport.getCamera().viewportWidth = 480;
        viewport.getCamera().viewportHeight = 270;
        viewport.getCamera().position.set(240,135,0);
        viewport.getCamera().update();
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        float concertAlpha = bossDemo() ? 1 : smooth((map.crossing.lift.x-(Map.SAFE-map.crossing.lift.width)+72)/72);
        if (concertAlpha < 1) visuals.background(batch);
        if (concertAlpha > 0) {
            batch.setColor(1,1,1,concertAlpha);
            concertVisuals.background(batch);
            batch.setColor(Color.WHITE);
        }
        batch.end();
        float winBlend = clear ? smooth(victoryTime/.9f) : 0;
        float left = player1Health > 0 ? player1Bounds.x : player2Bounds.x;
        float right = player1Health > 0 ? player1Bounds.x+player1Bounds.width : player2Bounds.x+player2Bounds.width;
        if (player2Health > 0) {
            left = Math.min(left,player2Bounds.x);
            right = Math.max(right,player2Bounds.x+player2Bounds.width);
        }
        float winZoom = Math.max(.48f,(right-left+90)/480);
        float renderZoom = MathUtils.lerp(cameraZoom,winZoom,winBlend);
        float renderX = MathUtils.lerp(cameraX,(left+right)/2,winBlend);
        viewport.getCamera().viewportWidth = 480 * renderZoom;
        viewport.getCamera().viewportHeight = 270 * renderZoom;
        viewport.getCamera().position.set(renderX + (arena.taylor == null ? 0 : arena.taylor.cameraShake()), MathUtils.lerp(135*cameraZoom,150,winBlend) + (introTime < 0 ? 0 : 65 * (1-cameraZoom)), 0);
        viewport.getCamera().update();
        shapes.setProjectionMatrix(viewport.getCamera().combined);

        shapes.begin(ShapeRenderer.ShapeType.Filled);

        map.render(shapes, arena.taylor == null ? 0 : arena.taylor.stagePlatformWarning());
        if (!player1.armed) drawPickup(guitar1, true);
        if (!solo && !player2.armed) drawPickup(guitar2, false);
        if (!arena.boxBroken) {
            shapes.setColor(.65f, .4f, .2f, 1f);
            shapes.rect(arena.crate.x, arena.crate.y, arena.crate.width, arena.crate.height);
        }

        if (arena.taylor != null) {
            arena.taylor.draw(shapes);
            if (introTime >= ZOOM_END && introTime < LINE_END) {
                Rectangle boss = arena.taylor.body;
                shapes.setColor(.14f,.10f,.19f,1);
                shapes.rectLine(boss.x+1,boss.y+23,boss.x-6,boss.y+32,3);
                shapes.circle(boss.x-6,boss.y+32,3,10);
            }
        }
        for (Arena.Enemy enemy : arena.enemies) {
            shapes.setColor(1f, enemy.shooter ? .55f : .1f, .1f, 1f);
            shapes.rect(enemy.x, enemy.y, enemy.width, enemy.height);
        }

        shapes.setColor(1f, .2f, .2f, 1f);

        for (Arena.Shot shot : arena.shots) {
            shapes.rect(shot.x, shot.y, shot.width, shot.height);
        }
        for (Rectangle trumpet : arena.trumpets) {
            shapes.setColor(.2f, 1f, .3f, 1f);
            shapes.rect(trumpet.x, trumpet.y, trumpet.width, trumpet.height);
        }
        // Draw attack hitboxes only, not the old coloured player rectangles.
        if (player1Health > 0 && !equippedTrumpet[0]) renderAttack(player1);
        if (player2Health > 0 && !equippedTrumpet[1]) renderAttack(player2);
        shapes.end();

        batch.begin();
        for (Collectible item : collectibles) item.render(batch, coinSprite, eggSprite);
        if (player1Health > 0) visuals.player(batch, player1, player1Bounds, 0);
        if (player2Health > 0) visuals.player(batch, player2, player2Bounds, 1);
        renderMissionHud();
        if (player1Health == 0 && player2Health == 0) hud.renderGameOver(batch);
        else if (gameCompleted) missionFont.draw(batch, "GAME COMPLETED! Press R to restart", 130, 145);
        else if (transitionTimer >= 0f) missionFont.draw(batch, "MISSION COMPLETED!", 175, 145);
        else if (currentStage == LAST_STAGE && eggs >= targetEggs && !arena.won)
            missionFont.draw(batch, "Defeat the boss to finish!", 165, 205);
        if (paused) {
            batch.setColor(0f, 0f, 0f, .55f);
            batch.draw(buttonPixel, 0, 0, 480, 270);
            batch.setColor(Color.WHITE);
            missionFont.draw(batch, "GAME PAUSED", 0, 145, 480, Align.center, false);
            missionFont.draw(batch, "Click RESUME or press ESC", 0, 128, 480, Align.center, false);
        }
        renderStageControls();
        batch.end();
    }

    private boolean handleStageControls() {
        if (exitPending) return true;
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            togglePause();
            return true;
        }
        if (!Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) return false;
        pointer.set(Gdx.input.getX(), Gdx.input.getY());
        viewport.unproject(pointer);
        if (pauseButton.contains(pointer.x, pointer.y)) {
            togglePause();
            return true;
        }
        if (restartButton.contains(pointer.x, pointer.y)) {
            resetRound();
            paused = false;
            if (gameplayMusic != null) gameplayMusic.play();
            return true;
        }
        if (exitButton.contains(pointer.x, pointer.y)) {
            exitPending = true;
            if (gameplayMusic != null) gameplayMusic.pause();
            if (exitToMenu != null) Gdx.app.postRunnable(exitToMenu);
            else Gdx.app.exit(); // Standalone Main fallback.
            return true;
        }
        return false;
    }

    private void togglePause() {
        paused = !paused;
        if (gameplayMusic != null) {
            if (paused) gameplayMusic.pause();
            else gameplayMusic.play();
        }
    }

    private Texture loadButton(String name) {
        com.badlogic.gdx.files.FileHandle file = Gdx.files.internal("buttons/" + name + ".png");
        if (!file.exists()) file = Gdx.files.internal("menu_hd/rose.png");
        Texture texture = new Texture(file);
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        return texture;
    }

    private void renderStageControls() {
        batch.setColor(Color.WHITE);
        drawControl(pauseButton, paused ? resumeTexture : pauseTexture,
            paused ? "RESUME" : "PAUSE");
        drawControl(restartButton, restartTexture, "RESTART");
        drawControl(exitButton, exitTexture, "EXIT");
    }

    private void drawControl(Rectangle r, Texture texture, String label) {
        batch.draw(texture, r.x, r.y, r.width, r.height);
        controlFont.draw(batch, label, r.x,
            r.y + (r.height + controlFont.getCapHeight()) / 2f + 1f,
            r.width, Align.center, false);
    }

    private void renderAttack(Player player) {
        if (!player.isAttacking()) return;
        Rectangle r = player.getAttackBounds();
        shapes.setColor(1f, .35f, .2f, 1f);
        shapes.rect(r.x, r.y, r.width, r.height);
    }

    private void drawHealth(float x, int player, int hp) {
        batch.draw(heart, x, 245, 12, 12);
        batch.draw(healthFrame, x + 15, 244, 65, 14);
        float fraction = hp / (float) MAX_HEALTH;
        int pixels = Math.round(healthFill.getWidth() * fraction);
        if (pixels > 0) batch.draw(healthFill, x + 19, 248, 57 * fraction, 6,
            0, 0, pixels, healthFill.getHeight(), false, false);
        missionFont.draw(batch, "P" + player + " " + hp + "/" + MAX_HEALTH, x + 83, 255);
    }

    private void update(float delta) {
        if (gameCompleted) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.R)) resetRound();
            return;
        }
        if (player1Health == 0 && player2Health == 0) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.R)) {
                coins = coinsAtStageStart;
                loadStage(currentStage, false);
            }
            return;
        }
        if (transitionTimer >= 0f) {
            transitionTimer -= delta;
            if (transitionTimer <= 0f) {
                if (currentStage < LAST_STAGE) loadStage(currentStage + 1, true);
                else { gameCompleted = true; transitionTimer = -1f; }
            }
            return;
        }
        player1Invulnerability = Math.max(0f, player1Invulnerability - delta);
        player2Invulnerability = Math.max(0f, player2Invulnerability - delta);
        if (player1Health > 0) {
            player1.updateWithPlatforms(delta, map.getPlatforms());
            player1.writeBounds(player1Bounds);
        }

        if (player2Health > 0) {
            player2.updateWithPlatforms(delta, map.getPlatforms());
            player2.writeBounds(player2Bounds);
        }
        if (player1Health > 0) handleInstrument(0, player1, player1Bounds, Input.Keys.NUM_1, Input.Keys.NUM_2);
        if (player2Health > 0) handleInstrument(1, player2, player2Bounds, Input.Keys.H, Input.Keys.J);
        // Keep the boss encounter for the final stage.
        if (!arena.won) {
            if (player1Health > 0 && player2Health > 0) arena.step(delta, player1Bounds, player2Bounds);
            else if (player1Health > 0) arena.step(delta, player1Bounds);
            else if (player2Health > 0) arena.step(delta, player2Bounds);
        }

        if (player1Health > 0) {
            boolean hit = arena.hits(player1Bounds) || player1Bounds.overlaps(hazard);
            if (player1Invulnerability == 0f && hit) {
                player1Health--;
                player1Invulnerability = DAMAGE_COOLDOWN;
            }
        }
        if (player2Health > 0) {
            boolean hit = arena.hits(player2Bounds) || player2Bounds.overlaps(hazard);
            if (player2Invulnerability == 0f && hit) {
                player2Health--;
                player2Invulnerability = DAMAGE_COOLDOWN;
            }
        }
        for (Collectible item : collectibles) {
            if (player1Health > 0) collectItem(item, player1Bounds);
            if (player2Health > 0) collectItem(item, player2Bounds);
        }
        if ((player1Health > 0 || player2Health > 0) && eggs >= targetEggs
            && (currentStage < LAST_STAGE || arena.won)) {
            transitionTimer = STAGE_DELAY;
        }
    }

    private void handleInstrument(int index, Player player, Rectangle bounds, int guitarKey, int hornKey) {
        if (!ownsTrumpet[index] && arena.collectTrumpet(bounds)) {
            ownsTrumpet[index] = true;
            equippedTrumpet[index] = true;
        }
        if (Gdx.input.isKeyJustPressed(guitarKey)) equippedTrumpet[index] = false;
        if (ownsTrumpet[index] && Gdx.input.isKeyJustPressed(hornKey)) equippedTrumpet[index] = true;
        if (player.canApplyAttack()) {
            arena.attack(player, equippedTrumpet[index]);
            player.markAttackApplied();
        }
    }

    private void collectItem(Collectible item, Rectangle playerBounds) {
        Collectible.Kind collected = item.tryCollect(playerBounds);
        if (collected == COIN) coins++;
        else if (collected == EASTER_EGG) eggs++;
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
    public void pause() { if (gameplayMusic != null) gameplayMusic.pause(); }

    @Override
    public void resume() { if (gameplayMusic != null && !paused && !exitPending) gameplayMusic.play(); }

    @Override
    public void dispose() {
        click.dispose(); gold.dispose(); blue.dispose(); caption.dispose();
        shapes.dispose();
        batch.dispose();
        coinSprite.getTexture().dispose();
        eggSprite.getTexture().dispose();
        visuals.dispose();
        concertVisuals.dispose();
        if (gameplayMusic != null) gameplayMusic.dispose();
        controlFont.dispose();
        heart.dispose();
        healthFrame.dispose();
        healthFill.dispose();
        pauseTexture.dispose();
        resumeTexture.dispose();
        restartTexture.dispose();
        exitTexture.dispose();
    }
}
