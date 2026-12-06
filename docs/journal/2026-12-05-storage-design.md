# The design of Krios: Storage & Logistics (R-8.2)

The design of the mod starts on 2026-12-05 with a grilling session in two passes: the frame of the mod first, then its first slice in detail. This file holds both passes: what was asked, what the user chose and what was set aside. The result is the design document (`docs/mods/03-storage-design.md`) and ADR-050 to ADR-053.

## Found

What the code and the documents said before the session:

- The Neural Conduit has no block entity: it is a pure `NetworkConductor`, and holds no configuration.
- A network moves nothing without exactly one formed KOIOS core (`Network.isValid`).
- `Flow.ITEM` already exists in `FaceConfig`. A face has five free bits left, so a filter or a channel does not fit there.
- A network holds 4096 blocks at most, conduits included (`NetworkManager.MAX_COMPONENT_BLOCKS`).
- Industry's inventory adapter (`IItemAccess`) inserts and extracts, and cannot list what an inventory holds: a terminal needs more than it gives.
- A tier 2 core is crafted with vanilla's and Core's materials alone (a tier 1 core, four compute chips, four neurite ingots): a base with no Krios machine can make it.
- `docs/VISION.md` still said "One universal conduit". The brief of 2026-10-01 (the Industry design document, "Item transport") said "two cable kinds forever": a second, transport-capable cable, routing scoped to its run, MANUAL faces at both ends.
- The reason for that brief: on 2026-10-01 the network-wide item routing was withdrawn from Industry after play, because a freshly placed machine was filled from across the factory.

## The choices, with the user (first pass, 2026-12-05)

### The frame

- **One cable.** The Neural Conduit serves every use this mod and the next ones add. The user: "j'ai horreur des mods où pour chaque mécanique on a un cable différent". This withdraws "two cable kinds forever". What the second cable settled is settled otherwise: the scope of the routing by the storage model below, the opt-in by the Node.
- **First pillar: KOIOS is the brain.** It decides when two good ideas conflict. Weighed and set aside as the first pillar: "one cable, no plumbing" (Claude's recommendation), "the universal manager", "nothing costs at rest".
- **A formed KOIOS core is required.** The user: this is what crafting a core at the wanted tier is for. Set aside: transport without a core at a base rate (Claude's recommendation), and a mod that KOIOS does not change.
- **Transport opens at tier 1** of the core, and the tiers improve it. This replaces "storage's cable transport = core tier 2 unlock" of Core's design. Reason: for a base built on other mods, tier 1 would be a craft cost with no use.
- **The tier of the core sets the rate; a Node has no tier.** Set aside: Nodes as a line of tiers with kits, features unlocked by tier, no effect at first. The user fears that the scale Claude named (8, 16, 32, 64, Industry's pull batch) is too low, above all at the last tier, which is meant to make everything nearly unlimited and instant: the numbers go to the second pass.
- **Transport gives no XP.** XP will come from the operations that produce something (a craft), when autocrafting exists. Reason: two chests exchanging items in a loop would be an XP farm.

### The model

- **AE2's model.** An input pours into the network's storage; an output draws from it by filter, and does nothing without a filter. So a freshly placed machine receives nothing until its filtered output is set, which is what the failure of 2026-10-01 asked for. Set aside: outputs served before the storage, end to end by channel (Claude's first recommendation), explicit links, filters alone.
- **Two pieces**: the Exchange Node (input or output, the mode changed with the Calibrator, an ON/OFF switch) and the Storage Node (the inventory it touches becomes storage of the network). The user first described three (input only, output only, both). Set aside: one connector with three modes (Claude's recommendation). The names are provisional.
- **A piece sits on the conduit** and takes no block of its own, as AE2's parts do. Set aside: a full connector block, and a conduit configured with the Calibrator with no item.
- **The mechanism that lets a conduit carry a piece lives in Core and is generic**: each mod declares its pieces, a conduit without a piece keeps no block entity, and removing Storage leaves the conduit and the network in place. Set aside: a block of Storage's own that replaces the conduit segment.
- **A Krios machine is connected with an Exchange Node, like any other block.** The user: the faces panel would become too crowded otherwise, and glued machines keep exchanging, so a base already built does not break. Set aside: the machine's own face with a filter in the faces panel (Claude's recommendation).
- **A Node reaches a machine as a hopper does**: virgin and auto faces are open, a face closed to items by hand is closed to the Node too. The doctrine "what the player wrote on a face is what anyone gets" holds. The user asked that auto faces be included, the Node being required anyway, with the ON/OFF switch to stop a flow.
- **Industry's local flow does not change**: a face that touches a machine gives to it, as today. Installing Storage never changes the behaviour of a line of glued machines.

### Access and diagnosis

- **Three ways to the storage, in the end**: a terminal that sits on the conduit as a piece, a terminal block, and the screen of the KOIOS core. The three open the same screen.
- **A status line** in the Node's screen, read by the Calibrator too, says why nothing moves: no storage accepts the item, the filter is empty, the network has no valid core, the face is closed by hand. It is in the first wave.

### Use cases and delivery

The user asked to list the use cases before defining the connectors. The list, and where each one goes:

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

- The user: everything will have to be handled in the end. The first pass of delivery is cases 1 to 9, 11, 12, 14, 19, 20 and 21, in several waves.
- **Wave 1 (0.1.0)**: the Exchange Node, the Storage Node, the terminal on the conduit, the status line. Set aside: the Nodes alone (the storage would show nowhere), and crafting from the storage in the first wave (the largest screen of the lot).
- **Wave 2**: cases 3, 4, 5, 9 and 12, the terminal block, the access from the core's screen.
- **Wave 3**: the interface block (14).
- **Then**: KOIOS shows and alerts (26), because the other mods of the genre already do the rest and this is the first pillar. Set aside as the next block: digital storage, autocrafting, fluids and XP.
- The portable terminal (13) waits for wireless, which the vision keeps as the reward of the last tier.

## Assumed, not asked

- Without a valid network (no core, or two cores), nothing moves.
- Storage depends on Core alone, never on Industry.
- The item engine lives in `krios_storage`; Core receives the piece mechanism only.
- A piece's configuration is saved with the conduit that carries it.
- A Node works on a cadence through the device scheduler (ADR-027), not every tick.
- A storage in a chunk that is not loaded is invisible to the network. The engine already works so: the graph walk stops at positions that are not loaded (`NetworkManager`), and a device runs only while its chunk ticks (`TickManager`).

## The choices, with the user (second pass, 2026-12-05)

The second pass is the first wave in detail.

### Pieces on the conduit

- **One piece per free face** of a segment, up to six, as on AE2's cables: one segment between two inventories serves both. Set aside: one piece per segment.
- **Gestures**: a right click on the conduit with the piece in hand sets it on the face clicked; a right click with an empty hand on the piece opens its screen, which holds every setting (mode, ON/OFF, filter). The Calibrator adds two shortcuts: a right click switches the mode, a sneak right click takes the piece off. Breaking the conduit drops the conduit and its pieces. The user had first said that the mode changes with the Calibrator; set aside: the mode with the Calibrator alone (no way to switch without it), and nothing on the Calibrator.

### Exchange Node

- **As an input it draws everything, and its filter is optional**; as an output it does nothing without a filter. Drawing into the storage is safe, pushing blindly is not. Set aside: nothing without a filter in both directions, and a black list from the first wave.
- **A filter line has two modes**: every item of that kind, or identical to the model set in the line. The user: "Le filtre devrait pouvoir comparer l'item et ses données et doit pouvoir être paramétré pour chaque item du filtrage. Par exmeple, je doit pouvoir filtrer les pioche en diamant (peu importe la durabilité) mais aussi filtrer les pelle en fer (uniquement en durabilité max). C'est un exemple mais tu vois le truc. Chaque item doit pouvoir être configuré indépendemment. Il faudra donc réfléchir à comment le présenter dans l'interface". Claude had recommended the item alone for the whole filter. Set aside for the first wave: a third mode "undamaged, the rest indifferent", and a panel that picks the data to compare one by one. Known limit of two modes: "new but enchanted, whatever the enchantment" cannot be said.
- **Rate**: 8, 64 and 512 items per second at tiers 1 to 3, then no limit at tier 4. A hopper moves 2.5 items per second. The user: "On part sur l'option 1 et on ajustera au feeling". Set aside: one stack per second from tier 1 (tiers 2 and 3 would hardly be felt), and Industry's 8, 16, 32, 64 per pass.

### Storage Node

- **Where an item goes** when several storages accept it: a storage whose filter names the item first, then the highest priority, then the storage that already holds the item. Automatic sorting works as soon as the dedicated chests have a filter, with no priority to set: the chest with no filter is the catch-all. Set aside: AE2's rule (priority, then already present) and priority alone.
- **Where an item is drawn from**: the reverse order, so the catch-all and the low priorities empty first. Set aside: the same order as storing.

### Energy

- **Moving an item costs energy.** Claude recommended free transport, because only Industry produces energy on a network today. The user: "Option 2 et on rajoute dans Core un bloc qui sert de buffer d'énergie et qui accepte toutes les énergies des autres mods".
- **Core gains an inlet block** that receives the energy of other mods and pours it into the network's pool, for everything on the network and with no cap. Claude recommended an inlet rate capped by the core's tier, and named the cost of no cap in the question: in a modpack, one generator of another mod makes Industry's reactors useless. The user chose no cap. Set aside: energy for logistics only (two pools on one network).
- **The inlet keeps a small reserve and is no battery**: batteries stay Industry's, to design there. Claude recommended one battery for the whole ecosystem, in Core.
- **The conversion rate is a server setting**, one for one by default, so a modpack can correct the gap between mods. Set aside: one for one with no setting.
- **With no energy**: nothing automatic, no deposit, and taking items out by hand still works. The user: "Je me demande si laisser le retrait d'item gratuit quand on a plus d'énergie serait pas le sweet spot. Plus rien ne se fait automatiquement, on ne peut plus stocker (auto ou à la main) mais on peut toujours retirer (uniquement à la main) des items du réseau, pour notamment le faire repartir. Comme ça on garde la notion de gestion du réseau par l'utilisateur sans lke rendre trop punitif si jamais un élément a été oublié ou raté". Set aside: Nodes stop and the whole terminal stays free (Claude's recommendation), everything stops, a free minimal rate.
- **Taking out by hand is always free**, with or without energy; a deposit by hand and every automatic transfer cost. Set aside: everything costs while there is energy, which would make an empty network the cheap way to take items out.
- **The core has its own generator.** Claude's objection: with Core and Storage alone, and no other tech mod, nothing produces energy, so nothing moves, while the store page promises vanilla chests and furnaces. The user: "Option 1 en justifiant que le coeur de KOIOS à son propre générateur miniature destiné à l'auto alimenter mais qu'il peut aussi servir en cas d'urgence". Set aside: requiring Industry or a tech mod, and an inlet that burns fuel (a generator in Core, doubling Industry's Thermal Reactor).

### Names

- The working names (Exchange Node, Storage Node, terminal, energy inlet) hold until a naming pass, just before the code: ADR-021 asks for names of advanced technology chosen by the user, and a registered id cannot change without breaking saves. Set aside: naming now, and keeping the working names.

### Assumed in the second pass, not asked

- Nine filter lines per Node.
- An output fills its target until the target refuses (the level to keep is in wave 2).
- When the storage is full, the item stays in its source and the status line says so.
- The network reads the chests when it needs them, with no cache; an open terminal refreshes on a cadence.
- A double chest reached by two Storage Nodes is counted once.
- "The energy of other mods" means FE on NeoForge and TRE on Fabric (ADR-005).
- The cost per item goes through the existing difficulty multiplier (`energy_cost`).
- The limit of 4096 blocks per network stays until a real base reaches it.
- The inventory adapter that can list a content lives in Storage; Industry's `IItemAccess` does not move (a second use, not a third).
- ~~A release of Core comes before Storage 0.1.0.~~ *Revised 2026-12-06*: the user chose to release Core 0.4.0 with Storage 0.1.0 (`docs/journal/2026-12-06-storage-wave-1.md`).

## Done

- `docs/mods/03-storage-design.md`: the design, with its use cases and its open points.
- ADR-050 (one conduit, pieces mounted on it), ADR-051 (AE2's model), ADR-052 (KOIOS: a core required, tier 1, the rate), ADR-053 (energy). The index marks ADR-018 and ADR-005 as amended.
- Brought in line: `docs/VISION.md` (the row of Storage & Logistics), `docs/mods/02-core-design.md` (the conduit, the tier 2 unlock, what Core gains), `docs/mods/01-industry-design.md` (the brief of 2026-10-01, struck through), `docs/STATUS.md`, the roadmap (R-8.2 in progress).

## Not done

- `docs/listing/storage/`: the page does not say that a formed KOIOS core is required, and its line on transport describes a cable run shared in turn, which is no longer the model. The user accepted these texts "for now" on 2026-12-04, to review as the mod takes shape: they are left for a review with him.
- The wave grew on Core's side (the piece mechanism, the inlet block, the core's generator, a config key). No estimate of its length before the plan.

## Mockups (2026-12-06)

- Four boards at game pixels, scale 3: the Exchange Node as an input with no filter, the Exchange Node as an output with a filter and a network out of energy, the Storage Node on a dedicated chest, the terminal. They are on an Artifact canvas of the user's account; the screens they settle are in the design document, "Screens".
- The user accepted them ("ok maquette"). The rendering was not checked by Claude: the font is not Minecraft's and is narrower, the items are colour squares.
- Left for the test in game: the number of rows of the terminal, and whether the "=" mark of a filter line reads well at the real size.

## The naming pass (2026-12-06)

Four names, with the user, in three rounds (ADR-054; the table is in the design document, "Names"). This file keeps the working names above, as they were used during the session.

- **Energy block**: Flux Transducer was accepted at the first round. It was dropped when the exchange piece became a Transceiver: Claude named the risk of a Transducer and a Transceiver on one network. Claude proposed Flux Coupler in its place; the user asked for another round, then answered it with his own name: "Flux Resonator ? J'ai fais un mix avec tes propositions".
- **Exchange piece**: nothing of the first round spoke to the user (Synapse, Axon Port, Flux Node, the working name), who asked for names that read more as technology and AI. At the second round (Vector Actuator, Transceiver, Dispatch Agent, Transfer Daemon) he proposed "Quantum tranceiver ? Pour rappeler la physique que controle KOIOS ?": Quantum Transceiver.
- **Storage piece**: the user liked "Neural" but found it would become redundant with the items that already carry it. He kept "Indexer" from the second round, found it odd alone, did not like "Tensor", and weighed Synaptic Indexer (it does not say what the piece does) and Inventory Indexer. After a third round of words to put before it (Archive, Cache, Lattice, Semantic): "Rien ne me parle bien, on va rester sur Storage Indexer".
- **Screen**: the user likes "Terminal" and "Console". Query Terminal "aurait pu marcher mais c'est pas encore ça": "je pense qu'on va se rabattre sur Storage Console qu'on déclinera à mesure qu'on rajoutera des type différents de Console".
- "Quantum" is now carried by three names (Quantum Lure, Quantum Mining Rig, Quantum Transceiver). Not raised with the user.
- The French names of the Storage Indexer, the Storage Console and the Flux Resonator are Claude's proposals, to confirm.

## Next

The plan is validated: `docs/plans/storage-wave-1.md`, its journal `docs/journal/2026-12-06-storage-wave-1.md`.
