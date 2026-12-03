/*
 * NIM  : 18225117
 * Nama : Omerio Orlando Manalu
 */
package nangorblast.model.block;

import java.util.Objects;

import nangorblast.model.bomb.BombType;
import nangorblast.util.Position;

/**
 * Induk block map (F04).
 *
 * <p>Block hancur ketika menerima ledakan yang sesuai jenisnya. {@code onHit}
 * adalah kontrak yang dipakai Explosion (F03): semua block menghentikan
 * penyebaran ledakan, dan hasilnya memberi tahu apakah block ikut hancur.
 */
public abstract class Block {

    private final Position position;
    private boolean active = true;

    protected Block(Position position) {
        this.position = Objects.requireNonNull(position);
    }

    /**
     * Dipanggil saat ledakan mengenai tile block ini.
     *
     * @return true bila block hancur, false bila hanya menghentikan ledakan
     */
    public final boolean onHit(BombType bombType) {
        Objects.requireNonNull(bombType);
        if (!active || !isDestroyedBy(bombType)) {
            return false;
        }
        onExplode();
        return true;
    }

    /** Aturan tiap jenis block terhadap jenis bomb (F04.2). */
    protected abstract boolean isDestroyedBy(BombType bombType);

    public void onExplode() {
        active = false;
    }

    public final Position getPosition() {
        return position;
    }

    public final boolean isActive() {
        return active;
    }
}
