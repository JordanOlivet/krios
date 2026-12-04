# Counting ores over RCON

Used by `tools/acceptance/ore_generation.py` (server acceptance, core phase).

- Force-load the four chunks of the test area in the target dimension (`forceload add 0 0 31 31`), then wait until `if loaded` answers passed for each chunk.
- For each ore, `fill <x1> <y1> <z1> <x2> <y2> <z2> <filler> replace krios_core:<block>` over each chunk. The output `filled N block(s)` is the count. The filler is stone in the overworld and netherrack in the Nether; the world is thrown away afterwards.
- The Y range is the one of the ore's placed feature in its worldgen JSON; keep the table in the script in step with those JSONs.
- Deepslate variants count with the ore they belong to.
