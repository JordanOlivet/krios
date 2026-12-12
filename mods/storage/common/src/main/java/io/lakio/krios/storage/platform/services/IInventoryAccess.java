package io.lakio.krios.storage.platform.services;

import io.lakio.krios.storage.inventory.ItemInventory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Finds the inventory of a block through the loader's item API (the item
 * handler capability on NeoForge, the Transfer API on Fabric): what a
 * hopper or a pipe of another mod would reach from that side, so a face
 * the player closed by hand is closed to a piece too.
 */
public interface IInventoryAccess {

    /** The inventory of the block at {@code pos} seen from {@code side}, or null when it shows none there. */
    @Nullable
    ItemInventory find(Level level, BlockPos pos, Direction side);
}
