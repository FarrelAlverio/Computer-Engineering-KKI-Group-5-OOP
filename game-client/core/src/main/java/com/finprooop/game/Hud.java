package com.finprooop.game;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Disposable;

final class Hud implements Disposable {

    private final BitmapFont font = new BitmapFont();

    private final Texture frame =
        new Texture("hud/health_bar_frame.png");

    private final Texture fill =
        new Texture("hud/health_bar_fill.png");

    private final Texture heart =
        new Texture("hud/heart.png");

    private final TextureRegion visibleFill =
        new TextureRegion(fill);

    private static final int MAX_EGGS = 5;

    // Single-player HUD
    void render(SpriteBatch batch, TextureRegion coin,
                TextureRegion egg, int health,
                int maxHealth, int coins, int eggs) {

        renderHealthBar(batch, "Player 1",
            health, maxHealth, 10, 220);

        renderCollectibles(batch, coin, egg, coins, eggs);
    }

    // Multiplayer HUD
    void render(SpriteBatch batch, TextureRegion coin,
                TextureRegion egg, int healthP1,
                int healthP2, int maxHealth,
                int coins, int eggs) {

        renderHealthBar(batch, "Player 1",
            healthP1, maxHealth, 10, 220);

        renderHealthBar(batch, "Player 2",
            healthP2, maxHealth, 310, 220);

        renderCollectibles(batch, coin, egg, coins, eggs);
    }

    // Health bar rendering
    private void renderHealthBar(
        SpriteBatch batch, String playerName,
        int health, int maxHealth, float x, float y
    ) {

        font.draw(batch, playerName, x, y + 47);

        batch.draw(heart, x, y + 3, 18, 16);
        batch.draw(frame, x + 22, y, 88, 24);

        float healthFraction = maxHealth > 0
            ? Math.max(0f, Math.min(1f,
            (float) health / maxHealth))
            : 0f;

        int visibleWidth = Math.round(
            fill.getWidth() * healthFraction
        );

        if (visibleWidth > 0) {

            visibleFill.setRegion(
                0, 0, visibleWidth, fill.getHeight()
            );

            batch.draw(
                visibleFill,
                x + 26,
                y + 5,
                80 * healthFraction,
                14
            );
        }

        font.draw(batch,
            health + " / " + maxHealth,
            x + 116, y + 18);
    }

    // Coin and Easter Egg counters
    private void renderCollectibles(
        SpriteBatch batch,
        TextureRegion coin,
        TextureRegion egg,
        int coins,
        int eggs
    ) {

        batch.draw(coin, 180, 242, 16, 16);

        font.draw(batch,
            "Coins: " + coins,
            200, 257);

        batch.draw(egg, 180, 217, 15, 18);

        font.draw(batch,
            "Eggs: " + eggs + "/" + MAX_EGGS,
            200, 232);

        if (eggs >= MAX_EGGS) {

            font.draw(batch,
                "MISSION COMPLETED!",
                170, 195);
        }
    }

    // Game over display
    void renderGameOver(SpriteBatch batch) {

        font.draw(batch,
            "Out of health. Press R to retry.",
            132, 172);
    }

    @Override
    public void dispose() {

        font.dispose();
        frame.dispose();
        fill.dispose();
        heart.dispose();
    }
}
