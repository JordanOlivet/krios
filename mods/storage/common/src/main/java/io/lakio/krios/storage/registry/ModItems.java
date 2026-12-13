package io.lakio.krios.storage.registry;

import java.util.function.Supplier;

import io.lakio.krios.core.platform.Services;
import io.lakio.krios.storage.Constants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

/** The pieces as items (ADR-050): what the player holds, sets on a conduit and gets back. */
public final class ModItems {

    public static final Supplier<Item> QUANTUM_TRANSCEIVER = register("quantum_transceiver",
            () -> new Item(new Item.Properties()));

    public static final Supplier<Item> STORAGE_INDEXER = register("storage_indexer",
            () -> new Item(new Item.Properties()));

    public static final Supplier<Item> STORAGE_CONSOLE = register("storage_console",
            () -> new Item(new Item.Properties()));

    private ModItems() {
    }

    public static void init() {
        // Forces static registration; called once from CommonClass.init().
    }

    private static Supplier<Item> register(String name, Supplier<Item> factory) {
        return Services.REGISTRAR.register(BuiltInRegistries.ITEM, Constants.id(name), factory);
    }
}
