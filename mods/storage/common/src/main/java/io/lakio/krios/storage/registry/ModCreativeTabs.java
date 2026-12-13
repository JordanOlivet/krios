package io.lakio.krios.storage.registry;

import java.util.function.Supplier;

import io.lakio.krios.core.platform.Services;
import io.lakio.krios.storage.Constants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

public final class ModCreativeTabs {

    public static final Supplier<CreativeModeTab> MAIN = Services.REGISTRAR.register(
            BuiltInRegistries.CREATIVE_MODE_TAB, Constants.id("main"),
            () -> Services.REGISTRAR.createTabBuilder()
                    .title(Component.translatable("itemGroup." + Constants.MOD_ID))
                    .icon(() -> new ItemStack(ModItems.QUANTUM_TRANSCEIVER.get()))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.QUANTUM_TRANSCEIVER.get());
                        output.accept(ModItems.STORAGE_INDEXER.get());
                        output.accept(ModItems.STORAGE_CONSOLE.get());
                    })
                    .build());

    private ModCreativeTabs() {
    }

    public static void init() {
        // Forces static registration; called once from CommonClass.init().
    }
}
