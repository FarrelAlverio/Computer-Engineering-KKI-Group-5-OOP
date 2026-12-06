package com.finprooop.game.boss.phases;

import com.finprooop.game.TaylorBoss;

public final class SoundcheckPhase implements BossPhase {
    public String name() { return "Soundcheck"; }
    public float duration() { return 7f; }
    public void pose(TaylorBoss s, float t) {
        s.wave(t, true);
        s.wave(t - 2.4f, false);
        s.spots(t - 4.8f);
    }
}
