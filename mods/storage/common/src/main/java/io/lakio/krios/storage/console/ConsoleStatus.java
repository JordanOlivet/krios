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
    FULL,
    /** More than one packet holds: the most held are shown, the rest is cut (ADR-058). */
    TOO_MANY;

    private static final ConsoleStatus[] VALUES = values();

    public boolean fine() {
        return this == READY;
    }

    public Component line() {
        return Component.translatable("gui." + Constants.MOD_ID + ".console.status." + name().toLowerCase(Locale.ROOT));
    }

    /** The status the server names; a server of another version is refused at login, so an unknown one is a fault to log. */
    public static ConsoleStatus byIndex(int index) {
        if (index >= 0 && index < VALUES.length) {
            return VALUES[index];
        }
        Constants.LOG.warn("A Storage Console status the mod does not know came from the server ({}): shown as ready", index);
        return READY;
    }
}
