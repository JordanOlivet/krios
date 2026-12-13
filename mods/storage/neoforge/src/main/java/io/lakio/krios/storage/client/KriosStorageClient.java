package io.lakio.krios.storage.client;

import io.lakio.krios.storage.Constants;
import io.lakio.krios.storage.client.screen.ConsoleScreen;
import io.lakio.krios.storage.client.screen.IndexerScreen;
import io.lakio.krios.storage.client.screen.TransceiverScreen;
import io.lakio.krios.storage.registry.ModMenus;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class KriosStorageClient {

    private KriosStorageClient() {
    }

    @SubscribeEvent
    public static void onRegisterScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.QUANTUM_TRANSCEIVER.get(), TransceiverScreen::new);
        event.register(ModMenus.STORAGE_INDEXER.get(), IndexerScreen::new);
        event.register(ModMenus.STORAGE_CONSOLE.get(), ConsoleScreen::new);
    }
}
