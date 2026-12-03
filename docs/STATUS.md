# Status

Where Krios stands and what comes next. The reasons are in `docs/journal/` (and in the daily logs of `docs/progress/` up to 2026-12-02); the decisions in `docs/adr/`.

## Current state

- Released: Krios: Core 0.1.1 and Krios: Industry 0.1.1 (tags `core/v0.1.1` and `industry/v0.1.1`), for Minecraft 1.21.1 on NeoForge and Fabric.
- On `main` and not released: the Quantum Mining Rig (ADR-040 to ADR-042), built in six pull requests, and the Calibrator's hint on screen (ADR-043).
- The project follows the common process rules since 2026-12-02 (ADR-044): one file per ADR, a journal per subject, this file. Its check is `uv run tools/check.py` (ADR-045): the asset check, the file size ratchet (14 files over 600 lines in `ratchet-baseline.txt`), the ADR numbers, white space hygiene (ADR-046: no layout formatter), static analysis (ADR-047: Error Prone for Java, ruff for Python) and both mods' unit tests.
- Rehearsal: the shared checkout's 1.21.1 jars date from 2026-11-25. Rebuild it before a client run from `main`, whose `local.properties` points at it.

## Next

1. The user's call on what follows the Rig; nothing is queued.
2. To think through, noted by the user as a point to treat: a better way to give the client runs their Rehearsal. Today a shared checkout holds jars that go stale without a sign, each session works in its own worktree of it, and `rehearsal.dir` is pointed by hand in every Krios worktree.
3. Decided after playing (the user, 2026-12-02), both to revisit on players' feedback: the Calibrator does not set the zone's corners in the world, and no terminal mark shows that a machine holds chunks loaded.
4. Still open from the Rig's design: the zone map's and the filter's first-pass choices (other Krios machines not drawn, caves counted as rock, the survey counting whole sections, the no-drop list without glass).
5. The files of `ratchet-baseline.txt`, split when a change touches them. If the user wants it: the dead code Error Prone reports with its rules left off (`UnusedVariable`, `UnusedMethod`, ADR-047).
6. Waiting on the user, who has not settled what he wants yet: texture polish (the Rig, the drill head, the two modules, the Magma Reactor, the dusts if wanted), the two mod icons, gallery pictures.
