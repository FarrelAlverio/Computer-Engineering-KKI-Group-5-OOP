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
    int eggs;
    final Collectible[] collectibles = {
        new Collectible(COIN,106,54,14,14), new Collectible(COIN,155,54,14,14),
        new Collectible(COIN,225,101,14,14), new Collectible(COIN,304,54,14,14),
        new Collectible(COIN,416,54,14,14), new Collectible(EASTER_EGG,181,113,15,18),
        new Collectible(EASTER_EGG,378,114,15,18)
    };
    final Map map = new Map();
    final Player[] players = {new Player(), new Player(20)};
    final List<Enemy> enemies = new ArrayList<>();
    final List<Shot> shots = new ArrayList<>();
    final Rectangle crate = new Rectangle(80,48,18,20);
    final Rectangle keyboard = new Rectangle(184,53,12,8);
    final Rectangle hazard = new Rectangle(254,48,28,14);
    Rectangle trumpet;
    boolean boxBroken, hasKeyboard, unlocked, bossSpawned, won;
    int score;

    Arena() {
        enemies.add(new Enemy(130,190,2,false,false));
        enemies.add(new Enemy(290,390,3,true,false));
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

    boolean lost() { return players[0].hp == 0 && players[1].hp == 0; }

    void control(Player p,float dt,int direction,boolean jump,boolean dash,boolean attack) {
        if (p.hp == 0) return;
        p.move(dt, map.getPlatforms(), direction, jump, dash);
        if(attack && p.attackCooldown<=0) {
            p.attackCooldown=.28f;
            attacker = p;
            setInstrument(p.ranged && unlocked ? horn : guitar);
            useInstrument();
        }
        if(p.overlaps(hazard)) p.hurt();
        if(p.overlaps(keyboard)) hasKeyboard=true;
        if(trumpet!=null && p.overlaps(trumpet)) { unlocked=true; trumpet=null; }
        for (Collectible item : collectibles) {
            Collectible.Kind pickup = item.tryCollect(p);
            if (pickup == COIN) score++;
            if (pickup == EASTER_EGG) eggs++;
        }
    }
    @Override public void fireNote() {
        shots.add(new Shot(attacker.x + attacker.width/2, attacker.y+12, attacker.facing*245, 0, false));
    }
    @Override public void hitMelee() {
        attacker.swing = .12f;
        Rectangle hit = attacker.reach();
        if (hit.overlaps(crate)) boxBroken = true;
        for (Enemy e : enemies) if (hit.overlaps(e)) e.hp--;
    }

    void step(float dt) {
        for(Enemy e : enemies) {
            if(e.hp<=0) continue;
            e.x+=e.direction*(e.boss ? 50 : 30)*dt;
            if(e.x>=e.right || e.x<=e.left) {
                e.x=Math.max(e.left,Math.min(e.right,e.x)); e.direction=e.x==e.left ? 1 : -1;
            }
            Player target=null;
            float nearest=e.boss ? 245 : 150;
            for(Player p : players) {
                if(p.hp==0) continue;
                if(e.overlaps(p)) p.hurt();
                float distance=(float)Math.hypot(p.x-e.x,p.y-e.y);
                if(p.hp>0 && distance<nearest) { nearest=distance; target=p; }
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
            if(s.hostile) {
                for(Player p : players) if(p.hp>0 && s.overlaps(p)) { p.hurt(); spent=true; break; }
            } else {
                for(Enemy e : enemies) if(e.hp>0 && s.overlaps(e)) { e.hp--; spent=true; break; }
            }
            if(spent || s.x<0 || s.x>480 || s.y<0 || s.y>270) it.remove();
        }
        for(Iterator<Enemy> it=enemies.iterator();it.hasNext();) {
            Enemy e=it.next();
            if(e.hp>0) continue;
            if(e.shooter) trumpet=new Rectangle(e.x,48,12,10);
            if(e.boss) won=true;
            it.remove();
        }
        if(enemies.isEmpty() && unlocked && !bossSpawned) {
            enemies.add(new Enemy(305,445,12,false,true)); bossSpawned=true;
        }
    }
}
