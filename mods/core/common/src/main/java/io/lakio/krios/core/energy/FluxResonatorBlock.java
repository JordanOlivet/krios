package io.lakio.krios.core.energy;

import io.lakio.krios.core.network.NetworkConductor;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Flux Resonator's block (ADR-053): a network block like a machine,
 * with no screen and no setting. Its block entity joins and leaves the
 * graph by itself, so the block has no place or remove hook.
 */
public class FluxResonatorBlock extends Block implements NetworkConductor, EntityBlock {

    public FluxResonatorBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FluxResonatorBlockEntity(pos, state);
    }
}
