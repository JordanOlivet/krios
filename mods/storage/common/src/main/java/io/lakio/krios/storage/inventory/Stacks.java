package io.lakio.krios.storage.inventory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import net.minecraft.world.item.ItemStack;

/** What the pieces do with a list of stacks read from inventories. */
public final class Stacks {

    private Stacks() {
    }

    /**
     * One stack per different item of {@code stacks} that {@code wanted}
     * takes, its count the sum (an int at most), in the order they first
     * come. Grouped by the item's hash first, so a storage of thousands of
     * stacks is merged in one pass, not one comparison per pair.
     */
    public static List<ItemStack> kinds(List<ItemStack> stacks, Predicate<ItemStack> wanted) {
        List<ItemStack> kinds = new ArrayList<>();
        Map<Integer, List<ItemStack>> byHash = new HashMap<>();
        for (ItemStack stack : stacks) {
            if (!wanted.test(stack)) {
                continue;
            }
            List<ItemStack> bucket = byHash.computeIfAbsent(ItemStack.hashItemAndComponents(stack), hash -> new ArrayList<>(1));
            ItemStack known = null;
            for (ItemStack kind : bucket) {
                if (ItemStack.isSameItemSameComponents(kind, stack)) {
                    known = kind;
                    break;
                }
            }
            if (known == null) {
                ItemStack kind = stack.copy();
                bucket.add(kind);
                kinds.add(kind);
            } else {
                known.setCount((int) Math.min(Integer.MAX_VALUE, (long) known.getCount() + stack.getCount()));
            }
        }
        return kinds;
    }
}
