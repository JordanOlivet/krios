# ADR-052 — Logistics hangs on KOIOS: a formed core required, from tier 1, the core's tier sets the rate

**Date**: 2026-12-05 · **Status**: accepted · **Amends**: ADR-018

ADR-018 made the KOIOS tiers the progression spine and named cable transport "a core tier 2 unlock, shipped by storage". Since then the user decided that Storage & Logistics serves any base, including one built on other mods, with no Krios machine (2026-12-04). A core gains its XP from Krios machines, so such a base has no source of XP, and the gate had to be thought again. Settled with the user at the design session of 2026-12-05.

- **The first pillar of Storage & Logistics is "KOIOS is the brain".** It decides when two good ideas conflict.
- **A formed KOIOS core is required.** Without a valid network (no core, or two cores), nothing moves. A base built on other mods crafts its core at the tier it wants: this is what the craftable cores are for, and their recipes take nothing but vanilla's and Core's materials.
- **Logistics opens at tier 1.** ADR-018's "cable transport = a core tier 2 unlock" is withdrawn: for a base with no Krios machine, tier 1 would be a craft cost with no use.
- **The tier of the core sets the rate of a Node, and a Node has no tier.** A Node is one item forever, with no kit. ADR-020's lines of tiers are for machines. Starting numbers, per Node: 8, 64 and 512 items per second at tiers 1 to 3, no limit at tier 4, to adjust in play.
- **Moving or storing an item gives no XP.** Two chests exchanging items in a loop would be an XP farm. XP will come from the operations that produce something, with autocrafting.
- Rejected: transport with no core at a base rate, the core improving it (the doctrine of "vanilla parity when disconnected"; Claude's recommendation). A mod that KOIOS does not change. Tier 2 as planned. Nodes as a line of tiers improved by kit (recipes and kits per tier, a Node to improve one by one across a base). Features unlocked by tier (basic functions locked frustrate). XP per kind of item moved, under the diversity window (a balance to set at once, and a loop with many kinds of items stays exploitable).
