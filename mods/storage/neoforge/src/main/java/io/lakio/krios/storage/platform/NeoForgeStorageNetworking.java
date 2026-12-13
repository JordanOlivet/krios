package io.lakio.krios.storage.platform;

import io.lakio.krios.storage.console.ConsoleClick;
import io.lakio.krios.storage.console.ConsoleContents;
import io.lakio.krios.storage.menu.ConsoleMenu;
import io.lakio.krios.storage.platform.services.IStorageNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** Storage's packets on NeoForge (ADR-058): registered on the mod bus, handled on the game's thread. */
public class NeoForgeStorageNetworking implements IStorageNetworking {

    /** The protocol's version: a client and a server of another one are refused at login. */
    private static final String VERSION = "1";

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(VERSION);
        registrar.playToClient(ConsoleContents.TYPE, ConsoleContents.STREAM_CODEC,
                (payload, context) -> ConsoleMenu.received(context.player(), payload));
        registrar.playToServer(ConsoleClick.TYPE, ConsoleClick.STREAM_CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                ConsoleMenu.clicked(player, payload);
            }
        });
    }

    @Override
    public void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        PacketDistributor.sendToPlayer(player, payload);
    }

    @Override
    public void sendToServer(CustomPacketPayload payload) {
        PacketDistributor.sendToServer(payload);
    }
}
