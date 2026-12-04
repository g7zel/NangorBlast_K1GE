/*
 * NIM  :
 * Nama :
 */
package nangorblast.model.enemy;

import nangorblast.core.Updatable;
import nangorblast.model.map.GameMap;
import nangorblast.util.Direction;
import nangorblast.util.Position;
/**
 * Induk Normal Enemy (F05.1).
 */
public abstract class Enemy extends nangorblast.model.entity.Entity implements Updatable{
    protected int health;
    protected double speed;
    protected int scoreValue;
    protected Direction dir;
    protected GameMap map;
    private long moveAccumulatorMs = 0L;
    private long startDelayMs = 0L;

    /** Debug/playtest: 0.5 = setengah kecepatan. Default 1.0 (normal). */
    private static final double SPEED_MULTIPLIER = readSpeedMultiplier();

    /** Pengali tambahan per jenis musuh; default 1.0. */
    protected double speedMultiplier() {
        return SPEED_MULTIPLIER;
    }

    private static double readSpeedMultiplier() {
        String raw = System.getProperty("nangor.enemySpeedMultiplier");
        if (raw == null) {
            return 1.0;
        }
        try {
            return Math.min(4.0, Math.max(0.1, Double.parseDouble(raw)));
        } catch (NumberFormatException error) {
            return 1.0;
        }
    }

    protected Enemy() {
        super(new Position(0, 0));
        this.health = 1;
        this.speed = 1.0;
        this.scoreValue = 100;
        this.dir = Direction.LEFT;
        this.active = true;
    }

    protected Enemy(Position position, double speed, Direction dir) {
        super(position);
        this.health = 1;
        this.speed = Math.max(0.1, speed);
        this.scoreValue = 100;
        this.dir = dir != null ? dir : Direction.LEFT;
        this.active = true;
    }

    protected Enemy(Position position, double speed, Direction dir, int scoreValue) {
        super(position);
        this.health = 1;
        this.speed = Math.max(0.1, speed);
        this.scoreValue = Math.max(0, scoreValue);
        this.dir = dir != null ? dir : Direction.LEFT;
        this.active = true;
    }

    public void setMap(GameMap map) {
        this.map = map;
    }

    /** Lama enemy diam sebelum mulai bergerak. */
    public void setStartDelayMs(long delayMs) {
        this.startDelayMs = Math.max(0L, delayMs);
    }

    public int getHealth(){
        return health;
    }

    public double getSpeed() {
        return speed;
    }

    public int getScoreValue() {
        return scoreValue;
    }

    public Direction getDir() {
        return dir;
    }

    public void setDir(Direction dir) {
        if (dir != null) {
            this.dir = dir;
        }
    }

    public boolean stepIntervalElapsed(long deltaMs) {
        if(!active || deltaMs <= 0L) {
            return false;
        }
        if (startDelayMs > 0L) {
            startDelayMs -= deltaMs;
            return false;
        }
        long stepIntervalMs = Math.max(50L, (long) (500.0 / speed / speedMultiplier()));
        moveAccumulatorMs += deltaMs;
        if(moveAccumulatorMs >= stepIntervalMs) {
            moveAccumulatorMs -= stepIntervalMs;
            return true;
        }
        return false;
    }

    protected boolean canMoveTo(Position target) {
        if (target == null || this.position == null) {
            return false;
        }
        if (map == null) {
            return true;
        }
        return map.isWalkable(target) && map.canEnter(target);
    }

    protected Position nextPositionIn(Direction direction) {
        return this.position.translate(direction);
    }

    @Override
    public abstract void update(long deltaMs);

    public void onHit() {
        this.health = Math.max(0, this.health - 1);
        if(this.health <= 0) {
            this.active = false;
        }
    }
}
