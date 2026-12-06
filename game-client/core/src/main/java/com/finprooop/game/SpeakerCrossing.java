package com.finprooop.game;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

final class SpeakerCrossing {
    static final float BEAT = .6f;
    static final int START = 1432;
    final Rectangle lift = new Rectangle(START, 102, 100, 10);
    final Rectangle switchBox = new Rectangle(1550, 160, 36, 27);
    boolean solo, running, pulse, done;
    boolean firstLit, secondLit;
    float dx1, dx2, curtain;
    private float count, travelTime;

    void reset() {
        lift.x = START;
        firstLit = secondLit = running = pulse = done = false;
        dx1 = dx2 = count = travelTime = curtain = 0;
    }

    int litBeats() { int n = 0; for (int i = 0; i < 4; i++) if (count > i * BEAT) n++; return n; }

    boolean hit(Arena.Shot shot) {
        if (shot.hostile || !shot.liftJump || shot.vx <= 0 || !shot.overlaps(switchBox)) return false;
        if (shot.musician == 1) firstLit = true;
        if (!solo && shot.musician == 2) secondLit = true;
        return true;
    }

    private boolean aboard(Rectangle body) {
        return Math.abs(body.y - lift.y - lift.height) < .5f &&
            body.x < lift.x + lift.width && body.x + body.width > lift.x;
    }

    void advance(float dt, Rectangle p1, Rectangle p2) {
        dx1 = dx2 = 0;
        pulse = false;
        if (done) return;
        boolean a = aboard(p1), b = !solo && aboard(p2);
        if (!running) {
            if (!firstLit || !a || (!solo && (!secondLit || !b))) {
                count = 0;
                return;
            }
            int beat = (int)(count / BEAT);
            pulse = count == 0;
            count += dt;
            pulse |= (int)(count / BEAT) != beat;
            if (count < 4 * BEAT) return;
            running = true;
        }
        travelTime += dt;
        float t = Math.min(1, travelTime / 4f);
        float destination = Map.SAFE - lift.width;
        float next = MathUtils.lerp(START, destination, t * t * (3 - 2 * t));
        if (a) dx1 = next - lift.x;
        if (b) dx2 = next - lift.x;
        lift.x = next;
        done = t >= 1;
    }

    private void drawLamp(ShapeRenderer s, float x, float y, boolean lit) {
        s.setColor(1,1,1,1);
        s.circle(x,y,8,16);
        s.setColor(lit ? .1f : 1f, lit ? .9f : .13f, .15f,1);
        s.circle(x,y,6,16);
    }

    void draw(ShapeRenderer s) {
        float x = switchBox.x, y = switchBox.y, w = switchBox.width, h = switchBox.height;
        float center = x + w / 2;
        s.setColor(.58f,.65f,.78f,1);
        s.rect(center-2,112,4,y-112);
        s.setColor(1f,.86f,.28f,1);
        s.rect(x,y,w,h);
        s.setColor(.10f,.10f,.17f,1);
        s.rect(x+2,y+2,w-4,h-4);
        drawLamp(s, solo ? center : x+10, y+h/2, firstLit);
        if (!solo) drawLamp(s,x+w-10,y+h/2,secondLit);
        if (!firstLit || (!solo && !secondLit)) {
            s.setColor(1f,.91f,.32f,1);
            s.rect(center-3,y+h+13,6,8);
            s.triangle(center-8,y+h+14,center+8,y+h+14,center,y+h+4);
        }
        for (int i=0;i<4;i++) {
            boolean lit = count > i * BEAT;
            s.setColor(lit ? 1f : .27f,lit ? .8f : .29f,.28f,1);
            s.rect(lift.x+8+23*i,lift.y+3,13,4);
            s.circle(Map.SAFE+35+95*i,228,lit ? 5 : 3,12);
        }
        s.setColor(.38f,.12f,.25f,1);
        s.rect(Map.SAFE+170,112+98*curtain,112,98*(1-curtain));
        s.setColor(.67f,.4f,.62f,1);
        s.rect(Map.SAFE+14,235,395,4);
    }
}