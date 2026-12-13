package io.lakio.krios.storage.console;

import io.lakio.krios.storage.Constants;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

/**
 * A click in a Storage Console's grid, from the player to the server
 * (ADR-058): what to take (the item shown, empty to put the stack in hand)
 * and how. The server checks everything: the menu open, the items there.
 */
public record ConsoleClick(int containerId, ItemStack model, ConsoleAction action) implements CustomPacketPayload {

    public static final Type<ConsoleClick> TYPE = new Type<>(Constants.id("console_click"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ConsoleClick> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ConsoleClick::containerId,
            ItemStack.OPTIONAL_STREAM_CODEC, ConsoleClick::model,
            ByteBufCodecs.VAR_INT.map(ConsoleAction::byIndex, ConsoleAction::ordinal), ConsoleClick::action,
            ConsoleClick::new);

    @Override
    public Type<ConsoleClick> type() {
        return TYPE;
    }
}
