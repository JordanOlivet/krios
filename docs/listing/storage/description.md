**Krios: Storage & Logistics** turns the chests of your base into one storage, run by **K.O.I.O.S.** (Kernel for Optimized Industrial Operations & Synthesis), the AI core of the Krios mods. Items flow in and out of it along a single cable, and you reach all of it from one screen.

It works with **any block that holds items**: vanilla chests and furnaces, the machines and the storage of other mods, and the machines of Krios: Industry.

NeoForge and Fabric · single player and servers · requires **Krios: Core**

## How it plays

1. **Build the core.** A K.O.I.O.S. Core inside a 3×3×3 shell of Neural Casing, from Krios: Core. The Calibrator projects a hologram of the structure to build in.
2. **Run a Neural Conduit** past your chests and your machines. It is the only cable: energy, storage and transport share it.
3. **Set pieces on the conduit.** Each one faces the block it serves. A conduit takes one on each of its free faces.
4. **Open the Storage Console** and take what you need.

## The pieces

| Piece | What it does |
|---|---|
| **Storage Indexer** | Gives the inventory it faces to the network, as storage. The items stay in their chest: take the piece off, and nothing has moved. A filter keeps a chest for some items, a priority says which storage fills first |
| **Quantum Transceiver** | As an input, empties the block it faces into the storage: everything, or only what its filter names. As an output, takes from the storage what its filter names and pushes it into the block. An output with no filter does nothing |
| **Storage Console** | Shows the whole storage on one screen: a search, a sort by count or by name, and the counts. Click to take a stack, half a stack, or a stack straight into your inventory; put items back the same way |

Each filter line names every item of a kind, or only what is identical to its model (a right click switches it).

## Energy and speed

- Moving an item costs a little energy, paid by the network: when a Quantum Transceiver moves it, or when you put it in through the console. **Taking items out of the console is always free**, even when the network is dry.
- The core makes a little energy by itself, enough for a small base. For more, connect the generators of Krios: Industry, or any other mod's energy through the Flux Resonator of Krios: Core.
- The tier of the core sets the speed of each Quantum Transceiver: 8 items a second at tier 1, about three hoppers, and 64 at tier 2. A tier 2 core is a craft, open to every base.

## With other mods

- A block that hoppers or other mods' pipes can reach is a source, a destination or a storage. The other mod needs no integration.
- The sides of a block are respected: a furnace takes its fuel and its input, and gives its result, from the same sides as with hoppers.
- **Krios: Industry is not required.** With it, a machine is fed from the storage and emptied into it, and its work teaches the core.

## Packs and servers

- Install it on the server and on the players' clients.
- Every recipe is datapack JSON. `/krios_core config` scales the energy costs of a world.
- Pieces sleep when they are switched off, and look again every two seconds when they have nothing to move.
- LGPL-3.0-or-later: use it in any modpack.

## Requirements

- **Krios: Core 0.4.0** or newer.
- Fabric: Fabric API.

In English and French.

## Not there yet

- **Autocrafting**, storage made for the network, and fluids.
- **Tiers 3 and 4** of the core, and the speeds they bring.
- This is the first public version: recipes, balance and some of the art will still move.

## Feedback

Bugs and ideas: [GitHub issues](https://github.com/JordanOlivet/krios/issues). Source: [github.com/JordanOlivet/krios](https://github.com/JordanOlivet/krios).
