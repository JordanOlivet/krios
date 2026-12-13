package io.lakio.krios.storage.client;

import io.lakio.krios.storage.console.ConsoleContents;
import io.lakio.krios.storage.menu.ConsoleMenu;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * The client's half of Storage's packets on Fabric (ADR-058), apart: Fabric
 * API's client networking names the game's client classes, which a
 * dedicated server does not have.
 */
public final class FabricClientNetworking {

    private FabricClientNetworking() {
    }

    static void register() {
        ClientPlayNetworking.registerGlobalReceiver(ConsoleContents.TYPE,
                (payload, context) -> ConsoleMenu.received(context.player(), payload));
    }

    public static void send(CustomPacketPayload payload) {
        ClientPlayNetworking.send(payload);
    }
}
