# 2026-12-18: the process review, after the release of Core 0.4.0, Industry 0.3.1 and Storage & Logistics 0.1.0

Krios's first process review (the common rule: at each release). It reads the 14 journals from the migration to the common rules (2026-12-02) to the release of 2026-12-18, the history of `ratchet-baseline.txt` and the CI runs of the period. The next review starts from this file.

## Found

### What the user found, and no test

- The faces set by hand on a machine of Industry were ignored, in every release from 0.1.0 to 0.3.0 (`2026-12-17-industry-manual-faces.md`). Every test setup used a furnace's sides, so none could see it.
- The words input and output of a Quantum Transceiver read the other way round (ADR-060). The change came after three merged pull requests had used the first meaning.
- The right click that makes a filter line identical was told nowhere, and a new Quantum Transceiver was an output, which would have emptied its machine as soon as it was set.
- The formatter (2026-12-02): its journal and its decision said it never joined lines, which was false in 12 places. The user saw it by reading the diff.
- Two claims written without a check: the Rig's zone "marked with the Calibrator" in a store page, taken from ADR-040 and not from the game (2026-12-03), and "the scenario language has no right click", which Rehearsal had (2026-12-13).

The four defects of the play test date from P4 (merged 2026-12-13) and waited until 2026-12-17: the play test was put off at P4 and at P5, on the user's decision.

### "Not verified" points still open

Nothing carries them: each journal lists its own, and the next one copies them.

- Another mod's pipe, storage or energy cable: 7 mentions in 3 journals. No test loads another mod, and Storage's page says it works with any block that holds items.
- CurseForge's pages, never read back: 4 mentions.
- A cost not measured (the pieces' rendering, a visit on a large storage, the Storage Console's contents packet): 3 mentions. No hot path is declared.
- The French texts on a capture: 4 mentions, one fix sized from the glyph widths.
- The new ores in a client (textures, Hyperion's glow, the recipe book): 2 mentions, since 2026-12-04.
- Also open: the upgrade from a world of 0.4.0, a face closed by hand in play, the generator's and the veins' numbers in play, the warnings that replaced the empty `catch` blocks, `tools/check.py` with no test of its own.

### Rules skipped

- The review: the last code commit of pull request 40 ("a new Quantum Transceiver is an input") had none. The rule said "before opening a PR" and named no commit added afterwards.
- `tools/acceptance/versions.toml` does not list Core 0.4.0 and Storage 0.1.0 while their saves differ from the listed ones (`CLAUDE.md`, ADR-031). The release's journal put it off to the next change of a saved format.
- "A sequence run more than twice becomes a tool": the planted bugs' script stayed a session's script through P1 to P5, and failed twice (an older run's reports read as results, fixes not committed yet wiped by its restore). Industry 0.3.1 on Core 0.3.0 was run by a script that was not kept.
- The release session passed 300k of context on one subject.
- The ratchet met without an extraction, three times: a blank line traded for an import, a check dropped because its file could not grow, a session's launcher in place of an option of the client tool (which P5 then added). A fourth, a listed file changed in place, was caught by the review and rebuilt.
- Noted and harmless: the tags' order differed from the plan; the plan's commit of 2026-12-06 skipped the check's two Gradle steps, the user needing the machine idle.

### Rules that caught nothing

The journals do not record a check that failed locally, so this means "no trace".

- CI as a gate: 137 runs since 2026-12-02, none failed (`gh run list`). Everything was caught locally before a push.
- `ratchet adr` and `ratchet roadmap`: no finding but the planted ones. They cost seconds.
- The performance rule: with no hot path declared it never applies.
- Error Prone: two of its seven named rules never had an instance (`FutureReturnValueIgnored`, `ModifyCollectionInEnhancedForLoop`). `IntLongMath` refused one planted overflow; the overflow of P4 (`TransferBudget.energyToDraw`) was found by the review.

### Rules that paid

- The review by an agent without the author's context: about thirty defects fixed before a merge, among them energy destroyed in a Fabric transaction, items dropped at the conduit at every visit, two packets that disconnected the player, a stack destroyed in creative, a server config rewritten with its defaults.
- "Every new test is seen failing once": five tests or checks that could not fail were found by it.
- Reading the captures: the mark of an identical filter line, broken by a review's fix, was seen on one.

### The ratchet list

- 14 files on 2026-12-02, 11 on 2026-12-18; 11,902 listed lines, then 9,472.
- Three files left the list (`KoiosCoreBlockEntity.java`, `client_acceptance.py`, `server_acceptance.py`), four went down by 8 to 14 lines, seven did not move: the list shrinks only where the work passes.
- No entry was added or raised. Two of the files that left are close under the threshold (592 and 588 lines): the next change to either starts with an extraction.

## The user's decisions (2026-12-18)

Ten proposals were put to the user: "go 1 à 7, 9 et 10. On laisse le 8 pour quand on aura fais le plus gros des modifs et qu'on sera en phase de polissage/optimisation".

1. Accepted, a common rule: every code commit of a pull request is reviewed before the merge; a commit added after the review gets a review of its own diff.
2. Accepted, a common rule: at a release, each "not verified" point still open is closed, turned into a roadmap line, or accepted by the user; none is copied on.
3. Accepted, in the `minecraft-mod-tests` skill: a test or a scenario of something the player can set uses at least one setting no default gives.
4. Accepted: R-15, the upgrade targets from a world of Core 0.4.0 and Storage 0.1.0.
5. Accepted: R-16, a mod's built jar on the oldest Core it accepts, as an option of the acceptance tools and a line in the release skill.
6. Accepted: R-17, an acceptance target with another mod loaded.
7. Accepted: R-11.1, a tool for the planted bugs, under R-11.
8. Put off, to the polish and optimisation phase: a first hot path with its protocol (a Quantum Transceiver's visit), and a client run in French. It has no roadmap line.
9. Accepted, in the `mod-version-release` skill: for CurseForge's pages, the user's word that they are pasted is the verification, and the point leaves the "not verified" lists.
10. Accepted: this file.

No rule was dropped: those with no finding cost seconds.

## Done

- The two common rules, in the user's setup (`rules/process.md`, "Review before a PR" and "Project memory"): commit `80e3c05` of the setup's repository, pushed.
- `docs/ROADMAP.md`: R-15, R-16 and R-17 at the end of "Not scheduled", R-11.1 under R-11. Their place in the order is the user's to set.
- The skills `minecraft-mod-tests` (rule 18) and `mod-version-release` (the CurseForge line).
- This file, the roadmap and those two skill lines: `4a0d6a6` on `main`.
- Beside the review, on the user's word ("gère les skills autoharness aussi"): the skill changes autoharness had left uncommitted in the main checkout since the Storage wave, five skills changed and four new ones with their two scripts, each read in full before it became public, and the ledger's lock file ignored (`2cae0ac` on `main`). The main checkout is clean again.

## Verified

- `uv run tools/check.py` before each of the commits: `check: 9 steps passed`, with `ratchet roadmap: docs\ROADMAP.md: 20 subjects, 1 plan link, no ID used twice, no dead link` and `ratchet sizes: 405 files checked, 11 over 600 lines, none grew`.
- No test level reaches these files, and no agent reviewed them: they are docs and skills, committed straight on `main`.

## Not done

- R-15 to R-17 and R-11.1 themselves: they are roadmap lines.
- The points of "Not verified" still open above, the rule of proposal 2 applied to them: R-17 takes the other mods, proposal 9 the CurseForge pages, proposal 8 the costs and the French texts, R-5 the ores' textures. The others wait for the next release's sort.

## Not verified

- The count of the review's defects is read from the journals' "Review" sections, not from the pull requests.
- The handoff's two facts on the release session (the commit with no review, the 300k of context) are taken from it: the journals do not state them.
