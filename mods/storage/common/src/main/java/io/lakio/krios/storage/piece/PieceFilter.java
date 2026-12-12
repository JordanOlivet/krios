package io.lakio.krios.storage.piece;

import io.lakio.krios.storage.StorageBalance;
import io.lakio.krios.storage.logic.Filter;
import io.lakio.krios.storage.logic.FilterMode;
import io.lakio.krios.storage.logic.ItemTraits;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

/**
 * A piece's filter on the game's items: the pure {@link Filter} with what
 * the game calls the same kind (the same item) and identical (the same
 * item and data, what stacks together), and its saved form. A line's model
 * is one item, never a stack.
 */
public final class PieceFilter {

    private static final ItemTraits<ItemStack> TRAITS = new ItemTraits<>() {
        @Override
        public boolean sameKind(ItemStack first, ItemStack second) {
            return ItemStack.isSameItem(first, second);
        }

        @Override
        public boolean identical(ItemStack first, ItemStack second) {
            return ItemStack.isSameItemSameComponents(first, second);
        }
    };

    private final Filter<ItemStack> lines = new Filter<>(StorageBalance.FILTER_LINES);

    public boolean isEmpty() {
        return lines.isEmpty();
    }

    /** A line names the item; always false for an empty filter. */
    public boolean names(ItemStack item) {
        return lines.names(item, TRAITS);
    }

    /** The line's model, or the empty stack. */
    public ItemStack model(int line) {
        ItemStack model = lines.model(line);
        return model == null ? ItemStack.EMPTY : model;
    }

    /** Sets the line's model from a stack (one item of it is kept); the empty stack empties the line. */
    public void setModel(int line, ItemStack stack) {
        lines.setModel(line, stack.isEmpty() ? null : stack.copyWithCount(1));
    }

    public boolean identical(int line) {
        return lines.mode(line) == FilterMode.IDENTICAL;
    }

    public void toggleMode(int line) {
        lines.toggleMode(line);
    }

    public void save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (int line = 0; line < lines.lines(); line++) {
            ItemStack model = lines.model(line);
            if (model == null && lines.mode(line) == FilterMode.KIND) {
                continue;
            }
            CompoundTag entry = new CompoundTag();
            entry.putByte("Line", (byte) line);
            entry.putBoolean("Identical", lines.mode(line) == FilterMode.IDENTICAL);
            if (model != null) {
                entry.put("Item", model.save(registries));
            }
            list.add(entry);
        }
        tag.put("Filter", list);
    }

    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        for (int line = 0; line < lines.lines(); line++) {
            lines.setModel(line, null);
            lines.setMode(line, FilterMode.KIND);
        }
        ListTag list = tag.getList("Filter", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            int line = entry.getByte("Line");
            if (line < 0 || line >= lines.lines()) {
                continue;
            }
            lines.setMode(line, entry.getBoolean("Identical") ? FilterMode.IDENTICAL : FilterMode.KIND);
            if (entry.contains("Item", Tag.TAG_COMPOUND)) {
                // An item of a mod since removed parses to nothing (the game logs it): its line comes back empty.
                lines.setModel(line, ItemStack.parse(registries, entry.getCompound("Item")).orElse(null));
            }
        }
    }
}
