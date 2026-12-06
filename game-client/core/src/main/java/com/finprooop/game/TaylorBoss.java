package com.finprooop.game;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.finprooop.game.boss.phases.*;
import java.util.ArrayList;

public final class TaylorBoss {
    private final BossPhase[] phases = {new SoundcheckPhase(), new RunwayPhase(), new MirrorShowPhase(), new EncorePhase()};
    private static final int SOLO_PHASE_HP = 30;
    private static final float FLOOR = 112f;
    private static final int MIRROR_SHOW = 2;
    private static final int ENCORE = 3;
    private static final float ROAR_WINDUP = .35f;
    private static final float FINALE_DASH_WARNING = 1.4f;
    private static final float DROP_WARNING = .65f;
    private static final float DROP_WIDTH = 22f;
    private static final float DROP_TOP = 270f;
    private static final float DROP_SPEED = 300f;
    private static final float FINALE_DASH_END = 3.4f;
    private static final float FINALE_END = FINALE_DASH_END + .45f + 1.5f;
    final Rectangle body = new Rectangle(0,FLOOR,26,40);
    final int maxHp;
    int hp, phase;
    private float elapsed, intro = 1;
    private float introStartX, introStartY;
    private boolean reverse;
    private boolean finaleQueued, roarPulse;
    private float roarTime, roarStartX, roarStartY;
    boolean roarPulse() { return roarPulse; }
    float cameraShake() {
        float age = roarTime-ROAR_WINDUP;
        return finaleQueued && age >= 0 && age < .25f ? 2f*(1-age/.25f)*MathUtils.sin(age*100) : 0;
    }
    private float finaleTime = -1f;
    private static final float[] PANEL_BEATS = {0,1.15f,2.8f,4f,5.45f};
    private static final int[][] PANEL_PATTERNS = {
        {0x11,0x8c,0x22,0x49,0xa4},
        {0xc2,0x09,0x34,0x82,0x51},
        {0x44,0x23,0x88,0x16,0x45}
    };
    private int mirrorRound;
    private final float[] muzzle = {FLOOR+16,FLOOR+16};
    private final float[] launchHeight = new float[4];
    private Rectangle firstTarget, secondTarget;
    private boolean playersStunned;
    private float impactTime = -1;
    private static final float ESCAPE = .75f;
    private final float[] marks = new float[2];
    private int markCount, escapePanels;
    void observePlayers(Rectangle first, Rectangle second, boolean stunned) {
        firstTarget = first;
        secondTarget = second;
        playersStunned = stunned;
    }

    private static int beat(float t) {
        int index = 0;
        while (index+1 < PANEL_BEATS.length && t >= PANEL_BEATS[index+1]) index++;
        return index;
    }

    private int mirrorMask(float t) {
        return PANEL_PATTERNS[mirrorRound][beat(t)];
    }

    private int mirrorDrops;
    private float mirrorDropDelay = MathUtils.random(.15f);
    private boolean targetFirst = MathUtils.randomBoolean();
    private float dropAge = -1f, dropX;
    private int targetPlatform = -1;

    private enum Mark { WARNING, LEFT_ARROW, RIGHT_ARROW, ATTACK, MIRROR, LIGHT, FALLING_LIGHT }
    private static final class Cue extends Rectangle { Mark kind; }
    private final ArrayList<Cue> cues = new ArrayList<>();
    private int count;

    TaylorBoss(boolean solo) {
        hp = maxHp = SOLO_PHASE_HP * (solo ? 1 : 2);
        moveTo(.5f);
        introStartX = body.x;
        introStartY = body.y;
    }

    boolean defeated() { return phase == phases.length; }
    boolean finaleAttacking() { return finaleTime >= 0 && finaleTime < FINALE_DASH_END; }

    boolean stagePlatformRaised(int index) {
        if (phase == MIRROR_SHOW) {
            return (mirrorMask(elapsed) & (1<<index)) != 0;
        }
        if (finaleQueued) return (escapePanels & (1<<index)) != 0;
        return finaleAttacking() &&
            (finaleTime < FINALE_DASH_WARNING+.2f || targetPlatform != index);
    }

    int stagePlatformWarning() {
        if (phase == MIRROR_SHOW) {
            float ahead = elapsed+.18f;
            int next = ahead < phases[phase].duration() ? mirrorMask(ahead)
                : PANEL_PATTERNS[(mirrorRound+1)%PANEL_PATTERNS.length][0];
            return next ^ mirrorMask(elapsed);
        }
        float warningTime = finaleTime-FINALE_DASH_WARNING;
        return warningTime >= 0 && warningTime < .2f && warningTime%.1f < .06f && targetPlatform >= 0 ? 1<<targetPlatform : 0;
    }

    String title() {
        String phaseName = finaleQueued || (finaleTime >= 0 && finaleTime < FINALE_END)
            ? "Finale" : phases[phase].name();
        return "Taylor Swift   " + (phase+1) + "/4   " + phaseName;
    }

    boolean strike(Rectangle hit, int damage) {
        if (defeated() || intro > 0 || !body.overlaps(hit)) return false;
        hp = Math.max(0, hp-damage);
        if (phase == ENCORE && !finaleQueued && finaleTime < 0 && hp <= maxHp/4) {
            finaleQueued = true;
            roarStartX = body.x;
            roarStartY = body.y;
            count = 0;
            dropAge = -1;
        }
        if (finaleQueued || finaleAttacking()) hp = Math.max(1, hp);
        if (hp == 0) {
            phase++;
            elapsed = 0;
            intro = 1;
            reverse = false;
            count = 0;
            dropAge = -1f;
            introStartX = body.x;
            introStartY = body.y;
            if (!defeated()) hp = maxHp;
        }
        return true;
    }

    void finishEntrance() { intro = 0; }

    // Preview art: which runway time the boss is acting out, or -1.
    float runwayTime() {
        if (defeated() || intro > 0 || finaleQueued) return -1;
        if (finaleTime >= 0 && finaleTime < FINALE_END) {
            float t = finaleTime - FINALE_DASH_WARNING;
            return t >= 0 && t < 2.45f ? t : -1;
        }
        if (phase == 1) return elapsed < 4.25f ? elapsed : -1;
        if (phase == ENCORE) {
            float t = elapsed - 3.2f;
            return t >= 0 && t < 2.45f ? t : -1;
        }
        return -1;
    }
    boolean runwayHasReturn() { return phase == 1 && !(finaleTime >= 0 && finaleTime < FINALE_END); }
    boolean reversed() { return reverse; }
    static boolean spriteBody = true;
    // Read-only views for the art layer.
    int cueCount() { return count; }
    Rectangle cueRect(int i) { return cues.get(i); }
    int cueKind(int i) { return cues.get(i).kind.ordinal(); }
    float phaseTime() { return elapsed; }
    float introLeft() { return intro; }
    boolean roaring() { return finaleQueued; }
    float roarAge() { return roarTime; }
    boolean inFinale() { return finaleTime >= 0 && finaleTime < FINALE_END; }
    float finaleAge() { return finaleTime; }

    void step(float dt) {
        roarPulse = false;
        count = 0;
        if (defeated()) return;
        if (intro > 0) {
            intro = Math.max(0, intro-dt);
            float progress = smooth(1-intro);
            float centerX = position(.5f)-body.width/2;
            body.x = introStartX+(centerX-introStartX)*progress;
            body.y = introStartY+(FLOOR-introStartY)*progress;
            return;
        }
        if (finaleQueued) {
            float previous = roarTime;
            roarTime += dt;
            roarPulse = previous < ROAR_WINDUP && roarTime >= ROAR_WINDUP;
            float t = smooth(unit(roarTime/ROAR_WINDUP));
            body.x = roarStartX+(position(.5f)-body.width/2-roarStartX)*t;
            body.y = roarStartY+(FLOOR-roarStartY)*t;
            if (roarTime < ROAR_WINDUP || roarPulse || playersStunned) return;
            if (impactTime < 0) {
                lockImpact();
                impactTime = 0;
            } else {
                impactTime += dt;
            }
            if (drawImpact(impactTime, impactTime-dt < ESCAPE)) return;
            finaleQueued = false;
            finaleTime = 0;
        }
        if (finaleTime >= 0 && finaleTime < FINALE_END) {
            finaleTime = Math.min(FINALE_END, finaleTime + dt);
            moveTo(.5f);
            spots(finaleTime);
            runway(finaleTime - FINALE_DASH_WARNING, false);
            if (finaleTime >= FINALE_END) elapsed = 0;
            return;
        }
        BossPhase current = phases[phase];
        elapsed += dt;
        if (elapsed >= current.duration()) {
            elapsed -= current.duration();
            reverse = !reverse;
            if (phase == MIRROR_SHOW) {
                mirrorRound = (mirrorRound+1)%PANEL_PATTERNS.length;
                mirrorDrops = 0;
                mirrorDropDelay = MathUtils.random(.15f);
            }
        }
        moveTo(.5f);
        if (phase == MIRROR_SHOW) aimMirrors(dt);
        current.pose(this, elapsed);
    }

    private void lockImpact() {
        for (Rectangle target : new Rectangle[]{firstTarget,secondTarget}) {
            if (target == null) continue;
            float x = target.x+target.width/2;
            if (markCount == 1 && Math.abs(marks[0]-x) < 16) marks[0]=(marks[0]+x)/2;
            else marks[markCount++]=x;
        }
        for (int k=0;k<markCount;k++) {
            float best = Float.MAX_VALUE;
            int selected = -1;
            for (int i=0;i<Map.PANELS;i++) {
                float center = Map.center(i);
                boolean clear = true;
                for (int j=0;j<markCount;j++)
                    if (Math.abs(center-marks[j]) < Map.PANEL_WIDTH/2+16) clear=false;
                float distance = Math.abs(center-marks[k]);
                if (clear && distance <= 120 && distance < best) { best=distance; selected=i; }
            }
            // Two nearby marks at a wall can cover part of every reachable panel.
            // In that case, choose a panel with enough clear space for a landing.
            if (selected < 0) {
                for (int i=0;i<Map.PANELS;i++) {
                    for (int offset=-15;offset<=15;offset+=3) {
                        float landing = Map.center(i)+offset;
                        float distance = Math.abs(landing-marks[k]);
                        boolean clear = distance <= 120;
                        for (int j=0;j<markCount;j++)
                            if (Math.abs(landing-marks[j]) < 30) clear=false;
                        if (clear && distance < best) { best=distance; selected=i; }
                    }
                }
            }
            if (selected >= 0) escapePanels |= 1<<selected;
        }
    }

    private boolean drawImpact(float age, boolean firstImpact) {
        if (age >= ESCAPE+.18f) return false;
        boolean damaging = age >= ESCAPE && firstImpact;
        for (int i=0;i<markCount;i++) {
            cueAt(marks[i],FLOOR,32,3,Mark.WARNING);
            float y = DROP_TOP-(DROP_TOP-FLOOR)*unit(age/ESCAPE);
            cueAt(marks[i],y,32,DROP_TOP-FLOOR,damaging ? Mark.ATTACK : Mark.LIGHT);
        }
        if (age >= ESCAPE)
            cueAt((Map.SAFE+Map.WIDTH)/2f,FLOOR,Map.WIDTH-Map.SAFE,10,damaging ? Mark.ATTACK : Mark.LIGHT);
        return true;
    }

    private void aimMirrors(float dt) {
        for (int side=0;side<2;side++) {
            Rectangle target = side==0 ? firstTarget : secondTarget;
            if (target==null) target = firstTarget!=null ? firstTarget : secondTarget;
            if (target==null) continue;
            float t = elapsed-(side==0 ? 0 : .8f);
            float later = elapsed-(side==0 ? 1.8f : 2f);
            if ((t>=.5f && t-dt<.7f) || (later>=.5f && later-dt<.7f)) continue;
            float goal = MathUtils.clamp(target.y+target.height/2,FLOOR+16,DROP_TOP-18);
            muzzle[side] += MathUtils.clamp(goal-muzzle[side],-300*dt,300*dt);
        }
    }

    void prepareStageDrop(float dt, Rectangle first, Rectangle second) {
        if (defeated()) return;
        if (dropAge >= 0) dropAge += dt;
        if (phase == MIRROR_SHOW && mirrorDrops < 2 &&
            elapsed >= 1f+2f*mirrorDrops+mirrorDropDelay) {
            startStageDrop(first, second);
            mirrorDrops++;
            mirrorDropDelay = MathUtils.random(.15f);
        } else if (finaleAttacking() && finaleTime >= FINALE_DASH_WARNING && targetPlatform < 0) {
            startStageDrop(first, second);
            targetPlatform = Map.nearestStage(dropX);
        }
    }

    private void startStageDrop(Rectangle first, Rectangle second) {
        Rectangle target = first != null && (targetFirst || second == null) ? first : second;
        if (target == null) return;
        if (first != null && second != null) targetFirst = !targetFirst;
        dropX = MathUtils.clamp(target.x+target.width/2, Map.SAFE+DROP_WIDTH/2, Map.WIDTH-DROP_WIDTH/2);
        dropAge = 0;
    }

    void placeStageDrop(Map map) {
        if (dropAge < 0) return;
        if (dropAge < DROP_WARNING) {
            cueAt(dropX,FLOOR+1,DROP_WIDTH,4,Mark.WARNING);
            cueAt(dropX,DROP_TOP-12,DROP_WIDTH,4,Mark.WARNING);
            return;
        }
        float y = DROP_TOP-DROP_SPEED*(dropAge-DROP_WARNING);
        if (y <= map.stageSurface(dropX-DROP_WIDTH/2, dropX+DROP_WIDTH/2)) {
            dropAge = -1f;
        } else {
            cueAt(dropX,y,DROP_WIDTH,12,Mark.FALLING_LIGHT);
        }
    }

    private float position(float fraction) {
        return Map.SAFE + (reverse ? 1-fraction : fraction)*(Map.WIDTH-Map.SAFE);
    }
    public void moveTo(float fraction) {
        body.x = position(fraction)-body.width/2;
        body.y = FLOOR;
    }

    private static float unit(float value) {
        return Math.max(0, Math.min(1, value));
    }

    private static float smooth(float progress) {
        return progress*progress*(3-2*progress);
    }

    private void hop(float from, float to, float progress) {
        moveTo(from+(to-from)*smooth(progress));
        body.y += 96*progress*(1-progress);
    }

    private void cue(float fraction, float y, float w, float h, Mark kind) {
        cueAt(position(fraction),y,w,h,kind);
    }

    private void cueAt(float x, float y, float w, float h, Mark kind) {
        if (w <= 0 || h <= 0) return;
        if (count == cues.size()) cues.add(new Cue());
        Cue c = cues.get(count++);
        c.set(x-w/2, y, w, h);
        c.kind = kind;
    }

    public void wave(float t, boolean left) {
        if (t < 0 || t >= 2.4f) return;
        if (t < .7f) {
            cue(left ? .025f : .975f,FLOOR,18,28,Mark.WARNING);
        } else {
            float progress = (t-.7f)/1.7f;
            cue(left ? progress : 1-progress,FLOOR,14,12*unit((t-.7f)/.25f),Mark.ATTACK);
        }
    }
    public void spots(float t) {
        if (t < 0 || t >= 1.4f) return;
        boolean active = t >= .8f;
        for (int i=0;i<2;i++) {
            float spot = .25f+.50f*i;
            if (active) {
                float height = 120*unit((t-.8f)/.25f);
                cue(spot,FLOOR+120-height,118,height,Mark.ATTACK);
            } else {
                cue(spot,FLOOR,118,4,Mark.WARNING);
            }
        }
    }
    private void dashWarning(boolean forward) {
        Mark arrow = forward != reverse ? Mark.RIGHT_ARROW : Mark.LEFT_ARROW;
        for (int i = 1; i <= 3; i++) {
            cue(.25f*i,FLOOR+2,16,8,arrow);
        }
    }

    private void dash(float fraction) {
        moveTo(fraction);
        cue(fraction,body.y,body.width,body.height,Mark.ATTACK);
    }

    public void runway(float t, boolean returnDash) {
        if (t < 0) return;
        if (t < .8f) {
            hop(.5f,.05f,unit(t/.6f));
            dashWarning(true);
        } else if (t < 2f) {
            dash(.05f+.90f*((t-.8f)/1.2f));
        } else if (!returnDash) {
            hop(.95f,.5f,unit((t-2f)/.45f));
        } else if (t < 2.6f) {
            moveTo(.95f);
            dashWarning(false);
        } else if (t < 3.8f) {
            dash(.95f-.90f*((t-2.6f)/1.2f));
        } else {
            hop(.05f,.5f,unit((t-3.8f)/.45f));
        }
    }

    public void microphone(float t) {
        if (t < 0 || t >= 3.4f) return;
        float distance = 1-Math.abs(1-t/1.7f);
        float size = unit(Math.min(t,3.4f-t)/.2f);
        cue(.05f+.90f*distance,134-4*size,16*size,8*size,Mark.ATTACK);
    }
    public void mirrors(float t) {
        float height = 40*unit(Math.min(t,5.4f-t)/.25f);
        cue(.04f,muzzle[0]-16,24,height,Mark.MIRROR);
        cue(.96f,muzzle[1]-16,24,height,Mark.MIRROR);
        if (t >= 6.4f) {
            hop(.14f,.5f,unit((t-6.4f)/.4f));
        } else if (t >= 5.4f) {
            hop(.5f,.14f,unit((t-5.4f)/.4f));
        }
        float fraction = (body.x+body.width/2-Map.SAFE)/(Map.WIDTH-Map.SAFE);
        cue(reverse ? 1-fraction : fraction,body.y+44,16,4,Mark.LIGHT);
    }
    public void mirrorShot(float t, boolean left, boolean low) {
        if (t < 0 || t >= 2.8f) return;
        float start = left ? .04f : .96f;
        int side = left ? 0 : 1;
        int slot = side+(low ? 2 : 0);
        if (t < .7f) {
            launchHeight[slot] = muzzle[side];
            cue(start,muzzle[side]-2,16,4,Mark.WARNING);
        }
        else {
            float p = (t-.7f)/2.1f;
            float size = unit(Math.min(t-.7f,2.8f-t)/.2f);
            float y = launchHeight[slot];
            cue(start+(left ? .92f : -.92f)*p,y-4*size,9*size,8*size,Mark.ATTACK);
        }
    }
    boolean hits(Rectangle player) {
        for (int i=0;i<count;i++) {
            Cue c = cues.get(i);
            if ((c.kind == Mark.ATTACK || c.kind == Mark.FALLING_LIGHT) && c.overlaps(player)) return true;
        }
        return false;
    }
    void draw(ShapeRenderer s) {
        if (defeated() || PreviewArt.ON) return;
        if (finaleQueued) {
            float radius = roarTime < ROAR_WINDUP ? 18-12*roarTime/ROAR_WINDUP : 6+400*(roarTime-ROAR_WINDUP);
            float x = body.x+body.width/2, y = body.y+body.height;
            s.setColor(1,.85f,.48f,1);
            for (int i=0;i<32;i++) {
                float a = i*MathUtils.PI2/32, end = (i+1)*MathUtils.PI2/32;
                s.rectLine(x+radius*MathUtils.cos(a),y+radius*MathUtils.sin(a),
                    x+radius*MathUtils.cos(end),y+radius*MathUtils.sin(end),2);
            }
        }
        if (finaleAttacking()) {
            s.setColor(1f,.35f,.48f,1f);
            s.rect(Map.SAFE,235,Map.WIDTH-Map.SAFE,4);
            for (int i=1; i<=4; i++) {
                s.circle(position(i*.2f),229,4,12);
            }
        }
        for (int i=0;i<count;i++) {
            Cue c = cues.get(i);
            switch(c.kind) {
                case FALLING_LIGHT: s.setColor(1f,.52f,.14f,1f); break;
                case ATTACK: s.setColor(.95f,.24f,.48f,1); break;
                case LEFT_ARROW:
                case RIGHT_ARROW:
                case WARNING: s.setColor(1,.82f,.18f,1); break;
                case MIRROR: s.setColor(.42f,.35f,.65f,1); break;
                default: s.setColor(1,1,1,1);
            }
            if (c.kind == Mark.LEFT_ARROW || c.kind == Mark.RIGHT_ARROW) {
                float left = c.x;
                float right = c.x+c.width;
                float tip = c.kind == Mark.RIGHT_ARROW ? right : left;
                float tail = c.kind == Mark.RIGHT_ARROW ? left : right;
                s.triangle(tail,c.y,tail,c.y+c.height,tip,c.y+c.height/2);
            } else {
                s.rect(c.x,c.y,c.width,c.height);
            }
        }
        if (spriteBody) return;
        s.setColor(.84f,.31f,.76f,1);
        s.rect(body.x,body.y,body.width,body.height);
        s.setColor(1,.83f,.46f,1);
        s.rect(body.x+4,body.y+29,18,12);
        s.setColor(.80f,.89f,.94f,1);
        s.rect(body.x-3,body.y+23,12,4);
    }
}
