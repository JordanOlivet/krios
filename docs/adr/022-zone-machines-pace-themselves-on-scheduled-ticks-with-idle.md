# ADR-022 — Zone machines pace themselves on scheduled ticks with idle backoff

**Date**: 2026-10-08 · **Status**: accepted

Zone machines (Chrono Farmer first; Cyclic Forester, Quantum Lure, creature lines next) must watch the world: crop growth rides random ticks nobody can observe, so "wake on input" (ADR-012) alone cannot drive them. Extending ADR-017, their only clock is the vanilla scheduler:

- **No ticker, ever.** Each `scheduleTick` wake processes a bounded batch of zone cells (a cursor sweeping the zone), then reschedules itself.
- **Idle backoff**: a full pass with nothing to do stretches the delay (order of 20 → 200 ticks, knobs in balance constants); the first action found restores the fast pace.
- **True stop** (no reschedule) when work is impossible, not merely absent: output buffer full, no energy, or a zone with no workable cell. The chain re-enters from player actions and state changes (item extracted, energy received, configuration edited) — never from chunk load (ADR-017); persisted pending ticks cover reloads.
- `LIT` means "working" (visual), no longer "ticker attached".
- Cells in unloaded chunks are skipped, never force-loaded.

Cost: one persisted, allocation-free scheduled tick per zone machine. Rejected: an always-on ticker scanning the zone (ADR-012), and a global zone-scan manager (same semantics, more code, not persisted).

**Amended at implementation (2026-10-08)**: the only true stop is a **full output buffer**. "No energy" cannot stop the chain — a reactor paused on a full buffer never pushes, so a stopped, starving machine would deadlock; it backs off and keeps pulling at each wake (the pull relights the producers). "No workable cell" cannot stop it either — nothing notifies the machine when the player tills its zone. Both ride the idle backoff. Shipped numbers: 10 ticks after a wake that acted, 100 after a wake with nothing to do; at most 4 x effective-tier speed factor actions per wake.
