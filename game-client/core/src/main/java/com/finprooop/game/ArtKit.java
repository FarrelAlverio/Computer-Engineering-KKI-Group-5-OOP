package com.finprooop.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.ObjectMap;

/** Shared, lazily loaded textures for the playtest art (assets/preview_art/v2). Always nearest-filtered. */
final class ArtKit {
    static final String V2 = "preview_art/v2/";
    private static ArtKit shared;
    private final ObjectMap<String, Texture> cache = new ObjectMap<>();
    final TextureRegion white;

    static ArtKit get() {
        if (shared == null) shared = new ArtKit();
        return shared;
    }

    static void disposeShared() {
        if (shared == null) return;
        for (Texture t : shared.cache.values()) t.dispose();
        shared.cache.clear();
        shared = null;
    }

    private ArtKit() { white = new TextureRegion(tex("white")); }

    Texture tex(String name) {
        Texture t = cache.get(name);
        if (t == null) {
            t = new Texture(Gdx.files.internal(V2 + name + ".png"));
            t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            cache.put(name, t);
        }
        return t;
    }

    TextureRegion region(String name) { return new TextureRegion(tex(name)); }

    /** Frames laid out left to right. */
    TextureRegion[] strip(String name, int frames) {
        Texture t = tex(name);
        int w = t.getWidth() / frames;
        TextureRegion[] r = new TextureRegion[frames];
        for (int i = 0; i < frames; i++) r[i] = new TextureRegion(t, i * w, 0, w, t.getHeight());
        return r;
    }

    /** Frames laid out top to bottom. */
    TextureRegion[] column(String name, int frames) {
        Texture t = tex(name);
        int h = t.getHeight() / frames;
        TextureRegion[] r = new TextureRegion[frames];
        for (int i = 0; i < frames; i++) r[i] = new TextureRegion(t, 0, i * h, t.getWidth(), h);
        return r;
    }

    /** Draws a region with its bottom-left at (x, y), optionally mirrored around its own width. */
    static void draw(SpriteBatch b, TextureRegion r, float x, float y, boolean flip) {
        int w = r.getRegionWidth(), h = r.getRegionHeight();
        if (flip) b.draw(r, x + w, y, -w, h);
        else b.draw(r, x, y, w, h);
    }

    void fill(SpriteBatch b, float x, float y, float w, float h, float r, float g, float bl, float a) {
        b.setColor(r, g, bl, a);
        b.draw(white, x, y, w, h);
        b.setColor(1, 1, 1, 1);
    }
}
