package io.lakio.krios.storage.inventory;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import net.minecraft.world.item.ItemStack;

/** What the pieces do with a list of stacks read from inventories. */
public final class Stacks {

    private Stacks() {
    }

    /** One stack per different item of {@code stacks} that {@code wanted} takes, its count the sum (an int at most). */
    public static List<ItemStack> kinds(List<ItemStack> stacks, Predicate<ItemStack> wanted) {
        List<ItemStack> kinds = new ArrayList<>();
        for (ItemStack stack : stacks) {
            if (!wanted.test(stack)) {
                continue;
            }
            ItemStack known = null;
            for (ItemStack kind : kinds) {
                if (ItemStack.isSameItemSameComponents(kind, stack)) {
                    known = kind;
                    break;
                }
            }
            if (known == null) {
                kinds.add(stack.copy());
            } else {
                known.setCount((int) Math.min(Integer.MAX_VALUE, (long) known.getCount() + stack.getCount()));
            }
        }
        return kinds;
    }
}
