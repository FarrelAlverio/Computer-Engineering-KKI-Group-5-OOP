package com.finprooop.game;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import java.util.ArrayList;
import java.util.List;

public class Map {
    private final Rectangle floor = new Rectangle(0, 0, 480, 48);

    private final List<Rectangle> platforms = new ArrayList<>();

    public Map() {
        platforms.add(floor);
        platforms.add(new Rectangle(100, 100, 90, 12));
        platforms.add(new Rectangle(400, 180, 90, 12));
        platforms.add(new Rectangle(350, 100, 110, 12));
    }

    public Rectangle getFloor() {
        return floor;
    }

    public List<Rectangle> getPlatforms() {
        return platforms;
    }

    public void render(ShapeRenderer shapes) {
        shapes.setColor(0.35f, 0.65f, 0.40f, 1f);
        shapes.rect(floor.x, floor.y, floor.width, floor.height);

        for (Rectangle platform : platforms) {
            if (platform != floor) {
                shapes.rect(
                    platform.x,
                    platform.y,
                    platform.width,
                    platform.height
                );
            }
        }
    }
}
