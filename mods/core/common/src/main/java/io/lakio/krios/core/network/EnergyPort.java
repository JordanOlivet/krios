package io.lakio.krios.core.network;

/**
 * A network member that can contribute energy to the pool. The
 * implementation applies its own rate caps and side effects (wake-ups,
 * dirty flags) — the engine only aggregates (ADR-013: no balance here).
 */
public interface EnergyPort {

    /** Extract up to {@code max} from this member, returns what was taken. */
    int extractNetworkEnergy(int max);

    /** The same for a known requester: a member that keeps some of its energy for others says so here (ADR-059). */
    default int extractNetworkEnergy(int max, NetworkNode requester) {
        return extractNetworkEnergy(max);
    }

    /** Current buffer content, for pool diagnostics. */
    int storedNetworkEnergy();

    /** Buffer capacity, for pool diagnostics. */
    int networkEnergyCapacity();
}
