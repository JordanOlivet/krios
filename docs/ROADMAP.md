# Roadmap

All of Krios's planned work, in order: one section per coming version of each mod, then "Not scheduled", then "Released". One file and one ID sequence for both mods; each version's title names its mod. The rule is the global one (ADR-044); the reasons are in `docs/journal/`, the designs in `docs/mods/`.

States: `[ ]` todo, `[~]` in progress, `[x]` done and verified, `[-]` dropped (with the reason).

## Not scheduled

- [x] R-3 Rehearsal for the client runs: jars that cannot go stale unseen, no `rehearsal.dir` set by hand in each worktree
- [x] R-10 Steady client scenarios: a wait on a condition instead of a count of ticks, the Rig filter's scroll checked against its own end
- [~] R-8 Krios: Storage & Logistics (vision: docs/VISION.md, "Ecosystem map")
  - [~] R-8.1 Its projects on CurseForge and Modrinth, opened early for their review time (both exist and hold the jars of 0.1.0 since 2026-12-18; remains: the approval of each, both under review since that day; the user says when)
- [ ] R-4 The Rig's first-pass choices: other Krios machines on the zone map, caves counted as rock, the survey by whole sections, glass in the no-drop list
- [ ] R-5 Art: texture polish (the Rig, the drill head, the two modules, the Magma Reactor, the dusts, the Atlasium and Hyperion drafts), the three mod icons (Core, Industry, Storage & Logistics), gallery pictures
- [ ] R-6 The dead code Error Prone reports with its rules off (`UnusedVariable`, `UnusedMethod`, ADR-047)
- [ ] R-7 Industry tier 2 (design: docs/mods/01-industry-design.md, "Tier model & tier 2")
- [ ] R-11 A faster verification loop: measure where a change's time goes (builds, game tests, the client suites, the Rehearsal round trip) and cut it
  - [ ] R-11.1 A tool in the repository for the planted bugs that prove a test can fail: plant, run, read each failure, restore and compare (a session's script so far, which once read an older run's reports and once wiped fixes not committed yet)
- [ ] R-12 KOIOS's energy alert holds for a few seconds: a machine starved one tick in several (on the core's generator alone, or on reactors too weak) makes it flicker and resyncs the core's screen each time
- [ ] R-13 Industry's machines show their items to other mods on NeoForge: they register no item handler there, so a pipe that reads only NeoForge's API does not see them (Fabric wraps them by itself; Storage & Logistics reads them since 0.1.0)
- [ ] R-14 The behavior of machine faces, thought again so that a player who discovers the mod understands it: between two machines, with a storage that touches them, and through a Quantum Transceiver (the user, 2026-12-17, after the play test of Storage & Logistics: today a face left alone gives its products below and takes its inputs elsewhere, as a furnace, a face set by hand follows its own settings, and a bottom open both ways gives without pulling)
- [ ] R-15 Upgrade targets from a world of Core 0.4.0 and Storage & Logistics 0.1.0: `tools/acceptance/versions.toml` stops at 0.3.0, and a world of 0.4.0 holds pieces and the core's generator, which the listed saves lack (ADR-031)
- [ ] R-16 A mod's built jar on the oldest Core its metadata accepts: an option of the acceptance tools, and a line in the release skill (that run before any tag of a mod whose floor is not raised; a script that was not kept did it for Industry 0.3.1 on Core 0.3.0)
- [ ] R-17 An acceptance target with another mod loaded: a pipe, a storage and an energy cable of other mods, against Storage's pieces, Industry's machines and the Flux Resonator, which no test has met

## Released

## Core 0.4.0, Industry 0.3.1 and Storage & Logistics 0.1.0 (2026-12-18, tags core/v0.4.0, industry/v0.3.1 and storage/v0.1.0)

- [x] R-8.2 Storage & Logistics, its first slice: the Quantum Transceiver, the Storage Indexer and the Storage Console, on Core's pieces and Core's own energy (plan: plans/storage-wave-1.md). Industry 0.3.1 goes with it: a face set by hand shows what it lets through, a bug its play test found

## Core 0.3.0 and Industry 0.3.0 (2026-12-04, tags core/v0.3.0 and industry/v0.3.0)

- [x] R-9 Core's future ores: the ores the coming mods will need, generated from now on, each with a use from its first release (Industry: the drill head and the Magma Reactor take them)

## Industry 0.2.0 (2026-12-03, tag industry/v0.2.0)

- [x] R-1 The Quantum Mining Rig (ADR-040 to ADR-042)

## Core 0.2.0 (2026-12-03, tag core/v0.2.0)

- [x] R-2 The Calibrator's hint on screen, placed by the player (ADR-043)

Versions released before this roadmap, up to Core 0.1.1 and Industry 0.1.1 (2026-11-25): the GitHub Releases.
