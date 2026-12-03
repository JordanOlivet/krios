package io.lakio.krios.industry.machine;

import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

/**
 * Input distribution across parallel process columns (user request,
 * 2026-09-30): FILL FIRST (default) tops the first column up before
 * touching the next; BALANCE elects the compatible column holding the
 * least. One elected column at a time — hoppers, machine flow and
 * shift-clicks all funnel through it, so both modes behave identically
 * whatever inserts.
 */
public final class InputDistribution {

    /**
     * The column slot the current stack should land in, or -1 when no
     * column accepts it (all full or item-incompatible).
     */
    public static int chooseColumn(Container container, int inputFirst, int columns,
            ItemStack stack, boolean balance) {
        int chosen = -1;
        int best = Integer.MAX_VALUE;
        for (int column = 0; column < columns; column++) {
            ItemStack slot = container.getItem(inputFirst + column);
            boolean fits = slot.isEmpty()
                    || (ItemStack.isSameItemSameComponents(slot, stack)
                            && slot.getCount() < slot.getMaxStackSize());
            if (!fits) {
                continue;
            }
            if (!balance) {
                return inputFirst + column;
            }
            if (slot.getCount() < best) {
                best = slot.getCount();
                chosen = inputFirst + column;
            }
        }
        return chosen;
    }

    /**
     * Spreads what the columns already hold, as balance mode would have
     * (user, play test 2026-12-01: switching to balance acts at once, not
     * only on the next items). Each kind of item keeps the columns it holds
     * and takes empty ones while it has more than one item per column, the
     * kind with the most per column first; then its items are split evenly
     * across its columns (the first ones take the remainder). A column never
     * changes kind, so a column at work keeps its item.
     *
     * @return true when a column changed
     */
    public static boolean rebalance(Container container, int inputFirst, int columns) {
        java.util.List<ItemStack> kinds = new java.util.ArrayList<>();
        java.util.List<java.util.List<Integer>> slots = new java.util.ArrayList<>();
        java.util.List<Integer> totals = new java.util.ArrayList<>();
        java.util.List<Integer> empty = new java.util.ArrayList<>();
        for (int column = 0; column < columns; column++) {
            int slot = inputFirst + column;
            ItemStack stack = container.getItem(slot);
            if (stack.isEmpty()) {
                empty.add(slot);
                continue;
            }
            int kind = -1;
            for (int k = 0; k < kinds.size(); k++) {
                if (ItemStack.isSameItemSameComponents(kinds.get(k), stack)) {
                    kind = k;
                    break;
                }
            }
            if (kind < 0) {
                kinds.add(stack.copyWithCount(1));
                slots.add(new java.util.ArrayList<>());
                totals.add(0);
                kind = kinds.size() - 1;
            }
            slots.get(kind).add(slot);
            totals.set(kind, totals.get(kind) + stack.getCount());
        }
        // Empty columns go, one at a time, to the kind with the most items per column.
        while (!empty.isEmpty()) {
            int best = -1;
            double bestShare = 1;
            for (int k = 0; k < kinds.size(); k++) {
                double share = (double) totals.get(k) / slots.get(k).size();
                if (share > bestShare) {
                    bestShare = share;
                    best = k;
                }
            }
            if (best < 0) {
                break;
            }
            slots.get(best).add(empty.removeFirst());
        }
        boolean changed = false;
        for (int k = 0; k < kinds.size(); k++) {
            java.util.List<Integer> own = slots.get(k);
            own.sort(null);
            int base = totals.get(k) / own.size();
            int rest = totals.get(k) % own.size();
            for (int i = 0; i < own.size(); i++) {
                int count = base + (i < rest ? 1 : 0);
                ItemStack now = container.getItem(own.get(i));
                if (now.getCount() != count || now.isEmpty()) {
                    container.setItem(own.get(i), kinds.get(k).copyWithCount(count));
                    changed = true;
                }
            }
        }
        if (changed) {
            container.setChanged();
        }
        return changed;
    }

    private InputDistribution() {
    }
}
