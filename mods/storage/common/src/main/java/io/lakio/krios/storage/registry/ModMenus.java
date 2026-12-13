package io.lakio.krios.storage.registry;

import java.util.function.Supplier;

import io.lakio.krios.core.platform.Services;
import io.lakio.krios.storage.Constants;
import io.lakio.krios.storage.menu.ConsoleMenu;
import io.lakio.krios.storage.menu.IndexerMenu;
import io.lakio.krios.storage.menu.TransceiverMenu;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;

public final class ModMenus {

    public static final Supplier<MenuType<TransceiverMenu>> QUANTUM_TRANSCEIVER = register("quantum_transceiver",
            () -> Services.REGISTRAR.createMenuType(TransceiverMenu::new));

    public static final Supplier<MenuType<IndexerMenu>> STORAGE_INDEXER = register("storage_indexer",
            () -> Services.REGISTRAR.createMenuType(IndexerMenu::new));

    public static final Supplier<MenuType<ConsoleMenu>> STORAGE_CONSOLE = register("storage_console",
            () -> Services.REGISTRAR.createMenuType(ConsoleMenu::new));

    private ModMenus() {
    }

    public static void init() {
        // Forces static registration; called once from CommonClass.init().
    }

    // The registry holds MenuType<?>; the cast back to the concrete generic is
    // safe because we registered that exact instance.
    @SuppressWarnings("unchecked")
    private static <T extends AbstractContainerMenu> Supplier<MenuType<T>> register(String name, Supplier<MenuType<T>> factory) {
        Supplier<MenuType<?>> registered =
                Services.REGISTRAR.register(BuiltInRegistries.MENU, Constants.id(name), () -> factory.get());
        return () -> (MenuType<T>) registered.get();
    }
}
