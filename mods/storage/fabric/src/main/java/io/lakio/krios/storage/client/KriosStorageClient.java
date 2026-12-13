package io.lakio.krios.storage.client;

import io.lakio.krios.storage.client.screen.ConsoleScreen;
import io.lakio.krios.storage.client.screen.IndexerScreen;
import io.lakio.krios.storage.client.screen.TransceiverScreen;
import io.lakio.krios.storage.registry.ModMenus;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.gui.screens.MenuScreens;

public class KriosStorageClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        MenuScreens.register(ModMenus.QUANTUM_TRANSCEIVER.get(), TransceiverScreen::new);
        MenuScreens.register(ModMenus.STORAGE_INDEXER.get(), IndexerScreen::new);
        MenuScreens.register(ModMenus.STORAGE_CONSOLE.get(), ConsoleScreen::new);
        FabricClientNetworking.register();
    }
}
