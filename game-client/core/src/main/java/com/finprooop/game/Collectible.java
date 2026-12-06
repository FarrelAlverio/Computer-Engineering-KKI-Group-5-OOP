package com.finprooop.game;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;

final class Collectible {
    enum Kind {
        COIN, EASTER_EGG
    }

    private final Kind kind;
    private final Rectangle bounds;
    private boolean collected;

    Collectible(Kind kind, float x, float y, float width, float height) {
        this.kind = kind;
        bounds = new Rectangle(x, y, width, height);
    }

    Kind kind() { return kind; }
    boolean isCollected() { return collected; }

    void restore(boolean collected) { this.collected = collected; }

    Kind tryCollect(Rectangle playerBounds) {
        if (collected || !bounds.overlaps(playerBounds)) {
            return null;
        }

        collected = true;
        return kind;
    }

    void render(SpriteBatch batch, TextureRegion coin, TextureRegion egg) {
        if (!collected) {
            batch.draw(kind == Kind.COIN ? coin : egg,
                bounds.x, bounds.y, bounds.width, bounds.height);
        }
    }
}
