# ADR-009 — Versioning: SemVer per mod, monorepo tags

**Date**: 2026-09-20 · **Status**: accepted

- Each mod versions independently (SemVer) in its own `gradle.properties`; one version number covers both loaders.
- MAJOR bumps also cover **saved-world compat breakage** and addon-facing API breakage — what players and addon authors actually track.
- The Minecraft version lives in file names and metadata only, never in the mod version: `krios_industry-<loader>-<mc>-<version>.jar`. Multi-version builds (Stonecutter, later) reuse the same mod version across MC targets.
- Git tags are mod-prefixed: `industry/v0.1.0`, `core/v0.3.2`. Tags drive releases.
- `krios_core` is versioned separately and shipped jar-in-jar inside each mod; players never download it directly.
