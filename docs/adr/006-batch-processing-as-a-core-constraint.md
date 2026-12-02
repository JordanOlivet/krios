# ADR-006 — Batch processing as a core constraint

**Date**: 2026-09-20 · **Status**: accepted

Machine logic computes "N operations elapsed" arithmetically per tick (or lazily on interaction) instead of iterating per item. Extreme speeds are a headline feature; per-item ticking would melt servers and is forbidden from day one. The batch engine lives in `krios_core`.
