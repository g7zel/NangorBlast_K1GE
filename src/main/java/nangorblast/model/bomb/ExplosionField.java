/*
 * NIM  : 18225117
 * Nama : Omerio Orlando Manalu
 */
package nangorblast.model.bomb;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import nangorblast.model.block.Block;
import nangorblast.util.Position;

/**
 * Bagian map yang dibutuhkan modul Explosion (F03).
 *
 * <p>Signature dibuat sama dengan {@code nangorblast.model.map.GameMap} supaya
 * GameMap cukup menambahkan {@code implements ExplosionField} saat integrasi.
 */
public interface ExplosionField {

    /** True bila posisi berada di dalam grid map. */
    boolean contains(Position position);

    /** Block aktif pada tile, bila ada. Setiap block menghentikan ledakan (F04). */
    Optional<Block> blockAt(Position position);

    /**
     * Menerapkan aturan F04 pada block yang terkena ledakan.
     *
     * @return true bila block hancur
     */
    boolean destroyBlock(Position position, BombType bombType);

    /** Mendaftarkan ledakan beserta area yang terkena untuk render dan update. */
    void addExplosion(Explosion explosion, Set<Position> affected);

    /** Semua bomb aktif, dipakai untuk rantai ledakan (F03.2). */
    List<Bomb> getBombs();
}
