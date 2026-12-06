package com.finprooop.game;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.MathUtils;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;

import com.finprooop.game.cloud.CloudAccountService;
import com.finprooop.game.cloud.GameProgress;

import static com.finprooop.game.Collectible.Kind.COIN;

public class Main extends ApplicationAdapter {
    private long startedAt, resumedMillis, finishedMillis;
    private final Rectangle boardButton = new Rectangle(111,105,118,22);
    private final Rectangle submitButton = new Rectangle(249,105,120,22);
    private String boardStatus = "";
    private String[] scoreRows = {};
    private boolean scoresBusy;
    private int runNumber;

    private long elapsedMillis() {
        if (clear) return finishedMillis;
        return resumedMillis + (startedAt == 0 ? 0 : (System.nanoTime() - startedAt) / 1_000_000);
    }

    private static String formatTime(long ms) {
        return String.format(java.util.Locale.ROOT,"%02d:%02d.%03d",ms/60000,ms/1000%60,ms%1000);
    }

    private static final int MAX_HEALTH = 5;
    private static final float DAMAGE_COOLDOWN = 1f;

    private final Rectangle player1Bounds = new Rectangle();
    private final Rectangle player2Bounds = new Rectangle();


    private FitViewport viewport;
    private ShapeRenderer shapes;
    private SpriteBatch batch;
    private TextureRegion coinSprite;
    private StageVisuals visuals;
    private PreviewArt art;
    private StageVisuals concertVisuals;
    private boolean[] dockCollectibles;
    private String coinRunId;
    private int dockCoins;
    private boolean dockTrumpet1, dockTrumpet2;
    private float checkpointNotice;
    private float introTime = -1;
    private float entranceCameraX, entranceZoom, entranceX1, entranceX2;
    private static final float WALK_END = .8f, ZOOM_END = 1.5f, LINE_END = 5.5f, INTRO_END = 6.1f;
    private Music parkourMusic, bossMusic;
    private float bossMusicMix;
    private BitmapFont controlFont;
    private Texture heart, healthFrame, healthFill;
    private final Rectangle pauseButton = new Rectangle(304, 247, 54, 19);
    private final Rectangle restartButton = new Rectangle(360, 247, 65, 19);
    private final Rectangle exitButton = new Rectangle(427, 247, 49, 19);
    private final Vector2 pointer = new Vector2();
    private Texture pauseTexture, resumeTexture, restartTexture, exitTexture;
    private boolean paused, exitPending, defeated;
    private final Rectangle checkpointButton = new Rectangle(105,101,135,32);
    private final Rectangle menuButton = new Rectangle(247,101,128,32);
    private static final float SECOND_LINE = 3.5f;
    private static final String FIRST_DIALOG = "So it's gonna be forever";
    private static final String SECOND_DIALOG = "Or it's gonna go down in flames.";
    private Runnable exitToMenu;
    private GameProgress cloudProgressToResume;

    public void setCloudProgressToResume(GameProgress progress) {
        cloudProgressToResume = progress;
    }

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

    private float player1Invulnerability;
    private float player2Invulnerability;

    @Override
    public void create() {
        viewport = new FitViewport(480, 270);
        shapes = new ShapeRenderer();
        batch = new SpriteBatch();

        coinSprite = new TextureRegion(new Texture("collectibles/coin.png"));

        solo = StageVisuals.playerCount == 1;
        visuals = new StageVisuals();
        art = new PreviewArt();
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
        parkourMusic = Gdx.audio.newMusic(Gdx.files.internal("music/stronger.mp3"));
        bossMusic = Gdx.audio.newMusic(Gdx.files.internal("music/blank-space.mp3"));
        parkourMusic.setLooping(true);
        bossMusic.setLooping(true);

        map = new Map();

        player1 = new Player(1, 50);
        player2 = new Player(2, 85);

        caption = new BitmapFont();
        caption.getData().setScale(.68f);
        click = sound("click"); gold = sound("gold"); blue = sound("horn");
        resetRound();
        if (cloudProgressToResume != null) restoreProgress(cloudProgressToResume);
    }

    private void restoreProgress(GameProgress progress) {
        if (progress.runId != null) coinRunId = progress.runId;
        map.locked = map.doorOpen = map.crossing.done = true;
        map.crossing.lift.x = Map.SAFE - map.crossing.lift.width;
        player1.armed = player1.hasTrumpet = true;
        player2.armed = player2.hasTrumpet = !solo;
        for (int i = 0; i < collectibles.length; i++) {
            boolean collected = progress.collected.length != 7 && i < progress.collected.length && progress.collected[i];
            collectibles[i].restore(collected);
            if (collected && collectibles[i].kind() == COIN) coins++;
        }
        captureDockCheckpoint();
        retry();
        clear = progress.completed;
        resumedMillis = progress.finishedMillis;
        finishedMillis = progress.finishedMillis;
    }

    private void saveProgress(boolean completed) {
        CloudAccountService account = CloudAccountService.get();
        if (!account.isSignedIn() || dockCollectibles == null) return;
        GameProgress progress = new GameProgress();
        progress.playerCount = solo ? 1 : 2;
        progress.characters = solo ? new int[] {StageVisuals.selectedCharacter(0)}
            : new int[] {StageVisuals.selectedCharacter(0), StageVisuals.selectedCharacter(1)};
        progress.runId = coinRunId;
        progress.skinIds = new String[progress.playerCount];
        for (int i = 0; i < progress.playerCount; i++)
            progress.skinIds[i] = com.finprooop.game.menu.MenuSelection.skinId(StageVisuals.selectedCharacter(i));
        progress.collected = dockCollectibles.clone();
        progress.completed = completed;
        progress.finishedMillis = elapsedMillis();
        if (!completed) {
            account.saveProgress(progress, ignored -> {});
            return;
        }
        scoresBusy = true;
        boardStatus = "Saving time...";
        int requestRun = runNumber;
        account.saveProgress(progress, result -> {
            if (exitPending || requestRun != runNumber) return;
            scoresBusy = false;
            if (result.succeeded()) requestScores(null, null);
            else boardStatus = "Time not saved. Select SAVE TIME to retry.";
        });
    }

    private Sound sound(String name) {
        return Gdx.audio.newSound(Gdx.files.internal("soundcheck/" + name + ".wav"));
    }

    private void resetRound() {
        defeated = false;
        coinRunId = java.util.UUID.randomUUID().toString();
        arena = new Arena(solo, map.crossing.lift);
        map.locked = map.doorOpen = false;
        map.rebuild();
        clear = false;
        victoryTime = 0;
        startedAt = resumedMillis = finishedMillis = 0;
        art.reset();
        runNumber++;
        scoreRows = new String[0];
        boardStatus = "";
        scoresBusy = false;
        dockCollectibles = null;
        checkpointNotice = 0;
        introTime = -1;
        cameraX = 240;
        cameraZoom = 1;
        player1.writeBounds(player1Bounds);
        player2.writeBounds(player2Bounds);
        player1.usesTrumpet = false;
        player2.usesTrumpet = false;

        player1.armed = player2.armed = false;
        player1.hasTrumpet = player2.hasTrumpet = false;
        map.crossing.solo = solo;
        player1.respawn();
        player2.respawn();

        player1Health = MAX_HEALTH;
        player2Health = solo ? 0 : MAX_HEALTH;

        player1Invulnerability = 0f;
        player2Invulnerability = 0f;

        coins = 0;

        collectibles = new Collectible[] {
            new Collectible(COIN, 40, 48, 14, 14),
            new Collectible(COIN, 75, 48, 14, 14),
            new Collectible(COIN, 110, 48, 14, 14),
            new Collectible(COIN, 145, 48, 14, 14),
            new Collectible(COIN, 175, 48, 14, 14),
            new Collectible(COIN, 205, 90, 14, 14),
            new Collectible(COIN, 230, 90, 14, 14),
            new Collectible(COIN, 304, 152, 14, 14),
            new Collectible(COIN, 286, 152, 14, 14),
            new Collectible(COIN, 322, 152, 14, 14),
            new Collectible(COIN, 354, 59, 14, 14),
            new Collectible(COIN, 374, 59, 14, 14),
            new Collectible(COIN, 430, 78, 14, 14),
            new Collectible(COIN, 446, 78, 14, 14),
            new Collectible(COIN, 462, 78, 14, 14),
            new Collectible(COIN, 530, 97, 14, 14),
            new Collectible(COIN, 546, 97, 14, 14),
            new Collectible(COIN, 562, 97, 14, 14),
            new Collectible(COIN, 635, 103, 14, 14),
            new Collectible(COIN, 665, 103, 14, 14),
            new Collectible(COIN, 729, 75, 14, 14),
            new Collectible(COIN, 770, 75, 14, 14),
            new Collectible(COIN, 820, 48, 14, 14),
            new Collectible(COIN, 912, 48, 14, 14),
            new Collectible(COIN, 1000, 48, 14, 14),
            new Collectible(COIN, 1120, 48, 14, 14),
            new Collectible(COIN, 1172, 48, 14, 14),
            new Collectible(COIN, 1232, 82, 14, 14),
            new Collectible(COIN, 1325, 112, 14, 14),
            new Collectible(COIN, 1390, 112, 14, 14),
        };

        Gdx.graphics.setTitle("YEEZKI | Ranked Speedrun");
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    @Override
    public void render() {
        CloudAccountService.get().pumpWallet();
        ScreenUtils.clear(0.15f, 0.15f, 0.20f, 1f);

        float delta = Math.min(Gdx.graphics.getDeltaTime(), 0.033f);
        boolean controlUsed = handleStageControls();
        if (!paused && !defeated && !exitPending && !controlUsed) {
            update(delta);
            visuals.update(delta);
            concertVisuals.update(delta);
            art.update(delta, player1Bounds, player1Health > 0 && player1.onPlatform(), solo ? null : player2Bounds, !solo && player2Health > 0 && player2.onPlatform(), arena);
            if (clear) victoryTime += delta;
        }
        updateMusic(delta);
        ArtActors.victory = clear ? victoryTime : -1;

        viewport.apply();
        viewport.getCamera().viewportWidth = 480;
        viewport.getCamera().viewportHeight = 270;
        viewport.getCamera().position.set(240,135,0);
        viewport.getCamera().update();
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        float concertAlpha = smooth((map.crossing.lift.x-(Map.SAFE-map.crossing.lift.width)+72)/72);
        if (PreviewArt.ON || concertAlpha < 1) art.backdrop(batch, cameraX);
        if (!PreviewArt.ON && concertAlpha > 0) {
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
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        art.world(batch, map, player1Bounds.x + player1Bounds.width / 2, arena.taylor, concertAlpha);
        batch.end();

        shapes.begin(ShapeRenderer.ShapeType.Filled);

        map.render(shapes, arena.taylor == null ? 0 : arena.taylor.stagePlatformWarning());
        if (!PreviewArt.ON && !player1.armed) drawPickup(guitar1, true);
        if (!PreviewArt.ON && !solo && !player2.armed) drawPickup(guitar2, false);
        if (!PreviewArt.ON && !arena.boxBroken) {
            shapes.setColor(.65f, .4f, .2f, 1f);
            shapes.rect(arena.crate.x, arena.crate.y, arena.crate.width, arena.crate.height);
        }

        if (arena.taylor != null) {
            arena.taylor.draw(shapes);
            if (!PreviewArt.ON && introTime >= ZOOM_END && introTime < LINE_END) {
                Rectangle boss = arena.taylor.body;
                shapes.setColor(.14f,.10f,.19f,1);
                shapes.rectLine(boss.x+1,boss.y+23,boss.x-6,boss.y+32,3);
                shapes.circle(boss.x-6,boss.y+32,3,10);
            }
        }
        for (Arena.Enemy enemy : PreviewArt.ON ? java.util.List.<Arena.Enemy>of() : arena.enemies) {
            shapes.setColor(1f, enemy.shooter ? .55f : .1f, .1f, 1f);
            shapes.rect(enemy.x, enemy.y, enemy.width, enemy.height);
        }

        shapes.setColor(1f, .2f, .2f, 1f);

        for (Arena.Shot shot : PreviewArt.ON ? java.util.List.<Arena.Shot>of() : arena.shots) {
            shapes.rect(shot.x, shot.y, shot.width, shot.height);
        }

        for (Rectangle trumpet : PreviewArt.ON ? java.util.List.<Rectangle>of() : arena.trumpets) {
            shapes.setColor(.2f, 1f, .3f, 1f);
            shapes.rect(
                trumpet.x,
                trumpet.y,
                trumpet.width,
                trumpet.height
            );
        }

        if (player1Health > 0) {
            if (!PreviewArt.ON && player1.isAttacking() && !player1.usesTrumpet) renderAttack(player1);
        }

        if (player2Health > 0) {
            if (!PreviewArt.ON && player2.isAttacking() && !player2.usesTrumpet) renderAttack(player2);
        }

        shapes.end();

        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();

        float hop = clear && victoryTime < .55f ? 16*MathUtils.sin(MathUtils.PI*victoryTime/.55f) : 0;
        player1Bounds.y += hop;
        player2Bounds.y += hop;
        if (PreviewArt.ON) {
            art.boss.cuesBack(batch, arena.taylor, map);
            art.actors.crate(batch, arena);
            if (!player1.armed) art.actors.guitarPickup(batch, guitar1, true);
            if (!solo && !player2.armed) art.actors.guitarPickup(batch, guitar2, false);
            art.actors.trumpets(batch, arena);
            art.actors.enemies(batch, arena);
            art.boss.boss(batch, arena.taylor, introTime, WALK_END, ZOOM_END, LINE_END);
        }
        if (player1Health > 0) visuals.player(batch, player1, player1Bounds, 0);
        if (player2Health > 0) visuals.player(batch, player2, player2Bounds, 1);
        if (PreviewArt.ON) {
            if (player1Health > 0) art.actors.playerFx(batch, player1, player1Bounds);
            if (player2Health > 0) art.actors.playerFx(batch, player2, player2Bounds);
        }
        player1Bounds.y -= hop;
        player2Bounds.y -= hop;
        for (Collectible item : collectibles) {
            item.render(batch, coinSprite);
        }
        if (PreviewArt.ON) {
            art.actors.shots(batch, arena);
            art.boss.cuesFront(batch, arena.taylor, map);
            art.boss.crowd(batch);
        }

        batch.end();
        viewport.getCamera().viewportWidth = 480;
        viewport.getCamera().viewportHeight = 270;
        viewport.getCamera().position.set(240,135,0);
        viewport.getCamera().update();
        batch.setProjectionMatrix(viewport.getCamera().combined);
        shapes.setProjectionMatrix(viewport.getCamera().combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        if (!PreviewArt.ON && arena.taylor != null && !clear) {
            shapes.setColor(.25f,.18f,.26f,1);
            shapes.rect(7,198,145,5);
            shapes.setColor(.94f,.39f,.70f,1);
            shapes.rect(7,198,145f*arena.taylor.hp/arena.taylor.maxHp,5);
        }
        if (clear) drawVictory();
        if (!PreviewArt.ON) drawWeaponBadge(solo ? 435 : 380, player1);
        if (!PreviewArt.ON && !solo) drawWeaponBadge(435, player2);
        if (!PreviewArt.ON && introTime >= ZOOM_END && introTime < LINE_END) {
            shapes.setColor(.12f,.08f,.17f,1);
            shapes.rect(95,36,290,44);
            shapes.setColor(.84f,.47f,.68f,1);
            shapes.rect(95,79,290,1);
        }
        shapes.end();
        batch.begin();
        if (PreviewArt.ON) {
            art.hud.players(batch, caption, solo, player1, player2, player1Health, player2Health, MAX_HEALTH);
            if (!clear) art.hud.timer(batch, caption, "RANKED", formatTime(elapsedMillis()));
            if (arena.taylor != null && !clear && introTime < 0)
                art.hud.boss(batch, caption, arena.taylor.title().replace("Taylor Swift", "TAYLOR SWIFT").replaceAll(" {2,}", "  "), arena.taylor.hp / (float) arena.taylor.maxHp);
            if (introTime < SECOND_LINE) {
                art.hud.textbox(batch, caption, introTime, ZOOM_END, SECOND_LINE, SECOND_LINE, "TAYLOR SWIFT", FIRST_DIALOG);
            } else {
                art.hud.textbox(batch, caption, introTime - (SECOND_LINE - ZOOM_END), ZOOM_END,
                    LINE_END - (SECOND_LINE - ZOOM_END), INTRO_END - (SECOND_LINE - ZOOM_END), "TAYLOR SWIFT", SECOND_DIALOG);
            }
        } else {
        caption.draw(batch, "P1", solo ? 435 : 380, 31);
        if (!solo) caption.draw(batch, "P2", 435, 31);
        drawHealth(8, 1, player1Health);
        if (!solo) drawHealth(150, 2, player2Health);
        }
        batch.draw(coinSprite, 294, 224, 12, 12);
        caption.draw(batch, "Coins " + coins, 310, 235);
        if (!defeated) renderStageControls();
        if (!PreviewArt.ON && !clear) caption.draw(batch, "Ranked " + formatTime(elapsedMillis()), 184, 249);

        if (clear) {
            if (victoryTime >= .9f) drawResults();
        
        } else if (!PreviewArt.ON && introTime >= ZOOM_END && introTime < LINE_END) {
            caption.draw(batch, "Taylor Swift", 30, 67, 420, Align.center, false);
            caption.draw(batch, introTime < SECOND_LINE ? FIRST_DIALOG : SECOND_DIALOG, 30, 50, 420, Align.center, false);
        } else if (introTime < 0) {
            caption.draw(batch, checkpointNotice > 0 ? "Checkpoint" : stageHint(), 7, PreviewArt.ON ? 229 : 218);
        }
        if (defeated) {
            batch.end();
            Gdx.gl.glEnable(com.badlogic.gdx.graphics.GL20.GL_BLEND);
            Gdx.gl.glBlendFunc(com.badlogic.gdx.graphics.GL20.GL_SRC_ALPHA, com.badlogic.gdx.graphics.GL20.GL_ONE_MINUS_SRC_ALPHA);
            shapes.begin(ShapeRenderer.ShapeType.Filled);
            shapes.setColor(0,0,0,.70f);
            shapes.rect(0,0,480,270);
            shapes.end();
            Gdx.gl.glDisable(com.badlogic.gdx.graphics.GL20.GL_BLEND);
            batch.begin();
            caption.draw(batch, "RUN INTERRUPTED", 0, 165, 480, Align.center, false);
            drawControl(checkpointButton,restartTexture,"LAST CHECKPOINT");
            drawControl(menuButton,exitTexture,"MAIN MENU");
        }
        batch.end();
    }

    private boolean handleStageControls() {
        if (exitPending) return true;
        if (defeated) {
            if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
                pointer.set(Gdx.input.getX(), Gdx.input.getY());
                viewport.unproject(pointer);
                if (checkpointButton.contains(pointer.x, pointer.y)) {
                    long carriedTime = elapsedMillis();
                    retry();
                    resumedMillis = carriedTime;
                    defeated = false;
                } else if (menuButton.contains(pointer.x, pointer.y)) {
                    leaveGame();
                }
            }
            return true;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            togglePause();
            return true;
        }
        if (!Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) return false;
        pointer.set(Gdx.input.getX(), Gdx.input.getY());
        viewport.unproject(pointer);
        if (clear && victoryTime >= .9f) {
            if (boardButton.contains(pointer.x,pointer.y)) { requestScores(null,null); return true; }
            if (submitButton.contains(pointer.x,pointer.y)) {
                if (CloudAccountService.get().isSignedIn()) {
                    if (!scoresBusy) saveProgress(true);
                } else promptScore();
                return true;
            }
        }
        if (pauseButton.contains(pointer.x, pointer.y)) {
            togglePause();
            return true;
        }
        if (restartButton.contains(pointer.x, pointer.y)) {
            resetRound();
            paused = false;
            return true;
        }
        if (exitButton.contains(pointer.x, pointer.y)) {
            leaveGame();
            return true;
        }
        return false;
    }

    private void leaveGame() {
        freezeTimer();
        if (!clear) saveProgress(false);
        exitPending = true;
        if (exitToMenu != null) Gdx.app.postRunnable(exitToMenu);
        else Gdx.app.exit();
    }

    private void freezeTimer() {
        if (startedAt == 0 || clear) return;
        resumedMillis = elapsedMillis();
        startedAt = 0;
    }

    private void togglePause() {
        paused = !paused;
        if (paused) freezeTimer();
    }

    private void updateMusic(float delta) {
        if (paused || defeated || exitPending || clear) {
            parkourMusic.pause();
            bossMusic.pause();
            return;
        }

        float step = delta / 1.5f;
        bossMusicMix = com.badlogic.gdx.math.MathUtils.clamp(
            bossMusicMix + (arena.bossSpawned ? step : -step), 0f, 1f);
        mixTrack(parkourMusic, 1f - bossMusicMix);
        mixTrack(bossMusic, bossMusicMix);
    }

    private void mixTrack(Music track, float level) {
        track.setVolume(.4f * level);
        if (level <= 0f) {
            if (track.isPlaying()) track.stop();
        } else if (!track.isPlaying()) {
            track.play();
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
        caption.draw(batch, "P" + player + " " + hp + "/" + MAX_HEALTH, x + 83, 255);
    }

    private void drawResults() {
        controlFont.draw(batch, "CONCERT RECLAIMED!", 100, 174, 280, Align.center, false);
        caption.draw(batch, "Ranked  " + formatTime(finishedMillis),
            100, 150, 280, Align.center, false);
        drawControl(boardButton,restartTexture,"LEADERBOARD");
        drawControl(submitButton,restartTexture,CloudAccountService.get().isSignedIn() ? "SAVE TIME" : "SUBMIT TIME");
        caption.draw(batch,boardStatus,110,99,260,Align.left,true);
        for (int i=0; i<scoreRows.length; i++) caption.draw(batch,scoreRows[i],110,83-i*8);
    }

    private void promptScore() {
        if (scoresBusy) return;
        Gdx.input.getTextInput(new Input.TextInputListener() {
            public void input(String name) {
                if (!name.trim().matches("[A-Za-z0-9 _-]{1,24}")) {
                    boardStatus = "Use 1-24 letters, numbers, spaces, - or _.";
                    return;
                }
                Gdx.input.getTextInput(new Input.TextInputListener() {
                    public void input(String code) { requestScores(name.trim(),code); }
                    public void canceled() {}
                },"Group code","","Code");
            }
            public void canceled() {}
        },solo ? "Player name" : "Team name","","Name");
    }

    private void requestScores(String name, String code) {
        if (scoresBusy) return;
        scoresBusy = true;
        boardStatus = "Connecting...";
        int requestRun = runNumber;
        CloudAccountService account = CloudAccountService.get();
        if (account.isSignedIn() || name == null) {
            account.loadTimes(solo ? "solo" : "coop", result -> {
                if (exitPending || requestRun != runNumber) return;
                scoresBusy = false;
                if (result.succeeded()) showScores(result.value);
                else boardStatus = "Could not load leaderboard. Try again.";
            });
            return;
        }
        Leaderboard.request(solo ? "solo" : "coop",finishedMillis,name,code,
            (response,error) -> Gdx.app.postRunnable(() -> {
                if (exitPending || requestRun != runNumber) return;
                scoresBusy = false;
                if (error != null) { boardStatus = "Connection failed. Try again."; return; }
                if (response.statusCode() != 200) {
                    boardStatus = response.statusCode() == 403 ? "Incorrect group code." : "Server rejected the request.";
                    return;
                }
                showScores(response.body());
            }));
    }

    private void showScores(String rows) {
        scoreRows = rows.isBlank() ? new String[0] : rows.strip().split("\\r?\\n");
        boardStatus = (solo ? "Solo" : "Co-op") + (scoreRows.length == 0 ? "  |  No scores yet" : "  |  Top 10");
    }

    private void drawVictory() {
        for (int i = 0; i < 84; i++) {
            float age = victoryTime - (i % 14) * .13f;
            if (age < 0 || age > 3.8f) continue;
            float x = (i * 137) % 480 + 11 * MathUtils.sin(age * 5 + i);
            float y = 268 - age * (45 + (i % 5) * 8);
            switch (i % 3) {
                case 0 -> shapes.setColor(1f,.79f,.28f,1);
                case 1 -> shapes.setColor(.98f,.36f,.68f,1);
                default -> shapes.setColor(.43f,.79f,1f,1);
            }
            shapes.rect(x,y,3,5);
        }
        if (victoryTime < .9f) return;
        shapes.setColor(.14f,.09f,.20f,1);
        shapes.rect(100,3,280,187);
        shapes.setColor(1f,.79f,.28f,1);
        shapes.rect(100,188,280,2);
    }

    private void update(float delta) {
        if (Gdx.input.isKeyJustPressed(Input.Keys.R)) { resetRound(); return; }
        if (startedAt == 0) startedAt = System.nanoTime();
        checkpointNotice = Math.max(0, checkpointNotice-delta);
        if (introTime >= 0) {
            updateConcertIntro(delta);
            return;
        }
        TaylorBoss boss = arena.taylor;
        boolean bossActive = boss != null && !clear && (player1Health > 0 || player2Health > 0);
        if (bossActive) {
            boss.observePlayers(player1Health > 0 ? player1Bounds : null,
                player2Health > 0 ? player2Bounds : null,
                (player1Health > 0 && player1.stunned()) || (player2Health > 0 && player2.stunned()));
            boss.step(delta);
            if (boss.roarPulse()) {
                float origin = boss.body.x+boss.body.width/2;
                if (player1Health > 0) player1.receiveRoar(origin);
                if (player2Health > 0) player2.receiveRoar(origin);
            }
            boss.prepareStageDrop(delta, player1Health > 0 ? player1Bounds : null,
                player2Health > 0 ? player2Bounds : null);
        }
        map.updateStagePlatforms(delta, boss, player1, player2);
        if (bossActive) boss.placeStageDrop(map);
        if (clear) return;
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

        map.bridge(player1Bounds, player2Bounds, solo);
        if (!map.locked) {
            player1.limitX(Map.GATE);
            player2.limitX(Map.GATE);
            player1.writeBounds(player1Bounds);
            player2.writeBounds(player2Bounds);
        }
        if (!map.doorOpen) {
            player1.limitX(Map.SAFE);
            player2.limitX(Map.SAFE);
            player1.writeBounds(player1Bounds);
            player2.writeBounds(player2Bounds);
        }
        player1.armed |= map.locked && player1Bounds.overlaps(guitar1);
        player2.armed |= !solo && map.locked && player2Bounds.overlaps(guitar2);
        if (player1Bounds.y < -32 || (!solo && player2Bounds.y < -32)) {
            showDefeat();
            return;
        }
        float focus = solo ? player1Bounds.x : (player1Bounds.x + player2Bounds.x) / 2;
        cameraZoom = solo ? 1 : MathUtils.clamp((Math.abs(player1Bounds.x - player2Bounds.x) + 88) / 480f, 1, Map.WIDTH / 480f);
        float halfView = 240 * cameraZoom;
        cameraX = MathUtils.clamp(focus + 12, halfView, Map.WIDTH - halfView);
        if (arena.bossSpawned) {
            cameraZoom = 1;
            cameraX = Map.WIDTH - 240;
            player1.carry(Math.max(0, Map.SAFE - player1Bounds.x));
            player1.writeBounds(player1Bounds);
            if (!solo) {
                player2.carry(Math.max(0, Map.SAFE - player2Bounds.x));
                player2.writeBounds(player2Bounds);
            }
        }
        arena.collectTrumpet(player1, player1Bounds);
        if (!solo) arena.collectTrumpet(player2, player2Bounds);
        if (player1.armed) handleWeapon(player1, Input.Keys.NUM_1, Input.Keys.NUM_2);
        if (player2.armed) handleWeapon(player2, Input.Keys.H, Input.Keys.J);
        // Update enemies using living players as targets.
        if (player1Health > 0 && player2Health > 0) {
            arena.step(delta, player1Bounds, player2Bounds);
        } else if (player1Health > 0) {
            arena.step(delta, player1Bounds);
        } else if (player2Health > 0) {
            arena.step(delta, player2Bounds);
        }

        if (allHaveTrumpets()) {
            SpeakerCrossing crossing = map.crossing;
            arena.shots.removeIf(crossing::hit);
            crossing.advance(delta, player1Bounds, player2Bounds);
            player1.carry(crossing.dx1);
            player2.carry(crossing.dx2);
            player1.writeBounds(player1Bounds);
            player2.writeBounds(player2Bounds);
            if (crossing.pulse) click.play(.6f);
            map.doorOpen = crossing.done;
            if (crossing.done && dockCollectibles == null) {
                captureDockCheckpoint();
                saveProgress(false);
            }
            if (crossing.done && !arena.bossSpawned && onStage(player1, player1Bounds)
                && (solo || onStage(player2, player2Bounds))) {
                startConcertIntro();
                return;
            }
            if (arena.won) {
                finishedMillis = elapsedMillis();
                clear = true;
                if (dockCollectibles != null) saveProgress(true);
                victoryTime = 0;
                gold.play(.8f);
                return;
            }
        }

        // Player 1 collision and health
        if (player1Health > 0) {
            boolean hit = arena.hits(player1Bounds)
               ;

            if (player1Invulnerability == 0f && hit) {
                player1Health--;
                player1Invulnerability = DAMAGE_COOLDOWN;
            }
        }

        // Player 2 collision and health
        if (player2Health > 0) {
            boolean hit = arena.hits(player2Bounds)
               ;

            if (player2Invulnerability == 0f && hit) {
                player2Health--;
                player2Invulnerability = DAMAGE_COOLDOWN;
            }
        }

        if (player1Health == 0 || (!solo && player2Health == 0)) {
            showDefeat();
            return;
        }
        // Both players share one set of collectible IDs.
        for (int i = 0; i < collectibles.length; i++) {
            Collectible item = collectibles[i];
            if (player1Health > 0) {
                collectItem(item, i, player1Bounds);
            }

            if (player2Health > 0) {
                collectItem(item, i, player2Bounds);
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

    private void collectItem(Collectible item, int coinId, Rectangle playerBounds) {
        Collectible.Kind collected = item.tryCollect(playerBounds);

        if (collected == COIN) {
            coins++;
            CloudAccountService.get().collectCoin(coinRunId, coinId);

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

    private boolean onStage(Player player, Rectangle bounds) {
        return player.onPlatform() && bounds.x >= Map.SAFE;
    }

    private static float smooth(float fraction) {
        float t = MathUtils.clamp(fraction,0,1);
        return t*t*(3-2*t);
    }

    private void captureDockCheckpoint() {
        dockCoins = coins;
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

    private void showDefeat() {
        freezeTimer();
        defeated = true;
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
        if (!allHaveTrumpets()) {
            String retryRunId = coinRunId;
            resetRound();
            coinRunId = retryRunId;
            return;
        }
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
        parkourMusic.dispose();
        bossMusic.dispose();
        click.dispose(); gold.dispose(); blue.dispose(); caption.dispose();
        shapes.dispose();
        art.dispose();
        batch.dispose();
        coinSprite.getTexture().dispose();
        visuals.dispose();
        concertVisuals.dispose();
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
