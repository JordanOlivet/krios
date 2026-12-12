package io.lakio.krios.storage.piece;

import io.lakio.krios.core.cable.piece.ConduitPiece;
import io.lakio.krios.core.cable.piece.PieceContext;
import io.lakio.krios.storage.Constants;
import io.lakio.krios.storage.StorageBalance;
import io.lakio.krios.storage.menu.IndexerMenu;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;

/**
 * The Storage Indexer (ADR-051): it gives the inventory it touches to the
 * network, as storage. Its settings are a filter (with one, the storage
 * accepts those items only) and a priority. It does nothing by itself and
 * never ticks: the network's storage reads it when an item moves.
 */
public final class IndexerPiece implements ConduitPiece {

    private final PieceFilter filter = new PieceFilter();
    private int priority;

    public PieceFilter filter() {
        return filter;
    }

    public int priority() {
        return priority;
    }

    /** Moves the priority by {@code step}, within its limits; tells the conduit when it changed. */
    public void addPriority(int step, PieceContext context) {
        int moved = Math.max(-StorageBalance.PRIORITY_LIMIT, Math.min(StorageBalance.PRIORITY_LIMIT, priority + step));
        if (moved != priority) {
            priority = moved;
            context.changed();
        }
    }

    @Override
    public MenuProvider menu(PieceContext context) {
        return new SimpleMenuProvider(
                (containerId, inventory, player) -> new IndexerMenu(containerId, inventory, this, context),
                Component.translatable("item." + Constants.MOD_ID + ".storage_indexer"));
    }

    @Override
    public void save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("Priority", priority);
        filter.save(tag, registries);
    }

    @Override
    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        priority = Math.max(-StorageBalance.PRIORITY_LIMIT,
                Math.min(StorageBalance.PRIORITY_LIMIT, tag.getInt("Priority")));
        filter.load(tag, registries);
    }
}
