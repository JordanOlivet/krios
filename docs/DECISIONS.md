# Architecture Decision Records

Lightweight ADR log. One entry per structural decision; newest at the bottom. Revisit only with a written superseding entry.

## ADR-001 — Multi-loader via MultiLoader Template

**Date**: 2026-09-20 · **Status**: accepted

Target NeoForge + Fabric from a shared `common` source set, following the MultiLoader Template pattern (Gradle subprojects `common` / `neoforge` / `fabric`).

- Rejected: single-loader (halves the audience for a public ecosystem).
- Rejected: Architectury (imposes a runtime API dependency on every player; less control).
- Cost accepted: platform abstraction layer maintained by us, notably around energy.
- Pristine template kept in `templates/multiloader/` (branch `1.21.1` of jaredlll08/MultiLoader-Template); the template's `forge/` subproject is dropped when instantiating — we ship NeoForge + Fabric only.

## ADR-002 — Minecraft 1.21.1, Java 21

**Date**: 2026-09-20 · **Status**: accepted

Start on MC 1.21.1 (existing experience: neo-voxy, mc-test-harness; rich surrounding mod ecosystem for compat testing). Multi-version support (Stonecutter) deliberately deferred until the first mod is stable.

## ADR-003 — Java, not Kotlin

**Date**: 2026-09-20 · **Status**: accepted

Runtime performance is identical (same bytecode); the decision is about the dependency chain. Kotlin would add a language adapter per loader (Kotlin for Forge + Fabric Language Kotlin), meaning two external dependencies to keep aligned and extra lag on every MC update. Mixins are Java regardless. Not worth it for a public multi-loader ecosystem.

## ADR-004 — Monorepo

**Date**: 2026-09-20 · **Status**: accepted

Single git repository holding docs, shared library, all mods, templates and tools. Each mod stays a standalone Gradle build. Rationale: solo development with a fast-moving shared library — cross-cutting refactors in one commit, no version dance. Splitting later with `git filter-repo` remains possible and history-preserving.

## ADR-005 — Energy: internal system exposed as FE / TRE

**Date**: 2026-09-20 · **Status**: accepted

Internal energy abstraction in `krios_core`, exposed natively as Forge Energy capabilities on NeoForge and Team Reborn Energy on Fabric. Immediate interop with the tech mods present in modpacks. Rejected: closed custom energy (isolates the ecosystem).

## ADR-006 — Batch processing as a core constraint

**Date**: 2026-09-20 · **Status**: accepted

Machine logic computes "N operations elapsed" arithmetically per tick (or lazily on interaction) instead of iterating per item. Extreme speeds are a headline feature; per-item ticking would melt servers and is forbidden from day one. The batch engine lives in `krios_core`.

## ADR-007 — Datapack-driven recipes + difficulty config

**Date**: 2026-09-20 · **Status**: accepted

All machine recipes are standard datapack recipe types. Progression difficulty (costs, gating) is configurable. Pack makers must be able to rebalance everything without touching code.

## ADR-008 — Material compat through `c:` tags

**Date**: 2026-09-20 · **Status**: accepted

New ores are few and theme-specific; common metals (tin, steel, titanium, …) are consumed through `c:` convention tags so any modpack's extended ore set satisfies recipes automatically.

## ADR-009 — Versioning: SemVer per mod, monorepo tags

**Date**: 2026-09-20 · **Status**: accepted

- Each mod versions independently (SemVer) in its own `gradle.properties`; one version number covers both loaders.
- MAJOR bumps also cover **saved-world compat breakage** and addon-facing API breakage — what players and addon authors actually track.
- The Minecraft version lives in file names and metadata only, never in the mod version: `krios_industry-<loader>-<mc>-<version>.jar`. Multi-version builds (Stonecutter, later) reuse the same mod version across MC targets.
- Git tags are mod-prefixed: `industry/v0.1.0`, `core/v0.3.2`. Tags drive releases.
- `krios_core` is versioned separately and shipped jar-in-jar inside each mod; players never download it directly.

## ADR-010 — CI: reusable workflows in ci-workflows

**Date**: 2026-09-20 · **Status**: accepted

- GitHub Actions. Build logic lives in `JordanOlivet/ci-workflows` (public) as the reusable `build-gradle-mod.yml`; krios keeps thin per-mod callers with path filters (`mods/<mod>/**` + `libs/core/**`).
- Gradle/Loom/NeoForm caches handled by `gradle/actions/setup-gradle`; `ubuntu-latest` runners (mod builds are cross-platform).
- Releases: deferred until the first publishable version — planned as tag-triggered (`<mod>/v*`) workflow building both jars and publishing via `mc-publish` (Modrinth + CurseForge + GitHub Release, `MODRINTH_TOKEN`/`CURSEFORGE_TOKEN` secrets).
- In-game testing: GameTest framework (`runGameTestServer`, headless-friendly) wired once the first machines exist; heavy client tests stay local via mc-test-harness.

## ADR-011 — License: LGPL-3.0, code and assets alike

**Date**: 2026-09-20 · **Status**: accepted

- Whole ecosystem under **LGPL-3.0-or-later** (SPDX `LGPL-3.0-or-later`), one license for code and assets — no split terms to maintain.
- Effect: modpacks redistribute freely, addons link freely, forks/derivatives must stay open source. Same choice as AE2.
- Rejected: MIT (allows closed forks of original mechanics), GPL-3.0 (legal grey zone for third-party addons), ARR (blocks modpack redistribution).
- Root `LICENSE` (LGPL-3.0) + `LICENSE.GPL` (GPL-3.0, incorporated by reference — both must ship).
- TODO when build conventions solidify: bundle `LICENSE` into each built jar.

## ADR-012 — Performance is a founding constraint

**Date**: 2026-09-20 · **Status**: accepted

Ultra-high performance is a product pillar, not an optimization pass. Rules applying to every mod in the ecosystem:

- **No per-tick, per-item work in hot paths** — machine logic computes batches arithmetically (extends ADR-006).
- **Idle costs nothing**: block entities never tick while idle — schedule wake-ups (next completion time) instead of polling every tick.
- **Zero allocation in hot paths**: no boxing, no streams, no lambda captures inside tick/render loops; reuse mutable state where the JVM cannot elide it.
- **Data-oriented where it counts**: prefer primitive arrays/flat structures over object graphs for per-machine runtime state.
- **Network discipline**: sync deltas, throttle block entity sync, never broadcast full state per tick.
- **Measured, not assumed**: profile with spark/JFR before each release; a feature that tanks TPS/FPS does not ship until fixed.

## ADR-013 — Network engine lives in Industry behind strict isolation

**Date**: 2026-09-25 · **Status**: accepted

The network engine (connectivity graph + transfers — the ecosystem's future backbone) is implemented inside `mods/industry` common as a self-contained `network/` package, instead of bootstrapping `krios_core` now. Extraction to `krios_core` happens when a second mod needs it: by then the API has a real consumer instead of guesses, and `templates/multiloader` makes the bootstrap cheap.

Three rules keep that extraction mechanical (a package move, not a refactor), enforced from the first commit:

1. **One-way dependency**: `network/` never imports Industry code (machines, registries, KOIOS, `KoiosBalance`). Machines implement the engine's interfaces (node and flow contracts); the KOIOS core is just a registered node type like any other.
2. **The graph is never persisted**: it rebuilds from world state, event-driven (same philosophy as the multiblock revalidation). Blocks save only their own state (e.g. per-face config in their block entity) — so extraction implies zero save-format migration.
3. **No balance in the engine**: rates, caps and unlocks are supplied by the consuming mod, never hardcoded in the engine.

- Rejected: creating `krios_core` immediately (freezes a public API with zero consumers; adds build/CI/version dance before any second client exists).

## ADR-014 — Ecosystem-wide art direction: "cold signal / warm metal", diegetic

**Date**: 2026-09-28 · **Status**: accepted

One art direction for the whole ecosystem, recorded in `docs/ART-DIRECTION.md` (binding reference; palette files in `docs/art/`):

- **Palette direction A**: cyan = software/AI, amber + copper = hardware/heat, gunmetal metal, near-black screens. Color roles are contracts — one color means one thing everywhere, across all mods.
- **Diegetic interfaces**: machine UIs are KOIOS terminals (shared chrome component), not vanilla-style menus; vanilla spirit kept (low-res, simple, uncluttered). Hi-res art allowed only inside framed diegetic displays (e.g. the KOIOS head video feed).
- **Distinct silhouettes**: every machine identifiable by shape alone; 1-block unit with small visual overhangs allowed (hitbox unchanged); structural blocks stay full cubes.
- **Multiblock look ≠ mechanic**: build mechanics never change for looks — only the FORMED representation is sculpted (per-position JSON shell + BER animated centerpiece).
- **In-house guide** ("KOIOS Archives", phased): no Ponder/Patchouli dependency — multiloader/license risk, and the guide's identity is KOIOS explaining its own ecosystem, entries growing with its level.
- Rejected: per-mod divergent styles; strict low-res dogma; external guide libraries.

## ADR-015 — Per-world server config in common, edited in game by command

**Date**: 2026-09-29 · **Status**: accepted

Mod configuration (first content: the ADR-007 difficulty multipliers `energy_cost` and `xp_rate`) lives in a per-world properties file, `<world>/serverconfig/krios_industry-server.properties`, owned by common code (`config/IndustryConfig`): lazy per-server cache (reloads when the singleplayer world changes), human decimals in the file, permille ints in game logic, failure-tolerant IO, file materialized on first use. Application points route through `KoiosBalance.scaled*` — it stays the single balance hookup. In-game editing is `/koios config [key] [value]` (ops, applied live, persisted immediately).

- Per-world (the NeoForge serverconfig location, implemented loader-agnostically via `getWorldPath`): balance is a property of a world like vanilla difficulty; saves can carry different tunings.
- No loader config API and no external library: NeoForge `ModConfigSpec` + Fabric Cloth Config/ModMenu would split config into per-loader code and formats, add hard Fabric dependencies, and produce generic screens against the diegetic AD (ADR-014). Rejected.
- Client display never reads config directly; anything a GUI shows keeps riding ContainerData (the constants-are-never-synced rule holds because scaled values are synced, thresholds stay constants).
- Later, without new dependencies: a codex-style config screen in common, hooked through NeoForge's native mod-list config button and a ModMenu soft entrypoint on Fabric (compile-only).

## ADR-016 — Command namespace: canonical root = modid, diegetic aliases

**Date**: 2026-09-29 · **Status**: accepted

User-facing commands root at the modid — `/krios_industry config`, `/krios_industry koios <info|xp|level|energy>` — so a player who knows the mod's name can discover them by completion; lore names are not an interface. Short diegetic aliases are allowed on top when they carry flavor: `/koios ...` stays as an alias of the KOIOS subtree only (talking to the AI; `config` is a mod knob, not a core one, and is not aliased). Every Krios mod follows the same shape.

- Deferred: a shared `/krios <mod> ...` ecosystem root once a second mod ships — Brigadier merges same-name literals, so each mod can graft its section; permission checks must then sit on the mod-section nodes, not the shared root.

## ADR-017 — Scheduled wake-ups ride vanilla scheduled block ticks

**Date**: 2026-10-01 · **Status**: accepted

ADR-012's tickless idle always promised "scheduled wake-ups" for the few jobs that must poll a passive neighbor — first client: pulling items from an adjacent chest (item transport, tier 2). The mechanism is the vanilla scheduler: `Level.scheduleTick(pos, block, delay)` + `BlockBehaviour.tick`. It is per-block, allocation-free, **persisted with the chunk save** (a pending wake survives save/load for free), and costs exactly zero for every machine that has no manual item face.

- Only machines with at least one MANUAL item face reschedule (~30 ticks); the chain is entered from player actions (face-config edits, neighbor changes) and from the wake itself — never from chunk load, where tick scheduling is unsafe; persistence of pending ticks covers reloads.
- Rejected: a custom per-level wake queue (same semantics, more code, not persisted) and any always-on ticker (ADR-012).

## ADR-018 — krios_core is a content mod: the three-mod ecosystem architecture

**Date**: 2026-10-01 · **Status**: accepted

The item-transport withdrawal (see the industry design doc, revision 2026-10-01) exposed the real boundary: Industry kept fencing features off as "krios_storage territory", and KOIOS has grown into the ecosystem's spine (tiers, ritual, network governance) — no longer an Industry subsystem. The ecosystem is therefore three mods with a settled ownership map, and `krios_core` is a standalone **content mod** ("Krios: Core"), not the jar-in-jar library ADR-009 imagined — registered content cannot be embedded twice, and core owns blocks and items. It is a hard dependency of every Krios content mod, auto-resolved by launchers; ADR-009's versioning and tagging (`core/vX.Y.Z`) are unchanged, its jar-in-jar line is superseded.

- **Ownership map** — `krios_core`: network engine, KOIOS complete (structure, casings, XP/levels/tiers, ritual, diversity, AI head), face-config system, Neural Conduit (backbone), Calibrator, blueprint/projection system, chronite/neurite ores + worldgen, compute chip, Codex framework, the ADR-014 UI chrome, command and config infrastructure. `krios_industry`: machines, modules, upgrade kits, batteries, machine recipes, LOCAL item flow (adjacency + manual passive-container exchange). `krios_storage`: transport cable, run-scoped routing, then buses/digitization/remote access (opening brief consigned 2026-10-01).
- **KOIOS tiers are the ecosystem's progression spine**: each content mod hangs its features on core tiers (cable transport = a core tier 2 unlock, shipped by storage). "Tiers ship as complete slices" becomes per-mod slices aligned on the shared skeleton.
- **Content mods never depend on each other** — only on core. Cross-mod recipes ride `c:` tags (ADR-008).
- **Inter-mod contract**: plain Java API in core — report operations (key, count, base XP), read level/effective tier, declare flow ports and face config, energy port/sink interfaces, scheduled-wake helper (ADR-017). The progression curve and diversity live in core; per-operation XP values and machine rates stay in each mod.
- **Sequencing**: finish Industry's tier-2 queue first (solar, Mk II modules, energy module, Codex), then extract core — the ADR-013 trigger honored at last: the second consumer is krios_storage's start — then storage v0. Builds stay per-mod in the monorepo, linked by Gradle composite build (`includeBuild`); CI keeps one thin caller per mod.
- **Accepted cost**: KOIOS content changes namespace (`krios_industry:*` → `krios_core:*`); pre-release test worlds break, assumed knowingly.

## ADR-019 — Layered difficulty config: global in core, per-mod overrides

**Date**: 2026-10-01 · **Status**: accepted

Extends ADR-015 (mechanism untouched: per-world properties, decimals in file / permille ints in logic, lazy per-server cache, in-game editing per ADR-016). The **shared difficulty vocabulary** (`energy_cost`, `xp_rate`, later the yield curve) lives in core's `serverconfig/krios_core-server.properties` — the global layer. Each mod's own file may **override** any shared knob; an absent key means *inherit*. Mod-private knobs exist only in their mod's file.

- Resolution order: mod override → global → built-in default. The `scaled*` helpers move to core and resolve per calling mod.
- `/krios_core config <knob>` edits the global; `/krios_<mod> config <knob>` edits that mod's override, with an `inherit` action to drop it; displays always show the effective value and its origin.
- One knob turns the whole ecosystem for pack makers; full per-mod granularity stays available (the P3 trade-off dissolved, session 2026-10-01).

## ADR-020 — Machine lines span t1→t4; simulated forms stand beside them

**Date**: 2026-10-06 · **Status**: accepted

Tier 1 was the MVP and tier 2 only validated the t1→t2 upgrade path; neither defines the content model. Settled in the machine roadmap session (user vision):

- **Every machine is a line.** Its base version lands at tier 1 (nearly every vanilla function gets a basic automation there — the solar panel moves to t1), and each tier brings an improved version of the same line through the existing upgrade kit and `min(machine tier, core tier)` rule — one interface across t1→t4, give or take exceptions. A machine may debut later than t1 only when it truly justifies it (tier-2 candidates: the quarry, whose draw and reach would break the t1 energy economy; the magmatic generator, gated by nether lava).
- **The simulated form is a separate block beside the line, not its last tier.** At tier 4 the player unlocks both the line's t4 machine (fastest, still acting on the world — for players who want to see it happen) and the line's *simulated* counterpart: the process is containerized inside the block (Docker as the reference) and run through space-time manipulation at outsized speed and yield. Different needs → different interface (no zone; inputs are the process's seeds — seed + soil, a mob's neural imprint...). Informally "t5", gated as a tier-4 unlock. It is the concrete meaning of the tier-4 name, Transcendence: KOIOS stops acting on the world and simulates it. Pure computation, no world interaction — the most ADR-012-friendly machine there is; energy scales with throughput, the single balance lever. Energy *generators* get an analogous concept, not yet designed.
- **Network energy only**: process machines run on network energy, never on fuel, unless explicitly specified (generators are the exception by nature).
- **No cross-mod crutch**: a machine's feature set never waits on another content mod (ADR-018's no-dependency rule applied to design, not just code). A quarry throttled by hopper throughput still ships whole; storage only makes it better.
- **Tool-scale counterparts** (a handheld excavator) belong to a future Krios: Technologies, never to Industry blocks.

## ADR-021 — Naming register: advanced-tech line names, cosmic simulated forms

**Date**: 2026-10-06 · **Status**: accepted

The roadmap names (ADR-020) and the MVP's plain names (Generator, Crusher, Induction Furnace, Solar Panel) were placeholders. They read as low-tech and generic, while the fiction is an AI coupling space-time mechanics to process matter. Settled in a dedicated naming pass (user calls throughout):

- **Line machines (t1→t4)**: names that read as advanced technology, with sci-fi allusions to AI, quantum mechanics and physics. Invented words are allowed. Varied word shapes, no uniform suffix: an earlier "Latinate -or" proposal was rejected as heavy and artificial. Families are welcome where the function is shared (Reactor, Pod).
- **Simulated forms (t5)**: a deliberate register shift from engineering to cosmology. KOIOS no longer builds machines, it bottles worlds. Each form gets a distinct, non-generic name that reads as end-game at a glance. One simulated block may serve several lines: each form is still a block of its own (ADR-020 holds).
- **Kept**: Calibrator, Codex, Neural Casing/Conduit, Compute Chip, Upgrade Kit, the modules, the ores (Chronite, Neurite), and the `Mk II/III/IV` suffix (t1 carries no suffix).
- **Everything is renamed, ids included** (pre-release, dev worlds only): registry ids, packages, classes, lang keys, assets, and the recipe type `krios_industry:crushing` → `krios_industry:grinding`. French names agree in gender in Codex prose (Matrice and Forge are feminine).

| Line (EN / FR / id) | Simulated form (EN / FR / id) |
|---|---|
| Thermal Reactor / Réacteur thermique / `thermal_reactor` | — (generators' analog not designed) |
| Magma Reactor / Réacteur magmatique / `magma_reactor` | — |
| Photon Array / Matrice photonique / `photon_array` | — |
| Fractal Grinder / Broyeur fractal / `fractal_grinder` | — |
| Plasma Forge / Forge à plasma / `plasma_forge` | — |
| Chrono Farmer / Chronoferme / `chrono_farmer` | Dyson Garden / Serre de Dyson / `dyson_garden` |
| Cyclic Forester / Sylviculteur cyclique / `cyclic_forester` | Timeless Forest / Forêt intemporelle / `timeless_forest` |
| Quantum Lure / Leurre quantique / `quantum_lure` | Abyss Aggregator / Agrégateur abyssal / `abyss_aggregator` |
| Quantum Mining Rig / Excavateur quantique / `quantum_mining_rig` | Entangled Graviton Core / Noyau à gravitons intriqués / `entangled_graviton_core` |
| Breeding Pod / Capsule d'élevage / `breeding_pod` | Genesis Engine / Moteur de Genèse / `genesis_engine` (shared) |
| Harvest Pod / Capsule de récolte / `harvest_pod` | Genesis Engine (shared) |
| Bio Synthesizer / Bio-synthétiseur / `bio_synthesizer` | Oblivion Engine / Moteur du Néant / `oblivion_engine` (shared) |
| Phase Death Field / Champ de mort phasique / `phase_death_field` | Oblivion Engine (shared) |
| Reaper Array / Faucheuse matricielle / `reaper_array` | Oblivion Engine (shared) |

- **Neural imprint → Engram / Engramme / `engram`.** Genesis and Oblivion Engine share one word for opposite functions (life's loop vs. death's loop), and the pairing is intended.
- **Watch points**: *Entangled Graviton Core* (23 characters) may overflow GUI titles and JEI, so shorten it to *Graviton Core* if it does. *Excavateur quantique* means the future Krios: Technologies handheld tool must not be named "excavateur". *Killing Field* was rejected because of its Cambodian-genocide connotation.
- Supersedes the design doc's "Naming: sober, no prefix" line.

## Open questions

*(none — next ones will come from design work)*

## Resolved outside ADRs

- Base Java package: **`io.lakio.krios.<mod>`** — user owns lakio.io (2026-09-20).
- Remote: https://github.com/JordanOlivet/krios, private until first release (2026-09-20).

## ADR-022 — Zone machines pace themselves on scheduled ticks with idle backoff

**Date**: 2026-10-08 · **Status**: accepted

Zone machines (Chrono Farmer first; Cyclic Forester, Quantum Lure, creature lines next) must watch the world: crop growth rides random ticks nobody can observe, so "wake on input" (ADR-012) alone cannot drive them. Extending ADR-017, their only clock is the vanilla scheduler:

- **No ticker, ever.** Each `scheduleTick` wake processes a bounded batch of zone cells (a cursor sweeping the zone), then reschedules itself.
- **Idle backoff**: a full pass with nothing to do stretches the delay (order of 20 → 200 ticks, knobs in balance constants); the first action found restores the fast pace.
- **True stop** (no reschedule) when work is impossible, not merely absent: output buffer full, no energy, or a zone with no workable cell. The chain re-enters from player actions and state changes (item extracted, energy received, configuration edited) — never from chunk load (ADR-017); persisted pending ticks cover reloads.
- `LIT` means "working" (visual), no longer "ticker attached".
- Cells in unloaded chunks are skipped, never force-loaded.

Cost: one persisted, allocation-free scheduled tick per zone machine. Rejected: an always-on ticker scanning the zone (ADR-012), and a global zone-scan manager (same semantics, more code, not persisted).

**Amended at implementation (2026-10-08)**: the only true stop is a **full output buffer**. "No energy" cannot stop the chain — a reactor paused on a full buffer never pushes, so a stopped, starving machine would deadlock; it backs off and keeps pulling at each wake (the pull relights the producers). "No workable cell" cannot stop it either — nothing notifies the machine when the player tills its zone. Both ride the idle backoff. Shipped numbers: 10 ticks after a wake that acted, 100 after a wake with nothing to do; at most 4 x effective-tier speed factor actions per wake.

## ADR-023 — Mixins: common, minimal, only where no loader API exists

**Date**: 2026-10-08 · **Status**: accepted

The Chrono Farmer must keep its zone's farmland moist. Topping moisture up on each pass left random dry blocks between passes (vanilla shows the moist texture only at moisture 7, and every random tick away from water decrements it). The robust fix is to make the zone count as near water: NeoForge has `FarmlandWaterManager` tickets, Fabric has nothing.

- **First mixin of the codebase**: `FarmBlockMixin` injects at the head of `FarmBlock.isNearWater` and answers true for soil inside a registered zone (`HydrationZones`, a v0 static per-level index like `KoiosNetwork`). It lives in the **common** mixin config — one behavior, both loaders, no divergent paths.
- **Rule for future mixins**: only when no loader API covers the need on both sides; common config by default; a HEAD inject or the narrowest injection point, never an overwrite; each one documents its reason in its Javadoc and is listed here.
- Rejected: NeoForge tickets + a Fabric-only mixin (two code paths for one behavior), and faster re-moisturizing passes (still flickers, costs scans).

## ADR-024 — Autonomous machines take no consumable prerequisite; tool enchantments become modules

**Date**: 2026-10-09 · **Status**: accepted

The roadmap gave the Quantum Lure a rod slot whose enchantments apply and whose durability wears. The user rejected it at design time: a line machine exists to make a process autonomous, and one that must be refilled with a tool on a schedule loses most of its point.

- **No consumable is indispensable to run a machine.** Inputs that ARE the process (seeds, a generator's fuel, ores) stay; a tool the machine wears out to function does not.
- **A tool's enchantments become machine modules** on the existing points model (Mk I = 1 pt, Mk II = 2), unlocked on the KOIOS ladder like every module. The player's effort moves from refilling to crafting upgrades. First instance: the Lure and Luck modules of the Quantum Lure (enchantments with no effect once there is no tool, such as Unbreaking or Mending, get no module).
- **Machine-specific axes share the one module bay** (user call: choosing what to slot is part of the game) and are refused elsewhere by the server-side `mayPlace` gate — the energy-module precedent.
- Applies to future lines with a natural tool (Mining Rig, Reaper Array...): their enchantments come as modules, never a tool slot. Supersedes the design doc's rod-slot line and the Cyclic Forester's "shears/silk slot may come later" note.

## ADR-025 — The zone-machine core splits: zone core, planting layer, direct clients

**Date**: 2026-10-09 · **Status**: accepted

The Quantum Lure, the third zone machine, plants nothing, scans no cells and paces itself on catch timers. The core extracted with the Cyclic Forester assumed plantables throughout (plant slots, plantables-first routing, voiding toggle, cell scan, forced growth).

- **`ZoneMachineBlockEntity`** keeps what every zone machine shares: the zone (behind the screen; edge per machine — tier-driven and resizable, or fixed), the ADR-022 wake chain (a machine supplies its work step, its next delay and its idle state), energy, the output buffer, faces, the module bay, KOIOS reporting and hologram sync. Its input area is generic: each machine declares how many input slots it has (zero allowed) and what they accept, and which module axes its bay takes.
- **`PlantingZoneBlockEntity`** carries the plant slots, the cell scan with its cursor and pass bookkeeping, Speed as forced random ticks, and the plantables-first routing with the warned voiding toggle. The Chrono Farmer and the Cyclic Forester extend it; their behavior does not change.
- **Direct clients** (the Quantum Lure first; the creature lines likely) extend the core and own their work model.
- Menus and terminals follow the same split (zone menu/screen base, planting menu/screen, per-machine work areas).
- Rejected: reusing the plant slots as a rod or input slot behind flags (routing and voiding logic would leak into machines with no plantables), and a separate non-zone base for the Lure (it still has a zone, a hologram and the zone pacing).

**Amended with the Breeding Pod (2026-10-09)**: the output buffer's size is declared per machine like the inputs, zero allowed — the Breeding Pod produces animals, not items. The core also offers push-only wakes (a non-empty buffer drains between work wakes) and an immediate wake on a module swap (user play-test calls on the Lure).

**Amended with the Harvest Pod (2026-10-13)**: the creature lines get their own layer, as the planting machines did. **`CreatureZoneBlockEntity`** extends the core and carries the three-block creature zone box, the animal scan grouped by species, the synced census (rendered by one shared Census annex panel on the terminals) and the time acceleration (Speed on animals). The Breeding Pod and the Harvest Pod extend it; the Reaper Array is expected to. Extracted at the second client (rule of two); the Breeding Pod's behavior, NBT keys and slot layout do not change.

## ADR-026 — The Reaper Array merges into the Phase Death Field

**Date**: 2026-10-13 · **Status**: accepted

The roadmap (ADR-020/021) carried two killing machines: the Reaper Array for livestock in a pen and the Phase Death Field for every mob in a zone. Once the creature layer existed (ADR-025, Harvest Pod amendment), the user called it: they would be one machine doing exactly the same thing on two creature families, and both need the same heavy part (a fake player for XP and player-only drops).

- **The Reaper Array is dropped.** Its role moves into the **Phase Death Field**, which kills in its zone and filters its targets (livestock, monsters, or both).
- **Spare the breeders** (user): an optional rule keeps N adults per species alive, player-set with -/+ like the Breeding Pod's cap, so a pen keeps breeding; babies are always spared. A Breeding Pod (fills up to its cap) next to a Phase Death Field (harvests above N) is the automated ranch.
- **Nothing is protected by default** (user): tamed animals, named mobs, villagers, golems and bosses fall to the filter like the rest — the player answers for where the field stands. Players are never targets by construction (the scan covers mobs). A later filtering module may offer finer choices.
- **Architecture**: the Phase Death Field is the third client of the creature layer, whose scan widens from animals to mobs (scan class per machine; census unchanged).
- The simulated form does not change: both machines already pointed at the Oblivion Engine. The `reaper_array` id is never registered; ADR-021's naming table keeps the row as history.

## ADR-027 — Machines tick through a managed device scheduler

**Date**: 2026-10-13 · **Status**: accepted

Play kept surfacing responsiveness papercuts (outputs leaving only after an action, modules applying at the next action), each patched on top of the tickless chains (ADR-012 "idle costs nothing", ADR-017 scheduled wakes, ADR-022 zone pacing). The user asked to settle the model before the storage mod, which will need AE2-grade ticking. Measured first (commit 8d9a72f, a temporary `/krios_industry bench`, NeoForge dedicated dev server, three suites at 10,000 / 20,000 / 10,000 nodes, cost per node and tick over the baseline):

| Model | µs / node / tick |
|---|---|
| Vanilla ticker, empty | 0.085 |
| Vanilla ticker, machine-like work (check per tick, batch every 10) | 0.13–0.14 |
| Scheduled tick every 10 ticks, same batch | 0.13–0.15 |
| One manager iterating plain objects, same work | 0.03–0.056 |
| Vanilla ticker + `setChanged()` every tick | 0.43 |

Findings: ticking is cheap (10,000 always-ticking machines ≈ 1.3 ms of a 50 ms tick); a scheduled tick costs about 1.3 µs per wake, so at an active cadence it saves nothing over a ticker and only wins on long sleeps; per-tick `setChanged()` is the real trap (3× all the rest); a single managed loop is 2–3× cheaper than vanilla tickers.

**Decision (user, option D)**:

- **A per-level `TickManager`** drives every machine. A machine is a **device** in one of three states: **awake** (ticked every tick; its work keeps its own cadence counters, while flows, module changes and GUI data react at once), **probing** (asleep, woken after N ticks — zone machines watching a world that changes without telling them), **asleep** (woken only by an alert: insertion or extraction, neighbor change, energy received, module swap, button, network change).
- Devices register in `setLevel` and leave in `setRemoved` (chunk unload included); a device ticks only while its chunk ticks, like vanilla. One level-tick hook per loader (NeoForge level tick event, Fabric end-world-tick); the manager itself is common code under ADR-013-style isolation, extracted to krios_core with the network engine (ADR-018).
- It **replaces** the LIT-gated vanilla tickers (reactor, grinder, forge, photon array) and the scheduled-tick chains (ADR-017 manual item faces, ADR-022 zone wakes). `LIT` becomes purely visual.
- **ADR-012 is amended**, not dropped: idle still costs nothing (an asleep device is never visited), batches stay arithmetic, zero allocation in the tick path. What goes is "an active machine does not tick". New rule: **`setChanged()` only when persistent state actually changes, never as a per-tick habit**.
- Sleep state is not persisted: a device wakes once on load and falls asleep again if idle.
- Rejected: B (a vanilla ticker gated by an `AWAKE` blockstate — cheaper to build, but slower and to be redone for storage), C (always-on vanilla tickers), and keeping the scheduled chains (A).

## ADR-028 — krios_core is extracted before the first public release

**Date**: 2026-11-22 · **Status**: accepted

ADR-018 scheduled the extraction of `krios_core` for the start of krios_storage, and accepted that the KOIOS content would change namespace then. The user decided to publish Industry now so that it can be found and added to modpacks: once worlds exist outside the dev runs, that namespace change would break them. The extraction therefore happens before the first release (user call), and the ids below are final.

- **`mods/core`** (`krios_core`, "Krios: Core", package `io.lakio.krios.core`) is a standalone multiloader build like Industry. It owns the ids `koios_core`, `neural_casing`, `neural_conduit`, the four ores, `chronite_shard`, `raw_neurite`, `neurite_dust`, `neurite_ingot`, `calibrator`, `compute_chip`, the `koios_data` component, the `koios_core` and `calibrator` menus, the ore worldgen and the `c:` material tags, with their assets, loot tables, recipes and recipe advancements. Its recipes only use its own items and `c:` tags, so core is craftable alone.
- **Code that moved**: `network/`, `koios/`, `tool/` (Calibrator, blueprints), `cable/`, `tick/` (the ADR-027 scheduler, moved now instead of with storage), `energy/` (`EnergyBuffer`, `EnergyStats`, `EnergyReport`), `config/` (`KriosConfig`), the `IRegistrar` and `IPlatformHelper` services, and the client chrome every terminal shares (`KriosTerminalScreen`, the annex, stats, faces and Codex panels, the core and Calibrator screens, the three renderers, `ClientPrefs`). Industry keeps the machines, modules, kits, the Engram, the grinding recipe type and its own two services (`IndustryServices`: item access, fake players).
- **Build link**: Industry's `settings.gradle` includes `../core` as a composite build and substitutes `io.lakio.krios.core:krios_core-<common|fabric|neoforge>` with core's projects. Core's Gradle group is `io.lakio.krios.core` (two builds with a `:common` project in one group would collide). Dependencies name the capability `io.lakio.krios.core:krios_core`. On Fabric, Industry takes core's dev (named) jar through a variant of its own (`devElements`, capability `krios_core-fabric-dev`): a composite build hands over a project, which Loom's mod configurations cannot remap. The released jars do not embed core; `fabric.mod.json` and `neoforge.mods.toml` declare it required (`krios_core_version` in Industry's `gradle.properties`).
- **Registration is shared**: content mods register through core's `Services.REGISTRAR` under their own namespace. The NeoForge registrar keeps one deferred register per registry and namespace, and each mod attaches its own (`NeoForgeRegistrar.attach(bus, modid)`).
- **Two extension points answer ADR-018's open questions with code contributions**: `CodexEntries` (a mod registers lang key bases with an order, core draws the Codex; core's entries sit under 100 and from 800, Industry takes 100-299) and `KoiosUnlocks` (a mod declares what a level unlocks, the core terminal lists the current tier's rungs). Both are plain data registered at common init.
- **Balance splits along ADR-018's line**: core's `KoiosBalance` keeps the level curve, the tier ladder, the diversity window and the `scaled*` difficulty helpers; `IndustryBalance` holds per-operation XP and energy, machine pacing and module rungs.
- **Config and commands**: the difficulty knobs live in `serverconfig/krios_core-server.properties`, edited with `/krios_core config`; `/krios_core koios` and `/koios` carry the KOIOS tools. ADR-019's per-mod overrides are not built yet (additive later); until then `/krios_industry` has no command. Client preferences moved to `config/krios_core-client.properties`.
- **CI and releases**: one thin caller per mod (`core.yml`, `industry.yml`, both triggered by `mods/core/**`) and one release workflow per mod (`core/v*`, `industry/v*`). A core release goes out before the Industry release that needs it.
- **Not done here**: the inter-mod API is still concrete classes (machines test `instanceof KoiosCoreBlockEntity`, extend core's screens); interfaces come with the second consumer, as ADR-013 intended. Core's Codex prose still names Industry's modules in its progression ladder.
- **Accepted cost** (as in ADR-018): dev worlds made before this commit lose their KOIOS blocks, ores and materials.

## ADR-029 — Recipe viewers: native JEI and EMI plugins, optional, in common code

**Date**: 2026-11-23 · **Status**: accepted

Before the first public release (user call): the grinding recipes were invisible outside the Codex, and nothing told a viewer where the terminals' side panels are. Both JEI and EMI are common in 1.21.1 packs; EMI only reads JEI plugins when JEI is installed too, so each gets a plugin of its own.

- **Optional, never a dependency.** The mods compile against the two APIs (`compileOnly`: `mezz.jei:jei-<mc>-common-api`, `dev.emi:emi-xplat-mojmap:<v>:api`) and ship nothing of them. A plugin class loads only when its viewer asks for it, so the jars run without either, on clients and dedicated servers.
- **Plugins live in common**, package `integration/jei` and `integration/emi` of each mod. Both APIs are loader-neutral; only discovery differs: NeoForge finds the classes by their annotations (`@JeiPlugin`, `@EmiEntrypoint`), Fabric by the `jei_mod_plugin` and `emi` entrypoints of `fabric.mod.json`.
- **Core owns the chrome.** `KriosTerminalScreen.extraAreas()` lists what a terminal draws outside its frame (annex panels through `AnnexPanel.bounds`, the whole screen while the Codex is open); core's plugins hand it to JEI (`getGuiExtraAreas`) and EMI (exclusion areas) for every terminal of every mod. Core also explains the KOIOS multiblock on its item, and names its `c:` item tags (`tag.item.c.*` lang keys) so viewers show a readable tag.
- **Industry owns its recipes**: a Grinding category (input, output, energy and duration of one operation; the output slot's tooltip says the count is a tier 1 grinder on a network), the Fractal Grinders as its catalysts, the Plasma Forges on vanilla smelting, the Thermal Reactors on vanilla fuels, and an information page on the Engram, whose copy is a special crafting recipe no viewer can list.
- **Compiled against JEI 19.21.2.313**, not the latest: the newest JEI (19.76.1.478) requires NeoForge 21.1.238 while the project builds on 21.1.80, and its Fabric jar needs a newer Loom than ours. Every JEI method the plugins call was checked to exist unchanged in the 19.76 API.
- **Dev runs**: `dev_recipe_viewer` in each mod's `gradle.properties` picks what the dev clients and servers load (`jei`, `emi`, `both`, `none`), overridable with `-Pdev_recipe_viewer=`. On NeoForge the viewers sit on a `localRuntime` configuration so that Industry's composite build does not inherit core's choice; `-Pjei_runtime_version=` runs another JEI than the one compiled against. `-Pquickplay=<world folder>` opens a dev client straight into a singleplayer world.
- **Not done**: moving a recipe's items into a machine from the viewer (JEI transfer handlers, EMI recipe handlers) — the process columns vary with the tier, to be designed; clicking a machine's progress arrow to open its recipes.

## ADR-030 — Acceptance tests run without the user: servers over RCON, clients under Rehearsal

**Date**: 2026-11-23 · **Status**: accepted

The first release was checked by hand-written throwaway scripts and by the user's own play test. The user asked for tools that test as much as possible with nobody at the keyboard, for every release after 0.1.0 (which does not wait for them). `docs/analysis/test-automation.md` holds the reasoning and the layers; this entry records what was built and the choices that bind.

- **Three tools, under `tools/`** (their README: `tools/acceptance/README.md`):
  - `check_assets.py`: registered blocks and items against their resources, dangling references, EN and FR keys.
  - `acceptance/server_acceptance.py`: a dedicated server driven over RCON with no player. It builds a base, runs it, reads the world back, restarts and checks again. Targets: both dev servers, the **production jars** on the loaders and viewers pinned in `acceptance/versions.toml`, and core alone.
  - `acceptance/client_acceptance.py`: a dev client under **Rehearsal** (the user's client test mod) runs command files (`acceptance/client/*.cmd`): every terminal opened, panels clicked, the viewers' keys pressed, screenshots taken.
- **Python 3.11+ through uv** (user call), standard library only, each script with its PEP 723 header: the same footing as Rehearsal's and Farfield's scripts. Bare `python` is not assumed to be Python 3.
- **A check must be able to fail.** A check whose answer does not depend on what it claims to test is removed, and an absence is only a proof after the presence was asserted.
- **Black box on purpose.** The server tool tests what ships (jars, loaders, datapacks, a restart), from outside. It is not where per-machine rules belong: those go to GameTest (ADR-010, still to build) and to unit tests, as the analysis orders them.
- **A test client is a dev client plus `-Prehearsal`**: Rehearsal's jar (from the checkout named by `rehearsal.dir` in the repository's gitignored `local.properties`) joins the run, which gets a game directory of its own (`<loader>/runs/rehearsal`), a fixed 1280x720 window in the background and no sound. Nothing of it exists in a normal run or in a jar.
- **Screenshots are part of the result.** A client run proves that screens open and input works; whether they look right is read from the pictures, by the agent after each run and by the user once for anything new.
- **Rehearsal gained the verbs this needs** (its own repository): `use`, `hold`, `hotbar`, `screen`, `wait screen`, `close`, `slot`, `cursor`, `click`, `scroll`, `key`, `type`, for Minecraft 1.20.1 and 1.21.1.
- **Everything a run writes goes under `build/acceptance/`** (ignored): downloads, production servers, reports, screenshots. Dev server targets delete the server world of the usual run dirs; nothing else of the user's is touched.
- **Not built**: unit tests, GameTest, the upgrade test on a previous release's world, production clients, Fabric clients, baselines for the screenshots, any of it in CI.

## ADR-031 — Upgrade test: a release's world is rebuilt from its published jars, never archived

**Date**: 2026-11-25 · **Status**: accepted · **Amends**: ADR-030 (the upgrade test is built)

ADR-009 promises that only a MAJOR bump breaks saved worlds, and nothing checked it. Since 0.1.0 players have worlds. `server_acceptance.py` gains the targets `neoforge-upgrade` and `fabric-upgrade` (group `upgrade`, part of `all`).

- **The fixture is derived, not stored.** A release's world is built on demand by the jars of that release, downloaded from its GitHub Releases, and cached under `build/acceptance/fixtures/` (ignored). No world goes into git or onto a release page: a world is megabytes of binary per release and loader, and the jars and the tag are already immutable and public.
- **The scenario is the tool at the release's tag**, loaded as a module (`git show <tag>:tools/acceptance/server_acceptance.py`). Its `phase_build` runs on the released jars, its `phase_verify` on the built jars. The current scenario cannot build an old world: it grows with every machine, and a release does not have the machines added after it. What the release's own test asserted after a restart is the definition of "the world still works".
- **`phase_build(c, server, r) -> int` and `phase_verify(c, server, r, xp)` are therefore a contract** between versions of the tool: their signatures and what they use of their arguments stay.
- **Releases are listed by hand** in `versions.toml` (`[[upgrade.from]]`), one per release whose saves differ from the ones listed. 0.1.0 is the first; 0.1.1 changed icons only.
- **A load is also judged by its log**: no warning or error naming a Krios id, which is how both loaders report a missing registry entry.
- **Run it** before a release, and after a change to a registered id, a block entity's NBT, a data component or the server config. It is not in CI (ADR-030: none of the acceptance tools is yet).
- **Not covered**: what the scenario of that release did not build (modules in a bay, face configuration, blueprints, a player's inventory). Those belong to the scenario first, and reach the upgrade test with the next listed release.

## ADR-032 — Recipe transfer: vanilla clicks, routed by the machine's menu

**Date**: 2026-11-25 · **Status**: accepted · **Amends**: ADR-029 (its "not done" on transfer)

ADR-029 left recipe transfer out because the process columns vary with the tier. JEI's "+" button and EMI's fill button now move a recipe's input into the open machine: grinding into the Fractal Grinder, vanilla smelting into the Plasma Forge, vanilla fuels into the Thermal Reactor. A click moves one item (one operation), a shift-click all that fits.

- **The menu decides where an item goes.** `MachineMenu.workInputSlot(stack)` answers with the slot the next item lands in, by the same election as a shift-click (`InputDistribution`: the columns of the machine's tier, fill-first or balance). The viewers know nothing of tiers; that was the open question.
- **The move is ordinary slot clicks** (pick the stack up, place on the input, put the rest back), sent and predicted like a player's. No packet of ours (the rule since the KOIOS head: no custom networking), and neither viewer's own transfer packet: JEI's needs JEI on the server, and EMI falls back to clicks itself when the server has no EMI. A server therefore needs nothing, and validates each click as any other.
- **One mover, two adapters.** `integration/MachineTransfer` (client-only) checks and moves; `MachineTransferHandler` (JEI, a full `IRecipeTransferHandler`) and `MachineEmiHandler` (EMI, an `EmiRecipeHandler`) translate each viewer's recipe into "which items are accepted" and its errors: nothing to move (the viewer's own wording), no room in the inputs, a stack on the cursor.
- **One-input recipes only.** Every machine recipe has one input; a recipe with another count gets no button rather than a partial move.
- **Contracts read from the pinned versions**: JEI 19.21.2.313 (API sources) and EMI 1.1.24+1.21.1 (API jar and sources).
- **Tested** by the viewer scenarios of the client acceptance tool, which gained `#expect slot` lines: the input empty before, one item in it after, one less in the inventory, on both loaders and both viewers; then a shift-click (all that fits), a tier 2 grinder's two columns filled first then second, and a balance-mode grinder ending 16 and 16. The shift-click needed Rehearsal to hold a click's modifiers for code that asks the keyboard (`click shift`, its `main` of 2026-11-25).

## ADR-033 — Terminals describe themselves: a readout and named controls, read by tests

**Date**: 2026-11-25 · **Status**: accepted · **Amends**: ADR-030 (the client scenarios)

The client scenarios clicked the terminals' own controls at pixels, and judged a terminal by its picture. Both were weak: a layout change moves a tab, and a panel's open state is kept between runs, so a blind click toggled from wherever the last run left it. What a terminal says (the voice line, a tier, the Codex order) was only checked by an eye on a screenshot.

- **Every terminal says what it shows**: `KriosTerminalScreen.readout()`, a map of JDK types in display order. Core's base gives the title and the network status; the machine terminal adds the voice line by its lang key, energy, tier and effective tier, the distribution mode, the panels; the KOIOS screen its level, tier, XP, unlocks, the Codex (open, page, entries in order, locked ones, the unread badge).
- **Every terminal names its controls**: `controls()`, a name, a click point and a toggle's state. `close`, `panel.<name>` (from the panel's title key), `distribution`, `codex`, `codex.entry.<name>`. A control is only listed where a click can reach it; one out of view (a Codex row below the sidebar's viewport) is brought into view first (`reveal`), by the screen's own wheel handling.
- **One Rehearsal extension, in core** (`integration/rehearsal/TerminalExtension`, optional like the recipe viewer plugins: found by name, JDK types only, inert in the jar). It holds no knowledge: `state` gains the open terminal's readout and controls, `krios press <control>` clicks one, `krios set <control> on|off` clicks a toggle only when it is not there yet. The click goes through the screen's own `mouseClicked`, at the point the terminal gave. The analysis expected one class per mod; a mod's screens extend core's, so they describe themselves and core's class serves them all.
- **Tests assert on data**: `#expect state <path> <value>` in a scenario, checked by `client_acceptance.py` like the slot expectations. Screenshots stay for what only an eye judges.
- **A new screen or control** overrides `readout()` and `controls()`; its scenario step reads and presses by name. Pixels remain for what is not ours (a recipe viewer's own buttons).
- **Release note**: Industry's screens now use API that core gains here. Its next release requires the core release that carries it.

## ADR-034 — Unit tests: JUnit in each mod's common, run by every build

**Date**: 2026-11-25 · **Status**: accepted · **Amends**: ADR-030 (its "not built: unit tests")

- **Where**: `common/src/test/java` of each mod, JUnit 5 (BOM 5.11.3), `useJUnitPlatform()`. `gradlew build` runs them, so every CI build does; `gradlew :common:test` runs one mod's alone.
- **What qualifies**: logic that needs no world and no registry. Vanilla value types are fine (`Direction`, `CompoundTag` load without bootstrapping the game): ModDevGradle's `addModdingDependenciesTo(sourceSets.test)` puts the NeoForm Minecraft on the test classpath. Anything that touches items, blocks or a level belongs to GameTest (ADR-010).
- **Logic is moved out to be tested**, not tested through a block entity: the KOIOS diversity window became `koios/DiversityWindow` (the block entity delegates and persists its keys as before; the 0.1.0 upgrade test passes).
- **Industry tests read core's numbers** (`testImplementation` of core's common): an unlock must sit on a classic level of its tier, never on a critical level or out of reach.
- **A test is proven able to fail** when it is written: one deliberate bug per mod (an evicted window key keeping its count, a tier 2 unlock on the critical level) failed three tests; the files were restored.
- **First set**: `KoiosBalance`, `DiversityWindow`, `EnergyBuffer`, `FaceConfig`, `KriosConfig.scale`, `MachineTiers`, `IndustryBalance`: 47 tests, under a second each mod.

## ADR-035 — GameTests: in each mod's jar, a vanilla generator in common, registered per loader

**Date**: 2026-11-25 · **Status**: accepted · **Amends**: ADR-010 (GameTest planned), ADR-030 (its "not built: GameTest")

The analysis left two questions to the user: where the tests live, and whether they can run against production jars. The user asked for the work and left the choice; this records it. It can be reversed by moving the classes to a dev-only test mod.

- **In each mod's jar**, package `gametest` of its common code. A separate test mod would keep them out of the jars but needs a source set, a mod descriptor and a run entry per loader and per mod. In the jars they are inert: NeoForge fires its registration event only where game tests are enabled, never in production (`GameTestHooks.isGametestEnabled` requires a dev environment); Fabric API registers the entrypoint's class always, which costs one class load, and runs nothing without its game test server.
- **A `@GameTestGenerator`**, not annotated test methods: it returns vanilla `TestFunction`s, so the class is plain vanilla in common. NeoForge's `@GameTestHolder` and `@PrefixGameTestTemplate` and Fabric's `FabricGameTest` are never needed, and both loaders name the tests and their structure the same way.
- **One arena for every mod**: `krios_core:gametest/empty`, an empty 8x8x8 structure in core's data (a generated binary NBT, `data/krios_core/structure/gametest/empty.nbt`). NeoForge keeps only the tests whose structure namespace is enabled, so its game test runs set `neoforge.enabledGameTestNamespaces=krios_core,krios_industry`.
- **Registration**: NeoForge, a mod-bus listener for `RegisterGameTestsEvent` in each mod's entry class; Fabric, a `fabric-gametest` entrypoint in each `fabric.mod.json`.
- **Runs**: `gameTestServer` (MDG run type) and `gametest` (Loom, `fabric-api.gametest`, a JUnit report) in each mod's loader builds, run dir `runs/gametest`; `tools/acceptance/gametest.py` runs them and reads the exit code and the summary line.
- **Production**: NeoForge cannot run game tests on production jars at all; Fabric could (its property works in production), not wired.
- **Every test is proven able to fail** with a planted bug when it is written (for the first five: the reactor eating the bucket, a grinder at recipe pace off the network, no tier cap, a casing that does not notify its core).
- **Not in CI yet**: the reusable build only runs `gradlew build`. The game test servers are headless and would run on a GitHub runner.

## ADR-036 — CI runs the asset checks and the GameTests

**Date**: 2026-11-25 · **Status**: accepted · **Amends**: ADR-030 (no acceptance tool in CI), ADR-035 ("not in CI yet")

- The reusable `build-gradle-mod.yml` of `JordanOlivet/ci-workflows` takes a `checks` command, run from the repository root after the build and the jar upload, with uv set up (ci-workflows#13).
- **Industry's CI** passes `uv run tools/check_assets.py && uv run tools/acceptance/gametest.py`: static checks of both mods, then both mods' game tests on the NeoForge and Fabric game test servers (Industry loads core). About three minutes more per run. It also triggers on changes to those two tools.
- **Core's CI** stays a build: every change to `mods/core` triggers Industry's CI too, which runs core's game tests. Core alone (`gametest.py --core`) is not run in CI.
- **Stay local**: the server acceptance (production jars, the upgrade from a release: minutes, downloads; to run before a release) and the client acceptance (a display, a Rehearsal checkout).

## ADR-037 — Every ore through the grinder: Krios dusts for the vanilla metals, tag results for the rest

**Date**: 2026-11-26 · **Status**: accepted · **Extends**: ADR-007 (datapack recipes), ADR-008 (`c:` tags)

The Fractal Grinder doubled chronite and neurite only. The user asked for the same chain on every material of that kind, vanilla or modded (raw iron ground into two dusts, each smelted into an ingot), before any new machine. The machines needed no change: the grinder scales a recipe's count (tiers, yield modules, 1:1 off the network) and the Plasma Forge runs vanilla smelting. What was missing is items, recipes, and a way to name a result Krios does not own.

- **Core owns three dusts**: `krios_core:iron_dust`, `gold_dust`, `copper_dust`, under `c:dusts/<metal>`, each smelted and blasted into the vanilla ingot. Core is the materials' home (ADR-028), so Krios alone gives the whole chain for vanilla. Their textures are drafts on vanilla redstone dust's shape and shading, in each metal's ramp (user call).
- **Vanilla metals follow neurite**: `c:ores/<metal>` gives raw metal, `c:raw_materials/<metal>` gives two dusts. **Vanilla gems and minerals follow chronite**: `c:ores/<name>` gives the item itself (coal, diamond, emerald, quartz, redstone, lapis). An ore recipe's count is twice what mining the block drops on average without Fortune (2 raw iron, 7 raw copper, 9 redstone, 13 lapis). Ancient debris is left out for now (user call: a balance lever for the numbers pass).
- **A result may name a tag**: `"result": {"tag": "c:dusts/tin", "count": 2}`. One recipe file per material covers whichever mod brings it, and a pack maker adds a material with one JSON. Industry ships an ore recipe and a raw recipe for fifteen metals other mods bring (aluminum, antimony, chromium, cobalt, iridium, lead, nickel, osmium, platinum, silver, tin, titanium, tungsten, uranium, zinc); the user extends the list on request.
- **Which member of the tag** (`TagOutputs`): Krios items first, then vanilla, then the other mods by namespace and path. Fixed and the same on every side; a configurable order of mods can come later without touching recipes.
- **A recipe whose result tag or ingredient has no item is unavailable**: it is loaded, matches nothing and is listed by neither JEI nor EMI. No loader condition (`neoforge:conditions`, `fabric:load_conditions`) is needed, so the files stay plain and identical on both loaders. NeoForge fills an empty tag ingredient with a named barrier: a barrier is no input.
- **Resolved late, sent resolved**: a tag result is read when the recipe is first used, never while recipes load (tags are bound after). The server sends the item it resolved to its clients, so a client shows what the server will give whatever order its tags and recipes arrive in.
- **Core ships `c:ores/<vanilla material>` item tags** pointing at vanilla's `minecraft:<name>_ores`: Fabric API 0.109 (the version the mods build against) has only `c:ores/quartz` and `c:ores/netherite_scrap`, later ones have them all. Found by the game test on Fabric, green on NeoForge.
- **Limit, a material with no dust in the pack**: its raw recipe stays unavailable (grinding raw into raw would loop), so only its ore block doubles. A dust comes with nearly every tech mod.
- **Limit, counts and the stack**: the grinder holds an operation whose result exceeds a stack. Up to tier 3 the highest multiplier is x4.5 (a bay of four Mk II yield modules; 13 lapis give 58); at tier 4 it is x6, and a count above 10 (lapis) would never fit. To settle before tier 4 (cap the count, or let the grinder spill over several operations).
- **Tests**: a unit test on the order (`TagOutputsTest`); GameTests for the doubling on a network, the tag resolution, the vanilla recipes being available, the fifteen metals being unavailable without their mod, the dusts smelting (core); the server scenario grinds raw iron and smelts iron dust on every target. Each proven able to fail with a planted bug.

## ADR-038 — Yield doubles, then stops at two points per tier

**Date**: 2026-11-27 · **Status**: accepted · **Amends**: the tier yield ladder (design, "Yield across tiers"), the points model (design 2026-10-01: no per-type cap), ADR-037 (ore counts and the stack, the limit of a material with no dust) · **Rationale**: `docs/analysis/yield-balance.md`

The yield model stacked a tier multiplier, uncapped Yield modules, two multiplied grinding steps and the forge's own Yield: one iron ore gave 81 ingots at tier 2 (243 through the forge), against 2.2 for a Fortune III pickaxe. User call: an ore or a raw metal gives two dusts, a dust gives one ingot; the mod's promise is speed, and an "infinity" upgrade will be a speed one, never a yield one.

- **One rule**: an operation gives the recipe's count, +25% per counted Yield point (quarter accumulator, ADR-006). **Counted points = the bay's total, at most 2 per effective tier** (`MachineTiers.yieldPointCap`: 2, 4, 6, 8; three times a recipe at most). No base multiplier by tier any more: tiers bring columns, modules bring speed.
- **Every machine that takes Yield** counts this way: the grinder and the zone machines, the Phase Death Field's Looting level included. Luck is another axis, uncapped.
- **The bay refuses** a Yield module that would pass the cap, before the KOIOS gate, on the client as on the server (the menus read the bay and the synced effective tier). Modules already past the cap stay, inert; the stats line shows the points counted over the cap, amber while some sit idle. No migration.
- **The Plasma Forge smelts one for one** and refuses Yield modules; one left in its bay is inert. Its yield carry (`YieldQuarters`, under one item per column) is dropped from its save.
- **The chain is linear**: metal ores grind straight into dusts (iron, gold, neurite 2; copper 7). Raw metals still give 2 dusts. Gems and minerals keep twice vanilla's average without Fortune and follow the same Yield rule. Fortune adds up with the grinder.
- **A result may be a list**, read in order, the first entry with an item winning. A modded ore names `c:dusts/<metal>` then `c:raw_materials/<metal>`, so it doubles into raw metal in a pack with no dust for it (the ADR-037 limit is lifted for ores; a raw metal with no dust still has no recipe).
- **Ancient debris** (`c:ores/netherite_scrap`) grinds into 2 netherite scraps, same rule, same cost. Every ore costs 800 E and 8 s, every raw metal 600 E and 6 s.
- **Off the network: exactly half**, never below one item (two lapis ores give 13, a one-for-one recipe stays one for one).
- **The stack**: the largest operation is 39 lapis at the last tier, so the grinder keeps one output slot per column and no overflow mechanism; a unit test holds every shipped recipe to a stack at the last tier.
- **Tests**: unit tests on the cap, the counted points, the fit at insertion, a grind's quarters on and off the network, the shipped recipe files; GameTests for the ores into dusts, the result list's fallback, the grinder and a zone machine counting two of four points at tier 1, the bay's refusal, the exact half off the network, the forge one for one. A terminal's readout now carries its stats rows (`krios.stats.<row>`, ADR-033), and the client `screens` scenario expects `+50 % · 2/2` from a tier 1 grinder holding two Yield II. Each proven able to fail with a planted bug.

## ADR-039 — The Magma Reactor: lava in bulk, fluid faces, Energy capped per tier

**Date**: 2026-11-27 · **Status**: accepted · **Amends**: the points model (design 2026-10-01: Energy uncapped), `Flow.FLUID` (reserved since the face model, now in use) · **Design**: `docs/mods/01-industry-design.md`, "Magma Reactor"

The first line born at tier 2 (ADR-020, gated by Nether lava). The Thermal Reactor already burned lava buckets; a grilling session with the user settled what a second lava machine brings.

- **Lava only, twice the energy**: 640 E per millibucket, 640,000 E a bucket (the Thermal's 320,000), constant across tiers. **32 E/t base**, times the tier factor: 64 E/t at tier 2, deliberately off the park ratio (a tier 2 Magma Reactor is worth two tier 2 Thermal Reactors). Buffer 100,000 E and tank 8,000 mB per hardware tier (200,000 E and 16 buckets at tier 2). Burn cycles of 100 mB. The Thermal Reactor keeps burning lava buckets, unchanged.
- **Lava in**: a bucket slot that pours into the tank and an output slot for the empty buckets (stack of 16, item-out faces and hoppers); **a lava cauldron touching a manual FLUID-in face** is emptied into the tank (the vanilla dripstone farm, renewable lava with no other mod); **other mods' pipes** through the loaders' fluid capabilities, registered in the loader entry points like the energy ones (NeoForge `IFluidHandler` in mB, Fabric `Storage<FluidVariant>` in droplets, 81 per mB, transactional). Draining lava source blocks was dropped: a source never comes back in vanilla.
- **The fluid face contract**: lava in through virgin faces and manual FLUID-in faces (the energy contract); **lava out only through manual FLUID-out faces**, so a pipe in extract mode never empties a generator by surprise, and no preset but "all" sets FLUID out. Cauldrons are drained through manual FLUID-in faces only, so a decorative cauldron is left alone. `Flow.FLUID` gets its first use: the faces panel offers it and draws it in lava orange, as the Calibrator's in-world overlay does, with no network transport behind it.
- **Energy is capped at one point per effective tier** (`MachineTiers.energyPointCap`: 1, 2, 3, 4; +25% to +100%), every generator included, the way ADR-038 caps Yield: Energy multiplies fuel as Yield multiplies ores. The bay refuses a module past the cap, before the KOIOS gate. The Thermal Reactor's two slots at tier 2 are unaffected. The Magma Reactor opens four slots at tier 2, like every tier 2 machine; two wait for tier 3 or Mk II modules. Its stats line reads `+50 % · 2/2`, amber while points sit idle.
- **KOIOS**: one operation and 2 base XP per 1,000 mB burned, under the Thermal's lava key (`burn:minecraft:lava_bucket`), so lava stays one fuel for the diversity window whatever its path.
- **Recipe**: a Thermal Reactor, a tier 2 kit, blaze rods, magma blocks, nether bricks; shown in the recipe book on the first tier 2 kit or the first lava bucket.
- **Recipe viewers**: a "Magma Reactor" category in JEI and EMI (a lava bucket and a bucket of lava fluid into energy), with the fill button. JEI's transfer handler now counts item inputs only, so a fluid shown beside them does not hide the button.
- **Contact pulls reach every reactor**: off the network the grinder, the forge and the zone machines pull from a touching `ContactEnergySource` (both reactors), no longer from the Thermal Reactor alone. A pull relights a generator paused on a full buffer; without it a full Magma Reactor never woke and its neighbor starved.
- **A platform service, for tests**: `IFluidAccess` reaches a block's fluid capability as another mod's pipe would; the machine never uses it, the GameTests do, so one common test checks the face contract on both loaders.
- **Tests**: unit tests on the energy cap, the lava's value and the tank; GameTests for the bucket pour, 6,400 E from 10 mB, the cauldron on a FLUID-in face and not on a virgin one, the energy cap in the bay, the pipes' face contract, and a grinder pulling from a paused Magma Reactor; the server scenario pours a bucket, lets a hopper take the empty one, leaves a cauldron by a virgin face full, and reads the tank back after a restart; the client `screens` scenario reads the terminal. Each proven able to fail with a planted bug.

## ADR-040 — The Quantum Mining Rig: a detached zone, a filter, chunk loading as a module

**Date**: 2026-11-30 · **Status**: accepted (design; nothing is built yet) · **Amends**: the zone machines' "never force-load" rule (design roadmap 2026-10-06, ADR-022), ADR-015 (the server config gains keys that are not multipliers), the roadmap's Mining Rig line and its three open questions · **Design**: `docs/mods/01-industry-design.md`, "Quantum Mining Rig"

The second line born at tier 2 (ADR-020). The roadmap left three questions open at build time (fluids, protected blocks, buffer size); a grilling session with the user answered them and settled what the roadmap had not seen: the zone, the filter and the loading of chunks.

- **It mines its whole volume, or only what a filter names.** No filter: every breakable block. A filter: the matching blocks, the rock stays. The output's logistics is the player's; the machine pauses on a full **18-slot buffer**.
- **The tier brings speed, not area**: the zone core's action budget, 16 / 32 / 64 blocks per second at tier 2 / 3 / 4, and the module slots of the machine tier. Off the network or on a tier 1 core, 8 blocks per second. Every dimension.
- **The zone is detached from the block** and set with the Calibrator, sneak only: sneak-click the Rig to link, a block for corner A then B, the air to unlink; the blueprint toggle is paused while linked. A hint on screen names the gestures (the first HUD element). The terminal shows the numbers and nudges each side and both heights. **No Ctrl gesture and no typed filter**: both need a custom packet, and the project has none.
- **Zone limits live in the server config**, the same at every tier: longest side 256, distance to the Rig 256.
- **Chunk by chunk, top down, on order**: a [Start] button that becomes [Pause/Stop]; editing the zone or the filter pauses. At the end it waits for the chunks that were never loaded, then reads "done".
- **Protection**: unbreakable blocks and Krios blocks are never mined (code); a block tag `krios_industry:mining_rig_protected`, empty as shipped; a list of whole mods in the server config (tags have no wildcards); **every block is broken in the placer's name through `IFakePlayers`**, so claim mods can refuse, the cost of that check measured at build. Blocks with an inventory are mined and their content caught into the buffer. The zone survey flags the blocks that drop nothing.
- **The filter is picked from a survey of the zone**: the tags of the blocks present in the loaded chunks, read from the chunk palettes, shown as a tree (`c:` roots first, sub-tags, blocks as leaves), every line checkable.
- **Fluids**: an option removes the sources met in the volume, off by default. Lava recovery waits for krios_storage and a balance pass (a source is worth 640,000 E in a Magma Reactor).
- **Yield is Fortune** on the Rig (counted Yield points, ADR-038's cap, through the vanilla loot tables: no duplication). **New module: Silk Touch**, Rig only, N8.
- **New module: chunk loading, for every zone machine**, N7. It keeps the machine's chunk and the chunks it works loaded (two for the Rig, up to ten for a 27×27 zone), a server rule can forbid it, and it is inert off the network like every module. "Never force-load" stays the default behavior of every zone machine. **Keeping a network loaded is left to the KOIOS core**, a capability to design on its own.
- **Energy by the hardness of the mined block; a skipped cell costs no energy and 1/16 of a mined block's time.** Time is the brake of the filtered mode.
- **KOIOS**: one operation per 64 blocks of the same block, key `mine:<block>`, at the farm permille.
- **Recipe**: a drill head (new intermediate, born here), actuators, a tier 2 kit, chronite, neurite ingots.
- Rejected: an area per tier (user: it caps a machine meant for very large zones), a zone behind the screen, landmark blocks, a chunk map, a typed filter, a filter of sample blocks (it needs the block in hand), a scan cost in energy, a Rig that keeps its whole network loaded (unbounded, and it would make the Rig the factory's chunk loader), lava recovery now, a 9-slot buffer.
- What was assumed without asking, and every number, is listed in the design section; the terminal and the filter tree get a mockup before any code.

**Amended at the terminal mockup (2026-12-01)**, before any code. The user reviewed a mockup at game pixels and changed four points (design section, "Revised at the terminal mockup"):

- **The zone is no longer detached.** It starts behind the machine like every zone machine, and is drawn on a top-down map in a window opened from the terminal: the side against the machine is fixed, the three others are dragged, the two heights are set by numbers. The Calibrator link and the corner clicks are withdrawn from the first build; the user decides after playing whether they come back.
- **The hint on screen stays** and lists the Calibrator's existing actions for what is aimed at. It is still the first HUD element.
- **The server config keeps the side limit (256) only**; the distance limit has no object.
- **The buffer is 9 slots**, 3×3, like the other zone machines.
- The layout: Zone and Filter are annex panels on the right of the frame; the Start/Pause button sits at the bottom of the center, above the voice line; the filter window has two views (the survey tree with a slot to drop a block, and the list of what is checked).
- Everything else in this ADR holds.

## ADR-041 — A mod declares its own settings in core's server config

**Date**: 2026-12-01 · **Status**: accepted · **Amends**: ADR-015 (the per-world server config held only the difficulty multipliers) · **Built in**: the Mining Rig's fourth PR (ADR-040)

The Mining Rig needed two server settings that are not multipliers: the longest side of a zone, and a list of whole mods whose blocks it never mines (ADR-040). ADR-015's config knew only permille multipliers, and ADR-019's per-mod overrides are not built.

- **A Krios mod declares its settings at init** through core's `KriosConfig`: a whole number in a range (`registerInt`) or a list of names (`registerList`). They live in the same file, `serverconfig/krios_core-server.properties` (a list comma separated), and the same command: `/krios_core config <id> <value>`, a list set as `a,b,c` or `none`. A file written before a mod declared its settings gets them added on the next load.
- **Core stays ignorant of the mods**: it holds the settings in declaration order and refuses an id taken twice; the mod keeps the handles (Industry's `IndustryConfig`).
- **The client learns a value through its menu's data** when a screen needs it (the zone map's side limit), no packet.
- Rejected: one file per mod (ADR-019's shape, more machinery for two settings), loader config APIs (ADR-015), string settings in general (a list of ids is the only need).

## ADR-042 — Chunk loading through Krios's own tickets, saved with the level

**Date**: 2026-12-02 · **Status**: accepted · **Builds**: ADR-040's chunk-loading module · **Built in**: the Mining Rig's fifth PR

ADR-040 made chunk loading a module for every zone machine, inert off the network, which a server rule can forbid. The game offers two ways to keep a chunk loaded: vanilla's forced chunks (what `/forceload` writes, saved by the game) and region tickets (not saved). NeoForge adds a ticket controller that saves its tickets; Fabric has nothing of the kind.

- **Region tickets of Krios's own type** (`krios_industry:zone_machine`, distance 2 like a forced chunk, so entities and block entities tick there), one per machine and chunk, the machine's position as the value. A player's `/forceload` is never touched: a machine letting go of a chunk cannot unforce one a player forced.
- **Saved with the level** (`ZoneChunkLoads`, a `SavedData` per level): per machine, the chunks it holds. When the server starts, the tickets are laid again for every level (NeoForge's `ServerStartedEvent`, Fabric's `SERVER_STARTED`), so a machine works on with no player around after a restart. The same code runs on both loaders.
- **The machine says what it holds on every wake**: its own chunk and every chunk its zone touches; the Mining Rig only its chunk and the one it works, which is how it loads the slices of a zone no player keeps loaded, one after another.
- **It lets go** when its block is removed, when the module leaves the bay, when the server rule is 0, or when it stays off the network for 10 seconds (its KOIOS core may load a few ticks after it on a restart; letting go at once would unload a machine that never comes back). After a start, a machine whose block is gone (a world edited outside the game) is let go once its chunk has loaded.
- **The server rule** is `zone_chunk_loading` in core's config (ADR-041): 1 allows the module (the default), 0 makes it inert. A machine applies a change at its next wake.
- Rejected: vanilla's forced chunks (shared with `/forceload`: a chunk forced by both would be unforced by whichever lets go first), NeoForge's ticket controller (NeoForge only), keeping the whole network loaded (ADR-040: a capability of the KOIOS core, to be designed on its own).
- Known limit: a chunk kept loaded by a ticket gets no random ticks without a player within 128 blocks (a vanilla rule). The zone machines do their own work and do not rely on them.

## ADR-043 — The HUD: an element the player places, behind a key with no default

**Date**: 2026-12-02 · **Status**: accepted · **Builds**: ADR-040's hint on screen · **Built in**: the Mining Rig's sixth PR

ADR-040 kept a hint on screen for the Calibrator: Krios's first HUD element. A pack stacks many mods' HUD elements, and no corner is free in all of them (user).

- **The player places it.** An element's place is a corner of the screen and its gap to that corner (`HudPlacement`), not a point: the element stays against its edges when the window or the GUI scale changes, and grows away from its corner when its text gets longer. The frame is never narrower than the longest of the Calibrator's own lines, so it keeps one width from a target to the next. Default: top left, the one corner the vanilla HUD leaves empty (the chat owns the bottom left, the effects the top right).
- **A screen moves it** (`CalibratorHintScreen`): the frame with a sample of its text, dragged with the mouse, taking the margin when dropped near an edge; a box hides the hint, a button puts it back in its corner. The world and the other mods' HUD stay in view behind it, with no blur, since the point is to find a place that covers nothing. Saved at once in core's client preferences (`ClientPrefs`, `config/krios_core-client.properties`).
- **A key opens that screen, and it is bound to nothing by default** (user): Krios's first key binding, under "Krios" in the game's controls. A default key would collide with another mod's in a pack, and this one is needed once.
- **Core draws the frame, the other mods add lines.** Core names the Calibrator's own actions from `CalibratorTarget`, the reading `CalibratorItem` acts on, so the hint cannot name an action the item does not take. A mod registers a `CalibratorHints.Source` at client init (Industry: the zone of the machine aimed at, the count of zones shown). The keys are written as the player bound them.
- **Per loader**: the HUD layer (NeoForge's `RegisterGuiLayersEvent`, Fabric's `HudRenderCallback`), the key (`RegisterKeyMappingsEvent`, `KeyBindingHelper`) and the client tick that reads it. The hint hides with the HUD (F1), under any screen and under F3. It shows for the main hand only: with the Calibrator in the off hand, a click goes to the main hand first (a machine opens its terminal), and the lines would not hold.
- **Tested as data** (ADR-033): the hint's readout rides the test extension's state, and the placement screen is a `NamedScreen`, the contract every terminal already kept (`readout()`, `controls()`), now an interface.
- Rejected: a fixed place (no corner is free in every pack), a default key, a settings menu (a second door to the same screen, when the controls screen already lists the key), a layout screen for several elements (there is one; it is generalized when a second comes), anchors at the middle of an edge.
