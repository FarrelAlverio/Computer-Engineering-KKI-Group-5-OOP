package com.finprooop.game;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.Pixmap;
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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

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
    private final Rectangle hazard = new Rectangle(254, 48, 28, 14);
    private final Random random = new Random();

    private FitViewport viewport;
    private ShapeRenderer shapes;
    private SpriteBatch batch;
    private TextureRegion coinSprite;
    private TextureRegion eggSprite;
    private Hud hud;
    private Arena arena;
    private final boolean[] ownsTrumpet = new boolean[2];
    private final boolean[] equippedTrumpet = new boolean[2];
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

    // Stage, mission and visual additions.
    private StageVisuals visuals;
    private Music gameplayMusic;
    private BitmapFont missionFont;
    private BitmapFont controlFont;
    private Texture heart, healthFrame, healthFill;
    private int playerCount;
    private int currentStage = 1;
    private int targetEggs;
    private float transitionTimer = -1f;
    private boolean gameCompleted;
    private int coinsAtStageStart;

    // Stage controls, in the existing 480 x 270 HUD coordinates.
    private final Rectangle pauseButton = new Rectangle(304, 247, 54, 19);
    private final Rectangle restartButton = new Rectangle(360, 247, 65, 19);
    private final Rectangle exitButton = new Rectangle(427, 247, 49, 19);
    private final Vector2 pointer = new Vector2();
    private Texture buttonPixel;
    private Texture pauseTexture, resumeTexture, restartTexture, exitTexture;
    private boolean paused, exitPending;
    private Runnable exitToMenu;

    public void setExitToMenu(Runnable callback) {
        exitToMenu = callback;
    }

    @Override
    public void create() {
        viewport = new FitViewport(480, 270);
        viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);
        shapes = new ShapeRenderer();
        batch = new SpriteBatch();
        coinSprite = new TextureRegion(new Texture("collectibles/coin.png"));
        eggSprite = new TextureRegion(new Texture("collectibles/easter_egg.png"));
        hud = new Hud();
        map = new Map();
        playerCount = StageVisuals.playerCount;
        player1 = new Player(1, 50);
        player2 = new Player(2, 406);
        visuals = new StageVisuals();
        missionFont = new BitmapFont();
        missionFont.getData().setScale(.65f);
        controlFont = new BitmapFont(Gdx.files.internal("menu_hd/menu_font.fnt"));
        controlFont.setUseIntegerPositions(false);
        controlFont.getRegion().getTexture().setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        controlFont.getData().setScale(.19f);
        controlFont.setColor(Color.valueOf("FFF7F5"));
        Pixmap pixel = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixel.setColor(Color.WHITE);
        pixel.fill();
        buttonPixel = new Texture(pixel);
        pixel.dispose();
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
        }
        viewport.apply();
        batch.setProjectionMatrix(viewport.getCamera().combined);
        shapes.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        visuals.background(batch);
        batch.end();

        shapes.begin(ShapeRenderer.ShapeType.Filled);
        map.render(shapes);
        renderHazard();
        if (!arena.boxBroken) {
            shapes.setColor(.6f,.4f,.2f,1f);
            shapes.rect(arena.crate.x,arena.crate.y,arena.crate.width,arena.crate.height);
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
            coins = coinsAtStageStart;
            gameCompleted = false;
            loadStage(currentStage, false);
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

    private void renderMissionHud() {
        drawHealth(8, 1, player1Health);
        if (playerCount == 2) drawHealth(150, 2, player2Health);
        batch.draw(coinSprite, 294, 224, 12, 12);
        missionFont.draw(batch, "Coins " + coins, 310, 235);
        batch.draw(eggSprite, 390, 222, 12, 15);
        missionFont.draw(batch, "Eggs " + eggs + "/" + targetEggs, 406, 235);
        missionFont.draw(batch, "STAGE " + currentStage + " / " + LAST_STAGE, 12, 230);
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

        // Player 2 collision and health
        if (player2Health > 0) {
            boolean hit = arena.hits(player2Bounds)
               ;

            if (!invincible() && player2Invulnerability == 0f && hit) {
                player2Health--;
                player2Invulnerability = DAMAGE_COOLDOWN;
            }
        }

        if (player1Health == 0 || (!solo && player2Health == 0)) { retry(); return; }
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

    private void handleWeapon(Player player, int guitarKey, int trumpetKey) {
        if (player.stunned()) return;
        if (Gdx.input.isKeyJustPressed(guitarKey)) player.usesTrumpet = false;
        if (player.hasTrumpet && Gdx.input.isKeyJustPressed(trumpetKey)) player.usesTrumpet = true;
        if (player.canApplyAttack()) {
            (player.usesTrumpet ? blue : gold).play(.5f);
            arena.attack(player, player.usesTrumpet);
            player.markAttackApplied();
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

    private void drawPickup(Rectangle pickup, boolean first) {
        shapes.setColor(first ? 1f : .25f, first ? .75f : .65f, first ? .2f : 1f, 1);
        shapes.circle(pickup.x+6,pickup.y+6,6);
        shapes.rect(pickup.x+6,pickup.y+7,3,13);
    }

    private void drawWeaponBadge(int x, Player player) {
        boolean first = player.getPlayerNumber() == 1;
        shapes.setColor(.10f, .10f, .16f, 1);
        shapes.rect(x - 3, 3, 43, 30);
        shapes.setColor(first ? 1f : .25f, first ? .85f : .65f, first ? .2f : 1f, 1);
        shapes.rect(x + 3, 12, 9, 8);
        shapes.rect(x + 1, 6, 13, 5);
        int cx = x + 27;
        shapes.setColor(.27f, .29f, .38f, 1);
        shapes.circle(cx, 14, 9, 24);
        if (!player.armed) {
            shapes.setColor(.95f, .75f, .58f, 1);
            shapes.rect(cx - 3, 11, 7, 5);
            shapes.rect(cx - 4, 14, 2, 4);
        } else if (player.usesTrumpet) {
            shapes.setColor(1f, .86f, .28f, 1);
            shapes.rect(cx - 6, 14, 10, 2);
            shapes.triangle(cx + 2, 15, cx + 6, 19, cx + 6, 11);
            shapes.rect(cx - 3, 11, 5, 2);
            shapes.rect(cx - 3, 12, 2, 3);
        } else {
            shapes.setColor(.94f, .54f, .24f, 1);
            shapes.circle(cx - 2, 12, 4, 12);
            shapes.rectLine(cx - 1, 13, cx + 5, 20, 2);
        }
    }

    private void rescueFromFall(Player player, Rectangle bounds) {
        if (bounds.y >= -32) return;
        Rectangle nearest = map.getFloor();
        float distance = Float.POSITIVE_INFINITY;
        float center = bounds.x + bounds.width/2;
        for (Rectangle platform : map.getPlatforms()) {
            float gap = Math.abs(center - MathUtils.clamp(center, platform.x, platform.x + platform.width));
            if (gap < distance) {
                nearest = platform;
                distance = gap;
            }
        }
        float x = MathUtils.clamp(bounds.x, nearest.x, nearest.x + nearest.width - bounds.width);
        player.respawnAt(x, nearest.y + nearest.height);
        player.writeBounds(bounds);
    }

    private boolean onStage(Player player, Rectangle bounds) {
        return player.onPlatform() && bounds.x >= Map.SAFE;
    }

    private static float smooth(float fraction) {
        float t = MathUtils.clamp(fraction,0,1);
        return t*t*(3-2*t);
    }

    private void saveDockCheckpoint() {
        dockCoins = coins;
        dockEggs = eggs;
        dockTrumpet1 = player1.usesTrumpet;
        dockTrumpet2 = player2.usesTrumpet;
        dockCollectibles = new boolean[collectibles.length];
        for (int i=0; i<collectibles.length; i++) dockCollectibles[i] = collectibles[i].isCollected();
        checkpointNotice = 1.6f;
    }

    private void startConcertIntro() {
        entranceCameraX = cameraX;
        entranceZoom = cameraZoom;
        entranceX1 = player1Bounds.x;
        entranceX2 = player2Bounds.x;
        introTime = 0;
        arena.startConcert();
    }

    private void updateConcertIntro(float delta) {
        float previous = introTime;
        introTime = Math.min(INTRO_END,introTime+delta);
        float walk = smooth(introTime/WALK_END);
        float bossX = arena.taylor.body.x+arena.taylor.body.width/2;
        player1.walkIntoPosition(MathUtils.lerp(entranceX1,bossX-105,walk),bossX);
        player1.writeBounds(player1Bounds);
        if (!solo) {
            player2.walkIntoPosition(MathUtils.lerp(entranceX2,bossX-67,walk),bossX);
            player2.writeBounds(player2Bounds);
        }
        float zoomIn = smooth((introTime-WALK_END)/(ZOOM_END-WALK_END));
        float zoomOut = smooth((introTime-LINE_END)/(INTRO_END-LINE_END));
        cameraX = MathUtils.lerp(MathUtils.lerp(entranceCameraX,bossX,zoomIn),Map.WIDTH-240,zoomOut);
        cameraZoom = MathUtils.lerp(MathUtils.lerp(entranceZoom,.55f,zoomIn),1,zoomOut);
        if (previous < ZOOM_END && introTime >= ZOOM_END) click.play(.75f);
        if (introTime >= INTRO_END) {
            introTime = -1;
            arena.taylor.finishEntrance();
        }
    }

    private void retry() {
        if (dockCollectibles != null) {
            map.resetStagePlatforms();
            float liftX = map.crossing.lift.x;
            player1.respawnAt(liftX+12,112);
            player2.respawnAt(liftX+52,112);
            player1.writeBounds(player1Bounds);
            player2.writeBounds(player2Bounds);
            player1.usesTrumpet = dockTrumpet1;
            player2.usesTrumpet = dockTrumpet2;
            player1Health = MAX_HEALTH;
            player2Health = solo ? 0 : MAX_HEALTH;
            player1Invulnerability = player2Invulnerability = DAMAGE_COOLDOWN;
            coins = dockCoins;
            eggs = dockEggs;
            for (int i=0; i<collectibles.length; i++) collectibles[i].restore(dockCollectibles[i]);
            arena.shots.clear();
            arena.taylor = null;
            arena.bossSpawned = arena.won = clear = false;
            introTime = -1;
            checkpointNotice = 1.6f;
            cameraZoom = 1;
            cameraX = liftX+50;
            return;
        }
        if (arena.bossSpawned) {
            map.resetStagePlatforms();
            player1.respawnAt(Map.SAFE + 16,112);
            player2.respawnAt(Map.SAFE + 48,112);
            player1Health = MAX_HEALTH;
            player2Health = solo ? 0 : MAX_HEALTH;
            player1Invulnerability = player2Invulnerability = DAMAGE_COOLDOWN;
            arena.bossSpawned = false;
            arena.won = clear = false;
            arena.startConcert();
            return;
        }
        if (!allHaveTrumpets()) { resetRound(); return; }
        map.rebuild();
        clear = false;
        player1.respawnAt(Map.CHECKPOINT,48);
        player2.respawnAt(Map.CHECKPOINT+30,48);
        player1Health = MAX_HEALTH;
        player2Health = solo ? 0 : MAX_HEALTH;
        player1Invulnerability = player2Invulnerability = DAMAGE_COOLDOWN;
        arena.shots.clear();
        arena.bossSpawned = arena.won = false;

    }

    private boolean allHaveTrumpets() { return player1.hasTrumpet && (solo || player2.hasTrumpet); }

    private String stageHint() {
        if (!map.locked) return solo ? "Solo. Step on GOLD to latch the bridge." : "Co-op. Hold GOLD while partner crosses to RED.";
        if (!player1.armed || (!solo && !player2.armed)) return "Rehearsal: collect your guitar (P1 gold, P2 blue).";
        if (!allHaveTrumpets()) return solo ? "Defeat the trumpeter and pick up its horn." :
            "Each needs a horn: P1 " + (player1.hasTrumpet ? "ready" : "missing") + " / P2 " + (player2.hasTrumpet ? "ready" : "missing");
        if (clear) return "Concert reclaimed!   R: replay";
        if (arena.bossSpawned) return arena.taylor.title();
        if (map.crossing.done) return "Step off the lift and onto the concert stage.";
        if (map.crossing.running) return "Kanye's concert ahead...";
        if (map.crossing.firstLit && (solo || map.crossing.secondLit)) return "All aboard! Stand on the lift for four beats.";
        return solo ? "Jump from the lift and shoot the red switch (2 / F)."
            : "Each jump from the lift and shoot the red switch (P1: 2/F, P2: J/N).";
    }

    @Override
    public void dispose() {
        shapes.dispose();
        batch.dispose();
        coinSprite.getTexture().dispose();
        eggSprite.getTexture().dispose();
        hud.dispose();
        visuals.dispose();
        missionFont.dispose();
        controlFont.dispose();
        buttonPixel.dispose();
        pauseTexture.dispose();
        resumeTexture.dispose();
        restartTexture.dispose();
        exitTexture.dispose();
        heart.dispose();
        healthFrame.dispose();
        healthFill.dispose();
        if (gameplayMusic != null) gameplayMusic.dispose();
    }
}
