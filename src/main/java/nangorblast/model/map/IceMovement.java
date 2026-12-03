/*
 * NIM  : 18225045
 * Nama : Tristan Anthony Wijaya
 */
package nangorblast.model.map;

import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Predicate;
import nangorblast.model.entity.Player;
import nangorblast.util.Direction;
import nangorblast.util.Position;

/** Mengunci arah selama luncur. Interval gerak tetap mengikuti cooldown Player F01. */
public final class IceMovement {
    private final GameMap map;
    private final Player player;
    private final Consumer<Position> entered;
    private Direction queued;
    private Direction sliding;

    public IceMovement(GameMap map, Player player, Consumer<Position> entered) {
        this.map = Objects.requireNonNull(map);
        this.player = Objects.requireNonNull(player);
        this.entered = Objects.requireNonNull(entered);
    }

    public boolean requestMove(Direction direction) {
        if (sliding != null) {
            return false;
        }
        queued = Objects.requireNonNull(direction);
        return true;
    }

    public boolean isSliding() {
        return sliding != null;
    }

    /** Panggil setelah Player.update(deltaMs) pada tick yang sama. */
    public void update(long deltaMs) {
        update(deltaMs, position -> true);
    }

    public void update(long deltaMs, Predicate<Position> additionalCollision) {
        if (deltaMs <= 0) {
            return;
        }
        Direction direction = sliding == null ? queued : sliding;
        queued = null;
        if (direction == null) {
            return;
        }
        Position current = player.getPosition();
        Position next = sliding == null ? current.translate(direction)
                : map.nextSlideStep(current, direction);
        if (next.equals(current) || !additionalCollision.test(next)) {
            sliding = null;
            return;
        }
        if (player.tryMove(direction, map::canPlayerEnter)) {
            Position position = player.getPosition();
            Position following = map.nextSlideStep(position, direction);
            sliding = !following.equals(position) && additionalCollision.test(following)
                    ? direction : null;
            entered.accept(position);
        }
    }

    public void reset() {
        queued = null;
        sliding = null;
    }
}
