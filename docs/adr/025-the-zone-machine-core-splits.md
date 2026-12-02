# ADR-025 — The zone-machine core splits: zone core, planting layer, direct clients

**Date**: 2026-10-09 · **Status**: accepted

The Quantum Lure, the third zone machine, plants nothing, scans no cells and paces itself on catch timers. The core extracted with the Cyclic Forester assumed plantables throughout (plant slots, plantables-first routing, voiding toggle, cell scan, forced growth).

- **`ZoneMachineBlockEntity`** keeps what every zone machine shares: the zone (behind the screen; edge per machine — tier-driven and resizable, or fixed), the ADR-022 wake chain (a machine supplies its work step, its next delay and its idle state), energy, the output buffer, faces, the module bay, KOIOS reporting and hologram sync. Its input area is generic: each machine declares how many input slots it has (zero allowed) and what they accept, and which module axes its bay takes.
- **`PlantingZoneBlockEntity`** carries the plant slots, the cell scan with its cursor and pass bookkeeping, Speed as forced random ticks, and the plantables-first routing with the warned voiding toggle. The Chrono Farmer and the Cyclic Forester extend it; their behavior does not change.
- **Direct clients** (the Quantum Lure first; the creature lines likely) extend the core and own their work model.
- Menus and terminals follow the same split (zone menu/screen base, planting menu/screen, per-machine work areas).
- Rejected: reusing the plant slots as a rod or input slot behind flags (routing and voiding logic would leak into machines with no plantables), and a separate non-zone base for the Lure (it still has a zone, a hologram and the zone pacing).

**Amended with the Breeding Pod (2026-10-09)**: the output buffer's size is declared per machine like the inputs, zero allowed — the Breeding Pod produces animals, not items. The core also offers push-only wakes (a non-empty buffer drains between work wakes) and an immediate wake on a module swap (user play-test calls on the Lure).

**Amended with the Harvest Pod (2026-10-13)**: the creature lines get their own layer, as the planting machines did. **`CreatureZoneBlockEntity`** extends the core and carries the three-block creature zone box, the animal scan grouped by species, the synced census (rendered by one shared Census annex panel on the terminals) and the time acceleration (Speed on animals). The Breeding Pod and the Harvest Pod extend it; the Reaper Array is expected to. Extracted at the second client (rule of two); the Breeding Pod's behavior, NBT keys and slot layout do not change.
