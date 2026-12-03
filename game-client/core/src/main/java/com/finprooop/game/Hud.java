package com.finprooop.game;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Disposable;

final class Hud implements Disposable {
    private final BitmapFont font = new BitmapFont();
    private final Texture frame = new Texture("hud/health_bar_frame.png");
    private final Texture fill = new Texture("hud/health_bar_fill.png");
    private final Texture heart = new Texture("hud/heart.png");
    private final TextureRegion visibleFill = new TextureRegion(fill);

    void render(SpriteBatch batch, TextureRegion coin, TextureRegion egg,
                int player1Health, int player2Health,
                int maxHealth, int coins, int eggs) {

        // Player 1 Health
        renderHealthBar(batch, 6, player1Health, maxHealth, "P1");

        // Player 2 Health
        renderHealthBar(batch, 137, player2Health, maxHealth, "P2");

        // Coin Counter
        batch.draw(coin, 286, 242, 16, 16);
        font.draw(batch, "Coins " + coins, 307, 257);

        // Easter Egg Counter
        batch.draw(egg, 394, 241, 15, 18);
        font.draw(batch, "Eggs " + eggs, 414, 257);
    }

    // Display individual player health
    private void renderHealthBar(SpriteBatch batch, float x,
                                 int health, int maxHealth, String label) {

        float healthFraction = Math.max(
            0f,
            Math.min(1f, (float) health / maxHealth)
        );

        batch.draw(heart, x, 242, 14, 14);

        batch.draw(frame, x + 17, 239, 64, 22);

        if (health > 0) {
            visibleFill.setRegion(
                0,
                0,
                Math.max(1, Math.round(fill.getWidth() * healthFraction)),
                fill.getHeight()
            );

            batch.draw(
                visibleFill,
                x + 20,
                244,
                58 * healthFraction,
                12
            );
        }

        font.draw(
            batch,
            label + " " + health + "/" + maxHealth,
            x + 84,
            257
        );
    }

    void renderGameOver(SpriteBatch batch) {
        font.draw(
            batch,
            "Both players are out of health. Press R to retry.",
            95,
            172
        );
    }

    @Override
    public void dispose() {
        font.dispose();
        frame.dispose();
        fill.dispose();
        heart.dispose();
    }
}
