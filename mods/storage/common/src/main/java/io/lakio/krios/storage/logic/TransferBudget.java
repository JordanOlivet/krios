package io.lakio.krios.storage.logic;

/**
 * How many items one visit of a Quantum Transceiver may move: the rate the
 * core's tier gives (ADR-052) and the energy the network gave (ADR-053).
 * A cost and an energy held are in one unit, whichever the caller counts
 * in; the piece counts in thousandths of E.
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

    /** The items {@code held} pays for, {@code wanted} at most; all of them when an item costs nothing. */
    public static int affordable(int wanted, long held, int costPerItem) {
        if (costPerItem <= 0) {
            return wanted;
        }
        return (int) Math.min(wanted, held / costPerItem);
    }

    /** What {@code items} cost: a long, since a rate with no limit times a cost passes an int. */
    public static long cost(int items, int costPerItem) {
        return (long) items * costPerItem;
    }

    /**
     * The whole units of energy to draw so that {@code wanted} items are
     * paid, {@code perUnit} of the cost's unit in one unit of energy (1000
     * for a cost in thousandths), with {@code held} already there. Rounded
     * up, never negative, and no more than an int holds.
     */
    public static int energyToDraw(int wanted, int costPerItem, long held, int perUnit) {
        long missing = cost(wanted, costPerItem) - held;
        if (missing <= 0) {
            return 0;
        }
        return (int) Math.min(Integer.MAX_VALUE, (missing + perUnit - 1) / perUnit);
    }
}
