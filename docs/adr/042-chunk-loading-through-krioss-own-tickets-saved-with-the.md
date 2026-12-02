# ADR-042 — Chunk loading through Krios's own tickets, saved with the level

**Date**: 2026-12-02 · **Status**: accepted · **Builds**: ADR-040's chunk-loading module · **Built in**: the Mining Rig's fifth PR

ADR-040 made chunk loading a module for every zone machine, inert off the network, which a server rule can forbid. The game offers two ways to keep a chunk loaded: vanilla's forced chunks (what `/forceload` writes, saved by the game) and region tickets (not saved). NeoForge adds a ticket controller that saves its tickets; Fabric has nothing of the kind.

- **Region tickets of Krios's own type** (`krios_industry:zone_machine`, distance 2 like a forced chunk, so entities and block entities tick there), one per machine and chunk, the machine's position as the value. A player's `/forceload` is never touched: a machine letting go of a chunk cannot unforce one a player forced.
- **Saved with the level** (`ZoneChunkLoads`, a `SavedData` per level): per machine, the chunks it holds. When the server starts, the tickets are laid again for every level (NeoForge's `ServerStartedEvent`, Fabric's `SERVER_STARTED`), so a machine works on with no player around after a restart. The same code runs on both loaders.
- **The machine says what it holds on every wake**: its own chunk and every chunk its zone touches; the Mining Rig only its chunk and the one it works, which is how it loads the slices of a zone no player keeps loaded, one after another.
- **It lets go** when its block is removed, when the module leaves the bay, when the server rule is 0, or when it stays off the network for 10 seconds (its KOIOS core may load a few ticks after it on a restart; letting go at once would unload a machine that never comes back). After a start, a machine whose block is gone (a world edited outside the game) is let go once its chunk has loaded.
- **The server rule** is `zone_chunk_loading` in core's config (ADR-041): 1 allows the module (the default), 0 makes it inert. A machine applies a change at its next wake.
- Rejected: vanilla's forced chunks (shared with `/forceload`: a chunk forced by both would be unforced by whichever lets go first), NeoForge's ticket controller (NeoForge only), keeping the whole network loaded (ADR-040: a capability of the KOIOS core, to be designed on its own).
- Known limit: a chunk kept loaded by a ticket gets no random ticks without a player within 128 blocks (a vanilla rule). The zone machines do their own work and do not rely on them.
