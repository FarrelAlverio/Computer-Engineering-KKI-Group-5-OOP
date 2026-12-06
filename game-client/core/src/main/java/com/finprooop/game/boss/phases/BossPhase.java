package com.finprooop.game.boss.phases;

import com.finprooop.game.TaylorBoss;

public interface BossPhase {
    String name();
    float duration();
    void pose(TaylorBoss stage, float time);
}
