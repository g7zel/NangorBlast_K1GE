/*
 * NIM  : 18225117
 * Nama : Omerio Orlando Manalu
 */
package nangorblast.model.bomb;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import nangorblast.util.Direction;
import nangorblast.util.Position;

/**
 * Menghitung area ledakan dan menerapkan efeknya saat bomb meledak (F03.2).
 *
 * <p>Aturan penyebaran:
 * <ul>
 *   <li>Ledakan menyebar ke atas, bawah, kiri, kanan, dan tile pusat.</li>
 *   <li>Block apa pun menghentikan penyebaran dan tile block tidak masuk area;
 *       apakah block hancur ditentukan aturan F04 ({@link ExplosionField#destroyBlock}).</li>
 *   <li>Ice Tile dan tile lain tidak menghalangi; batas map menghentikan ledakan.</li>
 *   <li>Bomb lain yang berada di area langsung dipicu (rantai), dan setiap bomb
 *       hanya meledak sekali karena {@link Bomb#trigger()} menjaga hal itu.</li>
 * </ul>
 *
 * <p>Damage ke enemy/boss belum dipanggil di sini karena API F05 belum masuk develop;
 * GameEngine menerapkan damage player berdasarkan area yang dikembalikan.
 */
public final class ExplosionService {

    private final ExplosionField field;

    public ExplosionService(ExplosionField field) {
        this.field = Objects.requireNonNull(field);
    }

    /** Menghitung, mencatat, dan memicu rantai ledakan untuk satu bomb. */
    public Explosion explode(Bomb bomb) {
        Objects.requireNonNull(bomb);
        Set<Position> affected = new LinkedHashSet<>();
        Position center = bomb.getPosition();
        if (field.contains(center)) {
            affected.add(center);
        }
        for (Direction direction : Direction.values()) {
            expand(center, direction, bomb, affected);
        }

        Explosion explosion = new Explosion(center, bomb.getBlastRange(),
                bomb.getOwner(), affected);
        field.addExplosion(explosion, affected);
        triggerChain(affected, bomb);
        return explosion;
    }

    private void expand(Position center, Direction direction, Bomb bomb, Set<Position> affected) {
        Position current = center;
        for (int step = 0; step < bomb.getBlastRange(); step++) {
            current = current.translate(direction);
            if (!field.contains(current)) {
                return;
            }
            if (field.blockAt(current).isPresent()) {
                field.destroyBlock(current, bomb.getType());
                return;
            }
            affected.add(current);
        }
    }

    private void triggerChain(Set<Position> affected, Bomb source) {
        for (Bomb other : List.copyOf(field.getBombs())) {
            if (other != source && other.isActive() && !other.hasExploded()
                    && affected.contains(other.getPosition())) {
                other.trigger();
            }
        }
    }
}
