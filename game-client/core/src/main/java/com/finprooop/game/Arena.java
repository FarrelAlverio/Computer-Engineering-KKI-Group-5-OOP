package com.finprooop.game;

import com.badlogic.gdx.math.Rectangle;
import com.finprooop.game.systems.GameWorld;
import com.finprooop.game.weapons.Guitar;
import com.finprooop.game.weapons.Trumpet;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Patrols, enemy projectiles, encounter progression, and weapon hooks. */
final class Arena extends GameWorld {
    private final Guitar guitar = new Guitar();
    private final Trumpet horn = new Trumpet();
    private final Rectangle tempBounds = new Rectangle();

    private Player attacker;
    private boolean rangedUnlocked;

    static final class Enemy extends Rectangle {
        final float left, right;
        final boolean shooter, boss;
        int hp, direction = 1;
        float cooldown = 1f;

        Enemy(float left, float right, int hp, boolean shooter, boolean boss) {
            super(left, 48, boss ? 32 : 16, boss ? 42 : 22);
            this.left = left;
            this.right = right;
            this.hp = hp;
            this.shooter = shooter;
            this.boss = boss;
        }
    }

    static final class Shot extends Rectangle {
        final float vx, vy;

        Shot(float x, float y, float dx, float dy) {
            super(x, y, 5, 5);
            float scale = 95f / (float) Math.max(1, Math.hypot(dx, dy));
            vx = dx * scale;
            vy = dy * scale;
        }
    }

    final List<Enemy> enemies = new ArrayList<>();
    final List<Shot> shots = new ArrayList<>();
    Rectangle trumpet;
    boolean won;
    private boolean bossSpawned;

    Arena() {
        enemies.add(new Enemy(130, 190, 2, false, false));
        enemies.add(new Enemy(290, 390, 3, true, false));
    }

    void unlockRanged() {
        rangedUnlocked = true;
    }

    boolean isRangedUnlocked() {
        return rangedUnlocked;
    }

    void triggerAttack(Player source, boolean useRanged) {
        if (source == null) return;
        attacker = source;
        setInstrument(useRanged && rangedUnlocked ? horn : guitar);
        useInstrument();
    }

    @Override
    public void fireNote() {
        if (attacker == null) return;
        attacker.writeBounds(tempBounds);
        float dir = attacker.isFacingRight() ? 1f : -1f;
        float cx = tempBounds.x + tempBounds.width / 2f;
        float cy = tempBounds.y + 12f;
        shots.add(new Shot(cx, cy, dir * 95f, 0f));
    }

    @Override
    public void hitMelee() {
        if (attacker == null) return;
        damageEnemies(attacker.getAttackBounds());
    }

    // Supply the bounds of living players only.
    void step(float dt, Rectangle... targets) {
        for (Iterator<Enemy> it = enemies.iterator(); it.hasNext();) {
            Enemy enemy = it.next();
            if (enemy.hp <= 0) {
                if (enemy.shooter) trumpet = new Rectangle(enemy.x, 48, 12, 10);
                if (enemy.boss) won = true;
                it.remove();
                continue;
            }
            enemy.x += enemy.direction * (enemy.boss ? 50 : 30) * dt;
            if (enemy.x >= enemy.right || enemy.x <= enemy.left) {
                enemy.x = Math.max(enemy.left, Math.min(enemy.right, enemy.x));
                enemy.direction = enemy.x == enemy.left ? 1 : -1;
            }
            enemy.cooldown -= dt;
            if ((!enemy.shooter && !enemy.boss) || enemy.cooldown > 0) continue;
            Rectangle target = null;
            double nearest = enemy.boss ? 245 : 150;
            for (Rectangle player : targets) {
                double distance = Math.hypot(player.x - enemy.x, player.y - enemy.y);
                if (distance < nearest) { nearest = distance; target = player; }
            }
            if (target != null) {
                float x = enemy.x + enemy.width / 2f, y = enemy.y + enemy.height / 2f;
                shots.add(new Shot(x, y, target.x + target.width / 2f - x, target.y + target.height / 2f - y));
                enemy.cooldown = enemy.boss ? 1f : 1.7f;
            }
        }
        for (Iterator<Shot> it = shots.iterator(); it.hasNext();) {
            Shot shot = it.next();
            shot.x += dt * shot.vx;
            shot.y += dt * shot.vy;
            if (shot.x < 0 || shot.x > 480 || shot.y < 0 || shot.y > 270) it.remove();
        }
        // The weapon pickup clears trumpet when collected.
        if (enemies.isEmpty() && trumpet == null && !bossSpawned) {
            enemies.add(new Enemy(305, 445, 12, false, true));
            bossSpawned = true;
        }
    }

    void damageEnemies(Rectangle attackBounds) {
        for (Enemy enemy : enemies) {
            if (enemy.hp > 0 && enemy.overlaps(attackBounds)) {
                enemy.hp--;
            }
        }
    }

    boolean hits(Rectangle player) {
        boolean hit = shots.removeIf(shot -> shot.overlaps(player));
        for (Enemy enemy : enemies) if (enemy.overlaps(player)) return true;
        return hit;
    }
}
