---
name: minecraft-common-tags
description: Use when a Krios ore misses c:ores or c:ore_rates tags.
category: minecraft-modding
---

# Minecraft common tags

A Krios block or item that other mods should recognise carries its `c:` tags in BOTH registries: a block tag under `data/c/tags/block/` and an item tag under `data/c/tags/item/`. A block with only an item tag, or with none, is invisible to block-side consumers such as miners and filters.

- Ores: `c:ores` holds the per-ore tag (`c:ores/chronite`, `c:ores/neurite`). Each ore also goes in `c:ores_in_ground/stone` or `c:ores_in_ground/deepslate` by its variant, and in `c:ore_rates/singular` when its loot table drops one item before Fortune.
- Pick the rate tag from the loot table (`loot_table/blocks/*.json`, look at `ore_drops` and `apply_bonus`), never by guess.
- Parent tags reference children with `#`: `c:ores` values are `"#c:ores/chronite"`, `"#c:ores/neurite"`.
- Cover it with a core GameTest that asserts each block with `is(TagKey)` and each item stack with `is(TagKey)`, for both variants. Prove it can fail as in minecraft-mod-tests.
- Never rely on a `c:` tag that Fabric API 0.109 lacks without shipping it (core ships `c:ores/vanilla-metal`, ADR-037).
