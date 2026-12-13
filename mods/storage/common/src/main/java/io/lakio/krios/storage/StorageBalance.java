package io.lakio.krios.storage;

import io.lakio.krios.storage.logic.TransferBudget;

/**
 * Storage and Logistics' balance knobs (ADR-018: a mod's content numbers
 * stay in the mod). Starting numbers, to adjust in play (ADR-052).
 */
public final class StorageBalance {

    /** The lines of a piece's filter. */
    public static final int FILTER_LINES = 9;

    /** Ticks between two visits of a Quantum Transceiver that moved something. */
    public static final int TRANSCEIVER_CADENCE_TICKS = 10;
    /** Ticks before a Quantum Transceiver that found nothing to move looks again. */
    public static final int TRANSCEIVER_IDLE_TICKS = 40;

    /** Ticks between two readings of the storage while a Storage Console is open; a click reads it at once. */
    public static final int CONSOLE_REFRESH_TICKS = 10;
    /**
     * The most bytes a Storage Console's contents take on the wire, under
     * the game's limit for one packet to a player (1 MiB), with room for
     * the rest of the packet: past it the least held are cut (ADR-058).
     */
    public static final int CONSOLE_PACKET_BUDGET_BYTES = 512 * 1024;

    /** Energy one item costs to move, before the server's energy_cost (ADR-053). */
    public static final int ENERGY_PER_ITEM = 1;

    /** A Storage Indexer's priority stays within this, on both sides of zero. */
    public static final int PRIORITY_LIMIT = 99;

    /** Items per second of a Quantum Transceiver by tier of the core (ADR-052); a hopper moves 2.5. */
    private static final int[] ITEMS_PER_SECOND = {8, 64, 512, TransferBudget.NO_LIMIT};

    private StorageBalance() {
    }

    /** The rate at a tier of the core, from 1; a tier past the table takes the last rate. */
    public static int itemsPerSecond(int tier) {
        return ITEMS_PER_SECOND[Math.max(1, Math.min(ITEMS_PER_SECOND.length, tier)) - 1];
    }
}
