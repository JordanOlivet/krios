package io.lakio.krios.storage.platform;

import java.util.ArrayList;
import java.util.List;

import io.lakio.krios.storage.inventory.ItemInventory;
import io.lakio.krios.storage.platform.services.IInventoryAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** Inventories through NeoForge's item handler capability. */
public class NeoForgeInventoryAccess implements IInventoryAccess {

    @Override
    public ItemInventory find(Level level, BlockPos pos, Direction side) {
        IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side);
        return handler == null ? null : new HandlerInventory(handler);
    }

    /** A view of one handler, built per query. */
    private record HandlerInventory(IItemHandler handler) implements ItemInventory {

        @Override
        public List<ItemStack> contents() {
            List<ItemStack> stacks = new ArrayList<>();
            for (int slot = 0; slot < handler.getSlots(); slot++) {
                ItemStack stack = handler.getStackInSlot(slot);
                if (!stack.isEmpty()) {
                    stacks.add(stack.copy());
                }
            }
            return stacks;
        }

        @Override
        public int insert(ItemStack model, int count, boolean simulate) {
            if (count <= 0) {
                return 0;
            }
            ItemStack left = ItemHandlerHelper.insertItemStacked(handler, model.copyWithCount(count), simulate);
            return count - left.getCount();
        }

        @Override
        public int extract(ItemStack model, int count, boolean simulate) {
            int taken = 0;
            for (int slot = 0; slot < handler.getSlots() && taken < count; slot++) {
                if (ItemStack.isSameItemSameComponents(handler.getStackInSlot(slot), model)) {
                    taken += handler.extractItem(slot, count - taken, simulate).getCount();
                }
            }
            return taken;
        }

        @Override
        public int slots() {
            return handler.getSlots();
        }
    }
}
