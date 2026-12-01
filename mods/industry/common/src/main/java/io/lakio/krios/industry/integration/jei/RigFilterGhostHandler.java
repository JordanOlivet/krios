package io.lakio.krios.industry.integration.jei;

import java.util.List;
import java.util.Optional;

import io.lakio.krios.industry.client.screen.QuantumMiningRigScreen;
import mezz.jei.api.gui.handlers.IGhostIngredientHandler;
import mezz.jei.api.ingredients.ITypedIngredient;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;

/**
 * A block dragged from JEI's list onto the Mining Rig's filter window joins
 * its list of brought-in blocks (a ghost ingredient: nothing leaves the
 * inventory). The target is the window's list, while the window is open.
 */
final class RigFilterGhostHandler implements IGhostIngredientHandler<QuantumMiningRigScreen> {

    @Override
    public <I> List<Target<I>> getTargetsTyped(QuantumMiningRigScreen gui, ITypedIngredient<I> ingredient,
            boolean doStart) {
        Rect2i area = gui.filterDropArea();
        Optional<ItemStack> stack = ingredient.getItemStack();
        if (area == null || stack.isEmpty() || !(stack.get().getItem() instanceof BlockItem)) {
            return List.of();
        }
        ItemStack block = stack.get();
        return List.of(new Target<I>() {
            @Override
            public Rect2i getArea() {
                return area;
            }

            @Override
            public void accept(I dropped) {
                gui.dropOnFilter(block);
            }
        });
    }

    @Override
    public void onComplete() {
    }
}
