package io.lakio.krios.storage.inventory;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.WorldlyContainerHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** The container a hopper finds in a block (its own lookup is private to the game). */
public final class VanillaContainers {

    private VanillaContainers() {
    }

    /** The container of the block at {@code pos}, a double chest whole, or null when it has none. */
    @Nullable
    public static Container at(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof WorldlyContainerHolder holder) {
            return holder.getContainer(state, level, pos);
        }
        BlockEntity block = level.getBlockEntity(pos);
        if (block instanceof ChestBlockEntity && state.getBlock() instanceof ChestBlock chest) {
            return ChestBlock.getContainer(chest, state, level, pos, true);
        }
        return block instanceof Container container ? container : null;
    }

    /** True when the container shows no slot on that side: a machine's face closed to items by hand. */
    public static boolean closed(Container container, Direction side) {
        return container instanceof WorldlyContainer sided && sided.getSlotsForFace(side).length == 0;
    }
}
