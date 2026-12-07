package io.lakio.krios.core.tool;

import io.lakio.krios.core.cable.MountedConduitBlockEntity;
import io.lakio.krios.core.cable.PieceMounting;
import io.lakio.krios.core.koios.NeuralCasingBlock;
import io.lakio.krios.core.network.NetworkConductor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

/**
 * What the Calibrator aims at, which decides what its clicks do. The item
 * and the hint on screen both read it, so the hint cannot name an action
 * the item does not take.
 */
public enum CalibratorTarget {

    /** A casing of a formed KOIOS shell: the structure acts as one block. */
    KOIOS_CORE,
    /** A piece on a conduit, of a kind a loaded mod declares (ADR-055): the clicks act on the piece. */
    CONDUIT_PIECE,
    /** Any other block of a network: a machine, a conduit, a casing or a core with no shell. */
    NETWORK_BLOCK,
    PLAIN_BLOCK;

    /** {@code hit} is where the aim meets the block, {@code clicked} the face it meets. */
    public static CalibratorTarget of(Level level, BlockPos pos, Vec3 hit, Direction clicked) {
        Block block = level.getBlockState(pos).getBlock();
        if (block instanceof NeuralCasingBlock && NeuralCasingBlock.findFormedCore(level, pos) != null) {
            return KOIOS_CORE;
        }
        Direction face = PieceMounting.pieceFace(level, pos, hit, clicked);
        if (face != null && level.getBlockEntity(pos) instanceof MountedConduitBlockEntity conduit
                && conduit.piece(face) != null) {
            return CONDUIT_PIECE;
        }
        return block instanceof NetworkConductor ? NETWORK_BLOCK : PLAIN_BLOCK;
    }
}
