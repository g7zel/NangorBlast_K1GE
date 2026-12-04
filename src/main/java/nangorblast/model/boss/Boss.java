/*
 * NIM  :
 * Nama :
 */
package nangorblast.model.boss;

import nangorblast.core.Updatable;
import nangorblast.model.boss.attack.BossAttack;
import nangorblast.model.map.GameMap;
import nangorblast.util.Direction;
import nangorblast.util.Position;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
/**
 * Induk Boss: 8 health, 2 fase, warning 1 detik, cooldown 5 detik (F05.3.1).
 */

public abstract class Boss extends nangorblast.model.entity.Entity implements Updatable{
    public static final int DEFAULT_MAX_HEALTH = 8;
    public static final long WARNING_DURATION_MS = 1000L;
    public static final long COOLDOWN_DURATION_MS = 5000L;
    public static final long VULNERABLE_DURATION_MS = 4000L;

    protected int maxHealth;
    protected int health;
    protected int currentPhase = 1;
    protected Direction direction = Direction.LEFT;
    protected BossAttack[] attacks;
    protected BossAttack attackPattern;
    protected double attackCooldown = COOLDOWN_DURATION_MS / 1000.0;
    protected boolean vulnerable = false;

    private long cooldownTimerMs = COOLDOWN_DURATION_MS;
    private long warningTimerMs = 0L;
    private long attackActiveTimerMs = 0L;
    private long vulnerableTimerMs = 0L;
    private boolean warningActive = false;
    private boolean attackActive = false;
    private int lastAttackIndex = -1;
    private Position currentPlayerPos;
    private int attackRange = Integer.MAX_VALUE;
    private GameMap map;

    protected Boss(Position position, int maxHealth, BossAttack[] attacks) {
        super(position);
        this.maxHealth = Math.max(1, maxHealth);
        this.health = this.maxHealth;
        this.attacks = attacks != null ? attacks : new BossAttack[0];
        this.active = true;
    }

    public void setMap(GameMap map) {
        this.map = map;
    }

    public void setPlayerPosition(Position playerPos) {
        this.currentPlayerPos = playerPos;
    }

    /** Jarak Manhattan maksimum ke player agar serangan baru dimulai. */
    public void setAttackRange(int tiles) {
        this.attackRange = Math.max(1, tiles);
    }

    private boolean isPlayerInRange() {
        if (currentPlayerPos == null || getPosition() == null) {
            return true;
        }
        return Math.abs(currentPlayerPos.row() - getPosition().row())
                + Math.abs(currentPlayerPos.col() - getPosition().col()) <= attackRange;
    }

    public int getMaxHealth() {
        return maxHealth;
    }

    public int getHealth() {
        return health;
    }

    public int getCurrentPhase() {
        return currentPhase;
    }

    public Direction getDirection() {
        return direction;
    }

    public void setDirection(Direction direction) {
        if (direction != null) {
            this.direction = direction;
        }
    }

    public BossAttack getAttackPattern() {
        return attackPattern;
    }

    public double getAttackCooldown() {
        return attackCooldown;
    }

    public boolean isVulnerable() {
        return vulnerable;
    }

    public boolean isWarningActive() {
        return warningActive;
    }

    public boolean isAttackActive() {
        return attackActive;
    }

    public List<Position> getWarningCells() {
        if(!warningActive || attackPattern == null) {
            return List.of();
        }
        return attackPattern.getActiveCells();
    }

    public List<Position> getActiveAttackCells() {
        if(!attackActive || attackPattern == null) {
            return List.of();
        }
        return attackPattern.getActiveCells();
    }

    public BossAttack chooseAttack() {
        if (attacks == null || attacks.length == 0) {
            return null;
        }
        int chosenIndex;
        if(attacks.length == 1) {
            chosenIndex = 0;
        } else {
            int candidate = ThreadLocalRandom.current().nextInt(attacks.length);
            if(candidate == lastAttackIndex) {
                candidate = (candidate + 1) % attacks.length;
            }
            chosenIndex = candidate;
        }
        lastAttackIndex = chosenIndex;
        attackPattern = attacks[chosenIndex];
        return attackPattern;
    }

    public void takeHit() {
        takeHit(1);
    }

    public void takeHit(int damage) {
        if(!active || health <= 0 || damage <= 0) {
            return;
        }
        health = Math.max(0, health - damage);
        if(health <= maxHealth / 2 && currentPhase < 2) {
            onEnterPhase2();
        }
        if (health <= 0) {
            active = false;
            warningActive = false;
            attackActive = false;
            vulnerable = false;
        }
    }

    protected void onEnterPhase2() {
    this.currentPhase = 2;
    }

    @Override
    public void update(long deltaMs) {
        if (!active || deltaMs <= 0L) {
            return;
        }
        if (vulnerable) {
            vulnerableTimerMs -= deltaMs;
            if (vulnerableTimerMs <= 0L) {
                vulnerable = false;
                vulnerableTimerMs = 0L;
            }
        }
        if (warningActive) {
            warningTimerMs -= deltaMs;
            if (warningTimerMs <= 0L) {
                warningActive = false;
                attackActive = true;
                attackActiveTimerMs = resolveAttackDurationMs(attackPattern);
                if (attackPattern != null) {
                    attackPattern.execute(this, map, currentPlayerPos);
                }
            }
            return;
        }
        if (attackActive) {
            attackActiveTimerMs -= deltaMs;
            if(attackActiveTimerMs <= 0L) {
                attackActive = false;
                attackActiveTimerMs = 0L;
                cooldownTimerMs = COOLDOWN_DURATION_MS;
                attackCooldown = cooldownTimerMs / 1000.0;
                if(attackPattern != null && attackPattern.isVulnerableAfterExecute()) {
                    vulnerable = true;
                    vulnerableTimerMs = VULNERABLE_DURATION_MS;
                }
                
            }
            return;
        }
        cooldownTimerMs -= deltaMs;
        attackCooldown = Math.max(0.0, cooldownTimerMs / 1000.0);
        if (cooldownTimerMs <= 0L && isPlayerInRange()) {
            BossAttack chosen = chooseAttack();
            if (chosen != null) {
                chosen.warn(this, map, currentPlayerPos);
                warningActive = true;
                warningTimerMs = WARNING_DURATION_MS;
            } else {
                cooldownTimerMs = COOLDOWN_DURATION_MS;
            }
        }
    }

    protected long resolveAttackDurationMs(BossAttack attack) {
        return 1000L;
    }

    protected boolean isVulnerableAfter(BossAttack attack) {
        return false;
    }
}
