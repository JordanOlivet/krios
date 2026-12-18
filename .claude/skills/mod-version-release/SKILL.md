---
name: mod-version-release
description: Use when tagging a Krios release or checking a release run.
category: workflow
---

# Mod version release

Tag and publish only on the user's explicit go, and only once the version's roadmap section is done and its pre-release pass is recorded. A mod whose code has not changed since its last release is not released again: its players keep the published jar, the acceptance tools take that jar with `--released-industry`, and the journal of the release says why. Tags are annotated, named `<mod>/vX.Y.Z`, and sit on a commit already on `main`. When the pre-release pass ran on the PR branch and the merge commit differs from it, check that the difference lies outside the jars (`git diff --stat <tested-tip> <merge> -- mods/` shows only docs or listing files); if it does, tag the merge commit and write the difference in the journal, as "its tree differs only by the listing texts, which are not in the jars".

1. Tag the validated commit: `git tag -a core/v0.2.0 -m "Krios: Core 0.2.0"`, then push that tag alone with `rtk git push origin core/v0.2.0`. When Industry needs the new Core, tag and publish Core first, then raise `krios_core_version` in `mods/industry/gradle.properties` (the floor both loaders declare) to that version before tagging Industry. A floor left on the old Core lets Industry load a recipe that names the new items and fail it. The floor is also the composite build's coordinate, so it moves with the release, never in a feature PR; a status line records the dependency until then.
2. Find the run by its tag, not by the latest run: `gh run list --workflow core-release.yml` (or `industry-release.yml`), keep the one whose `headBranch` is the tag, then `gh run watch <id> --exit-status`. Read every job: Prepare release, Build, Publish NeoForge, Publish Fabric, GitHub Release.
3. Check each destination on its own:
   - GitHub: `gh release view <tag> --json isDraft,assets` must show `draft: false` and both loaders' jars.
   - Modrinth: `https://api.modrinth.com/v2/project/krios-<mod>/version` lists `X.Y.Z+neoforge` and `X.Y.Z+fabric`.
   - CurseForge: the job's result for the files. Its page is pasted by the user, and their word that it is done is the verification (the user, 2026-12-18): it is not read back, and the journal does not list it as "not verified".
4. Store pages: push only the text the user validated (see `mod-store-listing`), then read it back.
5. Docs in one commit on `main`, after the tags: the roadmap moves the version under "Released" with its date and tag; `docs/STATUS.md` states the release; a journal file records the pre-release pass, what it found, and what stays not verified.
6. A red client pass is the user's decision to make: write each red line and its reading in the journal, never as a pass.
7. Report each point with its run id or URL, and say which destination was not read back.
8. A playtest the user wants on a version is a release condition, written in the roadmap or the plan on that version's line. It is not a gate on the merge: the user chose to test before the release rather than before a merge, and the PR merges with that test named as open. Nothing is tagged until the user says so.
