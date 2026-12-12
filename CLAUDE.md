# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

Monorepo for **Krios**, an ecosystem of original Minecraft mods (MC 1.21.1, Java 21, NeoForge + Fabric via the MultiLoader pattern — no Forge, no Architectury). Three mods so far: `mods/core` (Krios: Core, the spine every Krios mod requires — ADR-018/028), `mods/industry` (Krios: Industry, the machines) and `mods/storage` (Krios: Storage & Logistics, a skeleton until its first pieces land: `docs/plans/storage-wave-1.md`). Each mod is a standalone Gradle build; there is no root build. Industry and Storage include `../core` as a composite build, so building or running one builds and loads core too. Storage depends on core alone; its dev runs also load Industry beside it, through a second composite build and never as a dependency (`dev_industry` in its `gradle.properties`, `-Pdev_industry=false` to leave it out, which the check, the game tests and CI do). License: LGPL-3.0-or-later, code and assets (ADR-011).

Read first, in order: `docs/STATUS.md` (where the project stands), `docs/ROADMAP.md` (all the planned work, in order), `docs/adr/README.md` (the index of the ADRs — binding; open the ones the work touches), `docs/mods/01-industry-design.md` (gameplay design), `docs/VISION.md`.

## Commands

All Gradle work happens inside a mod directory (`mods/industry` for day-to-day work: its dev runs load core as well; `mods/core` to build or run core alone):

```powershell
uv run tools/check.py                    # from repo root, the check: assets, file size ratchet, ADR numbers, white space, roadmap, Python analysis, the three mods' Java analysis and unit tests (before each commit; CI runs it)
cd mods\industry
.\gradlew.bat build --no-daemon          # builds common + fabric + neoforge jars
.\gradlew.bat neoforge:runServer         # dev server (run dir: neoforge\run, eula.txt required)
.\gradlew.bat fabric:runServer           # dev server (run dir: fabric\runs\server)
tools\run-client.bat [neoforge|fabric]   # from repo root: launch a dev client for manual testing
```

Dev runs load a recipe viewer (ADR-029): `dev_recipe_viewer` in each mod's `gradle.properties` (`jei`, `emi`, `both`, `none`), or `-Pdev_recipe_viewer=emi` for one run. `-Pquickplay=<world folder>` opens a dev client straight into that singleplayer world.

Python 3 goes through **uv** (`uv run <script>`; bare `python` may be 2.7).

The check (ADR-045) is `uv run tools/check.py`, from the repository root: Krios has no root Gradle build, so it is a script. Its file size ratchet holds the source files to 600 lines: `ratchet-baseline.txt` lists the files already above, none of them may grow, and no other file may pass the threshold. It also fails when a listed file shrank and its entry was not lowered: run `uv run tools/check.py --update-baseline`, which lowers and removes entries; never raise or add one by hand. There is no layout formatter (ADR-046, which holds the trial that ruled it out): the check holds white space hygiene only, on the source files outside `templates/`: no trailing white space, no tab in an indentation, a final newline. `uv run tools/check.py --fix-whitespace` repairs what it reports. Static analysis (ADR-047): Error Prone runs in every Java compilation of the mods and fails it on its own error rules and seven named ones, listed in each mod's `buildSrc/src/main/groovy/multiloader-common.gradle`; `ruff check` runs on the Python tools with its default rules (`ruff.toml`). A finding is fixed; a `noqa` stays only where the code means what the rule warns of, with its reason on the line.

Versioning per ADR-009 (SemVer per mod, tags `industry/v0.1.0`).

CI: thin callers in `.github/workflows/` delegating to reusable workflows in `JordanOlivet/ci-workflows` (pinned `@main` until that repo's next proper release, then `@v1`). Never direct-push ci-workflows once its CI shape is finalized — PR + `VERSION` bump there. Storage is protected, and must stay so on any new workflow: the build reads the Gradle cache without writing it off `main` and cleans it on success, artifacts are kept 7 days, and `maintenance.yml` cleans the caches every week above 8 GB.

## Test levels

| Level | Command | Runs in CI |
|-------|---------|------------|
| unit | `.\gradlew.bat :common:test` in `mods\core`, `mods\industry` or `mods\storage` (JUnit 5, ADR-034; `build` runs them too) | yes |
| integration | `uv run tools/acceptance/gametest.py [--core] [--mods storage]`: GameTests on both loaders' game test servers (ADR-035) | yes, after Industry's build (ADR-036), and after Storage's for its own |
| end-to-end | `uv run tools/acceptance/server_acceptance.py all --build` (servers over RCON) and `uv run tools/acceptance/client_acceptance.py` (clients under Rehearsal) | no: they stay local, the client needs a window |

Beside them, a static check: `uv run tools/check_assets.py` (registries against resources, the three mods), run in CI.

Details in `tools/acceptance/README.md`, the reasoning in `docs/analysis/test-automation.md` (ADR-030):

```powershell
uv run tools/check_assets.py                                  # static: registries against resources, the three mods
.\gradlew.bat :common:test                                    # unit tests of one mod (in mods\core, mods\industry or mods\storage; `build` runs them too)
uv run tools/acceptance/gametest.py [--core] [--mods storage] # GameTests on both loaders' game test servers (Industry with core; --core: core alone; --mods storage: Storage with core)
uv run tools/acceptance/server_acceptance.py all --build      # servers over RCON: dev, production jars, core alone, upgrade
uv run tools/acceptance/server_acceptance.py upgrade          # a world saved by a release, loaded by the built jars
uv run tools/acceptance/client_acceptance.py                  # clients under Rehearsal: screens, world, JEI, EMI
uv run tools/acceptance/client_acceptance.py fabric --prod    # the same on the built jars (portablemc, pinned loader)
uv run tools/acceptance/client_acceptance.py neoforge --prod --server local   # client and server, both on the jars
```

- **Server tool**: it builds a base, runs it and reads the world back, on the dev servers and on the built jars with current loaders and viewers (`tools/acceptance/versions.toml`). Its upgrade targets build that base with a release's jars (from its GitHub Releases, scenario from the tool at the release's tag) and load the world with the built jars: run them after any change to a registered id, a block entity's NBT, a data component or the server config, and list a release in `versions.toml` when its saves differ from the ones listed (ADR-031).
- **Client tool**: it takes Rehearsal's jar from the release `versions.toml` pins (ADR-048: no machine setting; `--rehearsal-dir <checkout>` only for a Rehearsal change not released yet) and runs a dev client with `-Prehearsal` in its own game directory (or with `--prod` the built jars through portablemc, in `build/acceptance/client-prod/`), window in the background, sound off; `--server local` starts the matching server and makes the player an operator through `ops.json` (never `op Dev` over RCON: the server resolves the name at Mojang). A scenario that needs a newer Rehearsal raises that version in the same pull request, once Rehearsal released it; work on Rehearsal itself happens in a git worktree of its checkout. Its screenshots land in `build/acceptance/client/` and are meant to be looked at (read them after a run and say what they show).
- **Terminals in scenarios**: a scenario reads a terminal as data and presses its controls by name (`state`, `krios set panel.faces on`, `#expect state krios.voice …`, ADR-033): every terminal says what it shows in `KriosTerminalScreen.readout()` and names its controls in `controls()`, so a new screen or a new control overrides those two and its scenario step never clicks one of our terminals at a pixel. Add a check or a scenario step with the feature it covers.
- **Unit tests** (JUnit 5, ADR-034) live in each mod's `common/src/test` and cover the logic that needs no world: `KoiosBalance`, the diversity window, `FaceConfig`, `EnergyBuffer`, `MachineTiers`, Industry's unlock levels against core's ladder; `gradlew build` runs them, so CI does.
- **GameTests**: a rule that needs registries or a world is a GameTest (ADR-035): a `@GameTestGenerator` class in each mod's `common/.../gametest` (plain vanilla, one rule per `TestFunction`, all in core's empty arena `krios_core:gametest/empty`), registered by NeoForge's `RegisterGameTestsEvent` and Fabric's `fabric-gametest` entrypoint, run by `runGameTestServer` / `runGametest`. A new machine rule gets its GameTest, and every new test is proven able to fail (a planted bug, then the file restored).
- **CI**: Industry's CI runs the check (`check.py`, which runs `check_assets.py`) and `gametest.py` after its build (ADR-036, ADR-045), and Storage's CI the check and `gametest.py --mods storage` after its own, so the mods' asset checks and game tests gate every pull request that touches a mod; the server and client acceptance tools stay local; a manual client play test remains the first look at anything new.

## Hot paths

None declared: no benchmark or measurement protocol exists yet (the user, 2026-12-02). Performance is a founding constraint all the same (ADR-012): an idle machine costs nothing (ADR-027), and a change to the device scheduler or to a machine's tick is judged against that.

## Architecture

The mods with content, `mods/core` and `mods/industry`; `mods/storage` has the same layout and, so far, a bootstrap class, an entry point per loader and one game test.

MultiLoader layout: `common/` (99% of the code, compiled against pure vanilla via NeoForm), `neoforge/` and `fabric/` (thin platform layers). Common cannot touch loader APIs; the bridge is **Java ServiceLoader** services declared in `platform/services/` and implemented per loader (`META-INF/services` files in each loader's resources — file *name* must be the fully qualified interface name).

Who owns what (ADR-028): **core** (`io.lakio.krios.core`, ids `krios_core:*`) has the network engine, KOIOS, the Neural Conduit and the pieces other mods mount on it (`cable/piece`, the mounted conduit, ADR-055), the core's miniature generator and the Flux Resonator (`energy/`, ADR-053, ADR-056), the Calibrator and blueprints, the ores and materials, the device scheduler (`tick/`), `EnergyBuffer`, the config and commands, the platform services, and the client chrome shared by every terminal (`KriosTerminalScreen`, annex/stats/faces/Codex panels). **Industry** (`io.lakio.krios.industry`, ids `krios_industry:*`) has the machines, modules, kits, the Engram, the grinding recipe type and `IndustryBalance`. Industry depends on core, never the reverse; a mod contributes to core's screens through `CodexEntries` and `KoiosUnlocks` (registered in its `CommonClass`).

- `IRegistrar` (core's `Services.REGISTRAR`, used by every mod under its own namespace): all registration goes through it. Fabric registers immediately; NeoForge routes through `DeferredRegister`s that the entry point attaches to the mod bus (`NeoForgeRegistrar.attach(bus, modid)`, one deferred register per registry and namespace). It also constructs `CreativeModeTab.Builder`, `BlockEntityType` and `MenuType`, because vanilla keeps their factories package-private and each loader widens them differently — never construct these in common.
- `IPlatformHelper` (core): platform queries + `getBurnTime` (NeoForge extends fuels per-stack; Fabric uses the vanilla fuel map).
- Registries holding wildcard generics (`BlockEntityType<?>`, `MenuType<?>`, `RecipeType<?>`) need the cast-helper pattern used in `registry/ModBlockEntities`/`ModMenus`/`ModRecipeTypes`.

Machine pattern (Thermal Reactor and Fractal Grinder are the references; names per ADR-021):

- **Ticking (ADR-027, amends ADR-012/017/022)**: no vanilla tickers or scheduled ticks on machines. Every machine is a device on the per-level `tick/TickManager` (hooked per loader on the level tick): awake = visited every tick, `sleepFor(n)` = probe/cadence, `sleep()` = costs nothing until an alert (`alertDevice`, `ItemFlow.alertMachine`). LIT machines (reactor, grinder, forge, photon) use `machine/LitDevice`: awake while `LIT`, which is now purely visual. Register in `setLevel`, remove in `setRemoved`. Idle still costs nothing; `setChanged()` only when persistent state changes, never per tick.
- **Energy**: common `EnergyBuffer` (primitive ints) is the only thing game logic touches. Platform adapters wrap it: extract-only FE capability (neoforge entry) and TRE `SnapshotParticipant` adapter (fabric). The Fractal Grinder pulls from *adjacent* reactors directly — v0 transport, to be replaced by a proper network with scheduled wake-ups. Core's own energy (ADR-056): the KOIOS core's generator is a `PassiveGenerator`, a reserve settled from the game time when read, and the Flux Resonator lets other mods' energy in (receive-only FE on NeoForge, built per query; insert-only TRE on Fabric, one view per resonator, which holds the units a transaction accepted until it commits) at the server's `energy_conversion`; neither ticks, and both use `NetworkManager.markUnsaved` instead of `setChanged`.
- **GUI sync**: `ContainerData` truncates to signed 16-bit shorts. Any value that can exceed 32767 (energy!) ships as a low/high pair reassembled in the menu; constants are never synced.
- **Recipes**: everything is datapack (`data/krios_industry/recipe/` for machines and modules, `data/krios_core/recipe/` for core content). Custom type `krios_industry:grinding`. Material inputs use `c:` tags (ADR-008); we also provide `c:` tags for our materials. Materials (ADR-037): core owns the dusts of the vanilla metals; a grinding result may name a tag (`"result": {"tag": "c:dusts/tin", "count": 2}`, resolved by `TagOutputs`, Krios first) so one file covers a material any mod may bring, and such a recipe is unavailable (matches nothing, hidden from JEI and EMI) while a tag is empty. A new material is an ore recipe and a raw recipe, plus its name in `MaterialGameTests.MODDED_METALS`. Never rely on a `c:` tag Fabric API 0.109 lacks without shipping it (core ships `c:ores/<vanilla>`).
- **Server config (ADR-015)**: per-world `serverconfig/krios_core-server.properties` via core's `config/KriosConfig` (lazy per-server cache, permille ints in logic, decimals in the file). Difficulty multipliers (`energy_cost`, `xp_rate`) apply only through `KoiosBalance.scaled*`; `energy_conversion` is the Flux Resonator's rate (ADR-056); in-game editing is `/krios_core config` (ADR-019 per-mod overrides are not built yet). No loader config APIs, no Cloth Config/ModMenu hard deps.
- **Commands (ADR-016)**: canonical root = modid (`/krios_core config`, `/krios_core koios …`; Industry has no command yet); `/koios` is a diegetic alias of the KOIOS subtree only. Aliases rebuild the subtree (fresh builder per registration), no Brigadier redirects.
- **KOIOS** (core, `koios/` package): the progression knobs (level curve, tiers, diversity, `scaled*`) in `KoiosBalance`; content balance (per-operation XP and energy, pacing, module rungs) in Industry's `IndustryBalance`. The core block entity never ticks — multiblock revalidation is event-driven (placement, casing place/remove, GUI open) and machines push operations to it via `KoiosNetwork`, a v0 static per-dimension index (closest formed core ≤32 blocks; registered in `setLevel`, unregistered in `setRemoved`, lazily purged). Diversity = 64-op ring buffer + per-key counts. The core's XP survives breaking via the `krios_core:koios_data` data component (loot `copy_components` + `applyImplicitComponents` on place, keeping max). Module gating happens at slot insertion (server-authoritative `mayPlace`), never in recipes. Once formed, the core flips a FORMED state on all 26 casings — the structure acts as one block (casing right-click opens the core UI; Calibrator sneak-click on any face sets the screen side). The AI head is a client-only BER on the core: animations ride vanilla block events (`EVENT_PULSE/LEVEL_UP/BOOT` via `triggerEvent`), state rides `getUpdateTag`/`sendBlockUpdated` — no custom networking. Casing `onPlace` must ignore same-block property flips or shell updates would recurse into revalidation.
- **Zone machines** (Chrono Farmer, Cyclic Forester, Quantum Lure, Breeding Pod, Harvest Pod, Phase Death Field, Bio Synthesizer): `machine/zone/ZoneMachineBlockEntity` is the shared core (zone behind the screen, ADR-022 pacing on the ADR-027 device scheduler — push-only visits drain the buffer between work wakes, alerts wake at the next tick, a watched terminal refreshes live — energy, buffer, faces, modules); `PlantingZoneBlockEntity` adds plant slots, cell scan and routing (ADR-025); `CreatureZoneBlockEntity<E extends Mob>` adds the 5-tall creature zone, scan, census (shared Census annex) and time acceleration; the Phase Death Field kills through the `IFakePlayers` platform service (ADR-026). No machine takes a consumable tool: enchantment effects are modules (ADR-024).
- **Worldgen**: configured/placed features are common datapack JSONs; biome injection is per-loader (neoforge `biome_modifier` JSON vs `BiomeModifications` code in the fabric entry).

Recipe viewers (ADR-029): JEI and EMI plugins are optional and live in common, `integration/jei` and `integration/emi` of each mod (found by annotation on NeoForge, by the `jei_mod_plugin`/`emi` entrypoints of `fabric.mod.json` on Fabric). Core's plugins cover the terminals' off-frame areas (`KriosTerminalScreen.extraAreas()`, override it when a screen draws outside its frame); a mod's own plugins register its recipe categories and catalysts — a new machine recipe type needs a category in both. Recipe transfer (ADR-032): the viewers' fill buttons move a one-input recipe into the open machine through `integration/MachineTransfer`, with vanilla slot clicks (no packet, nothing needed on the server); the menu says where an item goes (`MachineMenu.workInputSlot`, the same election as a shift-click). A new machine with such recipes implements `workInputSlot` and gets a handler in both plugins (`MachineTransferHandler`, `MachineEmiHandler`).

Client code lives in `common/.../client/` of each mod (only referenced client-side); each mod registers its own screens per loader (`RegisterMenuScreensEvent` on NeoForge, `MenuScreens.register` in the fabric client entrypoint).

The HUD (ADR-043): core draws the Calibrator's hint on screen (`client/hud/CalibratorHint`, a layer each loader registers) from `CalibratorTarget`, the reading `CalibratorItem` acts on; a mod adds its lines with a `CalibratorHints.Source` registered at client init. The player places the hint in `CalibratorHintScreen`, opened by Krios's only key binding (no default key); the place is a `HudPlacement` (a corner and a gap) in `ClientPrefs`. A screen that is no terminal joins the client tests by implementing `NamedScreen`.

## Departures from the global rules

The process (plan, branches and pull requests, review, definition of done, ADRs, journal, status) is the one of the user's global rules (ADR-044). What is specific here:

- Language: docs/code/commits in English; conversation with the user in French.
- The journal is `docs/journal/`, one file per subject. The daily logs of `docs/progress/` end on 2026-12-02 and stay as an archive: read them for what came before, never add to them.
- The Markdown files are not hard-wrapped: one line per paragraph and per list item. Only the archived daily logs keep the wrap they were written with.
- Claude may propose a release: a version section of the roadmap, its number and its content, or a tag when that section is done. The user accepts or refuses; nothing is tagged or published without his yes (the user, 2026-12-03, replacing the rule that Claude never proposes one).
- The tests have more levels than the common three: a static asset check beside the unit tests, and two end-to-end tools (servers, clients); see "Test levels".
- Docs, skills and other minor changes that cannot disturb another session working on the project may still go straight to `main` (the user, 2026-11-25, after 0.1.0); everything else (code, build, workflows, assets) goes through a git worktree on a dedicated branch and a PR with green CI, so concurrent sessions never conflict.

## Gotchas

- Windows: a backgrounded/killed gradle `runServer` orphans the child JVM. After automated smoke tests, sweep leftovers: `Get-CimInstance Win32_Process -Filter "Name = 'java.exe'" | Where-Object { $_.CommandLine -match 'krios' }`.
- Windows: run-dir config files (`eula.txt`, `server.properties`) must be ASCII/no-BOM — a PowerShell `>` redirect writes a UTF-8 BOM and the server then reads the first key as `﻿eula` and refuses the EULA. The same trap has a second door: never round-trip source files through Windows PowerShell 5.1 text cmdlets (`Get-Content -Raw` without `-Encoding` reads UTF-8 as ANSI and mangles non-ASCII like em-dashes; `Set-Content -Encoding utf8` writes a BOM javac rejects) — use the dedicated edit tools or Python for bulk text surgery.
- Textures started as script-generated placeholders (`tools/gen_textures.py`, pure-stdlib PNG writer), but the user has since hand-polished most of them in Aseprite (nearly all item textures as of 2026-09-29). **Never overwrite or regenerate any texture without asking the user first.** `gen_textures.py` (in `mods/industry/tools`, it writes core-owned textures into `mods/core`) refuses to run without an explicit filter argument; beware that substring filters can over-match (`ore` also matches `koios_core_*`) — check `git status` on the textures after any run.
- `templates/multiloader/` is the pristine upstream template for bootstrapping new mods — never edit it in place: copy it where the new mod starts, then edit the copy. Its `README.md` only explains how to use it.
