package io.lakio.krios.core.registry;

import java.util.function.Supplier;

import io.lakio.krios.core.Constants;
import io.lakio.krios.core.platform.Services;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

public final class ModCreativeTabs {

    public static final Supplier<CreativeModeTab> MAIN = Services.REGISTRAR.register(
            BuiltInRegistries.CREATIVE_MODE_TAB, Constants.id("main"),
            () -> Services.REGISTRAR.createTabBuilder()
                    .title(Component.translatable("itemGroup." + Constants.MOD_ID))
                    .icon(() -> new ItemStack(ModItems.CHRONITE_SHARD.get()))
                    .displayItems((params, output) -> {
                        output.accept(ModBlocks.CHRONITE_ORE.get());
                        output.accept(ModBlocks.DEEPSLATE_CHRONITE_ORE.get());
                        output.accept(ModBlocks.NEURITE_ORE.get());
                        output.accept(ModBlocks.DEEPSLATE_NEURITE_ORE.get());
                        output.accept(ModItems.CHRONITE_SHARD.get());
                        output.accept(ModItems.RAW_NEURITE.get());
                        output.accept(ModItems.NEURITE_DUST.get());
                        output.accept(ModItems.NEURITE_INGOT.get());
                        output.accept(ModBlocks.ATLASIUM_ORE.get());
                        output.accept(ModBlocks.DEEPSLATE_ATLASIUM_ORE.get());
                        output.accept(ModItems.RAW_ATLASIUM.get());
                        output.accept(ModItems.ATLASIUM_DUST.get());
                        output.accept(ModItems.ATLASIUM_INGOT.get());
                        output.accept(ModBlocks.NETHER_HYPERION_ORE.get());
                        output.accept(ModItems.HYPERION_SHARD.get());
                        output.accept(ModItems.IRON_DUST.get());
                        output.accept(ModItems.GOLD_DUST.get());
                        output.accept(ModItems.COPPER_DUST.get());
                        output.accept(ModBlocks.NEURAL_CASING.get());
                        output.accept(ModBlocks.NEURAL_CONDUIT.get());
                        output.accept(ModBlocks.KOIOS_CORE.get());
                        output.accept(ModBlocks.FLUX_RESONATOR.get());
                        output.accept(ModItems.CALIBRATOR.get());
                        output.accept(ModItems.COMPUTE_CHIP.get());
                    })
                    .build());

    private ModCreativeTabs() {
    }

    public static void init() {
        // Forces static registration; called once from CommonClass.init().
    }
}
