package com.finprooop.game;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;

/** Players, Swiftie enemies, projectiles and pickups. Visual only. */
final class ArtActors {
    /** Menu skin index -> sheet (MenuSelection order). */
    static final String[] SKINS = {"striped_jacket",
        "red_suit", "stunt_suit", "shutter_shades", "yeezus_mask"};
    /** Seconds since the win, or -1 while the boss is alive. Set by Main every frame. */
    static float victory = -1;

    // ------------------------------------------------------------------ player

    /**
     * 8x6 sheet of 48x48 cells, feet at (25, 46):
     * row0 idle, row1 run, row2 takeoff/rise/apex/fall/land/recover/neutral/dash,
     * row3 neutral/hurt/knock/air/lie x4, row4 guitar ready/strum/recover + trumpet raise/blow/blow2/lower,
     * row5 win tug/arm/arm-up/arm-up-bob + stun x2.
     */
    static final class PlayerSprite {
        private final TextureRegion[][] cells = new TextureRegion[6][8];
        private float time, landTimer, lastX = Float.NaN;
        private boolean wasGrounded = true;

        PlayerSprite(int skinIndex) {
            String name = "skin_" + SKINS[Math.floorMod(skinIndex, SKINS.length)];
            com.badlogic.gdx.graphics.Texture t = ArtKit.get().tex(name);
            for (int r = 0; r < 6; r++)
                for (int c = 0; c < 8; c++) cells[r][c] = new TextureRegion(t, c * 48, r * 48, 48, 48);
        }

        void draw(SpriteBatch batch, Player p, Rectangle bounds, float delta) {
            time += delta;
            boolean grounded = p.onPlatform();
            boolean moving = !Float.isNaN(lastX) && Math.abs(bounds.x - lastX) > .05f;
            lastX = bounds.x;
            if (grounded && !wasGrounded) landTimer = .16f;
            wasGrounded = grounded;
            landTimer = Math.max(0, landTimer - delta);

            TextureRegion frame;
            float vy = p.verticalSpeed();
            float attack = p.attackProgress();
            if (victory >= 0) {
                float v = victory;
                frame = v < .25f ? cells[5][0] : v < .4f ? cells[5][1] : cells[5][2 + ((int)(v / .3f)) % 2];
            } else if (p.stunned()) frame = cells[5][4 + ((int)(time / .1f)) % 2];
            else if (attack >= 0 && p.armed) {
                if (p.usesTrumpet) frame = cells[4][attack < .08f ? 3 : attack < .45f ? 4 : attack < .7f ? 5 : 6];
                else frame = cells[4][attack < .12f ? 0 : attack < .55f ? 1 : 2];
            } else if (p.isDashing()) frame = cells[2][7];
            else if (!grounded) frame = cells[2][vy > 360 ? 0 : vy > 140 ? 1 : vy > -140 ? 2 : 3];
            else if (landTimer > .08f) frame = cells[2][4];
            else if (landTimer > 0) frame = cells[2][5];
            else if (moving) frame = cells[1][((int)(time / .08f)) % 8];
            else frame = cells[0][((int)(time / .16f)) % 8];

            float x = bounds.x + bounds.width / 2 - 25, y = bounds.y - 1;
            if (p.isFacingRight()) batch.draw(frame, x, y, 48, 48);
            else batch.draw(frame, x + 50, y, -48, 48);
        }
    }

    // ------------------------------------------------------------------ effects around players

    private final ArtKit kit = ArtKit.get();
    private final TextureRegion[] swipe = kit.strip("vfx_swipe_2f", 2);
    private final TextureRegion[] spark = kit.strip("vfx_hit_2f", 2);
    private final TextureRegion star = kit.region("vfx_star");
    private final TextureRegion noteP1 = kit.region("note_p1"), noteP2 = kit.region("note_p2"), heart = kit.region("note_hostile");
    private final TextureRegion pickupGuitar = kit.region("pickup_guitar"), pickupTrumpet = kit.region("pickup_trumpet");
    private final TextureRegion crate = kit.region("crate");
    private float clock;

    void playerFx(SpriteBatch b, Player p, Rectangle bounds) {
        float a = p.attackProgress();
        boolean right = p.isFacingRight();
        if (a >= 0 && p.armed && !p.usesTrumpet && a < .55f) {
            Rectangle r = p.getAttackBounds();
            ArtKit.draw(b, swipe[a < .25f ? 0 : 1], right ? r.x : r.x + r.width - 34, r.y, !right);
        }
        if (a >= 0 && p.armed && p.usesTrumpet && a < .35f) {
            float bx = bounds.x + bounds.width / 2 + (right ? 18 : -27);
            ArtKit.draw(b, spark[a < .15f ? 0 : 1], bx, bounds.y + 19, !right);
        }
        if (p.stunned()) {
            for (int i = 0; i < 3; i++) {
                float ang = clock * 6 + i * MathUtils.PI2 / 3;
                b.draw(star, bounds.x + bounds.width / 2 - 2 + 9 * MathUtils.cos(ang), bounds.y + 38 + 3 * MathUtils.sin(ang));
            }
        }
    }

    void guitarPickup(SpriteBatch b, Rectangle r, boolean first) {
        float bob = 2 * MathUtils.sin(clock * 3 + (first ? 0 : 1.5f));
        if (first) b.setColor(1f, .8f, .3f, .55f); else b.setColor(.35f, .75f, 1f, .55f);
        b.draw(kit.white, r.x - 1, r.y, r.width + 2, 2);
        b.setColor(1, 1, 1, 1);
        b.draw(pickupGuitar, r.x + (r.width - 11) / 2f, r.y + 2 + bob);
    }

    void trumpets(SpriteBatch b, Arena arena) {
        for (Rectangle t : arena.trumpets) {
            float bob = 1.5f * MathUtils.sin(clock * 4 + t.x);
            b.draw(pickupTrumpet, t.x, t.y + 1 + bob);
            if (((int)(clock * 4)) % 2 == 0) b.draw(star, t.x + 10, t.y + 8 + bob);
        }
    }

    void crate(SpriteBatch b, Arena arena) {
        if (!arena.boxBroken) b.draw(crate, arena.crate.x, arena.crate.y);
    }

    void shots(SpriteBatch b, Arena arena) {
        for (Arena.Shot s : arena.shots) {
            TextureRegion r = s.hostile ? heart : (s.musician == 2 ? noteP2 : noteP1);
            b.draw(r, s.x, s.y);
        }
    }

    // ------------------------------------------------------------------ Swiftie enemies

    private static final String[] VARIANTS = {"lover", "fearless", "reputation"};
    private final TextureRegion[][] swiftie = new TextureRegion[3][];
    private static final int IDLE = 0, WALK = 2, HIT = 6, DEFEAT = 8, AIM = 12, FIRE = 13;

    private static final class State {
        int variant, lastHp;
        float lastX, lastCooldown, hitTimer, fireTimer;
        boolean facingRight = true, moving;
    }
    private final IdentityHashMap<Arena.Enemy, State> states = new IdentityHashMap<>();
    private final ArrayList<float[]> defeats = new ArrayList<>(); // x, y, variant, age, facing
    private int attempt, seen;
    private Arena trackedArena;

    ArtActors() {
        for (int i = 0; i < 3; i++) swiftie[i] = kit.strip("swiftie_" + VARIANTS[i], 15);
    }

    void newAttempt() { attempt++; states.clear(); defeats.clear(); seen = 0; }

    void update(float dt, Arena arena) {
        clock += dt;
        if (arena != trackedArena) { trackedArena = arena; states.clear(); seen = 0; }
        for (Iterator<java.util.Map.Entry<Arena.Enemy, State>> it = states.entrySet().iterator(); it.hasNext();) {
            java.util.Map.Entry<Arena.Enemy, State> e = it.next();
            if (!arena.enemies.contains(e.getKey())) {
                Arena.Enemy en = e.getKey();
                defeats.add(new float[]{en.x + en.width / 2, en.y, e.getValue().variant, 0, e.getValue().facingRight ? 1 : 0});
                it.remove();
            }
        }
        for (Arena.Enemy en : arena.enemies) {
            State s = states.get(en);
            if (s == null) {
                s = new State();
                s.variant = (seen++ + attempt) % 3;
                s.lastHp = en.hp; s.lastX = en.x; s.lastCooldown = en.cooldown;
                states.put(en, s);
            }
            if (en.hp < s.lastHp) s.hitTimer = .18f;
            if (en.cooldown > s.lastCooldown + .05f) s.fireTimer = .16f;
            s.moving = Math.abs(en.x - s.lastX) > .01f;
            if (s.moving) s.facingRight = en.x > s.lastX;
            s.hitTimer = Math.max(0, s.hitTimer - dt);
            s.fireTimer = Math.max(0, s.fireTimer - dt);
            s.lastHp = en.hp; s.lastX = en.x; s.lastCooldown = en.cooldown;
        }
        for (Iterator<float[]> it = defeats.iterator(); it.hasNext();) {
            float[] d = it.next();
            d[3] += dt;
            if (d[3] > .7f) it.remove();
        }
    }

    void enemies(SpriteBatch b, Arena arena) {
        for (Arena.Enemy en : arena.enemies) {
            State s = states.get(en);
            if (s == null) continue;
            TextureRegion[] f = swiftie[s.variant];
            int i;
            if (s.hitTimer > 0) i = HIT + (s.hitTimer > .12f ? 0 : 1);
            else if (en.shooter && s.fireTimer > 0) i = FIRE + (s.fireTimer > .08f ? 0 : 1);
            else if (en.shooter && en.cooldown < .3f) i = AIM;
            else if (!s.moving) i = IDLE + ((int)(clock / .4f)) % 2;
            else i = WALK + ((int)(clock / .14f)) % 4;
            ArtKit.draw(b, f[i], en.x + en.width / 2 - 16, en.y - 1, !s.facingRight);
        }
        for (float[] d : defeats) {
            TextureRegion[] f = swiftie[(int) d[2]];
            int i = DEFEAT + Math.min(3, (int)(d[3] / .16f));
            ArtKit.draw(b, f[i], d[0] - 16, d[1] - 1, d[4] < .5f);
            if (d[3] < .3f) ArtKit.draw(b, spark[d[3] < .12f ? 0 : 1], d[0] - 4, d[1] + 18, false);
        }
    }
}
