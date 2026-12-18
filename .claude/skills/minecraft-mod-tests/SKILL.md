---
name: minecraft-mod-tests
description: Use when writing Minecraft GameTest, JUnit or client tests.
category: minecraft-modding
---

# Minecraft mod tests

Logic that needs no world or registry gets a JUnit unit test. Anything that touches blocks, items or a level gets a GameTest. Register GameTests per loader, never from common. Client scenarios run on top of both, after the server suite is green.

1. **Unit tests** live in `common/src/test/java` of each mod and run on every `gradlew build`, so CI runs them. Vanilla value types load without bootstrapping the game. Move logic out of a block entity into a plain class when it must be tested (the KOIOS diversity window is the case here). ADR-034 (`docs/adr/`).
   - Button ids packed into an int: test the round trip over every operation and index, and assert each id is clear of the sibling fields' ids and of the machine's own button constants. A collision otherwise only shows at runtime as a wrong click.
2. **Prove each new test can fail**: plant one deliberate bug that changes the test's outcome, watch the test go red, restore the file. Back the file up to the scratchpad first and confirm the restore with `cmp -s` before reporting. A data file (a tag, a recipe, a loot table) can be the planted bug itself: move it out to the scratchpad, run the test, move it back.
   - Mark every planted line with a `PLANTED` comment. After the restore, `grep -rl PLANTED <source dirs>` must print nothing, or a leftover bug can ship behind a green check.
   - A planted bug that is a no-op on the test's world (a skip that only crosses empty air, say) proves nothing. Add a sentinel instead: `throw new IllegalStateException("skip reached")` in the branch, run, and count the marker in `build/acceptance/logs/gametest-<mod>-<loader>.console.log`. Zero hits means the branch never ran, so the test is not covering it.
   - A red run with no test summary (`no test summary in the log`) is a crash, not a failed test: read the console log named in the message before judging the test.
3. **GameTests** are a `@GameTestGenerator` method returning `TestFunction`s, written in common as plain vanilla (no loader annotation). One batch per mod, all run in the shared empty arena. ADR-035.
   - Do not place or assert blocks with `helper.relativePos(...)` on 1.21.1: it applies a 180 degree turn even to an unrotated test, so the block lands on the wrong spot and the test fails on a block it never touched. Work in world coordinates: `ServerLevel level = helper.getLevel()`, `level.setBlockAndUpdate(pos, state)`, `level.getBlockState(pos)`, asserted with `helper.assertTrue`. Read the failing position from the `LogTestReporter` line in the server log before suspecting the mod.
4. **NeoForge**: add a mod-bus listener for `RegisterGameTestsEvent` that calls `event.register(Class)`. It fires only in game-test runs, never in production. Run with `gradlew neoforge:runGameTestServer`.
5. **Fabric**: list the class under a `"fabric-gametest"` entrypoint in `fabric.mod.json`. Run with `gradlew fabric:runGametest`.
6. Read the process exit code of a game test run before reporting it green. Quote the `exit N` line.
7. Before a GameTest asserts a machine's capacity or slot layout, read the constant in the class (`FractalGrinderBlockEntity.PROCESS_SLOTS` is 2 for every tier) instead of deriving it from a tier helper such as `MachineTiers.processSlots`. A wrong count fails the test for the wrong reason.
8. A machine placed on a live network consumes its inputs while the test runs. Feed it items no recipe of that machine matches (sticks for a grinder), or the asserted counts drift.
9. Stage test and data files by name only (`git add <file>`). A test run leaves an untracked `common/logs/` in the mod, and `git add .` would commit it.
10. A test that checks a swapped ingredient asserts both sides: the new ingredient is taken, and the old one is not. A presence-only check passes while the old ingredient still sits beside the new one in the recipe, so plant the old ingredient back into the recipe JSON to see the absence assertion go red.
11. A test or a scenario of something the player can set uses at least one setting no default gives: a machine fed through faces set by hand against a furnace's sides, a piece in its other mode, a filter line switched to identical. A setup that copies the defaults passes while the setting is ignored: Industry ignored the faces set by hand in every release up to 0.3.0, and each scenario fed its machine by a side and emptied it from below.

## Client acceptance runs

Launch rules, the scenario `.cmd` language (`#expect`, `krios set`, `krios press`, `cursor point`, `drag`), log reading and the proof-first procedure: `references/client-acceptance.md`. Headlines:

- Run clients one at a time, never while a Gradle build touches the same mod tree. Kill only this session's `java.exe` processes.
- The user's own client settings survive the run: copy the user's `options.txt` and save into the run dir before launch, and copy the run's `options.txt` back out before the worktree is removed. A run dir starts without them, and the user otherwise redoes every setting after each run.
- Every wait gets a deadline and fails fast on the disconnect screen, `Kicked` or `/FATAL]`.
- A client that opens and then sits on the first-run welcome screen, with its options unset, has an `options.txt` the game cannot read. The acceptance tool must write a `version:` line first (1.21.1 data version 3955): without it the game reads the keys as pre-1.13 numbers, fails the whole load and falls back to defaults. Read `logs/latest.log` before blaming the mod, then stop only this session's stuck `java.exe`.
- Drive terminals by name, never by pixel. Assert slot contents with `#expect slot`, never from a screenshot.
- A HUD element with no screen is driven the same way: its shown flag goes in the test extension's `state` readout, the scenario presses its key by name (bound in the run's `options.txt`), then `#expect state <path> true|false` on each side of the press.
- A new check is proven red first (unfixed build or tampered jar), then the fix runs green. Plant the red in a copy of the scenario in the scratchpad, passed with `--scenario`, never in the committed file; a planted line may occur more than once, so replace its first occurrence only, and check the count before writing.
- A drag check goes through the game's own mouse path: `cursor point <control>`, `drag dx dy`, `cursor off`, then `state` and `#expect`. Tests that call the handler directly miss a screen that swallows the drag before the overlay sees it.
- A wait is a condition with a deadline, never a fixed count of ticks: a count passes on a quiet machine and fails on a loaded one, and the failing line moves from run to run on the same jars. After an action whose result comes later, `wait until <path> <value>` for each value the next `state` checks (Rehearsal 0.2.0). A count of ticks stays only where no state shows what it waits for: 8 after `wait screen` (the terminal's boot flicker, which refuses `krios set` and `krios press`), 15 after a `tp` before a `use`, a few before a `screenshot`. The verb is `wait until [<seconds>] <path> <value>`, 10 s by default; a number first is the timeout only when a path and a value follow it (`wait until mod.count 3` waits for 3), and a path is never a number. It compares numbers by value (`1.2E7` equals `12000000.0`), null as `null`, a missing path as `absent`, and refuses a map. A scrollable list's length follows the zone's terrain, so assert its scroll against its own end (`krios.filter.atEnd true`), never against a literal. When a scenario turns red on a new line each run, record it as unproven in the report, not as the mod's fault.
- Insert new scenario steps after the screenshot anchor they extend, and write them with a script (CRLF-safe) rather than hand-edited; a scenario file may be CRLF.

Wiring snippets and the run-block settings: `references/gametest-wiring.md`.
