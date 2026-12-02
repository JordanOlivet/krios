# ADR-004 — Monorepo

**Date**: 2026-09-20 · **Status**: accepted

Single git repository holding docs, shared library, all mods, templates and tools. Each mod stays a standalone Gradle build. Rationale: solo development with a fast-moving shared library — cross-cutting refactors in one commit, no version dance. Splitting later with `git filter-repo` remains possible and history-preserving.
