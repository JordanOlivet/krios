# 2026-12-02: the common process rules, applied to Krios

Branch `chore/process-migration`. The user's rules common to all his projects (process, code quality, tests, project memory) live in his Claude setup. Farfield moved onto them first, the same day; Krios is the second project, moved with the migration procedure written from that first one.

## Plan

Validated by the user before any change.

**Goal**: Krios follows the common rules: `CLAUDE.md` on the common template, one file per ADR with an index, a journal and `docs/STATUS.md` in place of the daily log, one check command with the file size ratchet, and what Claude's memory of the project holds sorted.

**Found by the scout**:

- `docs/DECISIONS.md` holds 43 decisions numbered 1 to 43, and two sections that are not decisions between ADR-021 and ADR-022: "Open questions" (empty) and "Resolved outside ADRs" (two lines).
- 18 daily logs, no `docs/plans/`. Most Markdown files are written one line per paragraph already; a few are hard-wrapped.
- The tests already have five levels (asset check, unit tests, GameTests, server acceptance, client acceptance), and Industry's CI already runs a command after its build.
- 14 source files are over 600 lines.
- The project's skills are in `.claude/skills/`, which git ignores as a whole: they exist on one machine.

**Approach**, one branch, these commits in order:

1. The decisions split into `docs/adr/NNN-title.md` with the index, by a script, no word changed. "Resolved outside ADRs" goes under the index; the empty "Open questions" goes.
2. The hard-wrapped Markdown files unwrapped, format only. The 18 archived daily logs keep their wrap.
3. `CLAUDE.md` on the template, `docs/STATUS.md`, and the ADR that amends the project's conventions.
4. The project's skills tracked by git, after a look for private details.
5. The check, `uv run tools/check.py`: the asset check, both mods' unit tests, the file size ratchet, the ADR numbers; the baseline of the files over 600 lines; CI running it.
6. Durable rules promoted from Claude's memory of the project, after the user sorted them.

**Test level**: none reaches documentation. The split and the unwrap are proven by their scripts. The check must fail on planted violations, then pass, and the pull request's CI run must show its lines.

**Risks**:

- CI is filtered by path: a pull request that touches only `docs/` starts no run. The ADR folder and the baseline join Industry's paths.
- The working tree is checked out with CRLF endings and the repository has no `.gitattributes` at its root (each mod has its own). The scripts keep a file's endings; none is added at the root here.
- `CLAUDE.md` is dense: every line that goes is accounted for.

**Decided with the plan** (the user): the check is a Python script at the root, since Krios has no root Gradle build; the project's skills are tracked, as Farfield's are; no hot path is declared for now; `templates/multiloader/README.md` is unwrapped with the rest (it explains how to use the template; the template itself is what must not be edited in place).

## Done

- `docs/adr/`: 43 files and the index, written by the split script (`364f997`). The two lines of "Resolved outside ADRs" sit under the index's table; the empty "Open questions" section went. `docs/DECISIONS.md` is removed.
- Six hard-wrapped Markdown files unwrapped (`8d17ddf`): the two design docs, the test automation analysis, the listing's and the acceptance tools' READMEs, the template's README. The other files were already one line per paragraph.
- `CLAUDE.md` on the common template, `docs/STATUS.md`, ADR-044 (`33e9ea5`). The tests' paragraph became a table of levels and a list; no hot path is declared.
- The project's skills tracked by git (`0eb0546`): five active ones and six archived ones, 14 files, without the counters and the evidence files.
- The check, `uv run tools/check.py`, with `ratchet-baseline.txt` (14 files), Industry's workflow and ADR-045 (`9454757`).
- Step 6, the rules promoted from Claude's memory of the project, sorted by the user ("go mémoire"). Of 14 entries: two into `CLAUDE.md` (never propose a release; CI's storage protections), one into the machine addition skill (his rules for interface text and controls), one into a skill of his setup; seven were already written in the repository, its skills or the setup and are deleted; four stay (the machine's, private links).
- After the review of this branch: Industry's CI paths widened to every file the ratchet counts, five statuses marked by hand in the index, a step that cannot start counted as failed, the unit tests' log folder ignored.

## Verified

- The split changes no word: the script joined the 43 files and the two sections that were not decisions back into the original text, byte for byte (sha256 `63c99bbe...6d0d6` on both sides). The index links and the decision files are the same set.
- The unwrap changes no word: for each of the six files, the Markdown renders to the same HTML before and after, and the words are the same in the same order. No text line is left following another without a blank line between them.
- No line of the old `CLAUDE.md` is lost by accident: 22 sentences or clauses are not found word for word in the new one, each replaced on purpose (the lead-ins of the tests' list, the Conventions section, the "read first" line, two titles).
- The skills were read in full before they became public: no URL, host, path, account or e-mail in the 14 files.
- The check on Windows, clean, on the final tree: `0 finding(s)`, `ratchet sizes: 289 files checked, 14 over 600 lines, none grew`, `ratchet adr: 45 decisions in docs\adr, no number used twice`, `BUILD SUCCESSFUL` for each mod's unit tests, `check: 5 steps passed`.
- The check fails when it must. Three violations planted, then removed: a listed file one line longer (`grew from 625 to 626 lines`), a new file of 601 lines (`over the threshold of 600`), a second file numbered 44. `check: 2 of 5 steps failed: file sizes, ADR numbers`. The listed file was compared byte for byte with its backup after the run.
- `uv run tools/check.py --update-baseline` on the clean tree: `14 entries before, 14 after`.
- The check on Linux, in pull request 25's CI run, after Industry's build: `0 finding(s)`, `ratchet sizes: 289 files checked, 14 over 600 lines, none grew`, `ratchet adr: 45 decisions in docs/adr, no number used twice`, `BUILD SUCCESSFUL` for each mod's unit tests (started through `sh gradlew`), `check: 5 steps passed`; then the GameTests, `46 tests passed` on NeoForge and on Fabric. The whole job took 2 min 43 s.
- This branch was reviewed by an agent that had the diff and the rules only. It found the CI paths narrower than the ratchet (a tool could grow with no run) and five decisions the index called plain "active" while ADR-027 and ADR-028 amend them; both are fixed, with its smaller remarks.

## Found on the way

- The split script of the migration procedure took a section that is not a decision for the end of the decision before it. It was corrected before the split here: such a section now ends the decision and is copied under the index's table.
- The check's first run failed on both unit test steps: started as `cmd /c gradlew.bat`, the wrapper is not found when the shell sets `NoDefaultCurrentDirectoryInExePath`. The script starts it by its full path.
- A path filter on `pull_request` looks at the whole diff of the pull request, not at the last commit: once a pull request touches a watched path, every push to it starts a run, a documents-only commit included. Only a pull request that touches no watched path at all starts none.
- A unit test run leaves an untracked `mods/industry/common/logs/`. The check would make that folder appear at every run: it is ignored now.

## Not verified

- No test level reaches the documentation: the split's and the unwrap's proofs stand in.
- `tools/check.py` has no test of its own: it only starts the five steps and reports. It was seen failing and passing.

## Not done

- The two memory entries promoted into `CLAUDE.md` are deleted from Claude's memory only once this branch is on `main`.
- A pull request that touches only `docs/adr/` now runs Industry's whole build and its GameTests for a number check. A lighter workflow would need a reusable one in the shared repository.

## Tried and ruled out

- A Gradle task for the check: each mod is its own build, there is no root one.
- A root `.gitattributes` to settle the line endings (the working tree is CRLF, by the machine's git setting): it would rewrite every checked out file, for nothing this move needs.
- A pathspec leaving `templates/` out of the file size ratchet: its files are far under the threshold.
