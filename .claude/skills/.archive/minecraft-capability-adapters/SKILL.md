---
name: minecraft-capability-adapters
description: Use when writing a fluid or energy capability adapter.
category: minecraft-modding
---

# Machine capability adapters read machine state on every call

An adapter returned by a capability lookup reads the machine's current face contract and config inside each method call. It never copies them when the adapter is created: a pipe or cable that caches the handler would keep a face the player has since changed.

- Build one adapter per query, as a thin view: `record LavaFluidHandler(MagmaReactorBlockEntity reactor, @Nullable Direction side)`. State lives on the block entity; the adapter holds only the reference and the side.
- Register the provider with a constructor reference (`LavaFluidHandler::new`), not a lambda that precomputes booleans.
- A null side is a query from no face (a probe, a tool): it sees the tank read-only, and every insert or extract answers no.
- Game logic never calls the adapter. GameTests reach it through a platform service, so one common test checks the face contract on both loaders.
- Reference implementation: the Magma Reactor's `LavaFluidHandler` (NeoForge) and `LavaTankStorage` (Fabric), ADR-039.
- Energy pulled from a neighbour goes through the common `ContactEnergySource` interface, never `instanceof` one concrete block entity. A check on the Thermal Reactor alone left a full, off-network Magma Reactor asleep, and the Grinder beside it lost power. Give every new source that interface, and keep a GameTest where the new source feeds a neighbouring consumer off the network.
