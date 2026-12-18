# Release of Core 0.4.0, Industry 0.3.1 and Storage & Logistics 0.1.0

The user called for it on 2026-12-18 ("go release"), once the release's preparation (pull request 40) and Industry's fix (pull request 41) were merged, their play test passed and the three store pages accepted. They had pasted CurseForge's pages by hand before ("C'est bon j'ai mis à jour les pages sur curseforge"). What the release holds is in `2026-12-06-storage-wave-1.md` and `2026-12-17-industry-manual-faces.md`.

## Done

- Tags `core/v0.4.0`, `storage/v0.1.0` and `industry/v0.3.1`, in that order, all on `90b2b75` on `main`. Its tree differs from `6e99b29`, the merge of pull request 40, only by docs: `git diff --stat 6e99b29 90b2b75 -- mods tools .github` is empty. Storage went before Industry, against the plan's order, because Industry's tag waited for the run on the old Core below; neither depends on the other.
- Core Release run 50276750914, Storage Release run 50277151554, Industry Release run 50277676429: every job green (Prepare release, Build, GitHub Release, Publish NeoForge, Publish Fabric). Each publish job's log says "Successfully published the assets to CurseForge, Modrinth". It was the first run of Storage's release workflow.
- The three GitHub Releases are published, not drafts, each with both loaders' jars.
- Modrinth lists `0.4.0+neoforge` and `0.4.0+fabric` for Core, `0.3.1+neoforge` and `0.3.1+fabric` for Industry. Storage's project holds two versions.
- Store pages, as the user accepted them on 2026-12-18: pushed to Modrinth after the tags (body and summary of Core and of Storage, body of Industry, whose summary had not changed), then read back with the token, all three equal to `docs/listing/`. Core's and Industry's were read from the public API too, and match.
- The README's table has its third mod. It links to CurseForge alone, for the three mods, since the same day (the user: "mets uniquement les liens curseforge pour les 3 mods, sur modrinth ils ne passeront jamais avec leur politique anti ia"). Storage's address there was read from the project's public widget data; its page opens once CurseForge's review has passed. The mods are still published on Modrinth.

Commits on `main`, all docs: `f702609` (the release in the README, the roadmap, the status and the plan), `4f5db04` (Storage's Modrinth project under review), `45973b0` (the README's links).

## Verified before the tags

- The pass of the release's preparation, in the two journals above: the game tests, the ten server targets, the client scenarios on the production jars, the user's two play tests. The check passed on each of the 18 commits of pull request 40 after its rebase on Industry's fix, and the three CI workflows were green on its merge.
- **Industry 0.3.1 on Core 0.3.0**, which its metadata and its page accept ("Core 0.3.0 or newer"): its jar is compiled against Core 0.4.0, and no run had put it on the older Core. Run with the built jar of Industry and Core's published 0.3.0 jar, through the acceptance tools with their choice of jars replaced by a script that was not kept:
  - production servers, both loaders: 87 checks of 91 pass, no error in the logs, which name Core 0.3.0 and Industry 0.3.1. The four others, two on each start, count the data files: the tool counts the repository's, and Core 0.4.0 has one recipe and one advancement more, the Flux Resonator's.
  - the `screens` client scenario on the production jars, both loaders: 397 commands, 1 failed, 111 expectations, 1 not met, 0 log error. Both are the Codex's list, which lacks `energy`, the entry Core 0.4.0 adds.
  - So Industry's floor stays at Core 0.3.0.

## Not verified

- CurseForge: the jobs' results only. Its pages are pasted by the user and not read back. Without a login, its file list shows no file of Storage: the project is still under review.
- Storage's two versions on Modrinth, one by one: the token reads the project and gets 404 on its versions while the project is a draft. Storage's public page: neither store shows it yet. On Modrinth the project was a draft at the release; the user submitted it for review the same day, and its status reads `processing`.
- The release notes come from the commits, as before. Core's and Storage's list fixes that reviews found in code no release had held.
- The upgrade targets do not start from this release yet: `tools/acceptance/versions.toml` lists Core and Industry 0.3.0 as the newest saves, and a world of 0.4.0 holds pieces and the core's generator, which those lack. To add with the next change of a saved format.
- What the two subject journals list: a face closed by hand, in play; another mod's storage or pipe; the French texts on a capture.

## For the process review

The review of the journals since the last release was not done in this session; it is due (the common rule: at each release). No journal records an earlier one: it starts from the migration to the common rules, on 2026-12-02.

Found in this session, to propose there or at the roadmap's next sort:

- The upgrade targets do not start from a world of Core 0.4.0 and Storage 0.1.0 (above).
- The run of a mod's built jar on the oldest Core its metadata accepts was done by a script that replaced the tools' choice of jars. It belongs before any tag of a mod whose floor is not raised: an option of the acceptance tools, and a line in the release skill.
- A scenario that counts the data files or reads the Codex's list fails on an older Core for what that Core lacks; such a run reads its failures one by one.
