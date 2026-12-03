# ADR-047 — Static analysis: Error Prone and ruff, a short list of rules

**Date**: 2026-12-03 · **Status**: accepted · **Amends**: ADR-045

The common rules (ADR-044) ask for static analysis in the check; ADR-045 left it for a pull request of its own. Both tools were tried on a copy of the sources first, and the user chose the rules on the trial's numbers.

- Java: Error Prone runs in every Java compilation of both mods (the Gradle plugin `net.ltgt.errorprone`, in each mod's `buildSrc/src/main/groovy/multiloader-common.gradle`). It fails the compilation on its own error rules and on seven named rules that point at real bugs: `EmptyCatch`, `FutureReturnValueIgnored`, `IntLongMath`, `ListRemoveAmbiguous`, `MissingOverride`, `ModifyCollectionInEnhancedForLoop`, `NarrowCalculation`. Its warnings are off.
- The check's unit test steps compile each mod's common code, so they run it; CI's build runs it on the loaders' code as well.
- Python: `ruff check` with its default rules, over the Python files outside `templates/` (`ruff.toml`), a step of `uv run tools/check.py`.
- A finding is fixed. A `noqa` stays only where the code means what the rule warns of, with its reason on the line: three, in `server_acceptance.py` (a log file kept open while its server runs, two catch-alls that turn any error of a scenario into a failed check).
- Pinned: Error Prone 2.53.0, its plugin 5.2.0, ruff 0.17.6. A newer version can add rules that fail the build, so one is raised on purpose, in a commit of its own.
- What the trial measured. Error Prone with all its default rules, warnings included: 90 findings in 39 files, 13 rules, none in test sources (`MissingOverride` 31, `ReferenceEquality` 29, `EmptyCatch` 6, `EnumOrdinal` 6, `UnusedVariable` 4, 14 more across 8 rules). Most are style on this code. `ruff check`: 30 findings in 10 files.
- Two of the findings were bugs. An `int` product overflowed in `KoiosBalance.scaledOpXp`: an operation worth 3,000,000 XP came out at -1,294,967. Six empty `catch` blocks hid a config or preferences file that could not be read, written or parsed; behind one of them, an unreadable server config was then rewritten with the defaults. A third `int` product, in `CalibratorScreen`, would overflow only for an energy store above 214,748,364 FE.
- Rejected: every default warning as an error, which meant 90 findings to fix or silence, most of them style.
- Left off: `UnusedVariable` and `UnusedMethod`. The second reports a mixin's injected method, which nothing in the code calls. Dead code is a batch of its own, if the user wants one.
- Not tried: SpotBugs and PMD. Checkstyle checks layout, which ADR-046 leaves out.
- Checked (2026-12-03, Windows). Clean: `All checks passed!` for ruff, `BUILD SUCCESSFUL` for each mod's unit tests, `check: 7 steps passed`. With a fault planted in each language, then removed: an empty `catch` in `ClientPrefs.java` (`error: [EmptyCatch] Caught exceptions should not be ignored`, in both mods' steps, since Industry compiles core) and an unused import in `tools/rcon.py` (`F401`), and `check: 3 of 7 steps failed`.
