# ADR-012 — Performance is a founding constraint

**Date**: 2026-09-20 · **Status**: accepted

Ultra-high performance is a product pillar, not an optimization pass. Rules applying to every mod in the ecosystem:

- **No per-tick, per-item work in hot paths** — machine logic computes batches arithmetically (extends ADR-006).
- **Idle costs nothing**: block entities never tick while idle — schedule wake-ups (next completion time) instead of polling every tick.
- **Zero allocation in hot paths**: no boxing, no streams, no lambda captures inside tick/render loops; reuse mutable state where the JVM cannot elide it.
- **Data-oriented where it counts**: prefer primitive arrays/flat structures over object graphs for per-machine runtime state.
- **Network discipline**: sync deltas, throttle block entity sync, never broadcast full state per tick.
- **Measured, not assumed**: profile with spark/JFR before each release; a feature that tanks TPS/FPS does not ship until fixed.
