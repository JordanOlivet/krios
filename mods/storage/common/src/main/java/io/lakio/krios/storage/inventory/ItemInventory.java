package io.lakio.krios.storage.inventory;

import java.util.List;

import net.minecraft.world.item.ItemStack;

/**
 * An inventory of the world as a piece sees it, from one side: whatever
 * holds items, a vanilla chest or another mod's storage, behind each
 * loader's own item API. It can list what it holds, which Industry's
 * insert-and-extract access cannot. Read when needed, never kept: a chest
 * changes without notice.
 */
public interface ItemInventory {

    /**
     * What it holds, one stack per slot in use, each a copy: the count may
     * pass the item's stack size where a slot holds more (another mod's
     * storage).
     */
    List<ItemStack> contents();

    /** Puts in up to {@code count} of {@code model}; returns how many went in, or would when simulated. */
    int insert(ItemStack model, int count, boolean simulate);

    /** Takes out up to {@code count} of what is identical to {@code model}; returns how many came out, or would. */
    int extract(ItemStack model, int count, boolean simulate);

    /** Its slots, from this side. */
    int slots();
}
