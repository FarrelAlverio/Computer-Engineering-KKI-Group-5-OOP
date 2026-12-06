package com.finprooop.game.boss.phases;

import com.finprooop.game.TaylorBoss;

public final class EncorePhase implements BossPhase {
    public String name() { return "Encore"; }
    public float duration() { return 8f; }
    public void pose(TaylorBoss s, float t) {
        s.wave(t, true);
        s.spots(t - 2.4f);
        s.runway(t - 3.2f, false);
    }
}
