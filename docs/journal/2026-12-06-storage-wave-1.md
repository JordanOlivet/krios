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

## P1 — Core's pieces on the conduit (2026-12-08)

The user freed the machine on 2026-12-08 ("pc libre"). Branch `feat/core-conduit-pieces`; the contract is ADR-055.

Done:

- The contract, in `io.lakio.krios.core.cable.piece`: `PieceType` (id, item, factory), `ConduitPiece` (save, load, screen, mode, device), `PieceContext`, the `ConduitPieces` declarations, `MountedPieces` (the pieces by face and their saved form, an absent mod's piece kept inert), `PieceGeometry` (where a click lands).
- The mounted conduit, `krios_core:mounted_conduit`: block, block entity (a network node; one device per ticking piece), blockstate on the plain conduit's models (an arm under each piece), loot table (a Neural Conduit), names, pickaxe tag. A plain conduit draws no arm toward a face that carries a piece.
- Gestures: a piece in hand sets it (both conduit blocks), a click opens its screen, the Calibrator switches the mode or takes the piece off before its other actions; the Calibrator's target `CONDUIT_PIECE` and its two lines in the hint on screen.
- The renderer draws each piece's item model, in its `fixed` display, turned toward its face, on both loaders.
- `tools/check_assets.py` learns a block with no item: it needs no item model.

Found:

- A hit on a conduit gives the face of the shape hit, which is the side of an arm when the player clicks the arm toward a machine: a piece could not have gone toward a machine the conduit already reaches. Hence the rule of the farthest axis in `PieceGeometry`.
- The Calibrator's plain click reaches `useItemOn` of the block first, then `useWithoutItem`, which would have opened the piece's screen: the mounted conduit skips the block's default for the Calibrator, as the machines do.
- The plan said a piece type gives its shape. Every piece has the same plate (10 by 10 pixels, 2 thick), so the shape is Core's, and a type gives none (YAGNI); the look comes from the item's model.

Verified:

- Unit tests (`gradlew :common:test` in `mods/core`): 54 pass, 7 of them new (`PieceGeometryTest`, `MountedPiecesTest`). Each new test was seen failing: two rounds of planted bugs (the core rule dropped, then forced; the inert piece dropped; a face not cleared on load; the data not saved), then a third for the core's edge, a case added when the first round showed the core test could not fail.
- GameTests (`uv run tools/acceptance/gametest.py --core`): Industry 57 and Core alone 16, on NeoForge and Fabric; the nine rules of `ConduitPieceGameTests` among them. Each was seen failing in one NeoForge run with seven bugs planted at once (the stack kept, the refusal toward a conduit dropped, no plain conduit back, no drop of the piece, no mode switch, no screen asked, no device held), each with its own message.
- The check (`uv run tools/check.py`) on each commit of the branch.

- A play test by the user (2026-12-12, NeoForge dev client), with a piece declared for it on the comparator, in `CommonClass`, never committed and removed after: the piece set on the face toward a chest, drawn there turned toward it, over an arm, the stack losing one; the Calibrator's hint naming the mode and the take-off, the sneak click giving the comparator back and the plain conduit; breaking dropping a Neural Conduit and the comparator. "1 ok, 2 ok, 3 ok". The log shows the Calibrator's plain click switching the mode, before and after a reload of the world.

Not verified:

- The rendering on Fabric, and with a real piece's model (Storage's, in P4); its cost per frame is not measured.
- The hint's two piece lines in a client scenario: no piece exists in Core to aim at.

Review (an agent without the conversation, on the diff and the rules):

- Fixed, each test seen failing first: the diagnostic counted a mounted conduit as a machine (`NetworkNode.isMachine`, test `a_mounted_conduit_is_no_machine`); a refused piece returned `FAIL`, which let the item in hand act on its own, a comparator being placed beyond (now `CONSUME`, test `a_taken_face_refuses_a_second_piece`; it passed until the test gave the comparator a floor). The take-off test checks that nothing lies on the ground, the break test that exactly one piece drops.
- Fixed with no test that reaches it: the client took an empty-hand click on any piece, even one with no screen (the piece is now asked on both sides); the inert piece's warning was logged at each copy a client received (now the server's, at load); two arrays were copied per frame and per shape lookup.
- Decided: a conduit placed later against a piece joins the network, as the graph joins by contact, and now draws its arm toward the piece; the piece then serves a conduit, which holds nothing (ADR-055). The first version drew no arm, which hid a link the graph made.
- Left: `PieceContext.servedPos`, `network` and `alert` have no caller in Core: the contract is shaped for Storage's pieces (ADR-013), whose code calls them in P4. A world test of an inert piece saved and reloaded: the unit tests cover the saved form, and a GameTest cannot unload a mod.

## P2 — Core's energy (2026-12-12)

P1 was merged on 2026-12-12 (pull request 35), after the user's play test and on his word ("dès que la CI est verte, merge et puis continue sur P2"). Branch `feat/core-energy`; how the generator and the Flux Resonator work is ADR-056.

Done:

- Two extractions from `KoiosCoreBlockEntity`, with no change of behaviour: `KoiosShell` and `KoiosHeadClock` (643 to 539 lines), then `KoiosEnergyHealth` (513). The file left the ratchet baseline and is at 580 lines with the generator.
- The core's miniature generator: `PassiveGenerator`, a reserve settled from the game time when read; the core is an `EnergyPort` and shows in the diagnostic (`EnergyStats`). 4 E per tick, 4000 E, in `KoiosBalance`.
- The Flux Resonator, `krios_core:flux_resonator`: block, block entity, the FE view (NeoForge) and the Team Reborn Energy view (Fabric), `energy_conversion` in `KriosConfig`, `FluxIntake` (the conversion and its carried fraction), `TickRate` (the measured inflow of the diagnostic). Core's Fabric build ships Team Reborn Energy jar-in-jar.
- Recipe (four copper ingots, four redstone dusts, a Neural Casing: a placeholder), a draft texture as a new file, names in English and French ("Résonateur de flux", a proposal the user has to confirm, ADR-054), a Codex entry on energy.
- The client scenarios follow: the Codex's list of entries (`screens.cmd`), the resonator aimed at with the Calibrator (`world.cmd`).

Found:

- With the generator's port and stats the block entity went back over the threshold (604 lines): hence the second extraction, made before the generator, in its own commit.
- A core that just formed has an empty reserve: counted in the energy health KOIOS shows, it read as a network short of energy, on a value the client refreshes only on an event. The core's own reserve is left out of that reading.
- A reserve nothing reads would never start its clock: the core reads it once when it enters its level.
- A resonator whose reserve filled while the machines had no room would have refused for ever, since it poured only when it accepted: it offers its reserve again before each push.
- Team Reborn Energy moves inside transactions, and a pour into the network cannot be rolled back: the units accepted wait in the view until the commit.
- Error Prone refuses the overflow planted for a test (`IntLongMath`): that bug cannot be written, and the test that covers large offers was seen failing another way.
- The third round of planted bugs listed the second round's failures: the build had failed before the tests ran and the old reports were still there. The script now deletes the reports before each run.
- None of Industry's game tests relied on a network without energy: the core's free energy broke none.

Tried and ruled out:

- A reserve that is not saved, empty at each load: simpler, but a base on the core alone would start every session with nothing.
- The core's reserve counted in the health reading, as any buffer: see above.

Open, for the user:

- ~~With `energy_conversion` above one, a cable of another mod from a Krios reactor (FE out, one for one) to a Flux Resonator multiplies energy. At the default rate it gains nothing. Either the rate is capped at one, or the way out converts too, or the cost is accepted as a pack maker's setting.~~ Settled by the user, below.
- ~~A resonator nothing feeds has an empty reserve, which counts as a buffer in the health KOIOS shows: on a network with no machine, KOIOS says energy is low.~~ Settled by the review, below: no reserve energy only passes through counts in that reading.

Verified:

- Unit tests (`gradlew :common:test` in `mods/core`): 71 pass, 17 new (`PassiveGeneratorTest` 7, `FluxIntakeTest` 5, `TickRateTest` 3, two in `KriosConfigTest`: one after the review, one for the rate's cap). Each was seen failing, in four rounds of planted bugs, then the files restored. A sixteenth test could not fail (a rate that reads zero when nothing came) and was folded into another.
- GameTests (`uv run tools/acceptance/gametest.py --core`): Industry 63 on NeoForge and 64 on Fabric, Core alone 22 and 23; six new on NeoForge and seven on Fabric (five in `CoreEnergyGameTests`, and the loader's own: FE through the capability lookup; Team Reborn Energy through its lookup, a transaction aborted then committed, and, after the review, two faces in one transaction). Each was seen failing in one run per loader with one bug planted per test: on NeoForge each with its own message, on Fabric by name in the list of failed tests.
- Servers (`uv run tools/acceptance/server_acceptance.py all --build`): the eight targets, 0 failed check: the dev servers, the production jars (Core's Fabric jar with Team Reborn Energy inside, beside Industry's), Core alone, and a world saved by the 0.1.0 release loaded by the built jars (new ids, the core's new saved keys, the new setting).
- Clients (`client_acceptance.py neoforge`, the `world` and `screens` scenarios): 133 commands and 28 expectations, 397 commands and 111 expectations, none failed. Screenshots read: the Flux Resonator in the world with its draft texture, named by the Calibrator's hint; the diagnostic's production at 20 E per tick (a reactor's 16 and the core's 4); the Codex with its Energy entry between the conduit and the Calibrator.
- The check (`uv run tools/check.py`) on each commit of the branch.

Not verified:

- A cable of another mod pushing into the resonator in a game (Mekanism, a Tech Reborn cable): the two lookups are tested, no foreign mod is loaded in the tests.
- The client scenarios on Fabric and on the production jars: the NeoForge dev client only.
- The generator's numbers in play: they are starting numbers.

Review (an agent without the conversation, on the diff and the rules). It compared the two extractions line by line and found no change of behaviour.

- Fixed, the test seen failing first: on Fabric a view was built per query and kept its own waiting units, so a cable pushing into two faces of a resonator in one transaction had the second face accept what the first had already taken, and the commit destroyed it. One view per resonator now, shared by its faces, and a warning if a commit ever delivers less than it accepted (game test `two_faces_in_one_transaction_share_the_room`, Fabric).
- Fixed, the test seen failing first: the energy health left out the core's reserve only, so a Flux Resonator's reserve, empty most of the time, diluted the reading and made KOIOS say "energy low" on a network with no machine buffer. `EnergyStats.isMachineBuffer` now says which reserves energy only passes through; the health reads the others (an assertion added to `a_resonator_pours_into_the_networks_machines`).
- Fixed, the test seen failing by a planted bug: a multiplier or a rate added since a world's config file was written was not written to it (only a mod's missing setting was), so `energy_conversion` stayed out of the file of a 0.3.0 world until the command was used. `KriosConfig.holdsEverySetting` decides, with a unit test. A check first added to the server tool's upgrade target passed on the unfixed jars, since the 0.1.0 world lacks the mods' settings too and was rewritten anyway: it proved nothing and was dropped (the tool's file is in the ratchet baseline and may not grow for it); the unit test is what covers the bug.
- Fixed with no test: `docs/STATUS.md` quoted 14 files in the ratchet baseline (13); ADR-056 said a rate below one "loses nothing" where the fraction is not saved, and "just formed" where the clock starts at placement; the test machines are unregistered in a `finally`.
- Left, for the user: a machine fed by the core's trickle alone works one tick in several, and its starved state flips each time, which resyncs the core's screen and makes KOIOS's phrase flicker. The mechanism is older than this branch (a network whose reactors make less than its machines ask for flips the same way); the generator makes it reachable with no reactor at all. A held alert needs a decision on how long KOIOS keeps saying it: proposed for the roadmap.
- Left at the review, settled since: with `energy_conversion` above one, the loop from a Krios reactor through another mod's cable to a resonator multiplies energy.
- Left: a simulated push offers the reserve to the machines, and every push sweeps the network's members: the reserve is the resonator's own whatever becomes of the push, and the sweep allocates nothing.

The user's decisions on P2 (2026-12-12), to the three points put to him:

1. The conversion loop: "On plafonne". `energy_conversion` goes from 0 to 1 (`KriosConfig.Key.maxPermille`, a unit test seen failing on a planted bug). The multipliers keep their 0 to 10.
2. The flickering alert: "Oui rajoute le sujet". R-12 in the roadmap, not scheduled.
3. The French name of the Flux Resonator: "On le valide". "Résonateur de flux" is settled; the Storage Indexer's and the Storage Console's French names are still to confirm.

## P3 — Bootstrap of `mods/storage` (2026-12-12)

P2 was merged on 2026-12-12 (pull request 36), by the user. Branch `feat/storage-bootstrap`.

Done:

- `mods/storage`: mod id `krios_storage`, package `io.lakio.krios.storage`, version 0.1.0, a composite build on `../core`, the build conventions of the other mods (Error Prone, the unit test wiring, the game test and Rehearsal runs). Its code is a bootstrap class, an entry point per loader and one game test; no mixin, no platform service of its own (it registers through core's), no recipe viewer integration yet.
- Industry beside it in the dev runs, never a dependency: a second composite build on `../industry`, a `localRuntime` dependency per loader, both behind `dev_industry` (`gradle.properties`, true by default). Industry's Fabric build gained the dev (named) jar variant Core's has, which Storage's Fabric runs load.
- CI: `.github/workflows/storage.yml`, the reusable build with `-Pdev_industry=false`, then the check and Storage's game tests. The storage rules (cache read-only off `main`, artifacts kept 7 days) are the reusable workflow's.
- The tools: `check.py` runs Storage's unit tests and Java analysis (a ninth step); `check_assets.py` reads a third mod, and one with no block, no item and no lang file yet; `gametest.py --mods storage` runs Storage with core.
- The icon draft (`docs/art/icons/krios_storage-draft-32.png`) is in the jar as `krios_storage.png`.

Found:

- `templates/multiloader` is the upstream template, untouched; `mods/industry`'s build files are that template as Krios adapted it (the composite build, Error Prone, the runs). Storage's are derived from Industry's by a script, so the adaptations come along; the Gradle wrapper is byte for byte the template's.
- Core's Fabric entry point reads Team Reborn Energy since P2, and Core's dev jar carries no dependency: a Fabric dev run of a mod on Core needs it on its own classpath (`modLocalRuntime` in Storage; Industry has it as its own dependency).
- A build that includes `../industry`, which itself includes `../core`, resolves: Gradle takes the two inclusions of Core as one build.
- NeoForge keeps the game tests whose structure is in an enabled namespace, and every Krios test uses core's arena: a Storage run with Industry loaded runs Industry's tests too.
- Javadoc refuses a bare `&` in a comment ("Storage & Logistics"): the build failed on it once.

Verified:

- `gradlew build -Pdev_industry=false` in `mods/storage`: both jars.
- Game tests (`uv run tools/acceptance/gametest.py --mods storage`): 23 on NeoForge and 24 on Fabric (core's and Storage's own, `storage_loads_beside_core`, seen failing on Fabric with a wrong mod id planted in `Constants`).
- A dev run with Industry: the game test server of `mods/storage` with `dev_industry` at its default, on each loader: the three mods log their start, 64 tests pass on NeoForge and 65 on Fabric.
- The asset check lists three mods; the check has nine steps.

Not verified:

- A dev client of `mods/storage` (`tools\run-client.bat neoforge storage`): the server side of both loaders only.
- The server and client acceptance tools do not know Storage yet: they come with its content (P4, P5) and before the release (R1), as does its release workflow.

Review (an agent without the conversation, on the diff and the rules; its first run was cut by a usage limit and resumed). No blocking bug. It checked the group ids and capabilities against what Industry publishes, the three values of `dev_industry`, the mod metadata, the line endings, the wrapper and the workflow's inputs.

- Fixed: `check_assets.py` read a missing registry class or lang file as empty, for every mod, where it used to stop: a renamed `ModBlocks.java` would have passed with "0 blocks". A missing file is now a finding, except for a mod with no `registry` folder yet, for the mods named as having no block (`BLOCKLESS`, Storage), and for a lang file or a pickaxe tag of a mod with nothing to name or to mine. Seen on a planted absence (Core's `ModBlocks.java` renamed for one run).
- Fixed: `gametest.py` started the Gradle wrapper directly outside Windows, and `mods/core/gradlew` has no executable bit: `--mods core` would have raised there. It goes through `sh`, as `check.py` does. Not run on Linux here: CI runs it.
- Fixed: "both mods" in `industry.yml`'s comment, twice in `CLAUDE.md` and once in `docs/analysis/test-automation.md`; a dead default in `settings.gradle`; a JEI option copied from Industry that Storage has no use for.
- Left: the same words in the project skill `minecraft-machine-addition` (the user has local changes in that file) and in the `README.md`, which lists the released mods.
- Left: Industry's leftovers that the shared build conventions carry (the Loom mixin block, the Sponge repository): the three mods keep the same `buildSrc`.
- Left, known: a pull request that touches `tools/**` or `mods/core/**` runs the check in Industry's CI and in Storage's; no CI runs a Storage dev run with Industry loaded (`dev_industry=true`), which is checked by hand.
- For the next steps: `krios_core_version` in `mods/storage` goes to 0.4.0 with Core's own bump (added to R1); Storage has no client entry point yet (P4's screens bring it).

## P4 — Storage: transport (2026-12-12)

P3 was merged on 2026-12-12 (pull request 37), by the user. Branch `feat/storage-transport`; how transport is built is ADR-057.

Done:

- The pure rules (`logic/`): `Filter` (lines read by kind or as identical), `StorageOrder` (storing, drawing, what a storage accepts), `TransferBudget` (a visit's items from a rate, the items an energy pays). `StorageBalance` has the numbers.
- `ItemInventory` and its platform service: NeoForge's item handler, Fabric's Transfer API.
- Core's piece contract gained what the pieces needed (ADR-057 amends ADR-055): `PieceContext.drawEnergy`, `ConduitPiece.statusLine`, and a network's snapshot renewed when a piece is set or taken off.
- `NetworkStorage`, the Storage Indexer and the Quantum Transceiver; two items, their models, draft textures (new files), placeholder recipes, a creative tab, names in English and French, a Codex entry.
- The two screens and their menus, after the mockups; the Calibrator's hint shows a piece's status line.
- A client scenario for the screens (`tools/acceptance/storage/pieces.cmd`).

Found:

- The game's item stack cannot be built in a unit test (its registries are not there): the rules know an item through `ItemTraits`, and the tests use a plain value.
- A network's snapshot did not change when a second piece went on a conduit already mounted: the storage's list of Indexers would have been stale. Core renews the snapshot.
- One E an item, scaled by a server's `energy_cost` below one, rounded to zero: the cost is counted in thousandths of E.
- A vanilla furnace lets its input slot be taken out from above (only a hopper's direction hides it): an assertion that expected the contrary was wrong and was removed.
- A real network always has the core's generator behind it, so "no energy" cannot be set up in a world: the tests that need it, or that count a rate, visit a Quantum Transceiver by hand with a context that gives the energy they decide.
- `an_output_draws_what_its_filter_names` passed as soon as the coal was there, before the cobblestone could follow: with the filter ignored it still passed. It now checks after a fixed time, and was seen failing on that bug.
- An idle Quantum Transceiver is not free: it looks again every 40 ticks. The design's line said it cost nothing; it is revised there.
- The client tool names `mods/industry` in a constant and its file is in the ratchet baseline: the scenario was run through a launcher of the session's, which sets that constant to `mods/storage`. Giving the tool a mod is P5.3.
- The scenario's first run failed on the scenario itself: a click needs the virtual cursor placed first (`cursor slot`), and the aim at the piece was computed from the wrong height (the player stands on the floor, not at the conduits' height).

Tried and ruled out:

- Listing each storage's content to know whether it already holds an item: a simulated extract of one answers the same without building a list.
- A status sent to the players near at every visit: it is sent when it changes, which a piece that works steadily never does.

Verified:

- Unit tests (`gradlew :common:test -Pdev_industry=false` in `mods/storage`): 19, each seen failing on planted bugs (17 in three rounds, the two the review brought in a fourth). One more in Core (`KoiosBalanceTest`, the cost in thousandths), seen failing too.
- Game tests (`uv run tools/acceptance/gametest.py --mods storage`): 50 on NeoForge and 51 on Fabric, Core's 24 and 25 among them (two new in Core: the snapshot renewed, the energy drawn). Storage's own are 26: one of the bootstrap, three of the inventories, fifteen of transport (five after the review), seven of the menus. Each was seen failing on a planted bug, on both loaders (Core's two on NeoForge).
- Clients: the scenario on the NeoForge and the Fabric dev clients of `mods/storage`: 95 commands, 18 expectations, none failed, no error in the log. Screenshots read on both: the pieces drawn on their conduit under the chests, the Transceiver's screen as an input and as an output with and without a filter and switched off, the Indexer's screen with the slot and the kind the input filled, the Calibrator's hint on the piece with its status and its two actions.

Not verified:

- ~~The mark of an identical line on screen: the scenario language has no right click.~~ Verified since, below.
- Another mod's inventory or pipe (a drawer, a pipe pushing into a served block): vanilla blocks only.
- Krios machines with a piece (cases 19 and 20): the play test with Industry, before the release (R1).
- The cost of a visit on a large storage: not measured. A visit lists the served inventory, and an output lists the storage.

Review (an agent without the conversation, on the diff and the rules; read only). It found no fault in the menus' clicks, the cache's keys, Core's snapshot renewal, the adapters' simulations or the lifecycle of the device.

- Fixed, the test seen failing first: two Storage Indexers on one inventory (the halves of a double chest) each promised its free places, so an input drew twice what fit; from a source that takes nothing back (a furnace's result, from below) the rest fell at the conduit, at every visit. A move now goes one storage at a time (`two_indexers_on_one_inventory_never_overfill_it`: the furnace held 16 ingots, not 18).
- Fixed, the test seen failing first: an input on a chest that was also the network's storage moved its items onto itself, said "Moving items." and paid for each. The served inventory is left out of the storages (`an_inventory_never_moves_onto_itself`: it drew 4 E).
- Fixed, the test seen failing first: the storage listed one inventory per position, so a furnace given from above and from below showed one side's slots only; an output could never see its result. A block whose sides may differ is listed side by side (`each_side_of_a_sided_block_is_listed`).
- Fixed, no test reaches it: a Storage Indexer facing a chunk that is not loaded loaded it at every move (`ItemInventories.find` reads a loaded chunk only; a game test's chunks are all loaded).
- Fixed, with unit tests: the energy to draw overflowed an int for a huge move at the last tier and left the piece on "no energy" (`TransferBudget.energyToDraw`, in long).
- Fixed: Storage read the server's `energy_cost` itself, where the rule is that a cost goes through `KoiosBalance` (`scaledEnergyCostMilli`, in Core); Fabric's insert filled the first slot where NeoForge's tops up the stacks already there (`StorageUtil.insertStacking`); the French "sans limite" passed the rail and two voice lines wrapped to three lines over the inventory's label (shorter texts; not seen on a capture in French, estimated from the glyph widths); the identical mark drew over a stack in hand; a status that flipped between working and idle sent the conduit to the players near at each flip.
- Tests added that the review asked for, each seen failing on a planted bug: the priority orders storing and drawing in a world; a Quantum Transceiver comes back from its saved form; a visit draws the energy of what it moved.
- Left: the roadmap's line on `main` still says P4 remains; it is `main`'s to say, at the merge. A test of `giveBack` (what does not fit goes back, then falls): no vanilla inventory refuses what it just said it took, so nothing reaches it; the test of two Indexers on one inventory is what made it run before the fix.

The mark of an identical line (2026-12-13). Rehearsal has had a right click in a screen all along (`click right`): only its documentation lacked it (the user, after asking Rehearsal's session). The scenario now switches a line to "identical" and back, and captures it between, the cursor moved off the line so its tooltip covers nothing.

- The capture showed the mark broken: a dark box that ate the slot's border, and a "=" that did not read. Two causes. The box sat partly outside the slot. And the review's fix had drawn it at z 201 to stay under a stack in hand, where a slot draws its item at z 100 + 150 and a block's depth reaches about 260: the item covered it. The first draw, at z 400, was above the item but also above a stack in hand (at 232 + 150).
- Fixed: the mark is two bars in the slot's lower right corner, inside its border, at z 300, between the item and a stack in hand. Seen on both loaders, enlarged: the cyan border and a "=" that reads.
- Rehearsal 0.4.0 is out, with a "use entity" verb. The scenarios keep 0.2.0 (`tools/acceptance/versions.toml`): none needs the new verb, and a scenario raises the version in the pull request that needs it (ADR-048).

P4 was merged on 2026-12-13 (pull request 38), by the user. On the cadence of an idle Quantum Transceiver (a look every 40 ticks, where the design's assumption said an idle one cost nothing), the user, once the assumption was told apart from his own decisions: "ok pour les 40 ticks".

## P5 — Storage: the Storage Console (2026-12-13)

P4 was merged on 2026-12-13 (pull request 38), by the user. Branch `feat/storage-console`; the packets are ADR-058.

Done:

- An extraction first, with no change of behaviour: `EnergyPurse` (what a piece pays the network, in thousandths of E, and keeps) and `Stacks.kinds` leave the Quantum Transceiver; the Console pays and lists the same way.
- `ConsoleQuery`, the pure part: the search (every word in the name or the id, any case), the two orders (the most held first, or A to Z) and the compact count under an item (1.2k, 18k, 1.5M, rounded down). Unit tests.
- `NetworkStorage.listing`: the content with its slots in use and in all.
- The Storage Console as a piece (`krios_storage:storage_console`), its menu and its screen after the mockup: the search field, the sort button, five rows of nine with a scroll bar (the wheel, a drag of the thumb, a press on the track), the kinds, items and fill, the network's energy, KOIOS's voice line, the player's inventory.
- Krios's first custom packets (ADR-058), on both loaders, through `IStorageNetworking`.
- Taking out is free (a stack, half a stack, a stack to the inventory); putting in is paid and waits for energy (the stack in hand, one of it, a shift click from the inventory).
- A draft texture (a new file), a placeholder recipe, names in English and French, a line in the Codex's entry on logistics.
- The client tool: an extraction first (`client_prod.py`, the production client's launcher), then `--mod storage`, which runs Storage's dev client and its suite in `tools/acceptance/storage/`. A scenario for the Console.

Found:

- Rehearsal has `type`, `scroll` and right clicks in a screen (`click right`, `slot <n> right`) in its own README: the search could be tested in a scenario.
- A container screen closes on the inventory key: while the search field has the focus every key but Escape goes to the field.
- Fabric API's client networking names the game's client classes: its half of the Console's packets is a class of its own, which a dedicated server never loads.
- No energy cannot be set up with a real network, which always has the core's generator: the game tests drain the pool in the same tick as the deposit, before the generator refills it.
- A tooltip left by the last press covered the first entries on a capture: the scenario moves the cursor off the grid before it.

Verified:

- Unit tests of `mods/storage`: 24, 5 new (`ConsoleQueryTest`), each seen failing on a planted bug.
- Game tests (`uv run tools/acceptance/gametest.py --mods storage`): 62 on NeoForge and 63 on Fabric after the review, 12 new; first 7 (`ConsoleGameTests`: what the console reads, taking out free with no energy, putting in paid and refused with none, a shift click, half a stack and a stack to the inventory, no storage said, both packets through their bytes). Each was seen failing on a planted bug, on both loaders.
- Clients (`uv run tools/acceptance/client_acceptance.py <loader> --mod storage`): the suite of two scenarios on the NeoForge and the Fabric dev clients: `pieces` 106 commands and 19 expectations, `console` 82 commands and 15 expectations (after the review), none failed, no error in the log. Screenshots read: the Console's grid with its counts under the items, the rail and the energy gauge; the search showing one item; the storage after a deposit; the tooltip of an entry with its count.

Not verified:

- A dedicated server with a client: the packets ran in single player only (the client tool's `--server` stays Industry's). The game tests encode and decode both packets, but no two processes exchanged them.
- A storage large enough to make the contents packet heavy: not measured.
- The production jars with Storage: the server and client tools do not know Storage yet (R1, before the release).

Review of P5 (2026-12-13), by an agent without the session, on the diff and the rules. It found no duplication of items, the handlers on the game's thread on both loaders, the refactors equivalent, and Fabric's client half out of a dedicated server's reach. Fixed:

- A click carried the item: one with large data (a box full of books) made it larger than the game's limit for a packet to the server, which disconnects the player. A click now names the revision and the index of the entry in the list the server sent; a click on a list since replaced takes nothing. A game test.
- The whole list in one packet could pass the game's limit for a packet to the player, and disconnect everyone who opens a console. A budget of 512 KiB; past it the least held are cut, and the voice line says so. Not tested: no game test fills a storage that far.
- The list was sent again at each refresh, the energy in it changing nearly every tick; and merging the stacks compared each pair. The energy goes as data values, the list only when it changed, and the merge groups by hash.
- In creative, a stack taken to a full inventory was destroyed (`Inventory.add` empties a stack it cannot place there in creative). The menu's own move instead, the rest back to the storage. A game test.
- Nothing limited the clicks, each one reading the storage: one a tick, the rest dropped. A spectator could act: refused, as a vanilla slot click is (no game test: the game's mock players cannot be spectators). An unknown action fell back silently on "take a stack": dropped and logged. Game tests for the clicks from the wire.
- The search field kept the focus until the screen closed, so the inventory and hotbar keys did nothing: it keeps it only while clicked. The client scenario failed on it first (its backspaces went to the game), and now clicks the field again.
- The hover was drawn under the item; `PROD` was defined twice in the client tool; two docs were stale (Storage's services, the ratchet's count).

Seen failing: the five new game tests on planted bugs (the click's container and revision checks, the creative move, the payment, the hand already holding a stack), on both loaders. On the way, the planted-bug script, which restores with `git checkout`, wiped the review's fixes not committed yet; they were written again from the session, and the script now refuses a tree with uncommitted changes.

Left, with the reason: a deposit's room is summed over the storages, so an inventory given by two Storage Indexers is counted twice and the purse draws more than the move needs; what it does not spend stays in it for the next move (lost only when the piece unloads, at most one stack's cost). The count under an item is drawn at z 300, above the slots and under a stack in hand (z 382 with its item).

P5 was merged on 2026-12-15 (pull request 39), by the user, with no play test: "je voulais tester avant de merge mais je testerais avant la release pas grave, sinon on avancera jamais". The play test is a condition of the release (R1 of the plan).

## R1 — before the release (2026-12-15)

Called by the user on 2026-12-15 ("Oui fais ce que tu peux faire seul"): Claude does the technical part, the user keeps the play test and reviews the store page. He confirmed the French names "Indexeur de stockage" and "Console de stockage". On CurseForge's approval he expects it only with a first uploaded version ("L'approbation ne pourra se faire qu'à la première version livré je pense car le projet n'a pas bougé depuis la création"), so it does not hold the release back. Branch `feat/storage-release`.

Done:

- Core is 0.4.0 and Storage requires it: on Core 0.3.0, which has no pieces, Storage would load and fail.
- Industry is not released again. Its code has not changed since 0.3.0 (only a dev run's build file did), so players will run its published jar, compiled against Core 0.3.0, with Core 0.4.0. Both acceptance tools take that jar with `--released-industry`.
- The server tool has the targets `neoforge-storage` and `fabric-storage`, the three mods on a production server (`storage_scenario.py`): pieces set by command, items through the storage, an output's filter, a Fractal Grinder fed from the storage and emptied into it (cases 19 and 20 of the design, planned as a play test only), a restart. Its upgrade targets also load a world of Core and Industry 0.3.0.
- The client tool runs Storage on the production jars and on a dedicated server (`--mod storage --prod --server local`).
- Both tools were cut into modules first: the server tool, at 1100 lines, could not grow. It is under 600 and left the ratchet baseline.
- The release workflow of Storage (`storage-release.yml`, on a tag `storage/v*`) and its two repository variables, `STORAGE_MODRINTH_ID` and `STORAGE_CURSEFORGE_ID`.
- The store pages, as drafts for the user: Storage's says what the first version does, Core's its energy, Industry's no longer calls Storage planned. Nothing was sent to a store.

Found:

- **On NeoForge, no piece saw any machine of Industry.** NeoForge gives its item handler to the vanilla containers only. A mod's block that is a vanilla container and registers none shows nothing, where a hopper reaches it and Fabric's item API wraps it. The new server target failed on NeoForge and passed on Fabric. Storage now falls back on the container a hopper finds (`VanillaContainers`). The same gap exists the other way round: Industry's machines show no item handler to other mods' pipes on NeoForge (not fixed here: R-13 of the roadmap, accepted by the user).
- **A machine drains the core's generator before the pieces.** The storage target failed once in two runs, after the restart, with the pieces in "no energy". The saved world showed the core's reserve at 0 and the grinder's own buffer filling: a grinder asks for 400 E a tick, the generator makes 4, so the machine takes all of it and a piece gets some or none depending on the order of the ticks. The scenario got a Thermal Reactor, as a player's base would have, and passed on both loaders in each run after that. Who the generator serves first was a decision of design, left to the user: he chose that the pieces keep a share (below), and the reactor left the scenario.
- The tool loaded a release's scenario with today's modules beside it. It takes them from the same tag now.

Review, by an agent without the session, on the diff and the rules. It found no item lost or made and the refactor equivalent. Fixed: another mod's double chest was read by halves in the NeoForge fallback (a game test on the lookup, seen failing on both loaders with the halves planted back; no vanilla block goes through the fallback itself); the page said that a core stays at tier 1 without Industry, where a tier 2 core is a craft; the modules of a release's scenario, above; `--released-industry` with a version never released stopped late and without a clear word; stale lines in the listings, the tools' README and the tests skill. Left: the fallback itself is covered by the storage target, which is local, and not by CI; the release build configures Industry beside Storage (`dev_industry` is on by default and the shared workflow takes no argument), so it was run once on a clean clone, with `-Pversion=0.1.0`: it passes, and no jar holds anything of Industry.

Verified, on the production jars with Industry's published 0.3.0 jar (its checksum compared with the release's):

- `server_acceptance.py all --released-industry`: dev 91 checks, production 91, core alone 17, upgrade from 0.1.0 and 0.3.0, on each loader, 0 failed. The storage targets: 35 checks each, 0 failed, in four passes after the reactor was added (one check had failed before it, above).
- `client_acceptance.py <loader> --prod --released-industry`: 5 scenarios, and 2 on a dedicated server, on each loader, 0 failed.
- `client_acceptance.py <loader> --mod storage --prod`, alone and with `--server local`: `pieces` and `console` on each loader, 0 failed: the Storage Console's packets crossed a real connection. One pass found errors in the client's log: JEI's lookup history, kept from the runs with Industry. The tool clears it before each run now.
- The storage and upgrade targets and Storage's clients ran again on the final code; Industry's clients and the dev, production and core targets ran before the review's fixes, which touch Storage's NeoForge code and the tools only.
- Game tests of Storage: 63 on NeoForge, 64 on Fabric.

Not verified: the user's play test; a face of a Krios machine closed by hand, with a piece on it; another mod's inventory or pipe; the cost on a large storage; CurseForge's approval.

The share of the pieces (2026-12-15, the user: "1. oui", ADR-059). Machines leave the last 400 E of the core's reserve to the pieces on the conduit. The game test was seen failing on the code before the change ("the machine took 480 E of 480, not all but 400"), then again on a planted bug with a case the review asked for. The review, by an agent without the session, found no blocking defect; its remarks are in the ADR and the test. The storage scenario runs without a reactor again.

Verified on the new core, with Industry's published jar: the ten server targets, 0 failed check, the storage ones three times on each loader; Storage's two client scenarios on a dedicated server and Industry's `screens` scenario, on each loader, 0 failed; game tests of the three mods on both loaders (Core 25 and 26, Industry 66 and 67, Storage 64 and 65, NeoForge and Fabric). Industry's other client scenarios ran before this change.

## The user's play test, first pass (2026-12-17)

On a dev client with the three mods (NeoForge). The sections above use the words input and output as ADR-051 set them, from the network; from here on they are the block's (ADR-060).

What the user built: three chests given by Storage Indexers, each with its filter (cobblestone, stone, gravel), a fourth with none, a Plasma Forge and a Fractal Grinder each with two Quantum Transceivers, the machines' faces set by hand to match. What they reported, and what came of it:

1. **The right click that makes a filter line identical is told nowhere** ("n'est pas intuitif sans indication"). The line's tooltip says what it takes and the click that changes it, on an empty line and with a stack in hand too, and so does the legend's.
2. **Input and output read the other way round.** The user expects them to speak of the machine, as its own face configuration does. The two words are exchanged: ADR-060. A new piece was first left an output, the old default under its new name; the user had it changed to an input, which moves nothing until it has a filter, where an output starts to empty the machine as soon as it is set.
3. **Nothing moved, even once that was understood.** A bug of Industry, in every release so far: its machines showed their outputs on the bottom and their inputs elsewhere, whatever the faces set by hand said. The user had fed them from below and emptied them by a side. Fixed in Industry 0.3.1, on a branch of its own (`docs/journal/2026-12-17-industry-manual-faces.md`), so Industry is released again with Core 0.4.0 and Storage 0.1.0 (the user, 2026-12-17). R1 above said the contrary.
4. Found on the way: the piece said "This block takes no more" of an empty forge. On NeoForge a face that shows no slot was an inventory of none; it is no inventory now, and the text says that the face may be closed. The other text no longer says that a block is full when it may take other items on that side.

Why no test had it: the server scenario fed its grinder by a side and emptied it from below, a furnace's sides. It has a forge with faces set by hand against them now, then closed.

The user's world was read from its save (the pieces' settings, the faces, the statuses): the setup was right, and it showed the cause.

Review, by an agent without the session: no item lost or made. Fixed: with a bottom set to both, a machine would have drawn back what it gave to the chest below (Industry); a composter with nothing to give yet counted as a closed face on NeoForge; stale lines in the docs.
Verified, with the fix of Industry joined:

- Game tests of Storage: 65 on NeoForge, 66 on Fabric. The closed face's was seen failing on a planted bug.
- Servers on the built jars: dev and production 91 checks each, storage 40, on each loader, 0 failed. On the unfixed Industry the storage target failed on NeoForge (2 checks of 40: the forge got nothing). Core alone and the upgrades passed on the code before the review's fixes.
- Clients on the production jars: Storage's `pieces` and `console`, Industry's `screens`, on each loader, 0 failed. The captures were read: the two modes, the hints on an empty line with a stack in hand, on a line of a kind and on an identical one.
- A copy of the user's world, the saved modes renamed, on a NeoForge server: the forge and the grinder fill, the stone and the gravel go to the chests that name them.

Not verified: ~~the user's second pass;~~ the French texts on a capture; the legend's hint on a capture; another mod's storage.

## The user's play test, second pass (2026-12-18)

On a dev client with the three mods (NeoForge), both branches joined, in a copy of the user's world with its saved modes renamed. Three checks were asked for: the forge and the grinder fill and their products reach the filtered chests; a new Quantum Transceiver is an input, says that it needs a filter and leaves its chest full; an empty filter line tells the right click. The user played about two and a half minutes and answered for the whole: "c'est nikel". The client's log has no error.

Not verified: a face of a Krios machine closed by hand, in play (the game test and the server scenario hold it); another mod's storage; the French texts on a capture.

R1's branch was merged on 2026-12-18 (pull request 40), by the user, after that second pass and once rebased on Industry's fix (pull request 41, merged by the user the same day). The check passed on each of its 18 commits after the rebase. The release remains: the store pages reviewed with the user, then the tags on their yes (R2).

The user's answers, 2026-12-18:

- Storage 0.1.0 goes out with its placeholder recipes and its draft textures: "Pour le moment on le garde comme ça, je ferais une grosse passe pour refaire propre ou améliorer".
- The tags wait for their word: "Pas encore, je te dirasi".
- The store pages of the three mods (`docs/listing/`), after the list of what changed on Core's and Industry's: "ok pour les pages des stores". Nothing is sent to a store before the tags (R2).
