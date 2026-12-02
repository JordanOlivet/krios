# ADR-003 — Java, not Kotlin

**Date**: 2026-09-20 · **Status**: accepted

Runtime performance is identical (same bytecode); the decision is about the dependency chain. Kotlin would add a language adapter per loader (Kotlin for Forge + Fabric Language Kotlin), meaning two external dependencies to keep aligned and extra lag on every MC update. Mixins are Java regardless. Not worth it for a public multi-loader ecosystem.
