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

In Rehearsal, on the branch `ci/release` of a worktree (`rehearsal-worktrees/release`), two local commits on a0d7cca, not pushed:

- `ci: a tag builds every jar and attaches them to a GitHub Release`: `.github/workflows/release.yml`, a thin caller of `publish-mod.yml@v1` with no store id; `CLAUDE.md` says how a release is made and that the repository is public; the README says where the jars are.
- `docs: a build comment cited an ADR of another project`.

In Krios, on `build/r3-rehearsal`:

- `refactor(acceptance)`: `local_property` and `rehearsal_jar` moved to `tools/acceptance/rehearsal.py`, no behavior change (643 lines to 623 in `client_acceptance.py`).
- The behavior: `[rehearsal]` in `versions.toml` (0.1.0), `rehearsal_jar` downloads the pinned release or, with `--rehearsal-dir`, takes a checkout's build and refuses a jar older than its last commit; the jar is resolved once per run of the tool and copied into the `mods` folder of every run, both loaders; NeoForge's build file no longer reads `local.properties`; `local_property` is gone with its last caller.
- ADR-048, the acceptance README, `CLAUDE.md`, `local.properties.example`, `STATUS.md`, the client reference of the `minecraft-mod-tests` skill.

## Verified

- Red first: before the change, `client_acceptance.py neoforge --scenario tools/acceptance/client/world.cmd --viewer none` from this worktree stopped on "local.properties must name a Rehearsal checkout", no client started.
- The jar lookup alone, each branch called from a script with no client (2026-12-03):
  - the pinned release, which does not exist yet: "Rehearsal 0.1.0 could not be fetched (.../v0.1.0/rehearsal-neoforge-1.21.1-0.1.0.jar: HTTP Error 404: Not Found)", exit 1;
  - a clean clone built at a0d7cca: "Rehearsal from a checkout, not a release: rehearsal-neoforge-1.21.1-0.1.0.jar, built 2026-12-03 16:34, HEAD a0d7cca", and the same for Fabric;
  - the same jar dated 2026-11-25: "was built before the last commit of its checkout (a0d7cca)", exit 1; the date restored;
  - a folder with no `output/` jar, and one that is no git checkout: each refused with its reason.
- `uv run tools/check.py`: 8 steps passed.

## Not verified

- No client has run on the change yet: that NeoForge's dev client loads Rehearsal from the run's `mods` folder, the suites on both loaders, dev and `--prod`. They wait for the user's word.
- The release workflow has never run: the first tag runs it.
- The download of a real release: there is none until the repository is public and tagged.
