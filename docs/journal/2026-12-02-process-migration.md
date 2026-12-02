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
- The working tree is checked out with CRLF endings and the repository has no `.gitattributes`. The scripts keep a file's endings; no `.gitattributes` is added here.
- `CLAUDE.md` is dense: every line that goes is accounted for.

**Decided with the plan** (the user): the check is a Python script at the root, since Krios has no root Gradle build; the project's skills are tracked, as Farfield's are; no hot path is declared for now; `templates/multiloader/README.md` is unwrapped with the rest (it explains how to use the template; the template itself is what must not be edited in place).
