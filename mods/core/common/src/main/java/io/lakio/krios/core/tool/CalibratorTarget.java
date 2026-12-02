package io.lakio.krios.core.tool;

import io.lakio.krios.core.koios.NeuralCasingBlock;
import io.lakio.krios.core.network.NetworkConductor;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * What the Calibrator aims at, which decides what its clicks do. The item
 * and the hint on screen both read it, so the hint cannot name an action
 * the item does not take.
 */
public enum CalibratorTarget {

    /** A casing of a formed KOIOS shell: the structure acts as one block. */
    KOIOS_CORE,
    /** Any other block of a network: a machine, a conduit, a casing or a core with no shell. */
    NETWORK_BLOCK,
    PLAIN_BLOCK;

    public static CalibratorTarget of(Level level, BlockPos pos) {
        Block block = level.getBlockState(pos).getBlock();
        if (block instanceof NeuralCasingBlock && NeuralCasingBlock.findFormedCore(level, pos) != null) {
            return KOIOS_CORE;
        }
        return block instanceof NetworkConductor ? NETWORK_BLOCK : PLAIN_BLOCK;
    }
}
