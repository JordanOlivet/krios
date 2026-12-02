---
name: mod-release-publish
description: Use when tagging a mod release or a failed GitHub Release.
category: workflow
---

# Mod release publish

Preparing a release is not releasing. Version bumps, store listings, acceptance runs and the pre-release pass (item 9) are preparation: tag and publish only on the user's explicit go. When the user has not decided yet, record it in the progress log as their call, never as a next step already taken.

A store upload and the GitHub Release are separate jobs. A GitHub failure does not undo CurseForge or Modrinth: check each destination on its own before redoing anything.

1. Tag only a commit whose CI is green: `git tag -a industry/v0.1.1 -m "Krios: Industry 0.1.1"`, then push the tag.
2. Watch the run with `gh run watch RUN_ID --exit-status`, then read each job's conclusion.
3. If the stores succeeded and only the GitHub Release job failed: download the artifact with `gh run download RUN_ID -n release-jars` into a new empty scratch directory, check each jar with `unzip -l`, then `gh release upload TAG JAR` for every jar, and `gh release edit TAG --draft=false`. Read it back with `gh release view TAG`. Retry in a short sleep loop: 502s cleared within minutes.
4. To publish to one store only, relaunch the release workflow by hand with its per-platform inputs, so a store that already has the version is not uploaded twice.
5. The release changelog drops `docs`, `chore`, `ci` and `test` commits (`publish-mod.yml`'s grep). If every commit since the last tag is one of those, the GitHub notes come out empty: make the version-bump commit a `feat(<mod>)` or `fix(<mod>)` that says what is new.
6. A dependent mod declares its dependency by platform project ID, never by slug. After the first release, confirm on both stores that the dependency is recorded.
7. A dependent mod needs no new release when its dependency range already accepts the current version: Industry 0.1.1 kept accepting Core 0.1.0.
8. During a GitHub API outage: a PR that does not show its newest commit gets closed and reopened. A merge the UI refuses can go through the REST API, locked to the tested SHA. A remote branch delete that returns 502 is retried; GitHub may already have removed the branch on merge.
9. Before tagging, run the whole pre-release pass on jars built from the release branch: `check_assets.py`, `server_acceptance.py all --build` (its `upgrade` targets load the last release's world), then `client_acceptance.py <loader> --prod` and `--prod --server local` on both loaders. Copy the install folders (client-prod, downloads, fixtures, the prod and core installs) from the main checkout into the release worktree first, so nothing downloads twice. Read the production screenshots before opening the PR.
10. A core release that gains API an Industry screen calls is a MINOR bump. Industry then requires that core version (`krios_core_version` in `mods/industry/gradle.properties`) in its own release. Tag and publish core first, Industry after.