package io.lakio.krios.storage.platform;

import java.util.ArrayList;
import java.util.List;

import io.lakio.krios.storage.inventory.ItemInventory;
import io.lakio.krios.storage.platform.services.IInventoryAccess;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Inventories through Fabric's Transfer API. */
public class FabricInventoryAccess implements IInventoryAccess {

    @Override
    public ItemInventory find(Level level, BlockPos pos, Direction side) {
        Storage<ItemVariant> storage = ItemStorage.SIDED.find(level, pos, side);
        // No slot on that side: a machine's face closed to items shows an inventory of none.
        boolean closed = storage instanceof SlottedStorage<ItemVariant> slotted && slotted.getSlotCount() == 0;
        return storage == null || closed ? null : new StorageInventory(storage);
    }

    /** A view of one storage, built per query. A simulated move is a transaction left to abort. */
    private record StorageInventory(Storage<ItemVariant> storage) implements ItemInventory {

        @Override
        public List<ItemStack> contents() {
            List<ItemStack> stacks = new ArrayList<>();
            for (StorageView<ItemVariant> view : storage) {
                if (!view.isResourceBlank() && view.getAmount() > 0) {
                    stacks.add(view.getResource().toStack((int) Math.min(view.getAmount(), Integer.MAX_VALUE)));
                }
            }
            return stacks;
        }

        @Override
        public int insert(ItemStack model, int count, boolean simulate) {
            if (count <= 0 || !storage.supportsInsertion()) {
                return 0;
            }
            try (Transaction transaction = Transaction.openOuter()) {
                // Where the storage has slots, the stacks already there are topped up before an empty slot is
                // taken, as NeoForge's insert does; a storage with none decides alone.
                long moved = storage instanceof SlottedStorage<ItemVariant> slotted
                        ? StorageUtil.insertStacking(slotted.getSlots(), ItemVariant.of(model), count, transaction)
                        : storage.insert(ItemVariant.of(model), count, transaction);
                if (!simulate) {
                    transaction.commit();
                }
                return (int) moved;
            }
        }

        @Override
        public int extract(ItemStack model, int count, boolean simulate) {
            if (count <= 0 || !storage.supportsExtraction()) {
                return 0;
            }
            try (Transaction transaction = Transaction.openOuter()) {
                long moved = storage.extract(ItemVariant.of(model), count, transaction);
                if (!simulate) {
                    transaction.commit();
                }
                return (int) moved;
            }
        }

        @Override
        public int slots() {
            int slots = 0;
            for (StorageView<ItemVariant> ignored : storage) {
                slots++;
            }
            return slots;
        }
    }
}
