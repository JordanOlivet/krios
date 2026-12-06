# Storage & Logistics, wave 1 (R-8.2)

The code of the first wave: Core's pieces and energy, then the mod. The design is in `docs/mods/03-storage-design.md`; the design session in `docs/journal/2026-12-05-storage-design.md`.

## Plan (validated by the user, 2026-12-06)

- **Goal**: release Core 0.4.0 and Storage 0.1.0 with use cases 1, 2, 6, 7, 8, 11, 19, 20 and 21: the Quantum Transceiver, the Storage Indexer, the Storage Console, the Flux Resonator and the core's generator.
- **Approach**: five pull requests in order, checklist in `docs/plans/storage-wave-1.md`: P1 Core's pieces on the conduit, P2 Core's energy, P3 the bootstrap of `mods/storage`, P4 transport, P5 the Storage Console. Then the release, on the user's yes.
- **Tests**: unit tests for the pure rules (filters, storing and drawing orders, rate, energy cost, the generator's refill, the conversion, the encoding of the faces); game tests for the world rules (pieces set and taken off, items moved through the storage, a face closed by hand, no energy); a client scenario for the Console; the server tool's `upgrade` target before the release. Not verified automatically: the rendering of the pieces, its cost (not measured), cases 19 and 20 with Industry (a play test).
- **Risks**: the registered ids are final; the Console brings Krios's first custom packets; the core's generator gives some free energy to Industry too (accepted in the design); CurseForge has not approved the Storage project yet (R-8.1); the store page and the French names are to review with the user.

## Found while planning

- No custom networking exists in Krios: no `CustomPacketPayload` anywhere in `mods/`.
- `KoiosCoreBlockEntity.java` is 643 lines, in the ratchet baseline: the generator needs an extraction first.
- The KOIOS core does not touch energy today, and Core's Fabric build has no Team Reborn Energy (only Industry's has).
- The Calibrator opens the diagnostic on any network block and toggles the blueprint on a sneak click (`CalibratorItem.useOn`): a piece has to come before both.
- `tools/check.py`, `tools/check_assets.py` and `tools/acceptance/gametest.py` know two mods; CI has two callers.

## The user's decisions (2026-12-06)

The user answered "Oui" to the six, each as Claude recommended:

1. Custom packets for the Storage Console, in Storage only, with an ADR.
2. The mounted conduit is a second block, `krios_core:mounted_conduit`, invisible to the player, who gets a Neural Conduit back when breaking it.
3. A piece taken off comes back factory-new, as a machine's faces do.
4. When a mod is removed, its pieces stay inert in the saved data.
5. Industry is loaded in Storage's dev runs at runtime only, with no dependency in code; the game tests use vanilla blocks, and cases 19 and 20 are checked in a play test.
6. Core 0.4.0 is released with Storage 0.1.0, not before: the piece contract may still change until its first consumer is done (ADR-013). This replaces the assumption of the design session that a release of Core comes first.

## Constraint

On 2026-12-06 the user is running tests of his own and needs the machine as idle as possible: nothing that compiles (Gradle, game tests, clients) runs until he says so. The commit of this plan ran the light steps of the check by hand (assets, ADR numbers, white space, roadmap, Python analysis) and skipped the two Gradle steps, which docs cannot change.
