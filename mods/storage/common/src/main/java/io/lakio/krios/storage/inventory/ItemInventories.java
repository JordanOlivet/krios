package io.lakio.krios.storage.inventory;

import io.lakio.krios.storage.platform.StorageServices;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Where every piece finds an inventory: through the loader's item API, and only in a chunk that is loaded. */
public final class ItemInventories {

    private ItemInventories() {
    }

    /**
     * The inventory of the block at {@code pos} seen from {@code side}, or
     * null when it shows none there, or a face closed to items. A block in a chunk that is not loaded
     * shows none: reading it would load the chunk, at every visit of a
     * piece on the border, and the design keeps such a storage out of the
     * network.
     */
    @Nullable
    public static ItemInventory find(Level level, BlockPos pos, Direction side) {
        return level.isLoaded(pos) ? StorageServices.INVENTORIES.find(level, pos, side) : null;
    }
}
