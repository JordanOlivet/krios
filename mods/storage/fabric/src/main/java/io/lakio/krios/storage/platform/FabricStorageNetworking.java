package io.lakio.krios.storage.platform;

import io.lakio.krios.storage.console.ConsoleClick;
import io.lakio.krios.storage.console.ConsoleContents;
import io.lakio.krios.storage.menu.ConsoleMenu;
import io.lakio.krios.storage.platform.services.IStorageNetworking;
import io.lakio.krios.storage.client.FabricClientNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/**
 * Storage's packets on Fabric (ADR-058). The payloads and the server's
 * receiver are registered by the main entry point, the client's receiver
 * by the client's (FabricClientNetworking); Fabric API runs both on the
 * game's thread.
 */
public class FabricStorageNetworking implements IStorageNetworking {

    public static void registerCommon() {
        PayloadTypeRegistry.playS2C().register(ConsoleContents.TYPE, ConsoleContents.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(ConsoleClick.TYPE, ConsoleClick.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ConsoleClick.TYPE,
                (payload, context) -> ConsoleMenu.clicked(context.player(), payload));
    }

    @Override
    public void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        ServerPlayNetworking.send(player, payload);
    }

    /** Only the client calls it: the call reaches a client class, which a dedicated server never loads. */
    @Override
    public void sendToServer(CustomPacketPayload payload) {
        FabricClientNetworking.send(payload);
    }
}
