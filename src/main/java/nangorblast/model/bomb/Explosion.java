/*
 * NIM  : 18225117
 * Nama : Omerio Orlando Manalu
 */
package nangorblast.model.bomb;

import java.util.Objects;
import java.util.Set;

import nangorblast.core.Updatable;
import nangorblast.model.entity.Player;
import nangorblast.util.Position;

/**
 * Efek ledakan selama 0,5 detik (F03.1).
 *
 * <p>Area ledakan dihitung sekali saat bomb meledak oleh {@link ExplosionService}
 * dan disimpan immutable di sini. Explosion hanya bertugas menghitung sisa durasi.
 */
public final class Explosion implements Updatable {

    /** Durasi ledakan (F03.2). */
    public static final long DURATION_MS = 500;

    private final Position position;
    private final int blastRange;
    private final Player owner;
    private final Set<Position> affected;
    private long remainingMs = DURATION_MS;
    private boolean active = true;

    public Explosion(Position position, int blastRange, Player owner, Set<Position> affected) {
        this.position = Objects.requireNonNull(position);
        this.blastRange = blastRange;
        this.owner = Objects.requireNonNull(owner);
        this.affected = Set.copyOf(affected);
    }

    @Override
    public void update(long deltaMs) {
        if (!active) {
            return;
        }
        remainingMs = Math.max(0, remainingMs - Math.max(0L, deltaMs));
        if (remainingMs == 0) {
            active = false;
        }
    }

    /** True bila posisi berada di area ledakan pada saat bomb meledak. */
    public boolean hits(Position target) {
        return affected.contains(target);
    }

    public Position getPosition() {
        return position;
    }

    public int getBlastRange() {
        return blastRange;
    }

    public Player getOwner() {
        return owner;
    }

    /** Semua tile yang terkena ledakan; tile block tidak termasuk (F03.2). */
    public Set<Position> getAffected() {
        return affected;
    }

    public boolean isActive() {
        return active;
    }

    public long getRemainingMs() {
        return remainingMs;
    }
}
