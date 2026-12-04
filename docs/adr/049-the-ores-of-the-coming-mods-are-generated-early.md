# ADR-049 — The ores of the coming mods are generated early, each with a use from its first release

**Date**: 2026-12-04 · **Status**: accepted · **Amends**: ADR-018, ADR-039

An ore added later never appears in the chunks a world already holds: the player of a world started today would have to travel to new land to find it. Krios's coming mods (Storage & Logistics, Technologies, Exo, Construct, Vehicles, Industry's tiers 3 and 4) will need materials of their own, and every week of play generates chunks without them. A registered block id is a contract that cannot be withdrawn without breaking saves, and an ore with no use disappoints the player who mines it.

- **Core generates the ores the coming mods need, before those mods exist.** It owns the ores (ADR-018), so it ships them in its next release.
- **Two ores, chosen by the user from the needs of the ecosystem map** (2026-12-04):
  - **Atlasium**, a structural metal for armor (Exo), tools (Technologies), vehicles and the machine frames of tiers 3 and 4. Overworld, stone and deepslate, Y −24 to 56; the chain of neurite: ore, raw, dust, ingot.
  - **Hyperion**, an energy crystal for force fields (Construct) and Industry's superconductor at tiers 3 and 4. Nether, in netherrack, rarer than quartz; the chain of chronite: ore, shard. It glows like chronite and neurite; Atlasium, a plain metal, does not.
- **Each ore has a use from its first release**, in a recipe of a mod already shipped: Atlasium ingots replace the iron of the drill head, Hyperion shards the nether bricks of the Magma Reactor (ADR-039's recipe). Both are tier 2 recipes: a world that started before them finds the ores in new chunks by the time it reaches tier 2. A GameTest holds the rule (`early_ores_each_have_a_use`).
- **No ore for a dimension the mod generates itself.** Krios: Void's dimensions will be new chunks whenever that mod ships, so their ores wait for it.
- **Only the overworld and the Nether.** Every player generates both early; the End comes late in a game, and an End ore gains little from being early.
- **No storage blocks yet.** Neurite has none either; they need no early generation and come with a use.
- Rejected: no new ore, chronite and neurite serving every mod. A storage crystal for Storage & Logistics was weighed and left out: neurite, the software axis, covers it.
- The names: Atlas carries the sky, Hyperion is the Titan of light, in the family of Koios. The user chose names without the `-ite` ending (Atlasium); Hyperion keeps the Titan's bare name, which reads as a crystal where `-ium` reads as a metal.
