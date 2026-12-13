package io.lakio.krios.storage.console;

import java.util.Locale;

import io.lakio.krios.storage.Constants;
import net.minecraft.network.chat.Component;

/** What KOIOS says of the storage in a Storage Console's voice line. */
public enum ConsoleStatus {
    READY,
    /** No valid network: nothing to show, nothing taken or put. */
    NO_CORE,
    /** No Storage Indexer on the network. */
    NO_STORAGE,
    /** The pool is empty: taking out still works, putting in waits (ADR-053). */
    NO_ENERGY,
    FULL;

    private static final ConsoleStatus[] VALUES = values();

    public boolean fine() {
        return this == READY;
    }

    public Component line() {
        return Component.translatable("gui." + Constants.MOD_ID + ".console.status." + name().toLowerCase(Locale.ROOT));
    }

    public static ConsoleStatus byIndex(int index) {
        return index >= 0 && index < VALUES.length ? VALUES[index] : READY;
    }
}
