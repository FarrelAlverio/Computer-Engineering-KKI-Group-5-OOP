package com.finprooop.game;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import java.util.ArrayList;

/**
 * Rooftop concert arena and The Pop Star: stage set that changes per phase, boss poses
 * driven by TaylorBoss state, and art for every hazard cue drawn at the cue's exact rectangle.
 */
final class ArtBoss {
    private final ArtKit kit = ArtKit.get();
    private static final float FLOOR = 112;
    private static final int CUE_WARNING = 0, CUE_LEFT = 1, CUE_RIGHT = 2, CUE_ATTACK = 3, CUE_MIRROR = 4, CUE_LIGHT = 5, CUE_FALLING = 6;

    // phase colours {r,g,b} x2: idle, soundcheck, runway, mirror, encore/finale
    private static final float[][][] COLORS = {
        {{1f, .89f, .63f}, {1f, .78f, .9f}},
        {{1f, .7f, .27f}, {.35f, .67f, 1f}},
        {{1f, .98f, .94f}, {1f, .43f, .7f}},
        {{.47f, .94f, 1f}, {.7f, .47f, 1f}},
        {{1f, .27f, .75f}, {1f, .8f, .31f}},
    };
    private static final String[] LED = {"idle", "soundcheck", "runway", "mirror", "encore"};

    private final TextureRegion building = kit.region("arena_building"), riser = kit.region("stage_riser"), riserWarn = kit.region("stage_riser_warn");
    private final TextureRegion tower = kit.region("truss_tower"), beamBar = kit.region("truss_beam"), lampCan = kit.region("lamp_can"), lightBeam = kit.region("light_beam");
    private final TextureRegion[] speaker = kit.strip("speaker_stack_3f", 3), crowd = kit.column("crowd_2f", 2), floorLamp = kit.strip("floor_lamp_2f", 2);
    private final TextureRegion[][] led = new TextureRegion[5][];
    private final TextureRegion[] lift = kit.column("lift_5f", 5), switchBox = kit.column("switch_box_8f", 8);
    private final TextureRegion[] poses = kit.strip("popstar_poses", 13);
    private final TextureRegion[] runway;
    private final TextureRegion[] reflection = kit.strip("reflection_sheet", 2);
    private final TextureRegion mirror = kit.region("mirror_frame"), shard = kit.region("vfx_mirror_shard"), halo = kit.region("vfx_halo");
    private final TextureRegion[] wave = kit.strip("vfx_wave_2f", 2), micBlast = kit.strip("vfx_mic_blast_2f", 2), aim = kit.strip("vfx_aim_2f", 2), poof = kit.strip("vfx_poof_3f", 3);
    private final TextureRegion spotWarn = kit.region("vfx_spot_warn"), spotBeam = kit.region("vfx_spot_beam"), floorX = kit.region("vfx_floor_x");
    private final TextureRegion rig22 = kit.region("lamp_rig_22"), rig32 = kit.region("lamp_rig_32"), shadow22 = kit.region("drop_shadow_22"), shadow32 = kit.region("drop_shadow_32");
    private final TextureRegion impactMark = kit.region("vfx_impact_mark"), impactBand = kit.region("vfx_impact_band"), chevron = kit.region("vfx_chevron"), roarRing = kit.region("vfx_roar_ring");
    private final TextureRegion trail = kit.region("dash_trail_right");

    // pose ids: runway sheet 0..7, pose sheet 8..20
    static final int STAND = 0, CROUCH = 1, AIR = 2, WINDUP = 3, DASH_A = 4, DASH_B = 5, BRAKE = 6, TURN = 7,
        TALK = 8, TAP1 = 9, TAP2 = 10, SING_L = 11, SING_R = 12, CALL = 13, ROAR_PREP = 14, ROAR = 15, BREATH = 16,
        STAGGER = 17, KNEEL = 18;

    private float clock, defeatAge = -1, lastCx = Float.NaN;
    private final ArrayList<float[]> poofs = new ArrayList<>(); // x, y, age
    private boolean speakerLeft, speakerRight;

    ArtBoss() {
        for (int i = 0; i < 5; i++) led[i] = kit.strip("led_" + LED[i] + "_2f", 2);
        runway = new TextureRegion[8];
        TextureRegion[] rs = kit.strip("popstar_runway", 8);
        System.arraycopy(rs, 0, runway, 0, 8);
    }

    void reset() { defeatAge = -1; lastCx = Float.NaN; poofs.clear(); }

    private TextureRegion pose(int id) { return id < 8 ? runway[id] : poses[id - 8]; }

    private int colorSet(TaylorBoss t) {
        if (t == null) return 0;
        if (t.defeated()) return 0;
        if (t.roaring() || t.inFinale()) return 4;
        return 1 + Math.min(3, t.phase);
    }

    void update(float dt, TaylorBoss t) {
        clock += dt;
        for (int i = poofs.size() - 1; i >= 0; i--) { poofs.get(i)[2] += dt; if (poofs.get(i)[2] > .3f) poofs.remove(i); }
        if (t == null) { lastCx = Float.NaN; defeatAge = -1; return; }
        if (t.defeated()) { defeatAge = defeatAge < 0 ? 0 : defeatAge + dt; return; }
        float cx = t.body.x + t.body.width / 2;
        boolean dashing = isDash(runwayPose(t));
        if (!Float.isNaN(lastCx) && Math.abs(cx - lastCx) > 18 && !dashing) {
            poofs.add(new float[]{lastCx, t.body.y + 14, 0});
            poofs.add(new float[]{cx, t.body.y + 14, 0});
        }
        lastCx = cx;
    }

    // ------------------------------------------------------------------ stage set (world, behind actors)

    /** reveal: 0..1 from the lift's approach; turns the concert lights on gradually. */
    void stage(SpriteBatch b, Map map, TaylorBoss t, float reveal) {
        int set = colorSet(t);
        float[][] col = COLORS[set];
        boolean lightsOn = t == null || !t.defeated() || defeatAge < .5f;
        float lightK = reveal * (t != null && t.defeated() ? Math.max(0, 1 - defeatAge / .5f) : 1);
        // truss + LED
        b.draw(tower, Map.SAFE + 2, FLOOR);
        b.draw(tower, Map.WIDTH - 12, FLOOR);
        b.draw(beamBar, Map.SAFE, 246);
        b.setColor(1, 1, 1, Math.max(.35f, lightK));
        b.draw(led[t != null && t.defeated() ? 0 : set][((int)(clock / .35f)) % 2], Map.SAFE + 170, 140);
        b.setColor(1, 1, 1, 1);
        // speakers (pulse on the side a soundcheck wave comes from)
        b.draw(speaker[speakerLeft && ((int)(clock / .1f)) % 2 == 0 ? 1 : 0], Map.SAFE + 2, FLOOR);
        b.draw(speaker[speakerRight && ((int)(clock / .1f)) % 2 == 0 ? 2 : 0], Map.WIDTH - 30, FLOOR);
        speakerLeft = speakerRight = false;
        // lamp cans + beams
        for (int i = 0; i < 8; i++) {
            float lx = Map.center(i);
            float[] c = col[i % 2];
            if (lightsOn && lightK > 0) {
                float flick = .75f + .25f * MathUtils.sin(clock * 3 + i);
                b.setColor(c[0], c[1], c[2], lightK * flick);
                b.draw(lightBeam, lx - 22, 134);
            }
            b.setColor(lightsOn ? c[0] : .4f, lightsOn ? c[1] : .4f, lightsOn ? c[2] : .4f, 1);
            b.draw(lampCan, lx - 5, 234);
            b.setColor(1, 1, 1, 1);
        }
        // the tallest building with the stage deck on its roof
        b.draw(building, Map.SAFE - 10, 0);
        // floor lamps along the deck front: chase for the runway
        boolean[] lit = floorLamps(t);
        float[] fc = col[1];
        for (int i = 0; i < 8; i++) {
            if (lit[i]) b.setColor(fc[0], fc[1], fc[2], 1);
            b.draw(floorLamp[lit[i] ? 1 : 0], Map.center(i) - 3, FLOOR - 9);
            b.setColor(1, 1, 1, 1);
        }
        // risers (Mirror Show / finale platforms), drawn at their real collision height
        int warn = t == null ? 0 : t.stagePlatformWarning();
        for (int i = 0; i < Map.PANELS; i++) {
            Rectangle st = map.stage(i);
            if (st.height > 0) {
                int h = Math.round(st.height);
                b.draw(riser.getTexture(), st.x, FLOOR, st.width, h, 0, 0, 55, h, false, false);
            }
            if ((warn & (1 << i)) != 0) b.draw(riserWarn, st.x, st.y + st.height);
        }
    }

    /** Runway floor lamps: chase toward the dash direction during the windup and the return warning, trail while dashing. */
    private boolean[] floorLamps(TaylorBoss t) {
        boolean[] lit = new boolean[8];
        if (t == null || t.defeated()) return lit;
        float rt = t.runwayTime();
        if (rt < 0) return lit;
        boolean returnDash = t.runwayHasReturn();
        boolean forwardRight = !t.reversed();
        float cx = t.body.x + t.body.width / 2;
        if (rt < .8f && rt >= .55f || (returnDash && rt >= 2.18f && rt < 2.6f)) {
            boolean right = rt < .8f ? forwardRight : !forwardRight;
            int step = ((int)(clock / .06f)) % 8;
            lit[right ? step : 7 - step] = true;
        } else if ((rt >= .8f && rt < 2f) || (returnDash && rt >= 2.6f && rt < 3.8f)) {
            boolean right = rt < 2f ? forwardRight : !forwardRight;
            for (int i = 0; i < 8; i++) lit[i] = right ? Map.center(i) < cx : Map.center(i) > cx;
        } else if (rt >= 2f && rt < 2.18f) {
            boolean on = ((int)(clock / .05f)) % 2 == 0;
            for (int i = 0; i < 8; i++) lit[i] = on;
        }
        return lit;
    }

    /** The speaker lift (top surface = the lift's collision rectangle) and the switch box. */
    void lift(SpriteBatch b, SpeakerCrossing c) {
        Rectangle l = c.lift;
        kit.fill(b, l.x + 10, l.y + l.height, 1, 270, .3f, .32f, .4f, 1);
        kit.fill(b, l.x + 90, l.y + l.height, 1, 270, .3f, .32f, .4f, 1);
        b.draw(lift[Math.min(4, c.litBeats())], l.x, l.y + l.height - 30);
        Rectangle s = c.switchBox;
        kit.fill(b, s.x + s.width / 2 - 2, 112, 4, s.y - 112, .58f, .65f, .78f, 1);
        int idx = (c.solo ? 0 : 4) + (c.firstLit ? 2 : 0) + (c.secondLit ? 1 : 0);
        b.draw(switchBox[idx], s.x, s.y);
        if (!c.firstLit || (!c.solo && !c.secondLit)) {
            float bob = 2 * MathUtils.sin(clock * 6);
            b.draw(chevron, s.x + s.width / 2 - 4, s.y + s.height + 6 + bob, 4, 3.5f, 8, 7, 1, 1, -90);
        }
    }

    /** Foreground audience silhouettes in front of the stage. */
    void crowd(SpriteBatch b) {
        TextureRegion c = crowd[((int)(clock / .4f)) % 2];
        b.draw(c.getTexture(), Map.SAFE - 10, 0, Map.WIDTH - Map.SAFE + 10, 40, c.getRegionX() + 30, c.getRegionY(), Map.WIDTH - Map.SAFE + 10, 40, false, false);
    }

    // ------------------------------------------------------------------ boss

    private static boolean isDash(int pose) { return pose == DASH_A || pose == DASH_B; }

    private int runwayPose(TaylorBoss t) {
        float rt = t.runwayTime();
        if (rt < 0) return -1;
        return runwayFrame(rt, t.runwayHasReturn());
    }

    private static int runwayFrame(float t, boolean ret) {
        if (t < .06f) return CROUCH;
        if (t < .54f) return AIR;
        if (t < .60f) return CROUCH;
        if (t < .67f) return TURN;
        if (t < .80f) return WINDUP;
        if (t < 2f) return ((int)((t - .8f) / .1f)) % 2 == 0 ? DASH_A : DASH_B;
        if (!ret) return t < 2.06f ? BRAKE : t < 2.45f ? AIR : STAND;
        if (t < 2.18f) return BRAKE;
        if (t < 2.36f) return TURN;
        if (t < 2.6f) return WINDUP;
        if (t < 3.8f) return ((int)((t - 2.6f) / .1f)) % 2 == 0 ? DASH_A : DASH_B;
        if (t < 3.86f) return CROUCH;
        return t < 4.25f ? AIR : STAND;
    }

    /** Facing for side poses during the runway: forward = towards fraction .95. */
    private static boolean runwayForward(float t, boolean ret) {
        if (t < .6f) return false;
        if (t < 2.18f) return true;
        if (!ret) return false;
        return t < 2.36f;
    }

    void boss(SpriteBatch b, TaylorBoss t, float introTime, float walkEnd, float zoomEnd, float lineEnd) {
        if (t == null) return;
        Rectangle body = t.body;
        float cx = body.x + body.width / 2;
        if (t.defeated()) {
            int id = defeatAge < .5f ? STAGGER : KNEEL;
            ArtKit.draw(b, pose(id), cx - 32, body.y - 1, false);
            return;
        }
        int id; boolean faceRight = false;
        float rt = t.runwayTime();
        float e = t.phaseTime();
        if (introTime >= 0) {
            if (introTime < walkEnd) { id = STAND; faceRight = false; }
            else if (introTime < zoomEnd) id = TURN;
            else if (introTime < lineEnd) id = ((int)(introTime / .16f)) % 3 == 0 ? TAP2 : TALK;
            else id = CALL;
        } else if (t.introLeft() > 0) {
            id = body.y > FLOOR + .5f ? AIR : STAND;
            faceRight = cx < (Map.SAFE + Map.WIDTH) / 2f;
        } else if (t.roaring()) {
            float r = t.roarAge();
            id = r < .35f ? ROAR_PREP : r < .95f ? ROAR : CALL;
        } else if (rt >= 0) {
            boolean ret = t.runwayHasReturn();
            id = runwayFrame(rt, ret);
            faceRight = runwayForward(rt, ret) != t.reversed();
        } else if (t.inFinale()) {
            float f = t.finaleAge();
            id = f < .8f ? CALL : f < 1.4f ? TALK : BREATH;
        } else {
            switch (t.phase) {
                case 0 -> id = soundcheckPose(e);
                case 1 -> id = ((int)(e / .3f)) % 2 == 0 ? TALK : SING_L;
                case 2 -> id = e < .5f ? CALL : (body.y > FLOOR + .5f ? AIR : (e > 5.4f && e < 5.8f || e > 6.4f ? CROUCH : TALK));
                default -> id = e < .7f ? (((int)(e / .17f)) % 2 == 0 ? TAP1 : TAP2) : e < 2.4f ? SING_R : e < 3.2f ? CALL : e >= 5.65f ? BREATH : TALK;
            }
            faceRight = cx < (Map.SAFE + Map.WIDTH) / 2f;
        }
        if (isDash(id)) {
            float tx = faceRight ? cx - 10 - trail.getRegionWidth() : cx + 10;
            ArtKit.draw(b, trail, tx, body.y + 6, !faceRight);
        }
        boolean flip = id < 8 ? !faceRight : false;
        ArtKit.draw(b, pose(id), cx - 32, body.y - 1, flip);
    }

    private static int soundcheckPose(float e) {
        if (e < .7f) return ((int)(e / .17f)) % 2 == 0 ? TAP1 : TAP2;       // tap the mic twice
        if (e < 2.4f) return SING_R;                                          // wave travels left -> right
        if (e < 3.1f) return ((int)((e - 2.4f) / .17f)) % 2 == 0 ? TAP1 : TAP2;
        if (e < 4.8f) return SING_L;                                          // wave travels right -> left
        if (e < 5.6f) return CALL;                                            // spotlight warning
        return TALK;
    }

    // ------------------------------------------------------------------ hazards (drawn at each cue's rectangle)

    void cuesBack(SpriteBatch b, TaylorBoss t, Map map) {
        if (t == null || t.defeated()) return;
        for (int i = 0; i < t.cueCount(); i++) {
            Rectangle r = t.cueRect(i);
            int k = t.cueKind(i);
            if (k == CUE_ATTACK && near(r.width, 118)) tile(b, spotBeam, r);
            else if (k == CUE_MIRROR) mirror(b, t, r);
            else if (k == CUE_LIGHT && near(r.width, 32)) {
                b.setColor(1, .9f, .6f, .25f); b.draw(kit.white, r.x + 6, r.y, r.width - 12, Math.min(r.height, 270 - r.y)); b.setColor(1, 1, 1, 1);
                b.draw(rig32, r.x, r.y);
            }
        }
    }

    void cuesFront(SpriteBatch b, TaylorBoss t, Map map) {
        if (t == null) return;
        if (!t.defeated()) for (int i = 0; i < t.cueCount(); i++) {
            Rectangle r = t.cueRect(i);
            int k = t.cueKind(i);
            float cx = r.x + r.width / 2;
            switch (k) {
                case CUE_WARNING -> {
                    if (near(r.width, 18) && near(r.height, 28)) {                // soundcheck wave about to leave a speaker
                        if (cx < (Map.SAFE + Map.WIDTH) / 2f) speakerLeft = true; else speakerRight = true;
                        float p = (clock * 4) % 1;
                        b.setColor(1, .55f, .8f, 1 - p);
                        ring(b, cx, r.y + 14, 6 + 10 * p);
                        b.setColor(1, 1, 1, 1);
                    } else if (near(r.width, 118)) tile(b, spotWarn, r);
                    else if (near(r.width, 16) && near(r.height, 4)) b.draw(aim[((int)(clock / .08f)) % 2], r.x, r.y);
                    else if (near(r.width, 22)) {
                        if (r.y < 200) b.draw(floorX, r.x, r.y);
                        else b.draw(rig22, r.x + MathUtils.sin(clock * 60), r.y - 4);  // rig shaking up top
                    } else if (near(r.width, 32)) b.draw(impactMark, r.x, r.y);
                    else tile(b, spotWarn, r);
                }
                case CUE_LEFT, CUE_RIGHT -> {
                    boolean right = k == CUE_RIGHT;
                    float slide = (clock * 16) % 4;
                    ArtKit.draw(b, chevron, r.x + (right ? slide : 8 - slide), r.y, !right);
                    ArtKit.draw(b, chevron, r.x + (right ? slide + 6 : 2 - slide), r.y, !right);
                }
                case CUE_ATTACK -> {
                    if (near(r.width, 26) && near(r.height, 40)) break;           // dash: the boss sprite is the hazard
                    if (near(r.width, 118)) break;                                 // spotlight, drawn behind
                    if (r.width >= 400) tile(b, impactBand, r);
                    else if (near(r.width, 32)) { b.draw(rig32, r.x, r.y); tileTop(b, r); }
                    else if (r.width <= 14.5f && r.y <= FLOOR + 1 && r.height <= 12.5f) {
                        b.draw(wave[((int)(clock / .08f)) % 2], r.x, r.y, r.width, Math.max(1, r.height));
                    } else if (t.phase == 1 && r.y > 120) b.draw(micBlast[((int)(clock / .08f)) % 2], r.x, r.y, r.width, r.height);
                    else b.draw(shard, r.x + r.width / 2 - 2.5f, r.y + r.height / 2 - 3, 5, 6);
                }
                case CUE_LIGHT -> {
                    if (near(r.width, 16) && near(r.height, 4)) b.draw(halo, r.x, r.y);
                    else if (r.width >= 400) { b.setColor(1, 1, 1, .45f); tile(b, impactBand, r); b.setColor(1, 1, 1, 1); }
                }
                case CUE_FALLING -> {
                    float ground = map.stageSurface(r.x, r.x + r.width);
                    float k2 = MathUtils.clamp(1 - (r.y - ground) / 150f, .3f, 1);
                    b.setColor(1, 1, 1, k2); b.draw(shadow22, r.x, ground - 1); b.setColor(1, 1, 1, 1);
                    b.draw(rig22, r.x, r.y);
                }
                default -> {}
            }
        }
        if (t.roaring()) {
            float rt = t.roarAge();
            float radius = rt < .35f ? 18 - 12 * rt / .35f : 6 + 400 * (rt - .35f);
            float ox = t.body.x + t.body.width / 2, oy = t.body.y + t.body.height;
            if (radius <= 30) b.draw(roarRing, ox - radius, oy - radius, radius * 2, radius * 2);
            else if (radius < 520) {
                int n = 64;
                for (int i = 0; i < n; i++) {
                    float a = i * MathUtils.PI2 / n;
                    float seg = MathUtils.PI2 * radius / n;
                    b.setColor(i % 2 == 0 ? 1f : 1f, i % 2 == 0 ? .84f : .5f, i % 2 == 0 ? .47f : .78f, 1);
                    b.draw(kit.white, ox + radius * MathUtils.cos(a), oy + radius * MathUtils.sin(a), 0, 1, seg, 3, 1, 1, a * MathUtils.radiansToDegrees + 90);
                }
                b.setColor(1, 1, 1, 1);
            }
        }
        if (t.finaleAttacking()) {
            kit.fill(b, Map.SAFE, 222, Map.WIDTH - Map.SAFE, 3, 1f, .35f, .48f, 1);         // finale combo running (kept below the HUD)
            for (int i = 1; i <= 4; i++) kit.fill(b, Map.SAFE + i * .2f * (Map.WIDTH - Map.SAFE) - 3, 214, 6, 6, 1f, .8f, .3f, 1);
        }
        for (float[] p : poofs) b.draw(poof[Math.min(2, (int)(p[2] / .1f))], p[0] - 9, p[1] - 9);
    }

    private void mirror(SpriteBatch b, TaylorBoss t, Rectangle r) {
        int h = Math.round(Math.min(40, r.height));
        if (h <= 0) return;
        float cx = r.x + r.width / 2;
        boolean left = cx < (Map.SAFE + Map.WIDTH) / 2f;
        kit.fill(b, cx - 1, FLOOR, 2, Math.max(0, r.y - FLOOR), .78f, .6f, .25f, 1);          // stand down to the deck
        b.draw(mirror.getTexture(), r.x, r.y, 24, h, 0, 40 - h, 24, h, false, false);
        if (h < 30) return;
        boolean aiming = false, shooting = false;
        for (int i = 0; i < t.cueCount(); i++) {
            Rectangle c = t.cueRect(i);
            int k = t.cueKind(i);
            float ccx = c.x + c.width / 2;
            if (k == CUE_WARNING && near(c.width, 16) && near(c.height, 4) && Math.abs(ccx - cx) < 6) aiming = true;
            if (k == CUE_ATTACK && c.width <= 9.5f && c.height <= 8.5f && Math.abs(ccx - cx) < 40) shooting = true;
        }
        TextureRegion f = reflection[shooting ? 1 : 0];
        b.setColor(1, 1, 1, aiming || shooting ? 1 : .7f);
        ArtKit.draw(b, f, cx - f.getRegionWidth() / 2f, r.y + 2, !left);
        b.setColor(1, 1, 1, 1);
    }

    private void tile(SpriteBatch b, TextureRegion tex, Rectangle r) {
        if (r.width <= 0 || r.height <= 0) return;
        int th = tex.getRegionHeight(), tw = tex.getRegionWidth();
        if (Math.abs(r.width - tw) < 2) {
            for (float y = r.y; y < r.y + r.height; y += th) {
                float h = Math.min(th, r.y + r.height - y);
                b.draw(tex.getTexture(), r.x, y, r.width, h, tex.getRegionX(), tex.getRegionY(), tw, Math.max(1, Math.round(h)), false, false);
            }
        } else {
            for (float x = r.x; x < r.x + r.width; x += tw) {
                float w = Math.min(tw, r.x + r.width - x);
                b.draw(tex.getTexture(), x, r.y, w, r.height, tex.getRegionX(), tex.getRegionY(), Math.max(1, Math.round(w)), th, false, false);
            }
        }
    }

    private void tileTop(SpriteBatch b, Rectangle r) {
        b.setColor(1, .55f, .7f, .35f);
        b.draw(kit.white, r.x + 4, r.y + 12, r.width - 8, Math.max(0, r.height - 12));
        b.setColor(1, 1, 1, 1);
    }

    private void ring(SpriteBatch b, float cx, float cy, float rad) {
        b.draw(roarRing, cx - rad, cy - rad, rad * 2, rad * 2);
    }

    private static boolean near(float v, float target) { return Math.abs(v - target) < 1.5f; }
}
