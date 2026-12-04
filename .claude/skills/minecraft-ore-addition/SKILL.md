---
name: minecraft-ore-addition
description: Use when adding a Krios ore, ore vein or c: ore tag.
category: minecraft-modding
---

# Adding an ore to a Krios mod

An ore is registered once in common, its worldgen is datapack JSON, and each loader only injects the placed feature into biomes. Never give an ore a loader-only path.

- Register the ore block and its raw, dust and ingot items through `IRegistrar`. Add the `c:` tags (`c:ores/<name>`, `c:raw_materials/<name>`, `c:dusts/<name>`, `c:ingots/<name>`), loot tables and smelting recipes as datapacks.
- Worldgen (configured and placed features) is common JSON. Biome injection is per loader: a `biome_modifier` JSON on NeoForge, `BiomeSelectors` (`foundInOverworld()`, `foundInTheNether()`) in the Fabric entry.
- A registered id is forever. Name it once. A world already generated gets the ore only in new chunks: say so in the release notes, and state which recipes need the new ore.
- Name the material with the user before coding. The user chose the ending: the proposal `-ite` was rejected for `Atlasium`. For a crystal, prefer a bare name (`Hyperion`, like Quartz) over `-ium`, which reads as a metal. Offer two options, let the user pick.
- Give each new ore a use in the same release: an ingredient of an existing recipe. Add the new item to that recipe's unlock advancement criteria so the recipe book shows it when the player gets it. A GameTest asserts that every early ore has a use.
- Textures: draft only the new files; never overwrite a texture the user polished (CLAUDE.md gotchas).
- An emissive overlay (`gen_ore_glow.py`) keeps its background on the exact vanilla netherrack palette. A retouched nether ore that adds a shade of its own makes that shade glow.
- Tests: `check_assets` for the registries; GameTests for tags, smelting, grinding and biome injection per loader (biome checks: see the global skill `minecraft-gametest-biome-features`); server acceptance counts the ores in a fresh world (see `references/ore-acceptance-count.md`); run the `upgrade` target, which loads a released world with the new ids (no list to edit there).
- Plan first: ids and worldgen are a contract (plan-before-code).
