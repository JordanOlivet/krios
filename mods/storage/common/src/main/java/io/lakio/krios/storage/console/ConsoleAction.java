package io.lakio.krios.storage.console;

import org.jetbrains.annotations.Nullable;

/** What a click in a Storage Console's grid asks. */
public enum ConsoleAction {
    /** Left click, empty hand: a stack of the item into the hand. */
    TAKE_STACK,
    /** Right click, empty hand: half a stack into the hand. */
    TAKE_HALF,
    /** Shift click: a stack into the inventory, what fits. */
    TAKE_TO_INVENTORY,
    /** Left click with a stack in hand: all of it into the storage. */
    PUT_ALL,
    /** Right click with a stack in hand: one item of it into the storage. */
    PUT_ONE;

    private static final ConsoleAction[] VALUES = values();

    /** The action the wire names, or null for an index no version of the mod sends. */
    @Nullable
    public static ConsoleAction byIndex(int index) {
        return index >= 0 && index < VALUES.length ? VALUES[index] : null;
    }

    public boolean puts() {
        return this == PUT_ALL || this == PUT_ONE;
    }
}
