
package com.finprooop.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Disposable;

public final class ScrollingBackground
    implements Disposable {

    // Background textures
    private Texture background;
    private Texture snowTexture;

    // Viewport dimensions
    private final float viewWidth;
    private final float viewHeight;

    // Background settings
    private static final float PARALLAX_FACTOR = 0.35f;
    private static final float AUTO_SCROLL_SPEED = 3f;

    private float tileWidth;
    private float autoOffset = 0f;
    private float elapsedTime = 0f;

    private int currentStage;

    // Snow particle settings
    private static final int SNOW_COUNT = 100;

    private final float[] snowX = new float[SNOW_COUNT];
    private final float[] snowY = new float[SNOW_COUNT];
    private final float[] snowSize = new float[SNOW_COUNT];
    private final float[] snowSpeed = new float[SNOW_COUNT];
    private final float[] snowPhase = new float[SNOW_COUNT];

    private final Color previousColor = new Color();

    public ScrollingBackground(
        int stage,
        float viewWidth,
        float viewHeight
    ) {

        this.viewWidth = viewWidth;
        this.viewHeight = viewHeight;

        createSnowTexture();
        initializeSnow();
        loadStage(stage);
    }

    // Generate snow particle texture
    private void createSnowTexture() {

        Pixmap pixmap = new Pixmap(
            8,
            8,
            Pixmap.Format.RGBA8888
        );

        pixmap.setColor(Color.CLEAR);
        pixmap.fill();

        pixmap.setColor(Color.WHITE);
        pixmap.fillCircle(4, 4, 3);

        snowTexture = new Texture(pixmap);

        snowTexture.setFilter(
            Texture.TextureFilter.Linear,
            Texture.TextureFilter.Linear
        );

        pixmap.dispose();
    }

    // Initialize snow particles
    private void initializeSnow() {

        for (int i = 0; i < SNOW_COUNT; i++) {

            snowX[i] = MathUtils.random(
                0f, viewWidth
            );

            snowY[i] = MathUtils.random(
                0f, viewHeight
            );

            snowSize[i] = MathUtils.random(
                0.8f, 2.5f
            );

            snowSpeed[i] = MathUtils.random(
                6f, 18f
            );

            snowPhase[i] = MathUtils.random(
                0f, MathUtils.PI2
            );
        }
    }

    // Load background for each stage
    public void loadStage(int stage) {

        currentStage = MathUtils.clamp(stage, 1, 5);

        String path = StageTheme.getBackground(
            currentStage
        );

        if (!Gdx.files.internal(path).exists()) {

            throw new IllegalStateException(
                "Missing stage background: " + path
            );
        }

        Texture nextBackground = new Texture(
            Gdx.files.internal(path)
        );

        nextBackground.setFilter(
            Texture.TextureFilter.Linear,
            Texture.TextureFilter.Linear
        );

        if (background != null) {
            background.dispose();
        }

        background = nextBackground;

        float aspectRatio =
            (float) background.getWidth()
                / background.getHeight();

        tileWidth = Math.max(
            viewWidth,
            viewHeight * aspectRatio
        );

        autoOffset = 0f;
        elapsedTime = 0f;

        initializeSnow();
    }

    // Update background and snow movement
    public void update(float delta) {

        delta = Math.min(
            Math.max(delta, 0f),
            0.05f
        );

        elapsedTime += delta;

        // Stage 1-4: moving background
        if (currentStage != 5) {

            autoOffset += AUTO_SCROLL_SPEED * delta;

            autoOffset %= tileWidth * 2f;
        }

        // Update falling snow
        for (int i = 0; i < SNOW_COUNT; i++) {

            float sway = MathUtils.sin(
                elapsedTime * 0.8f + snowPhase[i]
            );

            snowX[i] += sway * 3f * delta;

            snowY[i] -= snowSpeed[i] * delta;

            if (snowY[i] < -5f) {

                snowY[i] = viewHeight + 5f;

                snowX[i] = MathUtils.random(
                    0f, viewWidth
                );
            }

            if (snowX[i] < -5f) {

                snowX[i] = viewWidth + 5f;

            } else if (snowX[i] > viewWidth + 5f) {

                snowX[i] = -5f;
            }
        }
    }

    // Main background renderer
    public void render(
        SpriteBatch batch,
        float cameraX
    ) {

        if (background == null) {
            return;
        }

        previousColor.set(batch.getColor());

        batch.setColor(Color.WHITE);

        if (currentStage == 5) {

            renderFinalArena(batch, cameraX);

        } else {

            renderScrollingStage(batch, cameraX);
        }

        renderSnow(batch, cameraX);

        batch.setColor(previousColor);
    }

    // Stage 1-4: parallax scrolling
    private void renderScrollingStage(
        SpriteBatch batch,
        float cameraX
    ) {

        float cameraLeft =
            cameraX - viewWidth / 2f;

        float offset =
            cameraLeft * PARALLAX_FACTOR
                + autoOffset;

        int tileIndex = (int) Math.floor(
            offset / tileWidth
        );

        float wrappedOffset =
            offset - tileIndex * tileWidth;

        float drawX =
            cameraLeft - wrappedOffset;

        while (drawX < cameraLeft + viewWidth) {

            // Mirror alternate tiles for smoother edges
            boolean mirrored = tileIndex % 2 != 0;

            if (mirrored) {

                batch.draw(
                    background,
                    drawX + tileWidth,
                    0,
                    -tileWidth,
                    viewHeight
                );

            } else {

                batch.draw(
                    background,
                    drawX,
                    0,
                    tileWidth,
                    viewHeight
                );
            }

            drawX += tileWidth;
            tileIndex++;
        }
    }

    // Stage 5: fixed YE concert arena
    private void renderFinalArena(
        SpriteBatch batch,
        float cameraX
    ) {

        float cameraLeft =
            cameraX - viewWidth / 2f;

        // Keep the concert background centered
        batch.draw(
            background,
            cameraLeft,
            0,
            viewWidth,
            viewHeight
        );
    }

    // Animated Christmas snow
    private void renderSnow(
        SpriteBatch batch,
        float cameraX
    ) {

        float cameraLeft =
            cameraX - viewWidth / 2f;

        // Fewer particles in the final boss arena
        int activeSnowCount =
            currentStage == 5 ? 25 : SNOW_COUNT;

        for (int i = 0; i < activeSnowCount; i++) {

            float alpha =
                currentStage == 5 ? 0.25f : 0.65f;

            batch.setColor(
                1f, 1f, 1f, alpha
            );

            batch.draw(
                snowTexture,
                cameraLeft + snowX[i],
                snowY[i],
                snowSize[i],
                snowSize[i]
            );
        }

        batch.setColor(Color.WHITE);
    }

    public int getCurrentStage() {

        return currentStage;
    }

    public boolean isFinalStage() {

        return currentStage == 5;
    }

    public void reset() {

        autoOffset = 0f;
        elapsedTime = 0f;

        initializeSnow();
    }

    @Override
    public void dispose() {

        if (background != null) {

            background.dispose();
            background = null;
        }

        if (snowTexture != null) {

            snowTexture.dispose();
            snowTexture = null;
        }
    }
}
