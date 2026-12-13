package io.lakio.krios.storage.console;

import io.lakio.krios.storage.Constants;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * A click in a Storage Console's grid, from the player to the server
 * (ADR-058): which entry of which list the player saw (its revision and
 * its index; -1 to put the stack in hand) and how. No item crosses the
 * wire: the server finds the entry in what it sent, so a heavy item never
 * makes the packet too large, and a client cannot name an item the storage
 * does not hold. An action the server does not know is dropped.
 */
public record ConsoleClick(int containerId, int revision, int index, int action) implements CustomPacketPayload {

    public static final Type<ConsoleClick> TYPE = new Type<>(Constants.id("console_click"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ConsoleClick> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ConsoleClick::containerId,
            ByteBufCodecs.VAR_INT, ConsoleClick::revision,
            ByteBufCodecs.VAR_INT, ConsoleClick::index,
            ByteBufCodecs.VAR_INT, ConsoleClick::action,
            ConsoleClick::new);

    public ConsoleClick(int containerId, int revision, int index, ConsoleAction action) {
        this(containerId, revision, index, action.ordinal());
    }

    @Override
    public Type<ConsoleClick> type() {
        return TYPE;
    }
}
