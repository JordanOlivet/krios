# Status

Where Krios stands. What comes next, in order, is in `docs/ROADMAP.md`; the reasons are in `docs/journal/` (and in the daily logs of `docs/progress/` up to 2026-12-02); the decisions in `docs/adr/`.

## Current state

- Released: Krios: Core 0.3.0 and Krios: Industry 0.3.0 (2026-12-04, tags `core/v0.3.0` and `industry/v0.3.0`), for Minecraft 1.21.1 on NeoForge and Fabric, on Modrinth, CurseForge and GitHub. Core 0.3.0 generates Atlasium (overworld) and Hyperion (Nether), the ores of the coming mods (ADR-049); Industry 0.3.0 grinds them, its drill head and Magma Reactor take them, and it requires Core 0.3.0. The new ores' textures are drafts (R-5). Before: Industry 0.2.0 brought the Magma Reactor and the Quantum Mining Rig, Core 0.2.0 the Calibrator's hint on screen.
- The project follows the common process rules since 2026-12-02 (ADR-044): one file per ADR, a journal per subject, this file, and the roadmap since 2026-12-03. Its check is `uv run tools/check.py` (ADR-045): the asset check, the file size ratchet (14 files over 600 lines in `ratchet-baseline.txt`), the ADR numbers, white space hygiene (ADR-046: no layout formatter), the roadmap (`ratchet roadmap`), static analysis (ADR-047: Error Prone for Java, ruff for Python) and both mods' unit tests.
- Rehearsal: the client runs take it by released version (ADR-048, `[rehearsal]` in `tools/acceptance/versions.toml`, 0.2.0); no checkout of it is needed. The client scenarios wait on a state value (`wait until`) rather than a count of ticks, and passed twice in a row on the four kinds of client (R-10).
