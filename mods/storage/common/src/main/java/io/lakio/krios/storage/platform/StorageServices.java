package io.lakio.krios.storage.platform;

import io.lakio.krios.core.platform.Services;
import io.lakio.krios.storage.platform.services.IInventoryAccess;

/** The platform services of this mod's own, loaded as core's are; registration goes through core's. */
public final class StorageServices {

    public static final IInventoryAccess INVENTORIES = Services.load(IInventoryAccess.class);

    private StorageServices() {
    }
}
