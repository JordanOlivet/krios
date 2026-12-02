# ADR-019 — Layered difficulty config: global in core, per-mod overrides

**Date**: 2026-10-01 · **Status**: accepted

Extends ADR-015 (mechanism untouched: per-world properties, decimals in file / permille ints in logic, lazy per-server cache, in-game editing per ADR-016). The **shared difficulty vocabulary** (`energy_cost`, `xp_rate`, later the yield curve) lives in core's `serverconfig/krios_core-server.properties` — the global layer. Each mod's own file may **override** any shared knob; an absent key means *inherit*. Mod-private knobs exist only in their mod's file.

- Resolution order: mod override → global → built-in default. The `scaled*` helpers move to core and resolve per calling mod.
- `/krios_core config <knob>` edits the global; `/krios_<mod> config <knob>` edits that mod's override, with an `inherit` action to drop it; displays always show the effective value and its origin.
- One knob turns the whole ecosystem for pack makers; full per-mod granularity stays available (the P3 trade-off dissolved, session 2026-10-01).
