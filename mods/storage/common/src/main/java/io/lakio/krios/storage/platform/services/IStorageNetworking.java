package io.lakio.krios.storage.platform.services;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/**
 * Sends Storage's packets through the loader's networking (ADR-058): Krios's
 * first, for the Storage Console only. Each loader registers the payloads
 * and their handlers in its entry points; this only sends.
 */
public interface IStorageNetworking {

    void sendToPlayer(ServerPlayer player, CustomPacketPayload payload);

    /** Client side only: the client's connection to its server. */
    void sendToServer(CustomPacketPayload payload);
}
