# Rehearsal for the client runs (R-3)

Roadmap subject R-3: "jars that cannot go stale unseen, no `rehearsal.dir` set by hand in each worktree". Branch `build/r3-rehearsal`.

## Plan

Status: approach chosen by the user on 2026-12-03 ("Option 2 et on va passer le repos en public, ça sera plus simple. il faudra juste s'assurer que rien n'est sensible avant ça"). The client runs of the verification wait for the user's word each time, while another session prepares the release.

### The problem, as found

- The client tool and NeoForge's build file take Rehearsal's jar from `<rehearsal.dir>/output/`, the most recent file by date. Nothing ties that jar to a commit: the checkout's HEAD can move without a rebuild (2026-12-01: HEAD at a0d7cca, 1.21.1 jars of 2026-11-25), and nothing says which Rehearsal a scenario needs (`screens.cmd` uses `drag` and `cursor point`, which a0d7cca brought; an older jar fails the run on a verb, far from the cause).
- `rehearsal.dir` lives in the gitignored `local.properties`, which a fresh worktree lacks: each session copies the file or points the key by hand, at the shared checkout or at a worktree of it.
- The shared checkout is one mutable place used by several sessions and two projects (Krios, Farfield): a rebuild there changes what every other session runs.

### Goal

A client run from any Krios worktree gets Rehearsal's jar with no machine setting, and that jar is, by construction, the one Krios names.

### Approach: Rehearsal publishes releases, Krios pins a version

In Rehearsal's repository (a worktree of it, never the shared checkout):

1. An audit of everything GitHub holds, before the repository goes public (below, "Found").
2. A release workflow: a pushed tag `v<version>` builds every jar at that version and attaches them to a GitHub Release, through the reusable `publish-mod.yml` of `JordanOlivet/ci-workflows` with no store id (Rehearsal goes to no mod store). Its `CLAUDE.md` and README say how a release is made and where the jars are.
3. The user makes the repository public, then the first tag is pushed on their word: `v0.1.0`, the version its `gradle.properties` already holds.

In Krios:

4. `tools/acceptance/versions.toml` gains a `[rehearsal]` table: the version, and where its releases are. A scenario that needs a newer verb bumps the version in the same pull request.
5. A new module, `tools/acceptance/rehearsal.py`, gives the jar of a loader: downloaded once into `build/acceptance/downloads/` under a name that carries its version, as the viewers are.
6. `--rehearsal-dir <checkout>` on the client tool, for a Rehearsal change not released yet: the jars of that checkout's `output/`, with a line that names the jar, its date and the checkout's HEAD. It replaces the `rehearsal.dir` key; nothing of Rehearsal is left in `local.properties`.
7. The build files stop reading `local.properties`. On NeoForge the tool copies the jar into the run's `mods` folder, as it already does on Fabric, if a run proves the dev client loads it from there; otherwise the tool hands the path to Gradle (`-Prehearsal_jar=<path>`).
8. First commit, no behavior change: `local_property` and `rehearsal_jar` leave `client_acceptance.py` (643 lines, on the ratchet list) for the new module.

### Test level

The Python tools have no unit level; the change is covered end to end, locally, by the tool it changes: `client_acceptance.py` on both loaders, dev and `--prod`, from this worktree, which has no `local.properties`.

- Red first: the same run before the change stops on "local.properties must name a Rehearsal checkout".
- The pin decides the jar: a version that has no release must stop the run before a client starts, naming the URL.
- The download: the first run logs it, the second finds the file.

### Risks

- The release workflow is first run by the first tag: if it fails, nothing is published, and the fix is a new commit and the tag moved before anyone used it.
- A Rehearsal change Krios waits for now costs a release there (a version bump and a tag). Three such changes landed in ten days; `--rehearsal-dir` covers the time before the release.
- Client runs for the verification while another session prepares the release: one client at a time, on the user's word.
- The other session's checkout of Rehearsal is not touched: the work there is a worktree and a branch.

### Alternatives ruled out

- **Krios pins a Rehearsal commit and the tool builds it once per machine** (a cache keyed by the commit, shared by the worktrees). Nothing to change in Rehearsal, exact by construction. Measured on 2026-12-03 from a clone of a0d7cca in a scratch folder: 3 min 26 s for the first run after a bump (clone 3 s, `gradlew --no-daemon :fabric:1.21.1:build :neoforge:1.21.1:build -x test` 203 s, Gradle's caches warm). Proposed first; the user preferred releases, the repository going public.
- **Keep the checkout, show the staleness**: Rehearsal stamps its commit in the jar's manifest, the tool compares it with the checkout's HEAD and with a minimum commit in `versions.toml`, and `rehearsal.dir` falls back to the main checkout's `local.properties`. Smaller, but the shared mutable checkout stays, and so does the question "who rebuilds it, and when".

## Found

### Rehearsal before it goes public (audit of 2026-12-03)

Read from a fresh clone of GitHub's copy (what a switch to public shows), nothing changed there:

- One branch (`main`), 18 commits, no tag. On GitHub: no issue, no pull request, no workflow run, no release, no wiki, no pages.
- Searched in every line the history ever added or removed, and in the commit messages: machine paths (`C:/Users`, `/home`, `AppData`), tokens and passwords, IP addresses, e-mail addresses, host names, the user's name. Nothing but placeholders (`C:/Users/<you>/...` in `local.properties.example`) and the examples of the README (seeds 1 and 12345).
- No private file was ever tracked: no `local.properties`, no log, no screenshot, no world; the only jar is Gradle's wrapper.
- The author of the 18 commits is the name and address already public on Krios's commits.
- It names Farfield (README, two commit messages) and Krios (one commit message): both repositories are public.
- To tidy, not sensitive: `stonecutter.gradle` cites "ADR-165", an ADR of Farfield, and `CLAUDE.md` says "private for now".
- The reusable workflow fits as it is: the jars of every Minecraft version land in `fabric/build/libs/` and `neoforge/build/libs/`, the paths it uploads.

## Done

In Rehearsal, on the branch `ci/release` of a worktree (`rehearsal-worktrees/release`, removed once merged), three commits on a0d7cca, merged by the user as JordanOlivet/rehearsal#1:

- `ci: a tag builds every jar and attaches them to a GitHub Release`: `.github/workflows/release.yml`, a thin caller of `publish-mod.yml@v1` with no store id; `CLAUDE.md` says how a release is made and that the repository is public; the README says where the jars are.
- `docs: a build comment cited an ADR of another project`.
- `docs: the release holds the default Minecraft versions, not 1.20.1`, from the review of that branch.

In Krios, on `build/r3-rehearsal`:

- `refactor(acceptance)`: `local_property` and `rehearsal_jar` moved to `tools/acceptance/rehearsal.py`, no behavior change (643 lines to 623 in `client_acceptance.py`).
- The behavior: `[rehearsal]` in `versions.toml` (0.1.0), `rehearsal_jar` downloads the pinned release or, with `--rehearsal-dir`, takes a checkout's build and says when a tracked file there is newer than the jar (first a refusal on the last commit's date, changed after the review, below); the jar is resolved once per run of the tool and copied into the `mods` folder of every run, both loaders; NeoForge's build file no longer reads `local.properties`; `local_property` is gone with its last caller.
- ADR-048, the acceptance README, `CLAUDE.md`, `local.properties.example`, `STATUS.md`, the client reference of the `minecraft-mod-tests` skill.
- The roadmap's line ticked, and the `rehearsal-release-handoff` skill, written during this work and carried here from the main checkout at the release session's request.

## Verified

- Red first: before the change, `client_acceptance.py neoforge --scenario tools/acceptance/client/world.cmd --viewer none` from this worktree stopped on "local.properties must name a Rehearsal checkout", no client started.
- The jar lookup alone, each branch called from a script with no client (2026-12-03):
  - the pinned release, which does not exist yet: "Rehearsal 0.1.0 could not be fetched (.../v0.1.0/rehearsal-neoforge-1.21.1-0.1.0.jar: HTTP Error 404: Not Found)", exit 1;
  - a clean clone built at a0d7cca: "Rehearsal from a checkout, not a release: rehearsal-neoforge-1.21.1-0.1.0.jar, built 2026-12-03 16:34, HEAD a0d7cca", and the same for Fabric;
  - the same jar dated 2026-11-25: "was built before the last commit of its checkout (a0d7cca)", exit 1; the date restored (that refusal is now a warning, see the review below);
  - a folder with no `output/` jar, and one that is no git checkout: each refused with its reason.
- `uv run tools/check.py`: 8 steps passed.
- The dev clients load Rehearsal from the run's `mods` folder, on both loaders (2026-12-03, on the user's word, `--rehearsal-dir` on the clean clone, `world.cmd` without a viewer): `PASS neoforge-none-world: 119 commands, 0 failed, 25 expectations, 0 not met, 10 screenshots, 0 log errors`, and the same line for `fabric-none-world`. NeoForge's screenshot of the Calibrator's hint shows the game, a Fractal Grinder and the hint's three lines. So the fallback of the plan (`-Prehearsal_jar`) is not needed.
- Rehearsal's branch was read by an agent without the author's context before its pull request (JordanOlivet/rehearsal#1). Fixed: the texts said "every jar" while 1.20.1 is not in the default versions; two lines past the wrap. Left, with the reason in the pull request: "public" written before the switch, no Forge target, a workflow that has never run.
- The release (2026-12-03): the user merged JordanOlivet/rehearsal#1 and made the repository public; the tag `v0.1.0` was pushed on their word, on the merge's last commit (052582e). The workflow's first run passed in ten minutes (run 47148345761: prepare, build and GitHub Release green, the store job skipped) and the release "Rehearsal 0.1.0" holds ten jars, NeoForge and Fabric for 1.21.1, 1.21.11, 26.1.2, 26.2 and 26.3.
- The download: the lookup fetched both 1.21.1 jars into `build/acceptance/downloads/` ("downloading rehearsal-neoforge-1.21.1-0.1.0.jar", then "Rehearsal 0.1.0: rehearsal-neoforge-1.21.1-0.1.0.jar"), and a second call found the file without a download. Their SHA-256 are those of the clean clone's own build of a0d7cca: the build is reproducible, and the two dev runs above ran the released bytes.

- The four client suites on the pinned release (2026-12-03, on the user's word, from this worktree with no `local.properties`; each starts with "Rehearsal 0.1.0: rehearsal-<loader>-1.21.1-0.1.0.jar"). 20 runs, 15 pass:
  - dev NeoForge, the one kind of client whose way to Rehearsal's jar changed: 5 of 5 (`screens` with JEI and with EMI at 326 commands and 111 expectations each, `world`, `viewers-jei`, `viewers-emi`), 0 log errors.
  - dev Fabric: 3 of 5. Both `screens` runs fail the two lines on the Rig filter's scroll (`krios.filter.maxScroll 632`: 588).
  - `neoforge --prod`: 4 of 5. `screens` with EMI fails `krios.voice ...quantum_mining_rig.paused` (it reads `working`).
  - `fabric --prod`: 3 of 5. `screens` with JEI fails the same voice line; `viewers-emi` fails three slot lines of a fill whose clicks moved nothing.
- The three production runs again, once: `viewers-emi` passes (241 commands, 29 expectations); the two `screens` runs fail again, on other lines (`krios.silkTouch true`, the voice line and `krios.filterSize 0` on NeoForge with EMI; `krios.silkTouch true` and `krios.filter.checked` on Fabric with JEI).

## Found in the client suites

- None of the failures is on the way Rehearsal's jar reaches the game: every run found the pinned jar, opened its inbox and answered every command (0 failed commands in the 23 runs).
- They are the ones the release pass of the same day met on `screens.cmd`, before this branch and with the shared checkout's jar (`docs/journal/2026-12-03-release-0.2.0.md`): the filter's scroll expected at a fixed length while the list follows the survey, and expectations that move from one run to the next (`krios.silkTouch`, `krios.filter.checked`). The Fabric dev capture of the filter shows a survey that starts with `c:chests`, `c:ore_rates/singular`, `c:ores`. The voice line and `krios.filterSize` are new lines of the same kind. They are roadmap subject R-10.
- Why this branch cannot be their cause, by reasoning and not by a run of `main` beside it: the game loads the same Krios code and the same scenario, and the released Rehearsal jar is byte for byte the build of a0d7cca. On Fabric and in production the jar already came through the `mods` folder.

## The review of the Krios branch

Read by an agent without the author's context, medium depth (the diff, the rules, no client). Five defects, all fixed in a commit of their own:

- The refusal of a checkout's jar older than its last commit was wrong both ways. It refused a good jar for good: build, try, commit, run again, and the build asked for has nothing to redo, so the jar keeps its date. And it accepted a stale one: a commit made before the build and pulled after it, or uncommitted changes. It is now a warning, on a better test: a tracked file of the checkout newer than the jar. A refusal on that test would keep the first trap (a file touched without a change), so the run goes on and says it.
- A production `mods` folder that could not be emptied was silent since this branch (`rmtree(ignore_errors=True)` then `mkdir(exist_ok=True)`): the removal now raises.
- A download failure that is not a 404 was reported as a wrong pin: only a 404 speaks of the pin now.
- A download cut short stayed in the cache as a good file (the shared `download` keeps any file that is not empty): the lookup now checks that the jar is a zip, removes it otherwise and stops.
- `--rehearsal-dir` on a folder that is not the root of a git checkout (a mistyped path, a folder inside another repository) answered "run gradlew build there" or read another repository's HEAD: it is refused by name.

Smaller: the journal's "Done" still said the Rehearsal commits were local; `local.properties.example` spoke of machine paths with only a token left; the client reference named a Rehearsal commit where versions are now the language.

Each fix seen by a probe with no client (2026-12-03, a script calling `rehearsal_jar` and `prepare` on scratch folders): a clean checkout passes without a warning; a tracked file touched after the build gives "WARNING: 1 tracked file(s) of that checkout changed after this jar was built (README.md)" and the run goes on; a folder inside the checkout and a path that does not exist are refused as "not the root of a git checkout"; a git worktree of the checkout is accepted; a closed port gives "the download failed, which says nothing of the pin"; version 9.9.9 gives the 404 and "must name a released version"; a jar cut to 50,000 bytes in the cache gives "came incomplete and was removed", and the next call downloads it again; a dev `mods` folder keeps its other jar and loses the older Rehearsal; a production one is emptied; a production one with a jar held open raises `PermissionError` instead of going on.

After the fixes, two control runs of `world.cmd` on the final tree, pinned release: `fabric --prod` passes (119 commands, 25 expectations). NeoForge dev fails two lines once (`krios.hint.target plain_block` reads `none`, ten ticks after a teleport), then passes on the next run with nothing changed: one more line for R-10, in a scenario that had passed three times that day.

## Not verified

- Why the `screens.cmd` expectations move: not looked for here (R-10). Until it is fixed, a full green pass of the four suites cannot be shown; each scenario passed at least once on NeoForge dev and on both production clients, and `screens.cmd` never on Fabric dev (the scroll lines).
- `--rehearsal-dir` on a full suite, or with `--prod`: two dev `world.cmd` runs only.
- No performance measure: the change touches no game code.
