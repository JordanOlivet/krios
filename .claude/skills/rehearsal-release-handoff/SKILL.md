---
name: rehearsal-release-handoff
description: Use when Rehearsal's jar, release tag or version is needed.
category: workflow
---

# Rehearsal release handoff

A mod's tests take Rehearsal's jar from its GitHub Release by version (`rehearsal-<loader>-<minecraft>-<version>.jar`), never from a checkout's `output/`. A Rehearsal change that a Krios test waits for does not exist for Krios until it is released.

1. In the Rehearsal worktree (`rehearsal-worktrees/<branch>`), bump `version=` in `gradle.properties` (a new verb is a minor, a fix a patch) and commit on that branch.
2. Push the tag `v<version>` only on the user's word: `.github/workflows/release.yml` builds the jars of the default `minecraft_versions` of `gradle.properties`, on NeoForge and Fabric, and creates the release. There is no Forge target: a 1.20.1 jar is not released, and a Forge target would need its own upload step.
3. Never rebuild a released version. A fix is a new version.
4. Work in Rehearsal only through its worktree: another session may be using the checkout. Commit locally; push only when the user asks.
5. Krios side (ADR-048): `tools/acceptance/versions.toml` (`[rehearsal]`) pins the released version; the client tool downloads that release's jar and puts it in the run's `mods` folder on both loaders. No `rehearsal.dir` is set anywhere. A Rehearsal change not released yet runs through `--rehearsal-dir <worktree>`, which warns when a tracked file of that checkout is newer than its jar. Freshness is judged on the tracked files' modification times, never on the commit time: a commit made before the build and pulled after it passes a commit-time test, and a Windows copy keeps the source's date. Do not use that flag to get around a missing release on a Krios change that must be reproducible.
6. The tag goes on the commit of `main` that carries the bump, once the pull request is merged. A rebase merge gives the branch's commits new hashes, so the branch head is not on `main`: read the merge commit with `gh pr view <n> --json mergeCommit`, check `git show origin/main:gradle.properties` shows the new version, then `git tag v<version> <hash>` and `git push origin v<version>`.
