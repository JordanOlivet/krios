# ADR-051 — Storage & Logistics follows AE2's model: everything passes through the network's storage

**Date**: 2026-12-05 · **Status**: accepted

With one conduit (ADR-050) the item network is the whole factory. A rule has to say which end may send to which end, or the failure of 2026-10-01 comes back: a freshly placed machine filled from across the factory. Settled with the user at the design session of 2026-12-05.

- **Everything passes through the storage of the network.** An input draws from the inventory it touches and pours into the storage. An output draws from the storage the items its filter names and pushes them into the inventory it touches. There is no transfer from one end to another.
- **An output does nothing without a filter**; an input draws everything, and its filter is optional. Drawing into the storage is safe, pushing blindly is not. So a new machine receives nothing until an output with a filter is set on it.
- **Two pieces and a terminal**, all mounted on the conduit (ADR-050): the Exchange Node (input or output, an ON/OFF switch, a filter), the Storage Node (the inventory it touches becomes storage of the network, with a filter and a priority), and a terminal to see the storage, take from it and put into it. The names are working names until the naming pass (ADR-021).
- **Storing order**: a storage whose filter names the item first, then the highest priority, then the storage that already holds the item. **Drawing order**: the reverse. Sorting needs filters on the dedicated chests and no priority; the chest with no filter is the catch-all, and it empties first.
- **A filter line has two modes**: every item of that kind, or identical to the model set in the line.
- **A Krios machine is connected with an Exchange Node, like any other block.** The Node reaches it as a hopper does: virgin and auto faces are open, a face closed to items by hand is closed to the Node. The faces panel gains no filter, and Industry does not change.
- **Industry's local flow does not change.** A face that touches a machine gives to it, as today: installing Storage never changes the behaviour of a line of glued machines.
- **Storage depends on Core alone** (ADR-018): the item engine lives in `krios_storage`, and Core knows nothing about items.
- Rejected: an item served to the outputs before the storage (two rules, an order of service to explain). End to end by channel (pipes; not the model the user described, and to join to digital storage later). Explicit links from a source to its destinations (heavy from twenty machines on). Filters alone over one common pool between ends (two lines of the same item mix). The machine's own face as its end, with a filter in the faces panel (a crowded panel, a contract of Storage inside Core, a release of Industry). The network served before the local flow (the rule withdrawn on 2026-10-01).
