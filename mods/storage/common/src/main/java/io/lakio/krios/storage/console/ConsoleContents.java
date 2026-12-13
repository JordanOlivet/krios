package io.lakio.krios.storage.console;

import java.util.ArrayList;
import java.util.List;

import io.lakio.krios.storage.Constants;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

/**
 * What an open Storage Console shows, from the server to its player
 * (ADR-058): the storage's content as one entry per item, its slots and
 * what KOIOS says of it. Sent when the screen opens, then when it changes;
 * each sending has a revision, which a click names so the server knows
 * which list the player saw. The network's energy is no part of it: it
 * changes every tick, and goes as data values.
 */
public record ConsoleContents(int containerId, int revision, List<Entry> entries, int slotsUsed, int slots,
        ConsoleStatus status) implements CustomPacketPayload {

    /** One item the storage holds, and how many: the item is one, so its count is not a stack's. */
    public record Entry(ItemStack item, int count) {

        public static final StreamCodec<RegistryFriendlyByteBuf, Entry> STREAM_CODEC = StreamCodec.composite(
                ItemStack.STREAM_CODEC, Entry::item, ByteBufCodecs.VAR_INT, Entry::count, Entry::new);
    }

    public static final Type<ConsoleContents> TYPE = new Type<>(Constants.id("console_contents"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ConsoleContents> STREAM_CODEC = StreamCodec.of(
            (buffer, contents) -> {
                buffer.writeVarInt(contents.containerId);
                buffer.writeVarInt(contents.revision);
                buffer.writeVarInt(contents.entries.size());
                for (Entry entry : contents.entries) {
                    Entry.STREAM_CODEC.encode(buffer, entry);
                }
                buffer.writeVarInt(contents.slotsUsed);
                buffer.writeVarInt(contents.slots);
                buffer.writeVarInt(contents.status.ordinal());
            },
            buffer -> {
                int containerId = buffer.readVarInt();
                int revision = buffer.readVarInt();
                int size = buffer.readVarInt();
                List<Entry> entries = new ArrayList<>(Math.max(0, Math.min(size, 4096)));
                for (int i = 0; i < size; i++) {
                    entries.add(Entry.STREAM_CODEC.decode(buffer));
                }
                return new ConsoleContents(containerId, revision, entries, buffer.readVarInt(), buffer.readVarInt(),
                        ConsoleStatus.byIndex(buffer.readVarInt()));
            });

    /** Nothing yet: what the client shows until the first contents arrive. */
    public static ConsoleContents empty(int containerId) {
        return new ConsoleContents(containerId, -1, List.of(), 0, 0, ConsoleStatus.READY);
    }

    @Override
    public Type<ConsoleContents> type() {
        return TYPE;
    }
}
