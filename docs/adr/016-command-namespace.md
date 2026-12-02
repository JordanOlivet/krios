# ADR-016 — Command namespace: canonical root = modid, diegetic aliases

**Date**: 2026-09-29 · **Status**: accepted

User-facing commands root at the modid — `/krios_industry config`, `/krios_industry koios <info|xp|level|energy>` — so a player who knows the mod's name can discover them by completion; lore names are not an interface. Short diegetic aliases are allowed on top when they carry flavor: `/koios ...` stays as an alias of the KOIOS subtree only (talking to the AI; `config` is a mod knob, not a core one, and is not aliased). Every Krios mod follows the same shape.

- Deferred: a shared `/krios <mod> ...` ecosystem root once a second mod ships — Brigadier merges same-name literals, so each mod can graft its section; permission checks must then sit on the mod-section nodes, not the shared root.
