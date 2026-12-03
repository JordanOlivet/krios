# Status

Where Krios stands. What comes next, in order, is in `docs/ROADMAP.md`; the reasons are in `docs/journal/` (and in the daily logs of `docs/progress/` up to 2026-12-02); the decisions in `docs/adr/`.

## Current state

- Released: Krios: Core 0.1.1 and Krios: Industry 0.1.1 (tags `core/v0.1.1` and `industry/v0.1.1`), for Minecraft 1.21.1 on NeoForge and Fabric.
- On `main` and not released: the Quantum Mining Rig (ADR-040 to ADR-042), built in six pull requests, and the Calibrator's hint on screen (ADR-043). They make Industry 0.2.0 and Core 0.2.0 of the roadmap (numbers accepted by the user, 2026-12-03).
- The project follows the common process rules since 2026-12-02 (ADR-044): one file per ADR, a journal per subject, this file, and the roadmap since 2026-12-03. Its check is `uv run tools/check.py` (ADR-045): the asset check, the file size ratchet (14 files over 600 lines in `ratchet-baseline.txt`), the ADR numbers, white space hygiene (ADR-046: no layout formatter), the roadmap (`ratchet roadmap`), static analysis (ADR-047: Error Prone for Java, ruff for Python) and both mods' unit tests.
- Rehearsal: the shared checkout's 1.21.1 jars date from 2026-11-25. Rebuild it before a client run from `main`, whose `local.properties` points at it.
