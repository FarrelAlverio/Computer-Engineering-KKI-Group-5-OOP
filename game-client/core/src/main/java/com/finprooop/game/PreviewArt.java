package com.finprooop.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Disposable;

/**
 * Playtest art: snowy old-town parkour (parallax, brick roofs, KANYE LIVE billboard, concert glow on the
 * horizon), the rooftop concert arena, players, Swiftie enemies, The Pop Star and the HUD.
 * Visual only: physics, collision, damage and timing still come from Map, Player, Arena and TaylorBoss.
 * Set ON to false to fall back to the original shapes.
 */
public final class PreviewArt implements Disposable {
    public static final boolean ON = true;
    static final String DIR = "preview_art/";

    // Slabs replaced by art: {x, top, width}
    private static final int[][] BUILDINGS = {{0,48,196},{620,103,75},{702,75,85},{784,48,412},{1215,82,63},{1300,112,120}};
    private static final int[] BUILDING_ART_X = {0,620,702,787,1215,1300};
    private static final int[][] BALCONIES = {{195,90,55},{285,152,65},{345,59,45}};
    private static final int[][] BRIDGES = {{426,68,50},{528,87,48}};

    private static final float BILLBOARD_X = 998, BILLBOARD_Y = 48;
    private static final float NOD_FRAME = 0.1f;
    private static final int NOD_COUNT = 12;

    private final Texture sky, far, back, billboard, portraitSheet;
    private final Texture[] buildings = new Texture[BUILDINGS.length];
    private final Texture[] balconies = new Texture[BALCONIES.length];
    private final Texture[] girderOpen = new Texture[2], girderClosed = new Texture[2];
    private final TextureRegion[] portrait = new TextureRegion[NOD_COUNT];
    private final TextureRegion[] glow;
    private float nodTime = -1, clock;
    private boolean nodPlayed;

    final ArtActors actors;
    final ArtBoss boss;
    final ArtHud hud;

    public PreviewArt() {
        sky = load("sky_night.png");
        far = load("skyline_far_tile.png");
        back = load("buildings_back_tile.png");
        billboard = load("billboard_static.png");
        portraitSheet = load("billboard_portrait_sheet.png");
        for (int i = 0; i < BUILDINGS.length; i++)
            buildings[i] = load("building_" + BUILDING_ART_X[i] + "_" + BUILDINGS[i][1] + ".png");
        for (int i = 0; i < BALCONIES.length; i++) balconies[i] = load("balcony_" + BALCONIES[i][2] + ".png");
        for (int i = 0; i < 2; i++) {
            girderOpen[i] = load("girder_open_" + BRIDGES[i][2] + ".png");
            girderClosed[i] = load("girder_closed_" + BRIDGES[i][2] + ".png");
        }
        for (int i = 0; i < NOD_COUNT; i++) portrait[i] = new TextureRegion(portraitSheet, i * 50, 0, 50, 46);
        glow = ArtKit.get().strip("concert_glow_4f", 4);
        actors = new ArtActors();
        boss = new ArtBoss();
        hud = new ArtHud();
    }

    static Texture load(String name) {
        Texture t = new Texture(Gdx.files.internal(DIR + name));
        t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        return t;
    }

    /** Map.render skips the flat rectangles that now have art: roofs, ledges, girders, the stage deck and risers. */
    static boolean covers(Rectangle r) {
        if (!ON) return false;
        float top = r.y + r.height;
        for (int[] b : BUILDINGS) if (Math.abs(r.x - b[0]) < .5f && Math.abs(top - b[1]) < .5f) return true;
        for (int[] b : BALCONIES) if (Math.abs(r.x - b[0]) < .5f && Math.abs(top - b[1]) < .5f) return true;
        for (int[] b : BRIDGES) if (Math.abs(r.x - b[0]) < .5f && Math.abs(top - b[1]) < .5f) return true;
        if (r.x >= Map.SAFE - .5f && (Math.abs(r.y) < .5f || Math.abs(r.y - 112) < .5f)) return true;   // stage deck + risers
        return false;
    }

    public void reset() { nodTime = -1; nodPlayed = false; actors.newAttempt(); boss.reset(); }

    /** Starts the billboard once per attempt, on the first landing on the roof in front of it. */
    public void update(float delta, Rectangle a, boolean aGrounded, Rectangle b, boolean bGrounded, Arena arena) {
        clock += delta;
        if (!nodPlayed && (onBillboardRoof(a, aGrounded) || onBillboardRoof(b, bGrounded))) {
            nodPlayed = true;
            nodTime = 0;
        }
        if (nodTime >= 0) nodTime += delta;
        actors.update(delta, arena);
        boss.update(delta, arena.taylor);
    }

    private static boolean onBillboardRoof(Rectangle r, boolean grounded) {
        return r != null && grounded && Math.abs(r.y - 48) < .5f && r.x + r.width > 784 && r.x < 1196;
    }

    /** Screen-space sky, the concert glow on the horizon (15% layer) and the two parallax rows. */
    public void backdrop(SpriteBatch batch, float cameraX) {
        float left = cameraX - 240;
        batch.draw(sky, 0, 0, 480, 270);
        // The venue sits at world x ~2030; on the 15% layer that is screen x 505 - left*0.15.
        float gx = Math.round(505 - left * .15f - 100);
        batch.draw(glow[((int)(clock / .25f)) % 4], gx, 40);
        tile(batch, far, left * .15f);
        tile(batch, back, left * .45f);
    }

    private static void tile(SpriteBatch batch, Texture t, float offset) {
        int w = t.getWidth();
        float x = -(((offset % w) + w) % w);
        x = Math.round(x);
        for (; x < 480; x += w) batch.draw(t, x, 0);
    }

    /** World-space set: city roofs, billboard, lift, and the rooftop arena. Projection = gameplay camera. */
    public void world(SpriteBatch batch, Map map, float playerCenterX, TaylorBoss taylor, float reveal) {
        for (int i = 0; i < BUILDINGS.length; i++) {
            Texture t = buildings[i];
            batch.draw(t, BUILDING_ART_X[i] - 1, BUILDINGS[i][1] + 24 - t.getHeight());
        }
        for (int i = 0; i < BALCONIES.length; i++) batch.draw(balconies[i], BALCONIES[i][0], BALCONIES[i][1] - 26);
        for (int i = 0; i < 2; i++) {
            Texture g = map.extended ? girderOpen[i] : girderClosed[i];
            batch.draw(g, BRIDGES[i][0], BRIDGES[i][1] - 12);
        }
        batch.draw(billboard, BILLBOARD_X, BILLBOARD_Y);
        int frame = nodTime < 0 ? 0 : Math.min(NOD_COUNT - 1, (int)(nodTime / NOD_FRAME));
        float near = MathUtils.clamp(1 - ((1070 - playerCenterX) - 90) / 260f, 0, 1);
        float k = .45f + .55f * near;
        batch.setColor(k, k * .95f, Math.min(1, k * 1.05f + .05f), 1);
        batch.draw(portrait[frame], BILLBOARD_X + 8, BILLBOARD_Y + billboard.getHeight() - 9 - 46);
        batch.setColor(1, 1, 1, 1);
        boss.stage(batch, map, taylor, reveal);
        boss.lift(batch, map.crossing);
    }

    @Override
    public void dispose() {
        sky.dispose(); far.dispose(); back.dispose(); billboard.dispose(); portraitSheet.dispose();
        for (Texture t : buildings) t.dispose();
        for (Texture t : balconies) t.dispose();
        for (Texture t : girderOpen) t.dispose();
        for (Texture t : girderClosed) t.dispose();
        ArtKit.disposeShared();
    }
}
