package io.lakio.krios.storage.piece;

import java.util.Locale;

import io.lakio.krios.storage.Constants;
import net.minecraft.network.chat.Component;

/**
 * What a Quantum Transceiver says of itself (the design's "Diagnosis"): one
 * line, KOIOS's voice in its screen and the Calibrator's hint. It works, or
 * it says why it does not.
 */
public enum TransceiverStatus {
    WORKING,
    /** Nothing to move: the source is empty of what the filter names. */
    IDLE,
    OFF,
    /** No valid network: no formed core, or two. */
    NO_CORE,
    NO_ENERGY,
    /** The block it faces shows no inventory on that side: none, or a face closed to items by hand. */
    NO_INVENTORY,
    /** An input with no filter draws nothing. */
    FILTER_EMPTY,
    /** No Storage Indexer on the network accepts the item. */
    NO_STORAGE,
    STORAGE_FULL,
    /** The block an input pushes to takes none of it: it is full, or takes other items on that side. */
    TARGET_FULL;

    public static final TransceiverStatus[] VALUES = values();

    /** True while it moves items: the voice line is cyan, amber otherwise. */
    public boolean working() {
        return this == WORKING;
    }

    public Component line() {
        return Component.translatable("gui." + Constants.MOD_ID + ".transceiver.status." + name().toLowerCase(Locale.ROOT));
    }

    public static TransceiverStatus byIndex(int index) {
        return index >= 0 && index < VALUES.length ? VALUES[index] : IDLE;
    }
}
