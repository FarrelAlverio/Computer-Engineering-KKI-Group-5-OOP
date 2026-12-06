package com.finprooop.game.boss.phases;

import com.finprooop.game.TaylorBoss;

public final class RunwayPhase implements BossPhase {
    public String name() { return "Runway"; }
    public float duration() { return 8.2f; }
    public void pose(TaylorBoss s, float t) {
        s.runway(t, true);
        s.microphone(t - 3.8f);
    }
}
