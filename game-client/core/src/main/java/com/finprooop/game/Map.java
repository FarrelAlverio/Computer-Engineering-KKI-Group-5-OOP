package com.finprooop.game;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import java.util.ArrayList;
import java.util.List;

public class Map {
    static final int WIDTH = 2250;
    static final int SAFE = 1810;
    final SpeakerCrossing crossing = new SpeakerCrossing();
    private final List<Rectangle> platforms = new ArrayList<>();

    private static final float STAGE_FLOOR = 112f;
    private static final float STAGE_PLATFORM_HEIGHT = 48f;
    static final int PANELS = 8;
    static final float PANEL_WIDTH = (WIDTH-SAFE)/(float)PANELS;
    private final Rectangle[] stages = new Rectangle[PANELS];
    static float center(int i) { return SAFE+(i+.5f)*PANEL_WIDTH; }
    static int nearestStage(float x) {
        int best = 0;
        for (int i=1;i<PANELS;i++)
            if (Math.abs(x-center(i)) < Math.abs(x-center(best))) best=i;
        return best;
    }

    private final Rectangle floor = new Rectangle(0, 0, 196, 48);
    static final int PEDAL = 285, LEVER = 620, GATE = 694, CHECKPOINT = 1120;
    private final Rectangle bridgeA = new Rectangle(426, 68, 50, 10);
    private final Rectangle bridgeB = new Rectangle(528, 87, 48, 10);
    boolean locked, extended, doorOpen;


    private boolean standing(Rectangle body,int x,int y,int width) {
        float center=body.x+body.width/2;
        return center>=x && center<=x+width && Math.abs(body.y-y)<.5f;
    }

    void bridge(Rectangle a, Rectangle b, boolean solo) {
        boolean p1 = standing(a, PEDAL, 152, 65);
        boolean p2 = standing(b, PEDAL, 152, 65);
        if ((solo && p1) || (p1 && standing(b, LEVER, 103, 65)) ||
            (p2 && standing(a, LEVER, 103, 65))) locked = true;
        boolean active = locked || p1 || p2;
        if (active == extended) return;
        extended = active;
        if (active) { platforms.add(bridgeA); platforms.add(bridgeB); }
        else { platforms.remove(bridgeA); platforms.remove(bridgeB); }
    }


    public Map() {
        for (int i=0;i<stages.length;i++) stages[i]=new Rectangle(center(i)-PANEL_WIDTH/2,STAGE_FLOOR,PANEL_WIDTH,0);
        rebuild();
    }
    void rebuild() {
        platforms.clear();
        resetStagePlatforms();
        crossing.reset();
        doorOpen = false;
        platforms.add(floor);
        extended = false;
        slab(195, 90, 55);
        slab(PEDAL, 152, 65);
        slab(345, 59, 45);
        slab(LEVER, 103, 75);
        slab(702, 75, 85);
        slab(784, 48, 412);
        slab(1215, 82, 63);
        slab(1300,112,120);
        platforms.add(crossing.lift);
        platforms.add(new Rectangle(SAFE, 0, WIDTH - SAFE, 112));
    }
    void resetStagePlatforms() {
        for (Rectangle stage : stages) {
            platforms.remove(stage);
            stage.height=0;
        }
    }

    void updateStagePlatforms(float dt, TaylorBoss boss, Player first, Player second) {
        for (int i=0;i<stages.length;i++)
            moveStagePlatform(stages[i],boss != null && boss.stagePlatformRaised(i),dt,first,second);
    }

    private void moveStagePlatform(Rectangle platform, boolean raised, float dt, Player first, Player second) {
        float previousHeight = platform.height;
        float travel = STAGE_PLATFORM_HEIGHT*dt/.45f;
        float height = raised ? Math.min(STAGE_PLATFORM_HEIGHT, previousHeight+travel)
            : Math.max(0, previousHeight-travel);
        if (previousHeight == height) return;

        if (previousHeight == 0) platforms.add(platform);
        first.rideStagePlatform(platform, height);
        second.rideStagePlatform(platform, height);
        platform.height = height;
        if (height == 0) platforms.remove(platform);
    }

    Rectangle stage(int i) { return stages[i]; }

    float stageSurface(float left, float right) {
        float top = STAGE_FLOOR;
        for (Rectangle stage : stages)
            if (right > stage.x && left < stage.x+stage.width) top=Math.max(top,stage.y+stage.height);
        return top;
    }

    private void slab(int x, int top, int width) { platforms.add(new Rectangle(x, top - 12, width, 12)); }
    public Rectangle getFloor() { return floor; }
    public List<Rectangle> getPlatforms() { return platforms; }
    public void render(ShapeRenderer s, int platformWarning) {
        for (Rectangle slab : platforms) {
            if (PreviewArt.covers(slab) || (PreviewArt.ON && slab == crossing.lift)) continue;
            s.setColor(.23f,.29f,.43f,1);
            s.rect(slab.x,slab.y,slab.width,slab.height);
            s.setColor(.78f,.88f,.96f,1);
            s.rect(slab.x,slab.y + Math.max(0,slab.height - 3),slab.width,Math.min(3,slab.height));
        }
        for (int i=0;i<stages.length && !PreviewArt.ON;i++) {
            if ((platformWarning & (1<<i)) == 0) continue;
            Rectangle panel = stages[i];
            s.setColor(1,.65f,.15f,1);
            s.rect(panel.x,panel.y+panel.height,panel.width,2);
        }
        s.setColor(1,.75f,.12f,1);
        s.rect(PEDAL,152,65,3);
        s.setColor(locked ? .2f : 1f, locked ? 1f : .4f,.3f,1);
        s.rect(LEVER,103,65,3);
        if (!locked) s.rect(GATE, 24, 7, 170);
        s.setColor(1,.75f,.12f,1);
        if (!PreviewArt.ON) crossing.draw(s);
    }
}
