# Krios: Storage & Logistics — design

*Settled at the design session of 2026-12-05, in two passes (ADR-050 to ADR-053). What was asked, chosen and set aside is in `docs/journal/2026-12-05-storage-design.md`. The names are those of the naming pass of 2026-12-06 (ADR-054); the ADRs and the journal were written before it, with the working names listed in "Names".*

## What it is

The mod that moves, stores and manages the items of a base (`krios_storage`, display name "Krios: Storage & Logistics"). It works with any block that holds items: vanilla chests and furnaces, the machines and the storage of other mods, and the machines of Krios: Industry. It depends on Krios: Core alone, never on Industry.

## Pillars

1. **KOIOS is the brain.** This is the pillar that decides when two good ideas conflict. A formed KOIOS core is required, its tier sets what the logistics can do, and KOIOS is what shows and explains the base.
2. **One cable.** The Neural Conduit carries every use, this mod's and the next ones' (ADR-050). The user: "j'ai horreur des mods où pour chaque mécanique on a un cable différent".
3. **Any base.** A block needs no integration: what a hopper can reach, a piece can reach.

## The model

AE2's (ADR-051): everything passes through the network's storage.

- ~~An **input** draws items from the inventory it touches and pours them into the storage of the network.~~
- ~~An **output** draws from the storage of the network the items its filter names, and pushes them into the inventory it touches. With no filter it does nothing.~~
- Input and output are said from the block served, not from the network (revised 2026-12-17, ADR-060, after the user's play test: they read the two words the other way, as a machine's face configuration uses them). Everywhere below, the words have this meaning:
- An **input** draws from the storage of the network the items its filter names, and puts them into the inventory it touches. With no filter it does nothing.
- An **output** draws items from the inventory it touches and pours them into the storage of the network.
- A **storage** is an inventory that a Storage Indexer gave to the network.
- There is no transfer from one end to another. A freshly placed machine receives nothing until an input with a filter is set on it: this is what the failure of 2026-10-01 asked for (a new machine filled from across the factory).

## Pieces on the conduit

A piece is an item set on a face of a Neural Conduit segment (ADR-050). It takes no block of its own.

- One piece per free face of a segment, up to six: a face that links another conduit carries none. One segment between two inventories serves both.
- A piece faces the block it serves.
- The mechanism lives in Core and is generic: each mod declares its pieces. A conduit without a piece keeps no block entity.
- Removing Storage leaves the conduit and the network in place.

Gestures:

| Gesture | Effect |
|---|---|
| Right click on the conduit, the piece in hand | The piece is set on the face clicked |
| Right click on the piece, empty hand | Its screen: every setting is there |
| Right click on the piece with the Calibrator | Switches a Quantum Transceiver between input and output |
| Sneak right click on the piece with the Calibrator | Takes the piece off, into the inventory |
| Breaking the conduit | The conduit and its pieces drop |

### Quantum Transceiver

It exchanges between the network and the inventory it touches.

- **Mode**: input or output. A new one is an input, which does nothing until it has a filter (ADR-060).
- **ON/OFF**: stops the flow without taking the piece off.
- **Filter**: nine lines. Optional for an output, which draws everything without one; required for an input.
- **A filter line has two modes**, switched on the line: every item of that kind (every diamond pickaxe, whatever its wear), or identical to the model set in the line (an iron shovel as new). Known limit: "undamaged, the rest indifferent" cannot be said; a third mode or a choice of the data compared may come after the first wave.
- **Rate**: set by the tier of the core, see "KOIOS".
- An input fills its target until the target refuses. Keeping a level (16 coal, not 64) is in wave 2.
- When the storage is full, an output leaves the item in its source.

### Storage Indexer

It gives the inventory it touches to the network, as storage.

- **Filter**: nine lines, the same two modes. With a filter, the storage accepts those items only.
- **Priority**: a number.
- **Storing**: an item goes first to a storage whose filter names it, then to the highest priority, then to the storage that already holds it. Sorting works as soon as the dedicated chests have a filter, with no priority to set: the chest with no filter is the catch-all.
- **Drawing**: the reverse order. The catch-all and the low priorities empty first, the dedicated chests last.
- Read-only storage (a farm's chest) is in wave 2.

### Storage Console

The screen that shows the whole storage of the network, to take from it and to put into it.

- Three ways to it in the end, all opening the same screen: a Storage Console set on the conduit as a piece (wave 1), a Storage Console block that joins the network by contact (wave 2), the screen of the KOIOS core (wave 2).
- Wave 1: see, search, take and put. Crafting from the storage and filling a JEI or EMI recipe are in wave 2.
- Its layout is settled on a mockup.

## Screens

Drawn as mockups at game pixels and accepted by the user on 2026-12-06. Placement inside the work area is an estimate; the frame, the header and the player inventory come from the code.

- **The Quantum Transceiver and the Storage Indexer take the frame of the machine terminals** (256 x 194, `MachineTerminalScreen`), with the player inventory: a model item is taken from it and set in a filter line.
- **The status line is KOIOS's voice line** ("> ... _"): cyan while the piece works, amber while it waits (no energy, nothing to draw, storage full).
- **Quantum Transceiver**: a two-part switch for the mode (input, output), the ON/OFF button beside it, a line that names the block served ("Draws from: Chest", "Pushes to: Furnace"), the nine filter lines in one row aligned with the inventory, and on the left rail the rate and the cost per item.
- **A filter line in "identical" mode** has a cyan border and an "=" mark; a right click on the line switches its mode. The line's tooltip says what it takes and that click, and so does the legend's (2026-12-17, after the user's play test: nothing told of the right click). Whether the mark reads well at the real size is to decide after the test in game.
- **Storage Indexer**: the priority with its minus and plus buttons, the line that names the block served, the nine filter lines, and on the left rail the slots used and the kinds held.
- **Storage Console**: a taller frame (256 x 236, a new size), a search field and a sort button, a grid of five rows of nine with a scroll bar, the kinds, items and fill on the left rail, and the network's energy gauge on the right rail, since a deposit costs energy. The number of rows is to decide after the test in game.

## Krios machines

- A Krios machine is connected with a Quantum Transceiver, like any other block. Its faces panel gains nothing, and Industry does not change.
- A piece reaches a machine as a hopper does: virgin and auto faces are open, a face closed to items by hand is closed to the piece too. "What the player wrote on a face is what anyone gets" holds.
- **Industry's local flow does not change**: a face that touches a machine gives to it, as today. Installing Storage never changes the behaviour of a line of glued machines.

## KOIOS

ADR-052.

- **A formed KOIOS core is required.** Without a valid network (no core, or two cores) nothing moves. A base built on other mods crafts its core at the tier it wants: the core recipes take nothing but vanilla's and Core's materials.
- **Logistics opens at tier 1.** The tiers improve it.
- **The tier of the core sets the rate of a Quantum Transceiver; a piece has no tier.**

| Tier of the core | Items per second, per Quantum Transceiver |
|---|---|
| 1 | 8 |
| 2 | 64 |
| 3 | 512 |
| 4 | no limit |

  A hopper moves 2.5 items per second. These are starting numbers, to adjust in play (the user: "On part sur l'option 1 et on ajustera au feeling").
- **Moving or storing an item gives no XP.** XP will come from the operations that produce something, with autocrafting.
- After the three waves, the next block is KOIOS showing the flows and the stocks and alerting ("storage full", "iron low").

## Energy

ADR-053.

- Each item moved by a Quantum Transceiver, and each item put in by hand, costs energy from the network's pool. The number goes through the difficulty multiplier (`energy_cost`).
- **Taking out by hand is always free.**
- **With no energy**: nothing automatic, no deposit, and taking out by hand still works. The user: "Comme ça on garde la notion de gestion du réseau par l'utilisateur sans lke rendre trop punitif si jamais un élément a été oublié ou raté".
- **The KOIOS core has a miniature generator.** It powers the core itself, and serves in an emergency: a small base runs on it, a larger one needs real generation. With it, Storage works with Core alone.
- **Core gains the Flux Resonator**, an energy inlet block: it receives the energy of other mods (FE on NeoForge, TRE on Fabric) and pours it into the network's pool, for everything on the network, with no cap. It keeps a small reserve and is no battery: batteries stay Industry's.
- **The conversion rate is a server setting** of Core, one for one by default.
- **As built** (ADR-056, 2026-12-12): the generator makes 4 E per tick into a reserve of 4000 E; the Flux Resonator's reserve is 10 000 E; the setting is `energy_conversion`, from 0 (inlet closed) to 1, capped there by the user on 2026-12-12 so that no loop through another mod's cable multiplies energy. Starting numbers, tuned in play.
- Accepted cost: in a modpack, a generator of another mod can replace Industry's reactors. The conversion rate is what a pack maker has to correct it.

## Diagnosis

A piece that does nothing says why, in one status line in its screen, which the Calibrator shows too when it aims at the piece:

- no storage accepts the item;
- the filter is empty (an input);
- the network has no valid core;
- the face is closed to items by hand;
- the network has no energy;
- the storage is full.

## Use cases and delivery

The first pass of delivery is cases 1 to 9, 11, 12, 14, 19, 20 and 21, in three waves. Everything is handled in the end (the user).

| # | Use case | Goes to |
|---|---|---|
| 1 | Empty a machine's output into the network | Wave 1 |
| 2 | Feed a machine with given items | Wave 1 |
| 3 | Share between several machines (four furnaces, equal parts) | Wave 2 |
| 4 | Keep the target under a level (16 coal, not 64) | Wave 2 |
| 5 | Overflow: destroy or divert the surplus | Wave 2 |
| 6 | An existing chest becomes storage of the network | Wave 1 |
| 7 | Bulk storage of another mod (drawers, barrels) | Wave 1 |
| 8 | Automatic sorting: one drop chest, dedicated chests | Wave 1 |
| 9 | Read-only storage (a farm's chest) | Wave 2 |
| 10 | Digital storage of its own (disks) | Later |
| 11 | See, take and put the whole storage from one screen | Wave 1 |
| 12 | Craft from the storage, fill a JEI or EMI recipe | Wave 2 |
| 13 | Remote access (a portable terminal) | Later, with wireless |
| 14 | Another mod's pipe or hopper draws from the network (an interface block) | Wave 3 |
| 15 | Autocrafting on demand | Later |
| 16 | Keep a crafted stock (always 64 torches) | Later |
| 17 | Send a recipe's ingredients to a machine, take the result back | Later |
| 18 | Redstone: cut a connector, emit a signal under a level | Later |
| 19 | An Industry machine pours its outputs into the storage | Wave 1 |
| 20 | An Industry machine receives its inputs from the storage | Wave 1 |
| 21 | The local flow between glued machines keeps working | Wave 1 |
| 22 | Fluids (the Rig's lava, the Magma Reactor) | Later |
| 23 | Storable XP (Breeding Pod, Phase Death Field) | Later |
| 24 | Energy | Already on the conduit, outside this mod |
| 25 | Understand why an item does not move | Wave 1 for the status line, the rest with 26 |
| 26 | KOIOS shows flows and stocks, and alerts | The block after the three waves |
| 27 | What each tier of the core unlocks | The rate from wave 1, the rest later |
| 28 | A network across chunks that are not loaded | Later |
| 29 | Multiplayer: who may touch the storage | Later |

- **Wave 1 (Storage 0.1.0)**: the Quantum Transceiver, the Storage Indexer, the Storage Console on the conduit, the status line, the energy cost. On Core's side, ~~in a release that comes first~~ in Core 0.4.0, released with Storage 0.1.0 (*revised 2026-12-06*, the user: the piece contract may still change until its first consumer is done): the piece mechanism, the Flux Resonator, the core's generator, the conversion setting.
- **Wave 2**: cases 3, 4, 5, 9 and 12, the Storage Console block, the access from the core's screen.
- **Wave 3**: the interface block (14).
- **Then**: KOIOS shows and alerts (26). The rest has no order yet.

## How it works underneath

Not asked of the user; each line is an assumption the plan confirms or corrects. *As built in the first wave (ADR-057)*: the lines below held, but for the cost of an idle Quantum Transceiver, revised in its line. An item costs 1 E before the server's `energy_cost`; the double chest is told by its position; Storage's adapter is `ItemInventory`.

- The item engine lives in `krios_storage`. Core receives the piece mechanism, the Flux Resonator, the core's generator and the conversion setting, and nothing about items.
- A piece's configuration is saved with the conduit that carries it.
- A Quantum Transceiver works on a cadence through the device scheduler (ADR-027), never every tick, ~~and an idle one costs nothing~~. *Revised 2026-12-12 (ADR-057)*: a visit every 10 ticks while it moves items; one that finds nothing to move looks again every 40 ticks, since no loader tells a piece that a chest of any mod changed; one switched off costs nothing.
- The network reads the chests when it needs them, with no cache: a chest changes without notice. An open Storage Console refreshes on a cadence.
- A double chest reached by two Storage Indexers is counted once.
- A storage in a chunk that is not loaded is out of the network: the graph walk stops at positions that are not loaded, and a device runs only while its chunk ticks.
- A network holds 4096 blocks at most, conduits included (`NetworkManager.MAX_COMPONENT_BLOCKS`). The limit stays until a real base reaches it.
- Industry's inventory adapter (`IItemAccess`) inserts and extracts and cannot list a content. Storage gets its own adapter, which can; Industry's does not move.

## Names

The naming pass of 2026-12-06, with the user (ADR-054).

| Working name | English | French | Id |
|---|---|---|---|
| Exchange Node | Quantum Transceiver | Transcepteur quantique | `krios_storage:quantum_transceiver` |
| Storage Node | Storage Indexer | Indexeur de stockage | `krios_storage:storage_indexer` |
| Terminal (of the storage) | Storage Console | Console de stockage | `krios_storage:storage_console` |
| Energy inlet block | Flux Resonator | Résonateur de flux | `krios_core:flux_resonator` |

"Console" is a family: other kinds of console take the word as they come. No new name takes "Neural", which the casing and the conduit already carry.

## Open

- The French names of the Storage Indexer, the Storage Console ~~and the Flux Resonator~~ are Claude's proposals: to confirm with the user. *Revised 2026-12-12*: the user validated "Résonateur de flux" ("On le valide").
- The numbers: the energy cost per item, the output and the reserve of the core's generator, the reserve of the Flux Resonator, the cadence of a Quantum Transceiver.
- The recipes of the pieces and of the Flux Resonator.
- The shape of the piece contract in Core, settled against the code of its first consumer (the plan of R-8.2).
- The store page (`docs/listing/storage/`) does not say that a formed core is required, and describes a cable run shared in turn: to review with the user.
- The order of what comes after "KOIOS shows and alerts": digital storage, autocrafting, fluids and XP, redstone, wireless and the portable terminal, multiplayer rights.
