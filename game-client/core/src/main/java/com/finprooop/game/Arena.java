package com.finprooop.game;

import com.badlogic.gdx.math.Rectangle;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;


import com.finprooop.game.systems.GameWorld;
import com.finprooop.game.weapons.*;
import static com.finprooop.game.Collectible.Kind.*;

final class Arena extends GameWorld {
    private final Guitar guitar = new Guitar();
    private final Trumpet horn = new Trumpet();
    private Player attacker;
    private final Rectangle attackerBounds = new Rectangle();
    private final boolean finalStage;
    final List<Enemy> enemies = new ArrayList<>();
    final List<Shot> shots = new ArrayList<>();
    final Rectangle crate = new Rectangle(80,48,18,20);
    final List<Rectangle> trumpets = new ArrayList<>();
    boolean boxBroken, bossSpawned, won;

    Arena(boolean finalStage, int playerCount) {
        this.finalStage = finalStage;
        enemies.add(new Enemy(130,190,2,false,false));
        enemies.add(new Enemy(290,390,3,true,false));
        if (playerCount == 2) enemies.add(new Enemy(205,265,3,true,false));
    }

    static class Enemy extends Rectangle {
        final float left, right;
        final boolean shooter, boss;
        int hp, direction = 1;
        float cooldown = 1;
        Enemy(float left,float right,int hp,boolean shooter,boolean boss) {
            super(left,48,boss ? 32 : 16,boss ? 42 : 22);
            this.left=left; this.right=right; this.hp=hp; this.shooter=shooter; this.boss=boss;
        }
    }

    static class Shot extends Rectangle {
        final float vx, vy;
        final boolean hostile;
        Shot(float x,float y,float vx,float vy,boolean hostile) {
            super(x,y,5,5);
            this.vx=vx; this.vy=vy; this.hostile=hostile;
        }
    }

    boolean collectTrumpet(Rectangle bounds) {
        for (Iterator<Rectangle> it = trumpets.iterator(); it.hasNext();) {
            if (bounds.overlaps(it.next())) {
                it.remove();
                return true;
            }
        }
        return false;
    }

    void attack(Player player, boolean ranged) {
        attacker = player;
        setInstrument(ranged ? horn : guitar);
        useInstrument();
    }

    @Override public void fireNote() {
        attacker.writeBounds(attackerBounds);
        shots.add(new Shot(attackerBounds.x + attackerBounds.width / 2,
            attackerBounds.y + attackerBounds.height / 2,
            attacker.isFacingRight() ? 245 : -245, 0, false));
    }

    @Override public void hitMelee() {
        Rectangle hit = attacker.getAttackBounds();
        if (hit.overlaps(crate)) boxBroken = true;
        for (Enemy e : enemies) if (hit.overlaps(e) && e.hp > 0) e.hp--;
    }

    boolean hits(Rectangle player) {
        boolean hit = shots.removeIf(s -> s.hostile && s.overlaps(player));
        for (Enemy e : enemies) if (e.hp > 0 && e.overlaps(player)) return true;
        return hit;
    }

    void step(float dt, Rectangle... targets) {
        for(Enemy e : enemies) {
            if(e.hp<=0) continue;
            e.x+=e.direction*(e.boss ? 50 : 30)*dt;
            if(e.x>=e.right || e.x<=e.left) {
                e.x=Math.max(e.left,Math.min(e.right,e.x)); e.direction=e.x==e.left ? 1 : -1;
            }
            Rectangle target=null;
            float nearest=e.boss ? 245 : 150;
            for(Rectangle p : targets) {
                float distance=(float)Math.hypot(p.x-e.x,p.y-e.y);
                if(distance<nearest) { nearest=distance; target=p; }
            }
            e.cooldown-=dt;
            if((e.shooter || e.boss) && target!=null && e.cooldown<=0) {
                float x=e.x+e.width/2, y=e.y+e.height/2;
                float dx=target.x+target.width/2-x, dy=target.y+target.height/2-y;
                float scale=95/(float)Math.max(1,Math.hypot(dx,dy));
                shots.add(new Shot(x,y,dx*scale,dy*scale,true));
                e.cooldown=e.boss ? 1 : 1.7f;
            }
        }
        for(Iterator<Shot> it=shots.iterator();it.hasNext();) {
            Shot s=it.next(); s.x+=s.vx*dt; s.y+=s.vy*dt;
            boolean spent=false;
            if(!s.hostile) {
                for(Enemy e : enemies) if(e.hp>0 && s.overlaps(e)) { e.hp--; spent=true; break; }
            }
            if(spent || s.x<0 || s.x>480 || s.y<0 || s.y>270) it.remove();
        }
        for(Iterator<Enemy> it=enemies.iterator();it.hasNext();) {
            Enemy e=it.next();
            if(e.hp>0) continue;
            if(e.shooter) trumpets.add(new Rectangle(e.x,e.y,12,10));
            if(e.boss) won=true;
            it.remove();
        }
        if(finalStage && enemies.isEmpty() && !bossSpawned) {
            enemies.add(new Enemy(305,445,12,false,true)); bossSpawned=true;
        }
    }
}
