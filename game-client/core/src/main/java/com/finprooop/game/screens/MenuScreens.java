
package com.finprooop.game.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Scaling;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;

import com.finprooop.game.MenuGame;

import java.util.HashMap;
import java.util.Map;

public class MenuScreens {

    private static final String[] CHARACTERS = {
        "characters/01_pink_shirt.png",
        "characters/02_red_varsity.png",
        "characters/03_tan_hoodie.png",
        "characters/04_black_puffer.png",
        "characters/05_white_gold.png"
    };

    private static final String[] CHARACTER_NAMES = {
        "Pink Shirt",
        "Red Varsity",
        "Tan Hoodie",
        "Black Puffer",
        "White Gold"
    };

    private static final String[] WEAPONS = {
        "weapons/Retro Red Electric Guitar Sprite-1.png",
        "weapons/Pixel-Art Golden Saxophone-2.png",
        "weapons/Pixel Art Golden-Banded Microphone Sprite-3.png"
    };

    private static final String[] WEAPON_NAMES = {
        "Guitar",
        "Saxophone",
        "Microphone"
    };

    // Shared menu functionality

    public abstract static class BaseMenu
        extends ScreenAdapter {

        protected final MenuGame game;

        protected final Stage stage =
            new Stage(new FitViewport(960, 540));

        protected final BitmapFont font =
            new BitmapFont();

        private final Map<String, Texture> textures =
            new HashMap<>();

        private boolean disposed = false;

        public BaseMenu(MenuGame game) {

            this.game = game;

            font.getData().setScale(1.6f);
        }

        protected void clearActors() {

            stage.clear();
        }

        protected Texture loadTexture(String path) {

            if (path == null ||
                !Gdx.files.internal(path).exists()) {

                return null;
            }

            if (!textures.containsKey(path)) {

                Texture texture = new Texture(path);

                texture.setFilter(
                    Texture.TextureFilter.Nearest,
                    Texture.TextureFilter.Nearest
                );

                textures.put(path, texture);
            }

            return textures.get(path);
        }

        protected Image image(
            String path,
            float x,
            float y,
            float width,
            float height
        ) {

            Texture texture = loadTexture(path);

            if (texture == null) {
                return null;
            }

            Image image = new Image(texture);

            image.setScaling(Scaling.fit);

            image.setBounds(x, y, width, height);

            stage.addActor(image);

            return image;
        }

        protected Label label(
            String text,
            float x,
            float y,
            float width,
            float height
        ) {

            Label.LabelStyle style =
                new Label.LabelStyle(
                    font,
                    Color.WHITE
                );

            Label label = new Label(text, style);

            label.setAlignment(Align.center);

            label.setBounds(x, y, width, height);

            stage.addActor(label);

            return label;
        }

        protected void click(
            Actor actor,
            Runnable action
        ) {

            actor.addListener(new ClickListener() {

                @Override
                public void clicked(
                    InputEvent event,
                    float x,
                    float y
                ) {

                    Gdx.app.postRunnable(() -> {

                        if (!disposed &&
                            game.getScreen() == BaseMenu.this) {

                            action.run();
                        }
                    });
                }
            });
        }

        protected Button button(
            String text,
            String path,
            float x,
            float y,
            float width,
            float height,
            Runnable action
        ) {

            Button button;

            Texture texture = loadTexture(path);

            if (texture != null) {

                button = new Button(
                    new TextureRegionDrawable(
                        new TextureRegion(texture)
                    )
                );

            } else {

                TextButton.TextButtonStyle style =
                    new TextButton.TextButtonStyle();

                style.font = font;
                style.fontColor = Color.WHITE;
                style.overFontColor = Color.YELLOW;
                style.downFontColor = Color.LIGHT_GRAY;

                button = new TextButton(text, style);
            }

            button.setBounds(x, y, width, height);

            click(button, action);

            stage.addActor(button);

            return button;
        }

        protected void background() {

            Image bg = image(
                "backgrounds/stage_01.png",
                0, 0, 960, 540
            );

            if (bg != null) {

                bg.setScaling(Scaling.stretch);

                bg.setColor(
                    0.55f, 0.55f, 0.55f, 1f
                );
            }
        }

        protected void title(
            String asset,
            String text
        ) {

            Image title = image(
                asset,
                230, 465, 500, 60
            );

            if (title == null) {

                label(text, 230, 465, 500, 60);
            }
        }

        @Override
        public void show() {

            Gdx.input.setInputProcessor(stage);
        }

        @Override
        public void render(float delta) {

            ScreenUtils.clear(
                0.08f, 0.12f, 0.20f, 1f
            );

            stage.getViewport().apply();

            stage.act(delta);

            stage.draw();
        }

        @Override
        public void resize(int width, int height) {

            stage.getViewport().update(
                width, height, true
            );
        }

        @Override
        public void hide() {

            if (Gdx.input.getInputProcessor() == stage) {

                Gdx.input.setInputProcessor(null);
            }
        }

        @Override
        public void dispose() {

            disposed = true;

            stage.dispose();

            font.dispose();

            for (Texture texture : textures.values()) {

                texture.dispose();
            }

            textures.clear();
        }
    }

    // 1. Entering cover

    public static class CoverScreen
        extends BaseMenu {

        public CoverScreen(MenuGame game) {

            super(game);

            Image cover = image(
                "cover.png",
                0, 0, 960, 540
            );

            if (cover != null) {

                cover.setScaling(Scaling.stretch);

                click(cover, () ->

                    game.navigate(
                        new MainMenuScreen(game)
                    )
                );

            } else {

                background();

                Label logoText = label(
                    "YEEZKI",
                    230, 285, 500, 170
                );

                logoText.setFontScale(3f);

                click(logoText, () ->

                    game.navigate(
                        new MainMenuScreen(game)
                    )
                );

                label(
                    "2D MUSICAL ADVENTURE",
                    230, 235, 500, 45
                );
            }

            button(
                "PLAY",
                "buttons/play.png",
                380, 70, 200, 80,

                () -> game.navigate(
                    new MainMenuScreen(game)
                )
            );
        }
    }

    // 2. Main menu

    public static class MainMenuScreen
        extends BaseMenu {

        public MainMenuScreen(MenuGame game) {

            super(game);

            background();

            label(
                "MAIN MENU",
                280, 420, 400, 60
            ).setFontScale(1.5f);

            label(
                "LOCAL MULTIPLAYER",
                280, 365, 400, 45
            );

            button(
                "START GAME",
                "buttons/start.png",
                355, 260, 250, 80,

                () -> {

                    game.selection.reset();

                    game.navigate(
                        new CharacterSelectionScreen(game)
                    );
                }
            );

            button(
                "HOME",
                "buttons/home.png",
                355, 160, 250, 65,

                () -> game.navigate(
                    new CoverScreen(game)
                )
            );

            button(
                "QUIT",
                "buttons/quit.png",
                355, 65, 250, 65,

                () -> Gdx.app.exit()
            );
        }
    }

    // Shared character and weapon selection

    public abstract static class SelectionScreen
        extends BaseMenu {

        private final boolean characterMode;

        public SelectionScreen(
            MenuGame game,
            boolean characterMode
        ) {

            super(game);

            this.characterMode = characterMode;

            rebuild();
        }

        private int[] choices() {

            return characterMode
                ? game.selection.characters
                : game.selection.weapons;
        }

        private boolean[] confirmed() {

            return characterMode
                ? game.selection.characterSet
                : game.selection.weaponSet;
        }

        private void changeChoice(
            int player,
            int direction
        ) {

            if (confirmed()[player]) {
                return;
            }

            int total = characterMode
                ? CHARACTERS.length
                : WEAPONS.length;

            choices()[player] =
                (choices()[player] + direction + total)
                    % total;

            if (characterMode) {

                game.selection.weaponSet[player] = false;
            }

            rebuild();
        }

        private void toggleSet(int player) {

            confirmed()[player] =
                !confirmed()[player];

            rebuild();
        }

        private void rebuild() {

            clearActors();

            background();

            title(
                characterMode
                    ? "labels/character_select.png"
                    : "labels/weapon_select.png",

                characterMode
                    ? "SELECT CHARACTER"
                    : "SELECT WEAPON"
            );

            // Split selection for both players

            for (int i = 0; i < 2; i++) {

                final int player = i;

                float panelX = i == 0
                    ? 30
                    : 510;

                int selected = choices()[i];

                Image playerLabel = image(

                    i == 0
                        ? "labels/player_1.png"
                        : "labels/player_2.png",

                    panelX + 110,
                    415,
                    200,
                    40
                );

                if (playerLabel == null) {

                    label(
                        "PLAYER " + (i + 1),
                        panelX, 415, 420, 40
                    );
                }

                String asset = characterMode
                    ? CHARACTERS[selected]
                    : WEAPONS[selected];

                image(
                    asset,
                    panelX + 110,
                    215,
                    200,
                    190
                );

                String name = characterMode
                    ? CHARACTER_NAMES[selected]
                    : WEAPON_NAMES[selected];

                label(
                    name,
                    panelX + 60,
                    170,
                    300,
                    35
                );

                // Previous and next buttons

                if (!confirmed()[i]) {

                    button(
                        "<",
                        null,
                        panelX + 20,
                        270,
                        55,
                        55,

                        () -> changeChoice(player, -1)
                    );

                    button(
                        ">",
                        null,
                        panelX + 345,
                        270,
                        55,
                        55,

                        () -> changeChoice(player, 1)
                    );
                }

                // Confirm selection

                button(

                    confirmed()[i]
                        ? "SET OK - UNLOCK"
                        : "SET",

                    null,

                    panelX + 90,
                    95,
                    240,
                    60,

                    () -> toggleSet(player)
                );

                Label status = label(

                    confirmed()[i]
                        ? "READY"
                        : "NOT READY",

                    panelX + 110,
                    65,
                    200,
                    30
                );

                status.setColor(

                    confirmed()[i]
                        ? Color.GREEN
                        : Color.YELLOW
                );
            }

            // Continue when both players are ready

            boolean ready =
                confirmed()[0] &&
                    confirmed()[1];

            if (ready) {

                button(
                    "CONTINUE",
                    null,
                    365, 15, 230, 55,

                    () -> {

                        if (characterMode) {

                            if (!game.selection.charactersReady()) {
                                return;
                            }

                            game.navigate(
                                new WeaponSelectionScreen(game)
                            );

                        } else {

                            if (!game.selection.allReady()) {
                                return;
                            }

                            game.navigate(
                                new ReadyScreen(game)
                            );
                        }
                    }
                );

            } else {

                label(
                    "Both players must press SET",
                    230, 15, 500, 55
                );
            }

            // Back button

            button(
                "BACK",
                null,
                15, 15, 100, 50,

                () -> {

                    if (characterMode) {

                        game.navigate(
                            new MainMenuScreen(game)
                        );

                    } else {

                        game.selection.weaponSet[0] = false;
                        game.selection.weaponSet[1] = false;

                        game.navigate(
                            new CharacterSelectionScreen(game)
                        );
                    }
                }
            );
        }
    }

    // 3. Character selection

    public static class CharacterSelectionScreen
        extends SelectionScreen {

        public CharacterSelectionScreen(MenuGame game) {

            super(game, true);
        }
    }

    // 4. Weapon selection

    public static class WeaponSelectionScreen
        extends SelectionScreen {

        public WeaponSelectionScreen(MenuGame game) {

            super(game, false);
        }
    }

    // 5. Ready to play

    public static class ReadyScreen
        extends BaseMenu {

        public ReadyScreen(MenuGame game) {

            super(game);

            background();

            label(
                "READY TO PLAY",
                280, 460, 400, 50
            ).setFontScale(1.5f);

            for (int i = 0; i < 2; i++) {

                float x = i == 0
                    ? 100
                    : 580;

                Image playerLabel = image(

                    i == 0
                        ? "labels/player_1.png"
                        : "labels/player_2.png",

                    x + 40,
                    400,
                    200,
                    40
                );

                if (playerLabel == null) {

                    label(
                        "PLAYER " + (i + 1),
                        x, 400, 280, 40
                    );
                }

                image(

                    CHARACTERS[
                        game.selection.characters[i]
                        ],

                    x + 20,
                    220,
                    180,
                    170
                );

                image(

                    WEAPONS[
                        game.selection.weapons[i]
                        ],

                    x + 205,
                    240,
                    80,
                    80
                );

                label(

                    CHARACTER_NAMES[
                        game.selection.characters[i]
                        ],

                    x,
                    175,
                    280,
                    40
                );

                label(

                    WEAPON_NAMES[
                        game.selection.weapons[i]
                        ] + " - READY",

                    x,
                    135,
                    280,
                    40

                ).setColor(Color.GREEN);
            }

            button(
                "START",
                "buttons/start.png",
                355, 35, 250, 80,

                () -> {

                    if (game.selection.allReady()) {

                        game.navigate(
                            new GameplayPreviewScreen(game)
                        );
                    }
                }
            );

            button(
                "BACK",
                null,
                20, 20, 100, 50,

                () -> game.navigate(
                    new WeaponSelectionScreen(game)
                )
            );
        }
    }

    // 6. Gameplay UI preview

    public static class GameplayPreviewScreen
        extends BaseMenu {

        private boolean paused = false;

        public GameplayPreviewScreen(MenuGame game) {

            super(game);

            rebuild();
        }

        private void rebuild() {

            clearActors();

            Image bg = image(
                "backgrounds/stage_01.png",
                0, 0, 960, 540
            );

            if (bg != null) {

                bg.setScaling(Scaling.stretch);
            }

            // Player 1 character

            image(

                CHARACTERS[
                    game.selection.characters[0]
                    ],

                80, 80, 120, 140
            );

            // Player 2 character

            image(

                CHARACTERS[
                    game.selection.characters[1]
                    ],

                750, 80, 120, 140
            );

            // Selected weapons

            image(

                WEAPONS[
                    game.selection.weapons[0]
                    ],

                180, 100, 65, 65
            );

            image(

                WEAPONS[
                    game.selection.weapons[1]
                    ],

                700, 100, 65, 65
            );

            // Player 1 health bar

            label(
                "PLAYER 1",
                10, 495, 200, 30
            );

            image(
                "hud/heart.png",
                20, 455, 30, 30
            );

            image(
                "hud/health_bar_frame.png",
                60, 450, 170, 40
            );

            image(
                "hud/health_bar_fill.png",
                68, 458, 154, 24
            );

            label(
                "5/5",
                235, 455, 60, 30
            );

            // Player 2 health bar

            label(
                "PLAYER 2",
                750, 495, 200, 30
            );

            image(
                "hud/heart.png",
                670, 455, 30, 30
            );

            image(
                "hud/health_bar_frame.png",
                710, 450, 170, 40
            );

            image(
                "hud/health_bar_fill.png",
                718, 458, 154, 24
            );

            label(
                "5/5",
                885, 455, 60, 30
            );

            // Shared coin counter

            image(
                "collectibles/coin.png",
                375, 420, 30, 30
            );

            label(
                "0",
                410, 420, 40, 30
            );

            // Shared Easter Egg mission

            image(
                "collectibles/easter_egg.png",
                490, 420, 30, 30
            );

            label(
                "0/5",
                525, 420, 80, 30
            );

            label(
                "STAGE 1 - UI PREVIEW",
                280, 375, 400, 40
            );

            // Pause menu

            if (paused) {

                Image backdrop = image(
                    "panels/pause_backdrop.png",
                    230, 100, 500, 300
                );

                if (backdrop != null) {

                    backdrop.setScaling(Scaling.stretch);
                }

                label(
                    "GAME PAUSED",
                    280, 305, 400, 60
                ).setFontScale(2f);

                button(
                    "RESUME",
                    "buttons/resume.png",
                    380, 235, 200, 60,

                    () -> {

                        paused = false;

                        rebuild();
                    }
                );

                button(
                    "RESTART",
                    "buttons/restart.png",
                    380, 165, 200, 60,

                    () -> {

                        paused = false;

                        rebuild();
                    }
                );

                button(
                    "HOME",
                    "buttons/home.png",
                    380, 95, 200, 60,

                    () -> game.navigate(
                        new MainMenuScreen(game)
                    )
                );
            }

            // Top-center Pause / Resume

            button(

                paused ? "RESUME" : "PAUSE",

                paused
                    ? "buttons/play_icon.png"
                    : "buttons/pause_icon.png",

                390, 475, 50, 50,

                () -> {

                    paused = !paused;

                    rebuild();
                }
            );

            // Stop button

            button(
                "STOP",
                "buttons/stop_icon.png",
                455, 475, 50, 50,

                () -> game.navigate(
                    new MainMenuScreen(game)
                )
            );

            // Restart button

            button(
                "RESTART",
                "buttons/restart.png",
                520, 475, 80, 50,

                () -> {

                    paused = false;

                    rebuild();
                }
            );
        }
    }
}
