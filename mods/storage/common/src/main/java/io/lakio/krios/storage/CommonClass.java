package io.lakio.krios.storage;

import io.lakio.krios.core.platform.Services;

public class CommonClass {

    // Shared bootstrap invoked by each loader entry point. Registration goes
    // through core's services (ADR-028): this mod has no platform layer of its own.
    public static void init() {
        Constants.LOG.info("{} initialized on {}", Constants.MOD_NAME, Services.PLATFORM.getPlatformName());
    }
}
