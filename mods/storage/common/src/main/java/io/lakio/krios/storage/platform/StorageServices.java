package io.lakio.krios.storage.platform;

import io.lakio.krios.core.platform.Services;
import io.lakio.krios.storage.platform.services.IInventoryAccess;
import io.lakio.krios.storage.platform.services.IStorageNetworking;

/** The platform services of this mod's own, loaded as core's are; registration goes through core's. */
public final class StorageServices {

    public static final IInventoryAccess INVENTORIES = Services.load(IInventoryAccess.class);
    public static final IStorageNetworking NETWORKING = Services.load(IStorageNetworking.class);

    private StorageServices() {
    }
}
