package io.lakio.krios.storage;

import io.lakio.krios.core.koios.CodexEntries;
import io.lakio.krios.core.platform.Services;
import io.lakio.krios.storage.piece.StoragePieces;
import io.lakio.krios.storage.registry.ModCreativeTabs;
import io.lakio.krios.storage.registry.ModItems;
import io.lakio.krios.storage.registry.ModMenus;

public class CommonClass {

    // Shared bootstrap invoked by each loader entry point. Registration goes
    // through core's services (ADR-028). Items before the tab (its icon) and
    // before the pieces, which name their item.
    public static void init() {
        ModItems.init();
        ModMenus.init();
        ModCreativeTabs.init();
        StoragePieces.init();
        // The Codex entry on logistics, after core's on the conduit its pieces sit on.
        CodexEntries.register(812, "gui." + Constants.MOD_ID + ".codex.logistics", 1, true);
        Constants.LOG.info("{} initialized on {}", Constants.MOD_NAME, Services.PLATFORM.getPlatformName());
    }
}
