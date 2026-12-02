# ADR-040 — The Quantum Mining Rig: a detached zone, a filter, chunk loading as a module

**Date**: 2026-11-30 · **Status**: accepted (design; nothing is built yet) · **Amends**: the zone machines' "never force-load" rule (design roadmap 2026-10-06, ADR-022), ADR-015 (the server config gains keys that are not multipliers), the roadmap's Mining Rig line and its three open questions · **Design**: `docs/mods/01-industry-design.md`, "Quantum Mining Rig"

The second line born at tier 2 (ADR-020). The roadmap left three questions open at build time (fluids, protected blocks, buffer size); a grilling session with the user answered them and settled what the roadmap had not seen: the zone, the filter and the loading of chunks.

- **It mines its whole volume, or only what a filter names.** No filter: every breakable block. A filter: the matching blocks, the rock stays. The output's logistics is the player's; the machine pauses on a full **18-slot buffer**.
- **The tier brings speed, not area**: the zone core's action budget, 16 / 32 / 64 blocks per second at tier 2 / 3 / 4, and the module slots of the machine tier. Off the network or on a tier 1 core, 8 blocks per second. Every dimension.
- **The zone is detached from the block** and set with the Calibrator, sneak only: sneak-click the Rig to link, a block for corner A then B, the air to unlink; the blueprint toggle is paused while linked. A hint on screen names the gestures (the first HUD element). The terminal shows the numbers and nudges each side and both heights. **No Ctrl gesture and no typed filter**: both need a custom packet, and the project has none.
- **Zone limits live in the server config**, the same at every tier: longest side 256, distance to the Rig 256.
- **Chunk by chunk, top down, on order**: a [Start] button that becomes [Pause/Stop]; editing the zone or the filter pauses. At the end it waits for the chunks that were never loaded, then reads "done".
- **Protection**: unbreakable blocks and Krios blocks are never mined (code); a block tag `krios_industry:mining_rig_protected`, empty as shipped; a list of whole mods in the server config (tags have no wildcards); **every block is broken in the placer's name through `IFakePlayers`**, so claim mods can refuse, the cost of that check measured at build. Blocks with an inventory are mined and their content caught into the buffer. The zone survey flags the blocks that drop nothing.
- **The filter is picked from a survey of the zone**: the tags of the blocks present in the loaded chunks, read from the chunk palettes, shown as a tree (`c:` roots first, sub-tags, blocks as leaves), every line checkable.
- **Fluids**: an option removes the sources met in the volume, off by default. Lava recovery waits for krios_storage and a balance pass (a source is worth 640,000 E in a Magma Reactor).
- **Yield is Fortune** on the Rig (counted Yield points, ADR-038's cap, through the vanilla loot tables: no duplication). **New module: Silk Touch**, Rig only, N8.
- **New module: chunk loading, for every zone machine**, N7. It keeps the machine's chunk and the chunks it works loaded (two for the Rig, up to ten for a 27×27 zone), a server rule can forbid it, and it is inert off the network like every module. "Never force-load" stays the default behavior of every zone machine. **Keeping a network loaded is left to the KOIOS core**, a capability to design on its own.
- **Energy by the hardness of the mined block; a skipped cell costs no energy and 1/16 of a mined block's time.** Time is the brake of the filtered mode.
- **KOIOS**: one operation per 64 blocks of the same block, key `mine:<block>`, at the farm permille.
- **Recipe**: a drill head (new intermediate, born here), actuators, a tier 2 kit, chronite, neurite ingots.
- Rejected: an area per tier (user: it caps a machine meant for very large zones), a zone behind the screen, landmark blocks, a chunk map, a typed filter, a filter of sample blocks (it needs the block in hand), a scan cost in energy, a Rig that keeps its whole network loaded (unbounded, and it would make the Rig the factory's chunk loader), lava recovery now, a 9-slot buffer.
- What was assumed without asking, and every number, is listed in the design section; the terminal and the filter tree get a mockup before any code.

**Amended at the terminal mockup (2026-12-01)**, before any code. The user reviewed a mockup at game pixels and changed four points (design section, "Revised at the terminal mockup"):

- **The zone is no longer detached.** It starts behind the machine like every zone machine, and is drawn on a top-down map in a window opened from the terminal: the side against the machine is fixed, the three others are dragged, the two heights are set by numbers. The Calibrator link and the corner clicks are withdrawn from the first build; the user decides after playing whether they come back.
- **The hint on screen stays** and lists the Calibrator's existing actions for what is aimed at. It is still the first HUD element.
- **The server config keeps the side limit (256) only**; the distance limit has no object.
- **The buffer is 9 slots**, 3×3, like the other zone machines.
- The layout: Zone and Filter are annex panels on the right of the frame; the Start/Pause button sits at the bottom of the center, above the voice line; the filter window has two views (the survey tree with a slot to drop a block, and the list of what is checked).
- Everything else in this ADR holds.
