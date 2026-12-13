package io.lakio.krios.storage;

import net.fabricmc.api.ModInitializer;

public class KriosStorage implements ModInitializer {

    @Override
    public void onInitialize() {
        CommonClass.init();
        // ADR-058: the Storage Console's packets.
        io.lakio.krios.storage.platform.FabricStorageNetworking.registerCommon();
    }
}
