# R-9 — Core's future ores

## Plan (validated by the user, 2026-12-04)

- **Goal**: generate from Core's next release the ores the coming mods will need, Atlasium (Overworld) and Hyperion (Nether), each used in a tier 2 recipe of Industry.
- **Approach**: core registers the blocks and items, their `c:` tags, loot tables, smelting, worldgen (configured and placed features, biome injection on both loaders: a biome modifier on NeoForge, `BiomeModifications` on Fabric), Hyperion's emissive overlay. Industry grinds both (ore and raw Atlasium into 2 dusts, Hyperion ore into 2 shards, ADR-037/038); Atlasium ingots replace the iron of the drill head, Hyperion shards the nether bricks of the Magma Reactor. ADR-049 records the rule.
- **Tests**: static (`check_assets`), GameTests (the tags, the smelting, the biome injection on each loader, the grinding, the two recipes), end-to-end (the server tool counts the new ores in a new world, overworld and Nether; its `upgrade` target since ids are added).
- **Risks**: a registered id is forever; a world already played must find the ores in new chunks before crafting the drill head or the Magma Reactor (to say in the release notes); the veins' frequency is a first guess.
- **Textures**: drafts generated for the new files only, the hand-polished ones untouched; the user polishes them in Aseprite.

## The choices, with the user

- Needs kept: a structural metal (Exo, Technologies, Vehicles, frames of tiers 3-4) and an energy crystal (Construct, the superconductor of tiers 3-4). A storage crystal for Storage & Logistics was left out: neurite covers it. Krios: Void's dimensions are generated new, so its ores wait for it.
- Dimensions: the overworld and the Nether, which every player generates early. The End comes late.
- First use: an ingredient of an existing Industry recipe, so no new item or machine comes before its design.
- Names: Claude proposed Atlasite and Hyperionite; the user preferred an ending other than `-ite`: **Atlasium**. For the crystal, the user hesitated with Hyperionium and asked for Claude's view: `-ium` reads as a metal, while this one gives shards, so the bare name **Hyperion** (as Quartz or Amethyst). Accepted with the plan.

## Done

- Two extractions first, with no change of behavior: the grinding material tests leave `IndustryGameTests` (584 lines, the new test would have passed 600) for `MaterialGameTests`; the ore count of the server tool's core phase leaves `server_acceptance.py` (over the threshold) for `ore_generation.py`, each ore's dimension, blocks and range as data.
- Core: `atlasium_ore`, `deepslate_atlasium_ore`, `raw_atlasium`, `atlasium_dust`, `atlasium_ingot`, `nether_hyperion_ore`, `hyperion_shard`; their `c:` tags (`ores`, `ores_in_ground` with a new `netherrack`, `ore_rates/singular`, `dusts`, `ingots`, `raw_materials`), loot tables with Fortune and Silk Touch, smelting and blasting with their recipe book unlocks, English and French names. Atlasium veins: size 7, 5 a chunk, trapezoid Y −24 to 56 (vanilla iron's middle band). Hyperion veins: size 6, 6 a chunk, uniform from 10 above the bottom to 10 below the top, in netherrack only (vanilla quartz: size 14, 16 a chunk). The Nether ore is added at the `underground_ores` step on both loaders, so their feature order matches.
- The storage blocks of the plan (`atlasium_block`, `raw_atlasium_block`, `hyperion_block`) were left out while coding: neurite has none, and a block needs no early generation (ADR-049).
- Industry: Atlasium ore and raw Atlasium grind into 2 dusts, Hyperion ore into 2 shards; the drill head takes `c:ingots/atlasium` where it took iron, the Magma Reactor Hyperion shards where it took nether bricks; both recipes now show in the recipe book on the new item too.
- Textures: drafts written by a one-off script from `gen_textures.py`'s helpers (vanilla stone, deepslate and, extracted from the 1.21.1 client jar, netherrack under the veins), refusing to overwrite any file; Hyperion's `_glow` overlay by `gen_ore_glow.py`, which now reads a nether ore's background as the vanilla netherrack palette (its chroma rule would take all of netherrack). The four existing overlays came out byte for byte the same.

## Verified

- `uv run tools/check.py`: 8 steps passed.
- `uv run tools/acceptance/gametest.py --core`: Industry 48 tests on NeoForge and on Fabric, core alone 7 on each.
- Each new test seen failing once, in one run with a bug planted for each (then the files restored): `krios_ores_generate_in_their_dimension` (NeoForge without its Nether modifier: "nether_wastes does not generate hyperion_ore"; Fabric without the Atlasium line: "plains does not generate atlasium_ore"), `krios_ores_carry_the_common_ore_tags` (deepslate Atlasium out of its tag), `metal_dusts_smelt_into_their_ingots` (the dust's blasting recipe removed), `ores_grind_straight_into_dusts` (the Atlasium ore recipe removed), `early_ores_each_have_a_use` (the recipes not changed yet).
- The biome test's first form failed on Fabric for chronite too: Fabric's `foundInOverworld()` selects the biomes the dimension's generator can make, and the game test world never makes `mushroom_fields`. The test now walks the biomes each dimension of the world generates, which is what a player meets on both loaders.
- `uv run tools/acceptance/server_acceptance.py all --build`: 0 failed check on the dev servers, the production jars, core alone and the upgrade from 0.1.0. In core alone, on both loaders, the four ores generate in the four chunks counted, Hyperion in the Nether's.

## Review

An agent without this session's context reviewed the diff against the rules. Fixed:

- Industry's floor on Core (`krios_core_version`, 0.2.0) would let its next release run on a Core without the new items: the Magma Reactor's recipe would not load, the drill head could not be crafted. The floor is also the composite build's coordinate and follows Core's version, a release decision: `STATUS.md` says Industry's next release needs the next Core, released first, and the floor raised to it.
- Stale design lines (the drill head's iron in the names section, the recipe book triggers of both recipes) and ADR-049 now marks ADR-039 as amended.
- `early_ores_each_have_a_use` also checks that the old ingredient is gone (seen failing with iron put back beside Atlasium in the drill head).
- `gen_ore_glow.py` says that a retouched nether ore must keep the seven netherrack colors, or its new shade glows.

Left as they are: no test of the raw Atlasium and Hyperion ore furnace recipes, nor of the loot tables (as for chronite and neurite; `check_assets.py` checks their references); `ore_generation.py` repeats the fill count and the chunk wait of `server_acceptance.py` (second copies, and importing them back would be circular); the new item keys of the lang files sit after the Calibrator's keys, where the insertion found the last item key.

## Not verified

- The new ores in a client: their textures, the Hyperion glow, the recipe book. A manual look in game is the next step (no client scenario places them).
- The veins' frequency in play: the counts only prove that the ores generate.
