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
                int health, int maxHealth, int coins, int eggs) {
        batch.draw(heart, 10, 242, 18, 16);
        batch.draw(frame, 32, 239, 88, 24);

        float healthFraction = (float) health / maxHealth;
        if (health > 0) {
            visibleFill.setRegion(0, 0, Math.round(fill.getWidth() * healthFraction),
                fill.getHeight());
            batch.draw(visibleFill, 36, 244, 80 * healthFraction, 14);
        }

        font.draw(batch, health + " / " + maxHealth, 126, 257);
        batch.draw(coin, 300, 242, 16, 16);
        font.draw(batch, "Coins " + coins, 322, 257);
        batch.draw(egg, 394, 241, 15, 18);
        font.draw(batch, "Eggs " + eggs, 415, 257);
    }

    void renderGameOver(SpriteBatch batch) {
        font.draw(batch, "Out of health. Press R to retry.", 132, 172);
    }

    @Override
    public void dispose() {
        font.dispose();
        frame.dispose();
        fill.dispose();
        heart.dispose();
    }

    public void render (SpriteBatch batch, Player player) {
        font.draw(btach, "Coins: " + player.getCoinCount(), 20 , 450);
        font.draw(batch, "Health: " + player.getHealth(), 20, 420);
    }

}
