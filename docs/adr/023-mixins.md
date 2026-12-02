# ADR-023 — Mixins: common, minimal, only where no loader API exists

**Date**: 2026-10-08 · **Status**: accepted

The Chrono Farmer must keep its zone's farmland moist. Topping moisture up on each pass left random dry blocks between passes (vanilla shows the moist texture only at moisture 7, and every random tick away from water decrements it). The robust fix is to make the zone count as near water: NeoForge has `FarmlandWaterManager` tickets, Fabric has nothing.

- **First mixin of the codebase**: `FarmBlockMixin` injects at the head of `FarmBlock.isNearWater` and answers true for soil inside a registered zone (`HydrationZones`, a v0 static per-level index like `KoiosNetwork`). It lives in the **common** mixin config — one behavior, both loaders, no divergent paths.
- **Rule for future mixins**: only when no loader API covers the need on both sides; common config by default; a HEAD inject or the narrowest injection point, never an overwrite; each one documents its reason in its Javadoc and is listed here.
- Rejected: NeoForge tickets + a Fabric-only mixin (two code paths for one behavior), and faster re-moisturizing passes (still flickers, costs scans).
