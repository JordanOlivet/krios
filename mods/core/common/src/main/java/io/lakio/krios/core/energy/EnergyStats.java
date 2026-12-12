package io.lakio.krios.core.energy;

/**
 * Live energy accounting a machine exposes for diagnostics (Calibrator,
 * KOIOS alerts). Machine-side, not engine-side: the network engine stays
 * balance-free (ADR-013), consumers of the graph do the bookkeeping.
 */
public interface EnergyStats {

    /** Current demand while working, in E/t (0 while idle). */
    int energyDrawPerTick();

    /** Current production while running, in E/t (0 while idle). */
    int energySupplyPerTick();

    /** E actually consumed on the last work tick (0 while idle or starved). */
    int energyConsumedPerTick();

    /** Working, but the last tick's energy consume failed (frozen machine). */
    boolean energyStarved();

    int energyStored();

    int energyCapacity();

    /**
     * False for a reserve energy only passes through (the KOIOS core's
     * generator, a Flux Resonator): it counts in the diagnostic's totals
     * and stays out of the energy health KOIOS reads, which is about the
     * machines' buffers. Such a reserve is often empty with nothing wrong.
     */
    default boolean isMachineBuffer() {
        return true;
    }
}
