package io.lakio.krios.storage;

import io.lakio.krios.core.platform.Services;
import io.lakio.krios.storage.piece.StoragePieces;
import io.lakio.krios.storage.registry.ModCreativeTabs;
import io.lakio.krios.storage.registry.ModItems;

public class CommonClass {

    // Shared bootstrap invoked by each loader entry point. Registration goes
    // through core's services (ADR-028). Items before the tab (its icon) and
    // before the pieces, which name their item.
    public static void init() {
        ModItems.init();
        ModCreativeTabs.init();
        StoragePieces.init();
        Constants.LOG.info("{} initialized on {}", Constants.MOD_NAME, Services.PLATFORM.getPlatformName());
    }
}
