package io.lakio.krios.industry.machine.module;

/**
 * A module's AXIS. The magnitude lives on the item as POINTS (design
 * 2026-10-01: Mk I = 1, Mk II = 2; a future "infinity" module is just an
 * absurd count) — every machine formula takes the per-axis point total,
 * so marks mix freely in the same slots. ENERGY (+25%/pt energy from the
 * same fuel) is accepted by reactors only; LURE and LUCK (a fishing rod's
 * enchantments as modules, ADR-024) by the Quantum Lure only; SILK_TOUCH
 * by the Quantum Mining Rig only; CHUNK_LOADING by every zone machine
 * (ADR-040, ADR-042). The last two are switches: one is enough.
 */
public enum ModuleType {
    SPEED,
    EFFICIENCY,
    YIELD,
    ENERGY,
    LURE,
    LUCK,
    SILK_TOUCH,
    CHUNK_LOADING;

    /** The three axes every processing machine takes (speed, efficiency, yield). */
    public boolean isProcessAxis() {
        return this == SPEED || this == EFFICIENCY || this == YIELD;
    }

    /** What every zone machine takes: the three process axes and chunk loading. */
    public boolean fitsZoneMachine() {
        return isProcessAxis() || this == CHUNK_LOADING;
    }
}
