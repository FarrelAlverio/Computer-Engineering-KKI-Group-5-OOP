package com.finprooop.game;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;

public class Coin {
    private final Rectangle bounds;
    private boolean collected;

    public Coin(float x, float y) {
        bounds = new Rectangle(x, y, 14, 14);
    }

    public boolean collectIfOverlapping(Rectangle playerBounds) {
        if (collected || !bounds.overlaps(playerBounds)) {
            return false;
        }

        collected = true;
        return true;
    }

    public void render(ShapeRenderer shapes) {
        if (!collected) {
            shapes.setColor(1f, 0.75f, 0.1f, 1f);
            shapes.circle(bounds.x + 7, bounds.y + 7, 7);
        }
    }
}
