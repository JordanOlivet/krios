# Status

Where Krios stands. What comes next, in order, is in `docs/ROADMAP.md`; the reasons are in `docs/journal/` (and in the daily logs of `docs/progress/` up to 2026-12-02); the decisions in `docs/adr/`.

## Current state

- Released: Krios: Core 0.2.0 and Krios: Industry 0.2.0 (2026-12-03, tags `core/v0.2.0` and `industry/v0.2.0`), for Minecraft 1.21.1 on NeoForge and Fabric, on Modrinth, CurseForge and GitHub. Industry 0.2.0 brings the Magma Reactor and the Quantum Mining Rig, Core 0.2.0 the Calibrator's hint on screen.
- The project follows the common process rules since 2026-12-02 (ADR-044): one file per ADR, a journal per subject, this file, and the roadmap since 2026-12-03. Its check is `uv run tools/check.py` (ADR-045): the asset check, the file size ratchet (14 files over 600 lines in `ratchet-baseline.txt`), the ADR numbers, white space hygiene (ADR-046: no layout formatter), the roadmap (`ratchet roadmap`), static analysis (ADR-047: Error Prone for Java, ruff for Python) and both mods' unit tests.
- Rehearsal: the client runs take it by released version (ADR-048, `[rehearsal]` in `tools/acceptance/versions.toml`, 0.2.0); no checkout of it is needed. The client scenarios wait on a state value (`wait until`) rather than a count of ticks, and passed twice in a row on the four kinds of client (R-10).
- On `main`, not released: Core generates Atlasium (overworld) and Hyperion (Nether), the ores of the coming mods (ADR-049, R-9); Industry grinds them, and its drill head and Magma Reactor now take them. Their textures are drafts, for the user to polish. Industry's next release needs that Core: release Core first and raise `krios_core_version` (`mods/industry/gradle.properties`, the floor both loaders declare) to its version.
