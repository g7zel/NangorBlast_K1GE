/*
 * NIM  : 18225117
 * Nama : Omerio Orlando Manalu
 */
package nangorblast.model.block;

import nangorblast.model.bomb.BombType;
import nangorblast.util.Position;

/**
 * Block yang hanya hancur oleh Pumped Bomb (F04.2.3).
 */
public class ReinforcedBlock extends Block {

    public ReinforcedBlock(Position position) {
        super(position);
    }

    @Override
    protected boolean isDestroyedBy(BombType bombType) {
        return bombType == BombType.PUMPED;
    }
}
