package com.finprooop.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Disposable;

public final class CharacterAnimation implements Disposable {

    private static final String[] SPRITESHEETS = {
        "ye/YEEZKI Pixel Sprite Sheet-1.png",
        "ye/YEEZKI Costume 2 Pixel Sprite Sheet-2.png",
        "ye/Pixel Art Hoodie Character Sprite Sheet-3.png",
        "ye/YEEZKI Pixel Sprite Animation Sheet-4.png",
        "ye/Pixel Art Military Sprite Sheet-5.png"
    };

    private static final int COLUMNS = 8;
    private static final int ROWS = 4;

    private final Texture sheet;

    private final Animation<TextureRegion> idle;
    private final Animation<TextureRegion> run;
    private final Animation<TextureRegion> jump;

    private float stateTime = 0f;

    private enum State {
        IDLE,
        RUN,
        JUMP,
        ATTACK,
        DASH
    }

    private State currentState = State.IDLE;

    public CharacterAnimation(int characterIndex) {

        int index = Math.floorMod(
            characterIndex,
            SPRITESHEETS.length
        );

        sheet = new Texture(
            Gdx.files.internal(SPRITESHEETS[index])
        );

        sheet.setFilter(
            Texture.TextureFilter.Nearest,
            Texture.TextureFilter.Nearest
        );

        TextureRegion[][] frames =
            new TextureRegion[ROWS][COLUMNS];

        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLUMNS; col++) {

                int x1 = col * sheet.getWidth() / COLUMNS;
                int x2 = (col + 1) * sheet.getWidth() / COLUMNS;

                int y1 = row * sheet.getHeight() / ROWS;
                int y2 = (row + 1) * sheet.getHeight() / ROWS;

                frames[row][col] = new TextureRegion(
                    sheet,
                    x1,
                    y1,
                    x2 - x1,
                    y2 - y1
                );
            }
        }

        idle = new Animation<>(
            0.16f,
            frames[0]
        );

        run = new Animation<>(
            0.08f,
            frames[1]
        );

        jump = new Animation<>(
            0.12f,
            frames[2][0],
            frames[2][1],
            frames[2][2],
            frames[2][3]
        );
    }

    public void update(
        float delta,
        boolean moving,
        boolean grounded,
        boolean attacking,
        boolean dashing
    ) {

        State nextState;

        if (attacking) {
            nextState = State.ATTACK;

        } else if (dashing) {
            nextState = State.DASH;

        } else if (!grounded) {
            nextState = State.JUMP;

        } else if (moving) {
            nextState = State.RUN;

        } else {
            nextState = State.IDLE;
        }

        if (currentState != nextState) {

            currentState = nextState;
            stateTime = 0f;
        }

        stateTime += delta;
    }

    private TextureRegion getCurrentFrame() {

        switch (currentState) {

            case RUN:
                return run.getKeyFrame(stateTime, true);

            case DASH:
                return run.getKeyFrame(stateTime * 2f, true);

            case JUMP:
                return jump.getKeyFrame(stateTime, false);

            case ATTACK:
                return idle.getKeyFrame(0f);

            case IDLE:
            default:
                return idle.getKeyFrame(stateTime, true);
        }
    }

    public void render(
        SpriteBatch batch,
        float x,
        float y,
        float width,
        float height,
        boolean facingRight
    ) {

        TextureRegion frame = getCurrentFrame();

        if (facingRight) {

            batch.draw(frame, x, y, width, height);

        } else {

            batch.draw(
                frame,
                x + width,
                y,
                -width,
                height
            );
        }
    }

    public void reset() {
        currentState = State.IDLE;
        stateTime = 0f;
    }

    @Override
    public void dispose() {
        sheet.dispose();
    }
}
