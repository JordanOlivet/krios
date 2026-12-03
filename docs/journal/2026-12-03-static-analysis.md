# 2026-12-03: static analysis in the check

Branch `build/static-analysis`. The common rules ask for static analysis in each project's check; ADR-045 left it for a pull request of its own. This one adds Error Prone for the Java code and `ruff check` for the Python tools (ADR-047).

## Plan

Validated by the user, with each decision as recommended.

**Goal**: the check fails on a short list of Java defects that point at real bugs, and on ruff's default rules for Python.

**Approach**: the trial first, on a scratch copy of the sources outside the repository (the figures are under "Found"). Then, on this branch: the findings of the chosen rules fixed, a commit per kind, those that change no behavior first; Error Prone in both mods' build conventions and `ruff check` in `tools/check.py`, with the decision that records the rules; the docs.

**Decisions**:

1. Error Prone holds a short list of rules as errors, and its warnings are off. The other choice, every default rule, meant 90 findings to fix or silence, most of them style.
2. `UnusedVariable` stays off: possible dead code, but a batch of its own if wanted.
3. `ruff check` with its default rules, every finding fixed.

Farfield gets the same tools in a pull request of its own.

**Test level**: a unit test for a bug a unit test reaches (an overflow in `KoiosBalance`); each tool seen failing once on a planted fault, then the fault removed; the pull request's CI run read for the check's lines.

**Risks**: a newer Error Prone can add rules that fail the build, so its version is pinned and raised on purpose only. The compile time grows; measured on CI, before and after.

## Found

Error Prone 2.53.0 through the Gradle plugin `net.ltgt.errorprone` 5.2.0, and ruff 0.17.6, the latest of each, read from their repositories.

- Both mods compile with Error Prone on Java 21 and Gradle 8.10. Its default rules give 90 findings in 39 files (13 rules), none in test sources: `MissingOverride` 31, `ReferenceEquality` 29, `EmptyCatch` 6, `EnumOrdinal` 6, `UnusedVariable` 4, `RefactorSwitch` 3, two each of `StringSplitter`, `OperatorPrecedence`, `NarrowCalculation`, `MutablePublicArray`, and one each of `StringCaseLocaleUsage`, `ListRemoveAmbiguous`, `UnusedMethod` (a mixin's injected method).
- `ruff check` with its default rules gives 30 findings in the 10 Python files outside `templates/`: 15 `subprocess.run` calls without an explicit `check`, 3 loop variables captured by 2 lambdas (`B023`), 2 blind `except Exception`, and 10 others.
- The rule list as errors gave 40 findings: `MissingOverride` 31, `EmptyCatch` 6, `NarrowCalculation` 2, `ListRemoveAmbiguous` 1. Error Prone's own error rules found nothing.
- Two are bugs. `KoiosBalance.scaledOpXp` multiplied two `int` before widening: an operation worth 3,000,000 XP gave -1,294,967. The six empty `catch` blocks hid an unreadable, unwritable or unparsable config or preferences file. The third `int` product, in `CalibratorScreen`, needs an energy store above 214,748,364 FE.
- ruff applies `EXE001` (a shebang in a file that is not executable) on Linux only, so the Windows run did not show it; the review did. `gen_textures.py` and `gen_ore_glow.py` have a shebang and are now executable in git, since removing a line would change the ratchet's entry of the first.
- ruff 0.17 reads the code blocks of Markdown files unless told not to: `ruff.toml` holds it to `*.py`, and `ruff check --show-files` lists the 10 files.
- `allowsEnergyExtract` in `MagmaReactorBlockEntity` and `ThermalReactorBlockEntity` needed `@Override`, and both files are above 600 lines and may not grow. What their comments said of the method's callers moved to the interface, `ContactEnergySource`; each file keeps its size. `server_acceptance.py` (also listed) took its `ClassVar` import in place of the blank line after a class's docstring.

## Done

- `@Override` on the 31 methods, `List.removeFirst()` where `remove(0)` read as ambiguous: no behavior changes.
- ruff's remarks on the Python tools: `check=False` written where a call reads its exit code itself or ignores it, the loop variables bound in the two lambdas (`run_phase` calls them at once, so the values were the same), imports sorted, unused unpacked values named `_`, a `ClassVar`. Three `noqa`, each with its reason: the console log the server writes to until `stop()` closes it, and the two catch-alls of `run_phase`, which turn any error of a scenario into a failed check.
- The overflow: the product widened to `long` before it multiplies, in `KoiosBalance` and in `CalibratorScreen`.
- The empty `catch` blocks: each logs a warning that names the file and what is kept (the defaults, or the setting's default). Behind `KriosConfig`'s read, found by the review: a server config that could not be read was then rewritten with the defaults, its settings lost. It is now left as it is, until a change made with `/krios_core config` writes it.
- Error Prone in both mods' `multiloader-common` convention, its warnings off and seven rules as errors; `ruff.toml`; the "Python analysis" step in `tools/check.py`, whose two unit test steps are now named for the Java analysis their compilation runs; Industry CI starts on a change to `ruff.toml`. ADR-047, `CLAUDE.md`, `STATUS.md`.

## Verified

- The overflow test seen failing before the fix: `theXpOfALargeOperationDoesNotOverflow`, `expected: <3000000> but was: <-1294967>`. It passes after.
- The Python changes besides ruff's rules change no program: the syntax tree of each file is the same as on `main` once the explicit `check=False` and the lambdas' default values are removed, except where the change is the point (the import order, the names of unused values, an annotation, an f-string's conversion).
- The check, clean, on Windows: `ratchet sizes: 289 files checked, 14 over 600 lines, none grew`, `ratchet adr: 46 decisions in docs\adr, no number used twice`, `ratchet whitespace: 265 files checked, clean`, `All checks passed!` for ruff, `BUILD SUCCESSFUL` for each mod's Java analysis and unit tests, `check: 7 steps passed`.
- Four of the seven rules were seen failing the build as errors, on the code as it was: `MissingOverride`, `EmptyCatch`, `NarrowCalculation`, `ListRemoveAmbiguous`. The other three (`FutureReturnValueIgnored`, `IntLongMath`, `ModifyCollectionInEnhancedForLoop`) had no instance here; they are named the same way.
- The check fails when it must. Planted, then removed: an empty `catch` in `ClientPrefs.java` and an unused import in `tools/rcon.py`. `F401`, `ClientPrefs.java:129: error: [EmptyCatch] Caught exceptions should not be ignored` in both mods' steps (Industry compiles core), and `check: 3 of 7 steps failed: Python analysis, Java analysis and unit tests, core, Java analysis and unit tests, industry`. Both files came back byte for byte.

## Not verified

- The warnings that replace the empty `catch` blocks, in a running game, and the unreadable config left as it is: no test level reaches them (the config needs a server, the preferences a client). Each warning is one log call on a path that did nothing before.
- The acceptance tools after ruff's remarks: not run, the change is form only, as the syntax tree comparison shows.
- The check on Linux and the compile time before and after: the pull request's CI run shows them.

## Tried and ruled out

- Every default rule of Error Prone as an error: 90 findings, most of them style on this code.
- `UnusedVariable` and `UnusedMethod`: the second reports mixin methods, which the game calls by injection.
- Splitting `allowsEnergyExtract`'s files for one annotation each: the comments moved to the interface instead.
