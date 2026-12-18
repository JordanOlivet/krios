# Plan — Storage & Logistics, wave 1 (R-8.2)

The first wave of Krios: Storage & Logistics and what Core needs for it: Core 0.4.0 and Storage 0.1.0, released together. The design is `docs/mods/03-storage-design.md` (ADR-050 to ADR-054); the plan's reasons and the user's decisions are in `docs/journal/2026-12-06-storage-wave-1.md`. Validated by the user on 2026-12-06.

Use cases covered: 1, 2, 6, 7, 8, 11, 19, 20, 21, and the status line of 25.

States: `[ ]` todo, `[~]` in progress (says what remains), `[x]` done and verified, `[-]` dropped (with the reason). One pull request per P item; each commit builds and passes the check.

## P1 — Core: pieces mounted on the conduit (ADR-050)

Merged on 2026-12-12 (pull request 35, ADR-055).

- [x] P1.1 The piece contract: a registry of piece types in Core. A type gives its item, its saved data, its screen, its wake on the device scheduler (ADR-027) ~~and its shape~~ (revised 2026-12-08: every piece has the same plate, so Core owns the shape and the item's model gives the look). Shaped against Storage's pieces (ADR-013). An ADR for the contract and the mounted conduit's id.
- [x] P1.2 The mounted conduit, `krios_core:mounted_conduit`: a second block that replaces a Neural Conduit when its first piece is set and turns back into one when its last piece is taken off. It holds the block entity; each face is one of three states (empty, conduit, piece: 729 states); it joins the network as a node. Breaking it drops a Neural Conduit and its pieces.
- [x] P1.3 Saved data: the pieces by face and by type id. A piece whose mod is absent stays inert in the saved data and comes back when the mod returns.
- [x] P1.4 Gestures: a piece in hand on the conduit sets it on the face clicked; an empty hand on a piece opens its screen; the Calibrator, before its diagnostic and blueprint actions, switches a piece's mode (right click) and takes it off (sneak right click). A piece taken off comes back factory-new.
- [x] P1.5 Rendering: a block entity renderer draws each piece on its face, on both loaders. Its cost is not measured. (seen on NeoForge with a temporary piece by the user, 2026-12-12, then on both loaders with the Quantum Transceiver's own model in P4's client scenario)

## P2 — Core: energy (ADR-053)

Merged on 2026-12-12 (pull request 36, ADR-056).

- [x] P2.1 Extraction from `KoiosCoreBlockEntity` (643 lines, in the ratchet baseline), with no change of behaviour, before the generator goes in. (done: 513 lines after two extractions, out of the baseline; 580 with the generator)
- [x] P2.2 The core's miniature generator: the KOIOS core becomes an energy port with a reserve that refills from the game time when it is read, so the core still never ticks and costs nothing idle (ADR-027). Starting numbers in `KoiosBalance`, tuned in play.
- [x] P2.3 The Flux Resonator, `krios_core:flux_resonator`: it receives FE on NeoForge and TRE on Fabric (Core's Fabric build gains Team Reborn Energy, jar-in-jar, as Industry's has) and pours it into the network's pool through a small reserve. The conversion rate is a server setting of `KriosConfig`, one for one by default.
- [x] P2.4 Recipe, draft textures for the new files only (never overwrite a texture), names in English and French, a Codex entry.

## P3 — Bootstrap of `mods/storage`

Merged on 2026-12-12 (pull request 37).

- [x] P3.1 A copy of `templates/multiloader` (the template stays untouched), mod id `krios_storage`, package `io.lakio.krios.storage`, Gradle composite build on `../core`, Error Prone as in the other mods. (done from `mods/industry`'s build files, which are the template as Krios adapted it: the wrapper is the template's, unchanged)
- [x] P3.2 The dev runs load Industry at runtime only, with no dependency in code (the user, 2026-12-06): Storage's code and game tests use vanilla blocks.
- [x] P3.3 CI: a thin caller `.github/workflows/storage.yml`, with the storage rules of the other callers (ADR-036, CLAUDE.md).
- [x] P3.4 The tools learn the third mod: `tools/check.py` (its unit tests), `tools/check_assets.py` (its registries), `tools/acceptance/gametest.py` (its game tests).
- [x] P3.5 The icon in the jar (`docs/art/icons/krios_storage-draft-32.png`).

## P4 — Storage: transport

Merged on 2026-12-13 (pull request 38, ADR-057).

- [x] P4.1 The pure engine, with no world: the two filter modes, the storing order, the drawing order, the rate per tier (8, 64, 512 items per second, no limit), the energy cost of an item. Unit tests.
- [x] P4.2 An inventory adapter per loader that lists a content as well as inserting and extracting (NeoForge item handler, Fabric Transfer API). Industry's `IItemAccess` does not move.
- [x] P4.3 The storage index of a network: its Storage Indexers, rebuilt when the network changes.
- [x] P4.4 The Quantum Transceiver: input and output, ON/OFF, nine filter lines, the cadence on the device scheduler, the energy cost through the network's pool.
- [x] P4.5 The Storage Indexer: priority, nine filter lines, a double chest counted once.
- [x] P4.6 Their screens (mockups of 2026-12-06), the status line as KOIOS's voice, the Calibrator hint, `readout()` and `controls()`. (the mark of an identical line seen in a capture on both loaders, after a right click in the scenario; how it reads at the real size stays the user's to judge in play, as the design says)
- [x] P4.7 Game tests: chest to chest through the storage, sorting, a face closed by hand respected, an output with no filter does nothing (an input, since ADR-060), a network with no energy moves nothing, ~~taking out by hand stays free~~ (moved to P5: nothing is taken by hand before the Storage Console). The face closed by hand is tested in its vanilla form, a furnace's sides; with a Krios machine it is the play test of cases 19 and 20 (R1).

## P5 — Storage: the Storage Console

Merged on 2026-12-15 (pull request 39, ADR-058), before the user's play test, which the release waits for (R1).

- [x] P5.1 Krios's first custom packets, in Storage only and for the Console only (the user, 2026-12-06): the storage's content to the client, taking and putting to the server, on both loaders. An ADR.
- [x] P5.2 The Storage Console as a piece: grid, search, sort, the network's energy gauge, deposit paid in energy, taking out free.
- [x] P5.3 A client scenario under Rehearsal, its screenshots read. The client tool takes the mod to run (`--mod storage`, after an extraction: its file left the ratchet baseline); `tools/acceptance/storage/pieces.cmd` joins it, beside `console.cmd`. Taking out by hand stays free: a game test (`taking_out_is_free_even_with_no_energy`).

## Release

- [x] R1 Before the release: Core's version raised to 0.4.0 and `krios_core_version` with it in `mods/storage` (its metadata accepts Core 0.3.0 until then, which lacks the piece contract), the server tool's `upgrade` target (new ids, new data on the KOIOS core), the user's play test of the whole wave (the Storage Console and the two pieces, merged without one) with Industry for cases 19 and 20, the Storage Console on a dedicated server with a client (its packets ran in single player only), Storage's production jars on both loaders, the store page reviewed with the user, the French names (confirmed by the user on 2026-12-15: "Indexeur de stockage", "Console de stockage"). CurseForge's approval (R-8.1) does not hold the release back: the user expects it to come with the first uploaded version. (the technical part is done, 2026-12-15, branch `feat/storage-release`: the versions, the server tool's storage and upgrade targets, the production jars on both loaders, the Storage Console on a dedicated server, the release workflow; the core's generator keeps a share for the pieces, ADR-059; the user's play test, first pass on 2026-12-17: the words input and output exchanged, ADR-060, the filter lines' hint, a bug of Industry's faces; their second pass on 2026-12-18, with nothing to report; merged on 2026-12-18, pull request 40, after Industry's fix, pull request 41; the store pages of the three mods accepted by the user on 2026-12-18)
- [x] R2 Core 0.4.0, Industry 0.3.1 and Storage 0.1.0, released together, on the user's yes: the tag `core/v0.4.0` first, then `industry/v0.3.1` and `storage/v0.1.0`. ~~Industry is not released again: its code has not changed since 0.3.0, and that jar was run with Core 0.4.0.~~ (2026-12-17: its faces set by hand did not work, and a Quantum Transceiver meets that at once) With the tags: the README's table of mods, the store pages of the three mods pushed (Industry's names Storage), CurseForge's by hand. (released on 2026-12-18: `docs/journal/2026-12-18-release-storage-0.1.0.md`)
