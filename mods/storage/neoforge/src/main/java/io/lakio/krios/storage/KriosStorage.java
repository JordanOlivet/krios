package io.lakio.krios.storage;

import io.lakio.krios.core.platform.NeoForgeRegistrar;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(Constants.MOD_ID)
public class KriosStorage {

    public KriosStorage(IEventBus eventBus) {
        // init() fills the deferred registers; attach() hands them to the bus
        // before registry events fire.
        CommonClass.init();
        NeoForgeRegistrar.attach(eventBus, Constants.MOD_ID);
        // ADR-035: NeoForge fires this only where game tests are enabled, never in production.
        eventBus.addListener((net.neoforged.neoforge.event.RegisterGameTestsEvent event) -> {
            event.register(io.lakio.krios.storage.gametest.StorageGameTests.class);
            event.register(io.lakio.krios.storage.gametest.InventoryGameTests.class);
            event.register(io.lakio.krios.storage.gametest.TransportGameTests.class);
            event.register(io.lakio.krios.storage.gametest.PieceMenuGameTests.class);
        });
    }
}
