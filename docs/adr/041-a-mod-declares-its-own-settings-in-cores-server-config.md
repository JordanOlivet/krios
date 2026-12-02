# ADR-041 — A mod declares its own settings in core's server config

**Date**: 2026-12-01 · **Status**: accepted · **Amends**: ADR-015 (the per-world server config held only the difficulty multipliers) · **Built in**: the Mining Rig's fourth PR (ADR-040)

The Mining Rig needed two server settings that are not multipliers: the longest side of a zone, and a list of whole mods whose blocks it never mines (ADR-040). ADR-015's config knew only permille multipliers, and ADR-019's per-mod overrides are not built.

- **A Krios mod declares its settings at init** through core's `KriosConfig`: a whole number in a range (`registerInt`) or a list of names (`registerList`). They live in the same file, `serverconfig/krios_core-server.properties` (a list comma separated), and the same command: `/krios_core config <id> <value>`, a list set as `a,b,c` or `none`. A file written before a mod declared its settings gets them added on the next load.
- **Core stays ignorant of the mods**: it holds the settings in declaration order and refuses an id taken twice; the mod keeps the handles (Industry's `IndustryConfig`).
- **The client learns a value through its menu's data** when a screen needs it (the zone map's side limit), no packet.
- Rejected: one file per mod (ADR-019's shape, more machinery for two settings), loader config APIs (ADR-015), string settings in general (a list of ids is the only need).
