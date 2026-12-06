package com.finprooop.game;

import com.badlogic.gdx.math.Rectangle;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;


import com.finprooop.game.systems.GameWorld;
import com.finprooop.game.weapons.*;

final class Arena extends GameWorld {
    private final Guitar guitar = new Guitar();
    private final Trumpet horn = new Trumpet();
    private Player attacker;
    private final Rectangle attackerBounds = new Rectangle();
    final List<Enemy> enemies = new ArrayList<>();
    final List<Shot> shots = new ArrayList<>();
    final Rectangle crate = new Rectangle(855,48,18,20);
    final List<Rectangle> trumpets = new ArrayList<>();
    boolean boxBroken, bossSpawned, won;

    final Rectangle lift;
    final boolean solo;
    TaylorBoss taylor;
    private int lastPhase;

    Arena(boolean solo, Rectangle lift) {
        this.lift = lift;
        this.solo = solo;
        if (!solo) enemies.add(new Enemy(1090,1165,4,true));
        enemies.add(new Enemy(955, 1080, 4, true));

    }

    void startConcert() {
        if (bossSpawned) return;
        taylor = new TaylorBoss(solo);
        lastPhase = 0;
        shots.clear();
        bossSpawned = true;
    }

    static class Enemy extends Rectangle {
        final float left, right;
        final boolean shooter;
        int hp, direction = 1;
        boolean followUp;
        float cooldown = 1;
        Enemy(float left,float right,int hp,boolean shooter) {
            super(left,48,16,22);
            this.left=left; this.right=right; this.hp=hp; this.shooter=shooter;
        }
    }

    static class Shot extends Rectangle {
        final float vx, vy;
        final boolean hostile;
        int musician;
        boolean liftJump;
        Shot(float x,float y,float vx,float vy,boolean hostile) {
            super(x,y,5,5);
            this.vx=vx; this.vy=vy; this.hostile=hostile;
        }
    }

    void collectTrumpet(Player player, Rectangle bounds) {
        if (!player.armed || player.hasTrumpet) return;
        for (Iterator<Rectangle> it = trumpets.iterator(); it.hasNext();) {
            if (bounds.overlaps(it.next())) {
                it.remove();
                player.hasTrumpet = true;
                player.usesTrumpet = true;
                return;
            }
        }
    }

    void attack(Player player, boolean useTrumpet) {
        if (!player.armed) return;
        attacker = player;
        setInstrument(useTrumpet && player.hasTrumpet ? horn : guitar);
        useInstrument();
    }

    @Override public void fireNote() {
        attacker.writeBounds(attackerBounds);
        float x = attackerBounds.x + attackerBounds.width / 2;
        float y = attackerBounds.y + attackerBounds.height / 2;
        Shot note = new Shot(x, y, attacker.isFacingRight() ? 245 : -245, 0, false);
        note.musician = attacker.getPlayerNumber();
        note.liftJump = attacker.jumpSource == lift;
        shots.add(note);
    }

    @Override public void hitMelee() {
        Rectangle hit = attacker.getAttackBounds();
        if (taylor != null) taylor.strike(hit, 2);
        if (hit.overlaps(crate)) boxBroken = true;
        for (Enemy enemy : enemies) {
            if (enemy.hp > 0 && hit.overlaps(enemy)) enemy.hp--;
        }
    }

    boolean hits(Rectangle bounds) {
        boolean projectileHit = shots.removeIf(shot -> shot.hostile && shot.overlaps(bounds));
        for (Enemy enemy : enemies) {
            if (enemy.hp > 0 && enemy.overlaps(bounds)) return true;
        }
        return projectileHit || (taylor != null && taylor.hits(bounds));
    }

    void step(float dt, Rectangle... targets) {
        for(Enemy e : enemies) {
            if(e.hp<=0) continue;
            e.x+=e.direction*30*dt;
            if(e.x>=e.right || e.x<=e.left) {
                e.x=Math.max(e.left,Math.min(e.right,e.x)); e.direction=e.x==e.left ? 1 : -1;
            }
            Rectangle target=null;
            float nearest=150;
            for(Rectangle p : targets) {
                float distance=(float)Math.hypot(p.x-e.x,p.y-e.y);
                if(distance<nearest) { nearest=distance; target=p; }
            }
            e.cooldown-=dt;
            if(e.shooter && target!=null && e.cooldown<=0) {
                float x=e.x+e.width/2, y=e.y+e.height/2;
                float dx=target.x+target.width/2-x, dy=target.y+target.height/2-y;
                float scale=95/(float)Math.max(1,Math.hypot(dx,dy));
                shots.add(new Shot(x,y,dx*scale,dy*scale,true));
                e.followUp = !e.followUp;
                e.cooldown = e.followUp ? .35f : 2f;
            }
        }
        for(Iterator<Shot> it=shots.iterator();it.hasNext();) {
            Shot s=it.next(); s.x+=s.vx*dt; s.y+=s.vy*dt;
            boolean spent=false;
            if(!s.hostile) {
                for(Enemy e : enemies) if(e.hp>0 && s.overlaps(e)) { e.hp--; spent=true; break; }
            }
            if (!spent && !s.hostile && taylor != null) spent = taylor.strike(s, 1);
            if(spent || s.x<0 || s.x>Map.WIDTH || s.y<0 || s.y>270) it.remove();
        }
        if (taylor != null && taylor.phase != lastPhase) {
            shots.clear();
            lastPhase = taylor.phase;
            won = taylor.defeated();
        }
        for(Iterator<Enemy> it=enemies.iterator();it.hasNext();) {
            Enemy e=it.next();
            if(e.hp>0) continue;
            if(e.shooter) trumpets.add(new Rectangle(e.x,e.y,14,10));
            it.remove();
        }
    }
}
