package com.finprooop.game.boss.phases;

import com.finprooop.game.TaylorBoss;

public final class MirrorShowPhase implements BossPhase {
    public String name() { return "Mirror Show"; }
    public float duration() { return 6.8f; }
    public void pose(TaylorBoss s, float t) {
        s.mirrors(t);
        s.mirrorShot(t, true, false);
        s.mirrorShot(t - .8f, false, false);
        s.mirrorShot(t - 1.8f, true, true);
        s.mirrorShot(t - 2f, false, true);
    }
}
