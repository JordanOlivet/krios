package io.lakio.krios.industry.integration.jei;

import io.lakio.krios.industry.Constants;
import io.lakio.krios.industry.machine.forge.PlasmaForgeMenu;
import io.lakio.krios.industry.machine.grinder.FractalGrinderMenu;
import io.lakio.krios.industry.machine.grinder.GrindingRecipe;
import io.lakio.krios.industry.machine.reactor.ThermalReactorMenu;
import io.lakio.krios.industry.registry.ModBlocks;
import io.lakio.krios.industry.registry.ModItems;
import io.lakio.krios.industry.registry.ModMenus;
import io.lakio.krios.industry.registry.ModRecipeTypes;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;

/**
 * JEI integration of Industry (optional, client-only; found by its
 * annotation on NeoForge and by the {@code jei_mod_plugin} entrypoint on
 * Fabric): the grinding category, and the machines as catalysts of the
 * vanilla categories they run (smelting for the Plasma Forge, fuels for
 * the Thermal Reactor), the Magma Reactor's lava category, each with a
 * transfer handler that moves a recipe's input into the open machine. The terminals' off-frame areas are core's
 * part.
 */
@JeiPlugin
public class KriosIndustryJeiPlugin implements IModPlugin {

    public static final RecipeType<RecipeHolder<GrindingRecipe>> GRINDING =
            RecipeType.createRecipeHolderType(Constants.id("grinding"));

    public static final RecipeType<io.lakio.krios.industry.integration.MagmaReactorDisplay> MAGMA_REACTOR =
            RecipeType.create(Constants.MOD_ID, "magma_reactor",
                    io.lakio.krios.industry.integration.MagmaReactorDisplay.class);

    private static final ResourceLocation UID = Constants.id("jei");

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new GrindingCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new MagmaReactorCategory(registration.getJeiHelpers().getGuiHelper(),
                registration.getJeiHelpers().getPlatformFluidHelper().bucketVolume()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null) {
            // A recipe for a material no installed mod brings is not listed (ADR-037).
            registration.addRecipes(GRINDING,
                    level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.GRINDING.get()).stream()
                            .filter(holder -> holder.value().available())
                            .toList());
        }
        registration.addRecipes(MAGMA_REACTOR,
                java.util.List.of(io.lakio.krios.industry.integration.MagmaReactorDisplay.LAVA));
        // Copying an Engram is a special crafting recipe viewers cannot list.
        registration.addIngredientInfo(ModItems.ENGRAM.get(),
                Component.translatable("gui.krios_industry.viewer.engram_info"));
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        IRecipeTransferHandlerHelper helper = registration.getTransferHelper();
        registration.addRecipeTransferHandler(new MachineTransferHandler<>(
                FractalGrinderMenu.class, ModMenus.FRACTAL_GRINDER.get(), GRINDING, helper), GRINDING);
        registration.addRecipeTransferHandler(new MachineTransferHandler<>(
                PlasmaForgeMenu.class, ModMenus.PLASMA_FORGE.get(), RecipeTypes.SMELTING, helper),
                RecipeTypes.SMELTING);
        registration.addRecipeTransferHandler(new MachineTransferHandler<>(
                ThermalReactorMenu.class, ModMenus.THERMAL_REACTOR.get(), RecipeTypes.FUELING, helper),
                RecipeTypes.FUELING);
        registration.addRecipeTransferHandler(new MachineTransferHandler<>(
                io.lakio.krios.industry.machine.magma.MagmaReactorMenu.class, ModMenus.MAGMA_REACTOR.get(),
                MAGMA_REACTOR, helper), MAGMA_REACTOR);
    }

    /** Blocks dragged from JEI's list onto the Mining Rig's filter window. */
    @Override
    public void registerGuiHandlers(mezz.jei.api.registration.IGuiHandlerRegistration registration) {
        registration.addGhostIngredientHandler(io.lakio.krios.industry.client.screen.QuantumMiningRigScreen.class,
                new RigFilterGhostHandler());
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalysts(GRINDING,
                ModBlocks.FRACTAL_GRINDER.get(), ModBlocks.FRACTAL_GRINDER_TIER2.get());
        registration.addRecipeCatalysts(RecipeTypes.SMELTING,
                ModBlocks.PLASMA_FORGE.get(), ModBlocks.PLASMA_FORGE_TIER2.get());
        registration.addRecipeCatalysts(RecipeTypes.FUELING,
                ModBlocks.THERMAL_REACTOR.get(), ModBlocks.THERMAL_REACTOR_TIER2.get());
        registration.addRecipeCatalysts(MAGMA_REACTOR, ModBlocks.MAGMA_REACTOR.get());
    }
}
