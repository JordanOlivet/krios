package io.lakio.krios.storage.logic;

/**
 * How many items one visit of a Quantum Transceiver may move: the rate the
 * core's tier gives (ADR-052) and the energy the network gave (ADR-053).
 */
public final class TransferBudget {

    /** The rate of the last tier: no limit. */
    public static final int NO_LIMIT = Integer.MAX_VALUE;

    private static final int TICKS_PER_SECOND = 20;

    private TransferBudget() {
    }

    /**
     * The items one visit moves at most, for a rate in items per second and
     * a visit every {@code cadenceTicks}; at least one, so a slow rate on a
     * short cadence still moves.
     */
    public static int itemsPerVisit(int itemsPerSecond, int cadenceTicks) {
        if (itemsPerSecond == NO_LIMIT) {
            return NO_LIMIT;
        }
        return Math.max(1, (int) ((long) itemsPerSecond * cadenceTicks / TICKS_PER_SECOND));
    }

    /** The items {@code energy} pays for, {@code wanted} at most; all of them when an item costs nothing. */
    public static int affordable(int wanted, int energy, int costPerItem) {
        if (costPerItem <= 0) {
            return wanted;
        }
        return Math.min(wanted, energy / costPerItem);
    }

    /** The energy {@code items} cost, capped where an int ends (a rate with no limit asks for the most). */
    public static int cost(int items, int costPerItem) {
        return (int) Math.min(Integer.MAX_VALUE, (long) items * costPerItem);
    }
}
