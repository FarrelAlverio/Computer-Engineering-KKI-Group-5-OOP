package com.finprooop.game;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Align;
import com.finprooop.game.menu.MenuSelection;

/** Player panels (portrait, HP, active weapon), timer box, boss bar and Taylor's textbox. Screen space 480x270. */
final class ArtHud {
    private final ArtKit kit = ArtKit.get();
    private final TextureRegion panelP1 = kit.region("hud_panel_p1"), panelP2 = kit.region("hud_panel_p2");
    private final TextureRegion[] heart = kit.strip("hp_heart_2f", 2);
    private final TextureRegion iconGuitar = kit.region("icon_guitar"), iconTrumpet = kit.region("icon_trumpet"), iconNone = kit.region("icon_none");
    private final TextureRegion timer = kit.region("timer_box"), bossFrame = kit.region("boss_bar_frame"), bossFill = kit.region("boss_bar_fill");
    private final TextureRegion textbox = kit.region("textbox"), taylor = kit.region("portrait_taylor");
    private final TextureRegion[] portraits = new TextureRegion[ArtActors.SKINS.length];
    private static final Color GOLD = Color.valueOf("FFCE50"), CYAN = Color.valueOf("5AC8FF"), INK = Color.valueOf("FAF6EC");

    static final int PANEL_Y = 234;

    ArtHud() {
        for (int i = 0; i < portraits.length; i++) portraits[i] = kit.region("portrait_" + ArtActors.SKINS[i]);
    }

    void players(SpriteBatch b, BitmapFont font, boolean solo, Player p1, Player p2, int hp1, int hp2, int maxHp) {
        panel(b, font, 4, p1, hp1, maxHp, StageVisuals.skinIndex(0));
        if (!solo) panel(b, font, 126, p2, hp2, maxHp, StageVisuals.skinIndex(1));
    }

    private void panel(SpriteBatch b, BitmapFont font, float x, Player p, int hp, int maxHp, int skin) {
        boolean first = p.getPlayerNumber() == 1;
        b.draw(first ? panelP1 : panelP2, x, PANEL_Y);
        b.draw(portraits[Math.floorMod(skin, portraits.length)], x + 5, PANEL_Y + 3);
        for (int i = 0; i < maxHp; i++) b.draw(heart[i < hp ? 0 : 1], x + 34 + i * 8, PANEL_Y + 5);
        TextureRegion icon = !p.armed ? iconNone : p.usesTrumpet ? iconTrumpet : iconGuitar;
        b.draw(icon, x + 93 + (20 - icon.getRegionWidth()) / 2f, PANEL_Y + 7 + (18 - icon.getRegionHeight()) / 2f);
        if (p.armed && p.hasTrumpet) {                    // second weapon owned: small dot under the slot
            kit.fill(b, x + 101, PANEL_Y + 4, 4, 2, p.usesTrumpet ? .95f : 1f, p.usesTrumpet ? .78f : .6f, .3f, 1);
        }
        float s = font.getData().scaleX;
        font.getData().setScale(.5f);
        font.setColor(first ? GOLD : CYAN);
        font.draw(b, MenuSelection.characterNameForIndex(skin), x + 46, PANEL_Y + 27, 46, Align.left, false);
        font.getData().setScale(s);
        font.setColor(Color.WHITE);
    }

    void timer(SpriteBatch b, BitmapFont font, String mode, String time) {
        b.draw(timer, 247, 240);
        float s = font.getData().scaleX;
        font.getData().setScale(.48f);
        font.setColor(GOLD);
        font.draw(b, mode, 247, 262, 56, Align.center, false);
        font.getData().setScale(.6f);
        font.setColor(INK);
        font.draw(b, time, 247, 252, 56, Align.center, false);
        font.getData().setScale(s);
        font.setColor(Color.WHITE);
    }

    void boss(SpriteBatch b, BitmapFont font, String title, float fraction) {
        b.draw(bossFrame, 118, 4);
        int w = Math.round(238 * MathUtils.clamp(fraction, 0, 1));
        if (w > 0) b.draw(bossFill.getTexture(), 121, 7, w, 8, 0, 0, w, 8, false, false);
        float s = font.getData().scaleX;
        font.getData().setScale(.5f);
        font.setColor(Color.valueOf("FFECC8"));
        font.draw(b, title, 122, 24, 86, Align.left, false);
        font.getData().setScale(s);
        font.setColor(Color.WHITE);
    }

    /** Textbox slides up while the camera zooms toward Taylor, holds for the line, then slides away. */
    void textbox(SpriteBatch b, BitmapFont font, float introTime, float zoomEnd, float lineEnd, float introEnd, String name, String line) {
        if (introTime < 0) return;
        float in = smooth((introTime - (zoomEnd - .35f)) / .35f);
        float out = smooth((introTime - lineEnd) / .3f);
        float k = in * (1 - out);
        if (k <= 0) return;
        float y = 8 - 72 * (1 - k);
        b.draw(textbox, 88, y);
        b.draw(taylor, 96, y + 8);
        if (introTime >= zoomEnd && introTime < lineEnd) {
            float s = font.getData().scaleX;
            font.getData().setScale(.55f);
            font.setColor(Color.valueOf("FFECC8"));
            font.draw(b, name, 150, y + 54, 90, Align.left, false);
            font.getData().setScale(.8f);
            font.setColor(INK);
            int chars = Math.min(line.length(), (int)((introTime - zoomEnd) * 40));
            font.draw(b, line.substring(0, chars), 150, y + 36, 230, Align.left, true);
            font.getData().setScale(s);
            font.setColor(Color.WHITE);
        }
    }

    private static float smooth(float f) { float t = MathUtils.clamp(f, 0, 1); return t * t * (3 - 2 * t); }
}
