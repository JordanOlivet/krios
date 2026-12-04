# Steady client scenarios (R-10)

Roadmap subject R-10: "a wait on a condition instead of a count of ticks, the Rig filter's scroll checked against its own end". Branch `test/r10-steady-scenarios`; in Rehearsal, branch `feat/wait-until`.

## Plan

Status: validated by the user on 2026-12-04 ("go"), with the four recommended decisions.

- Goal: `screens.cmd` and `world.cmd` pass twice in a row on the four kinds of client, with no line that moves from run to run.
- Found: Rehearsal 0.1.0 has no wait on a condition (`wait ticks`, `wait seconds`, `wait stable`, `wait screen`). Every moving line of the release pass and of R-3 (`krios.silkTouch`, the Rig's `paused` voice, `filterSize`, `filter.checked`, `hint.target`) follows a `wait ticks N`, then `state`, then `#expect state`. The filter's scroll is asserted against a literal (`maxScroll 632`) while the list follows the survey.
- Decisions: (1) the wait is a Rehearsal verb, not a Krios extension answering "busy" to `wait stable`, which aims at no condition; (2) its shape is `wait until [<seconds>] <path> <value>`, the timeout first since a value may hold spaces; (3) the `state` and `#expect state` lines stay after the waits, so the tool and the count of expectations do not change; (4) only `screens.cmd` and `world.cmd`: the viewer suites wait on JEI's and EMI's layouts, not on a state.
- Steps: Rehearsal gets the verb and version 0.2.0 (pull request, then the tag on the user's word); Krios gets `filter.atEnd` in the filter's readout, the waits on conditions, the pin raised to 0.2.0, and these docs.
- Test levels: Rehearsal's unit tests (`:core:test`) for the parser and the path reading; the client suites for the rest, each new check seen red first.

## Rehearsal

Pull request JordanOlivet/rehearsal#2, branch `feat/wait-until`, four commits:

- Two extractions with no behavior change first. `RehearsalClient.java` held 788 lines: the frame measure goes to core (`FrameMeasure`), the screenshot capture to `Shots`, the screen commands' dispatch to `GuiDriver.run`, the HUD toggles to `McCompat` (96a4da0, 654 lines). `Command.java` would have crossed 600 lines with the verb: the wait parser goes to `WaitCommands`, the argument words to `Words` (a1641e8).
- The verb (869fff2): `Command.WaitUntil`, 10 s by default; a first word that is a number is the timeout only when a path and a value follow it, and a path is never a number, so `wait until mod.count 3` waits for 3 and `wait until 5 mod.count` is a usage error. `StatePath` finds a dotted path as the Krios tool's `lookup` does (a key may hold dots, the longest that exists wins) and compares numbers by value, null and non-finite numbers as `null`, a missing path as `absent`, the rest by text; a map is refused. The client reads the state every tick, answers with it once the value comes, and fails at the deadline with the value it had. `RehearsalClient.java` ends at 679 lines.
- Version 0.2.0 (b0a3a1e).
- Unit tests: `CommandTest.waitUntilAStateValue` and `StatePathTest` (6 tests); 43 pass. Seen red by planted bugs, restored and checked by `cmp`: a first version's two (the timeout never read, a float read by `toString`), then the final version's three (numbers compared by text only, a map accepted, a numeric path accepted), each failing its test.
- The review, by an agent without the author's context, found that the first version compared by text the way Java writes it, where the Krios tool compares the way Python prints what it reads back: `1.2E7` against `12000000.0`, `null` against `None`, a map as compact JSON against `json.dumps`; and `Command.java` at 601 lines. The branch was rebuilt before it was pushed: the parser's extraction first, numbers by value, maps refused. Left, in the pull request: `RehearsalClient.java` still over 600 lines; `wait screen`'s deadline comparison, which a timeout of centuries overflows.

## Krios

Three commits, rebuilt after the review below:

- d8ff586, an extraction with no behavior change: `RigFilterWindow` held 910 lines (in the ratchet baseline); the scroll arithmetic (how far the list goes, where the thumb sits) moves to `RigFilterScroll`, plain integer maths. 896 lines after it, the baseline lowered.
- 27525ef: `RigFilterScroll.atEnd` (scrolled to the list's end; false for a list that fits, which has no end to reach), read by the filter's readout in place of `maxScroll`; the scenario expects `krios.filter.atEnd false` before the scrollbar drag and `true` after it. `RigFilterScrollTest` (3 tests) covers the end and the thumb; seen red by two planted bugs (`scroll >= 0` in `atEnd`, a thumb that never moves): `aListThatFitsIsNeverAtAnEnd() FAILED`, `theThumbFollowsTheScroll() FAILED`, file restored and checked by `cmp`.
- 0851648: the scenarios, rewritten by a script on their CRLF bytes. Each `wait ticks N` followed by `state` and `#expect state` lines became one `wait until` per expectation: 41 blocks in `screens.cmd`, 7 in `world.cmd`, then by hand the block of `world.cmd` a comment kept apart from its `state` (the hint after `hint.done`) and the distribution toggle of both viewer suites. After `wait screen` the `wait ticks 8` stays (15 blocks): it covers the terminal's boot flicker, which no state shows and during which `krios set` and `krios press` are refused. The survey's waits get 30 s. `versions.toml` pins Rehearsal 0.2.0. `tools/acceptance/README.md` (the verb in the list, the rule) and the `minecraft-mod-tests` skill say to wait on a value after an action, and where a count of ticks stays.
- Decision (4) of the plan was partly wrong: the viewer suites wait on JEI's and EMI's layouts, but also hold one state read after a server round trip (the distribution toggle), converted like the others.

## Runs

Before Rehearsal's release, on dev clients with JEI, Rehearsal from its worktree (`--rehearsal-dir`):

- Red first: a copy of `screens.cmd` with `wait until 3 krios.panels.faces never` and the scrollbar dragged 4 pixels fails both: `krios.panels.faces is false after 3.0 s` and `krios.filter.atEnd is false`. That copy came from a first rewrite which also dropped the 8 ticks after `wait screen`: every `krios set` and `krios press` that followed a terminal's opening was refused as "still booting", the reason the rewrite keeps them.
- Green on the first jar (1b8e9bb, 12:41 to 12:46): NeoForge `screens` (397 commands, 111 expectations) and `world` (126, 25), Fabric `screens` and `world`, all PASS. Fabric dev `screens` had never passed before (the scroll lines).
- Green on the final jar (b0a3a1e): NeoForge and Fabric `screens`, PASS. Looked at: `13d1-rig-filter-scrolled` shows the list at its end (`minecraft:wooden_buttons` last, the thumb at the bottom of the track), `02-thermal-reactor-faces` the faces panel open and not dim.

Rehearsal 0.2.0 released on the user's word (2026-12-04): PR #2 merged, tag `v0.2.0` on dd766c3, release run 47332848650 green, ten jars. Then on the pinned release, no `--rehearsal-dir`, each run starting with "Rehearsal 0.2.0: rehearsal-<loader>-1.21.1-0.2.0.jar":

- The plan's goal, on the tree before the review's fixes (1eddb99): two passes of `screens` with JEI, `screens` with EMI and `world`, on NeoForge and Fabric dev and on both production clients (`--prod`), 13:23 to 13:52. 24 runs, 24 PASS: `screens` 397 commands and 111 expectations, `world` 126 and 25, 0 failed commands, 0 log errors.
- The final tree (0851648, after the review's fixes), one pass of the five suites on the four kinds of client, 13:57 to 14:21: `screens` with JEI and with EMI, `world` (now 128 commands), `viewers-jei` (252 commands, 29 expectations) and `viewers-emi` (241, 29). 20 runs, 20 PASS, 0 failed commands, 0 log errors. No Krios `java.exe` left after them.
- A run takes 1 to 1.5 minutes: the end time first announced for this pass (35 minutes) came from the older journals and was wrong by half. Noted in the skill's client reference; the loop's whole length is roadmap subject R-11, on the user's word.

## The review of the Krios branch

Read by an agent without the author's context (the diff, the journal, the rules; no client). No defect that fails a scenario on its own. Fixed: the viewer suites' distribution toggle and the `world.cmd` block above, still counted in ticks; the README and the skill, which stated the rule as "before each `#expect state`" (a state read with no action before it needs no wait) and "ticks after `wait screen` only" (a `tp` before a `use` keeps its 15); the README's verb list, which lacked `wait until`; the ratchet rule, which the first version broke by changing `RigFilterWindow` in place (the scroll arithmetic was extractable without accessors, and `atEnd` now has its unit test).

Left as is: `screens.cmd`'s check that the filter does not start the Rig (`running false`) now passes at once, as the two ticks before it did not protect it either; a `wait ticks 5` after a server-side `item replace` the next `krios press` depends on stays, since a miss there fails loudly at the next `wait until`.

## Not verified

- The server acceptance tool and the GameTests: no machine rule, registry, block entity or saved data changed (the readout of a client screen and test scenarios only); CI runs the GameTests on the pull request.
- No performance measure: no hot path declared, and the change touches no tick.

