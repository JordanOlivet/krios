# ADR-001 — Multi-loader via MultiLoader Template

**Date**: 2026-09-20 · **Status**: accepted

Target NeoForge + Fabric from a shared `common` source set, following the MultiLoader Template pattern (Gradle subprojects `common` / `neoforge` / `fabric`).

- Rejected: single-loader (halves the audience for a public ecosystem).
- Rejected: Architectury (imposes a runtime API dependency on every player; less control).
- Cost accepted: platform abstraction layer maintained by us, notably around energy.
- Pristine template kept in `templates/multiloader/` (branch `1.21.1` of jaredlll08/MultiLoader-Template); the template's `forge/` subproject is dropped when instantiating — we ship NeoForge + Fabric only.
