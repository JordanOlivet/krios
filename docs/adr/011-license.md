# ADR-011 — License: LGPL-3.0, code and assets alike

**Date**: 2026-09-20 · **Status**: accepted

- Whole ecosystem under **LGPL-3.0-or-later** (SPDX `LGPL-3.0-or-later`), one license for code and assets — no split terms to maintain.
- Effect: modpacks redistribute freely, addons link freely, forks/derivatives must stay open source. Same choice as AE2.
- Rejected: MIT (allows closed forks of original mechanics), GPL-3.0 (legal grey zone for third-party addons), ARR (blocks modpack redistribution).
- Root `LICENSE` (LGPL-3.0) + `LICENSE.GPL` (GPL-3.0, incorporated by reference — both must ship).
- TODO when build conventions solidify: bundle `LICENSE` into each built jar.
