# Architecture Decision Records

One file per structuring decision, `NNN-title.md`. This index has one line per decision. Decisions are **binding**. A decision file is never rewritten: a new decision amends or supersedes it, and this index marks the old one.

- **Status** here says whether a decision still holds: `active`, or `superseded by NNN`. "amended by" names the later decisions that change a part of it: read them with it. It was first filled from the relation each decision states in its status line or its first paragraph ("Amends: ADR-030"); five more were marked by hand, from what ADR-027 and ADR-028 say further down. A decision amended only in the body of another may still be unmarked.
- The status line inside a file is the one it was written with.
- A file is one line per paragraph and per list item, with no hard wrap.
- To add a decision: take the next free number on your branch, write the file, add its line here, and mark the decisions it amends or supersedes. The check fails when two files share a number; the branch merged second renumbers its own at the rebase.

| ADR | Decision | Date | Status |
|-----|----------|------|--------|
| [001](001-multi-loader-via-multiloader-template.md) | Multi-loader via MultiLoader Template | 2026-09-20 | active |
| [002](002-minecraft-1-21-1-java-21.md) | Minecraft 1.21.1, Java 21 | 2026-09-20 | active |
| [003](003-java-not-kotlin.md) | Java, not Kotlin | 2026-09-20 | active |
| [004](004-monorepo.md) | Monorepo | 2026-09-20 | active |
| [005](005-energy.md) | Energy: internal system exposed as FE / TRE | 2026-09-20 | active, amended by 053 |
| [006](006-batch-processing-as-a-core-constraint.md) | Batch processing as a core constraint | 2026-09-20 | active |
| [007](007-datapack-driven-recipes-difficulty-config.md) | Datapack-driven recipes + difficulty config | 2026-09-20 | active, amended by 037 |
| [008](008-material-compat-through-c.md) | Material compat through `c:` tags | 2026-09-20 | active, amended by 037 |
| [009](009-versioning.md) | Versioning: SemVer per mod, monorepo tags | 2026-09-20 | active |
| [010](010-ci.md) | CI: reusable workflows in ci-workflows | 2026-09-20 | active, amended by 035 |
| [011](011-license.md) | License: LGPL-3.0, code and assets alike | 2026-09-20 | active |
| [012](012-performance-is-a-founding-constraint.md) | Performance is a founding constraint | 2026-09-20 | active, amended by 027 |
| [013](013-network-engine-lives-in-industry-behind-strict-isolation.md) | Network engine lives in Industry behind strict isolation | 2026-09-25 | active, amended by 028 |
| [014](014-ecosystem-wide-art-direction.md) | Ecosystem-wide art direction: "cold signal / warm metal", diegetic | 2026-09-28 | active |
| [015](015-per-world-server-config-in-common-edited-in-game-by-command.md) | Per-world server config in common, edited in game by command | 2026-09-29 | active, amended by 019, 040, 041 |
| [016](016-command-namespace.md) | Command namespace: canonical root = modid, diegetic aliases | 2026-09-29 | active, amended by 019 |
| [017](017-scheduled-wake-ups-ride-vanilla-scheduled-block-ticks.md) | Scheduled wake-ups ride vanilla scheduled block ticks | 2026-10-01 | active, amended by 027 |
| [018](018-krios-core-is-a-content-mod.md) | krios_core is a content mod: the three-mod ecosystem architecture | 2026-10-01 | active, amended by 028, 049, 050, 052 |
| [019](019-layered-difficulty-config.md) | Layered difficulty config: global in core, per-mod overrides | 2026-10-01 | active |
| [020](020-machine-lines-span-t1-t4.md) | Machine lines span t1→t4; simulated forms stand beside them | 2026-10-06 | active |
| [021](021-naming-register.md) | Naming register: advanced-tech line names, cosmic simulated forms | 2026-10-06 | active, amended by 054 |
| [022](022-zone-machines-pace-themselves-on-scheduled-ticks-with-idle.md) | Zone machines pace themselves on scheduled ticks with idle backoff | 2026-10-08 | active, amended by 027, 040 |
| [023](023-mixins.md) | Mixins: common, minimal, only where no loader API exists | 2026-10-08 | active |
| [024](024-autonomous-machines-take-no-consumable-prerequisite.md) | Autonomous machines take no consumable prerequisite; tool enchantments become modules | 2026-10-09 | active |
| [025](025-the-zone-machine-core-splits.md) | The zone-machine core splits: zone core, planting layer, direct clients | 2026-10-09 | active |
| [026](026-the-reaper-array-merges-into-the-phase-death-field.md) | The Reaper Array merges into the Phase Death Field | 2026-10-13 | active |
| [027](027-machines-tick-through-a-managed-device-scheduler.md) | Machines tick through a managed device scheduler | 2026-10-13 | active |
| [028](028-krios-core-is-extracted-before-the-first-public-release.md) | krios_core is extracted before the first public release | 2026-11-22 | active |
| [029](029-recipe-viewers.md) | Recipe viewers: native JEI and EMI plugins, optional, in common code | 2026-11-23 | active, amended by 032 |
| [030](030-acceptance-tests-run-without-the-user.md) | Acceptance tests run without the user: servers over RCON, clients under Rehearsal | 2026-11-23 | active, amended by 031, 033, 034, 035, 036, 048 |
| [031](031-upgrade-test.md) | Upgrade test: a release's world is rebuilt from its published jars, never archived | 2026-11-25 | active |
| [032](032-recipe-transfer.md) | Recipe transfer: vanilla clicks, routed by the machine's menu | 2026-11-25 | active |
| [033](033-terminals-describe-themselves.md) | Terminals describe themselves: a readout and named controls, read by tests | 2026-11-25 | active |
| [034](034-unit-tests.md) | Unit tests: JUnit in each mod's common, run by every build | 2026-11-25 | active |
| [035](035-gametests.md) | GameTests: in each mod's jar, a vanilla generator in common, registered per loader | 2026-11-25 | active, amended by 036 |
| [036](036-ci-runs-the-asset-checks-and-the-gametests.md) | CI runs the asset checks and the GameTests | 2026-11-25 | active, amended by 045 |
| [037](037-every-ore-through-the-grinder.md) | Every ore through the grinder: Krios dusts for the vanilla metals, tag results for the rest | 2026-11-26 | active, amended by 038 |
| [038](038-yield-doubles-then-stops-at-two-points-per-tier.md) | Yield doubles, then stops at two points per tier | 2026-11-27 | active |
| [039](039-the-magma-reactor.md) | The Magma Reactor: lava in bulk, fluid faces, Energy capped per tier | 2026-11-27 | active, amended by 049 |
| [040](040-the-quantum-mining-rig.md) | The Quantum Mining Rig: a detached zone, a filter, chunk loading as a module | 2026-11-30 | active, amended by 041 |
| [041](041-a-mod-declares-its-own-settings-in-cores-server-config.md) | A mod declares its own settings in core's server config | 2026-12-01 | active |
| [042](042-chunk-loading-through-krioss-own-tickets-saved-with-the.md) | Chunk loading through Krios's own tickets, saved with the level | 2026-12-02 | active |
| [043](043-the-hud.md) | The HUD: an element the player places, behind a key with no default | 2026-12-02 | active |
| [044](044-the-common-process-rules.md) | The common process rules: one file per decision, a journal, a status file | 2026-12-02 | active |
| [045](045-the-check.md) | The check: assets, a file size ratchet, the ADR numbers, the unit tests | 2026-12-02 | active, amended by 046, 047 |
| [046](046-no-layout-formatter.md) | No layout formatter: a white space hygiene check | 2026-12-02 | active |
| [047](047-static-analysis.md) | Static analysis: Error Prone and ruff, a short list of rules | 2026-12-03 | active |
| [048](048-rehearsal-by-released-version.md) | Rehearsal by released version, not from a checkout | 2026-12-03 | active |
| [049](049-the-ores-of-the-coming-mods-are-generated-early.md) | The ores of the coming mods are generated early, each with a use from its first release | 2026-12-04 | active |
| [050](050-one-conduit-for-every-use.md) | One conduit for every use, with pieces mounted on it | 2026-12-05 | active |
| [051](051-storage-follows-ae2s-model.md) | Storage & Logistics follows AE2's model: everything passes through the network's storage | 2026-12-05 | active, amended by 060 |
| [052](052-logistics-hangs-on-koios.md) | Logistics hangs on KOIOS: a formed core required, from tier 1, the core's tier sets the rate | 2026-12-05 | active |
| [053](053-logistics-costs-energy.md) | Logistics costs energy; the core has a miniature generator and Core lets the energy of other mods in | 2026-12-05 | active |
| [054](054-the-names-of-storage-and-logistics-first-pieces.md) | The names of Storage & Logistics' first pieces | 2026-12-06 | active |
| [055](055-the-piece-contract-and-the-mounted-conduit.md) | The piece contract and the mounted conduit | 2026-12-08 | active, amended by 057 |
| [056](056-cores-energy-a-generator-read-from-the-clock-an-inlet-that-never-ticks.md) | Core's energy: a generator read from the clock, an inlet that never ticks | 2026-12-12 | active, amended by 059 |
| [057](057-how-transport-is-built.md) | How transport is built: the network's storage, the two pieces, their screens | 2026-12-12 | active |
| [058](058-storages-packets-the-storage-console-only.md) | Storage's packets: the Storage Console's, and no other | 2026-12-13 | active |
| [059](059-the-cores-generator-keeps-a-share-for-the-pieces.md) | The core's generator keeps a share for the pieces on the conduit (amends 056) | 2026-12-15 | active |
| [060](060-a-transceivers-mode-is-said-from-the-block-it-serves.md) | A Quantum Transceiver's mode is said from the block it serves: an input feeds it, an output empties it (amends 051) | 2026-12-17 | active |

## Resolved outside ADRs

- Base Java package: **`io.lakio.krios.<mod>`** — user owns lakio.io (2026-09-20).
- Remote: https://github.com/JordanOlivet/krios, private until the first release (2026-09-20), public since.
