# Client acceptance runs: details

From the former `minecraft-client-acceptance` skill. Read the headlines in `SKILL.md` first; this file holds the procedures.

## Launching and the Rehearsal checkout

- Clients may be launched without asking: acceptance clients (`tools/acceptance/client_acceptance.py`, dev or `--prod`), and dev or play-test clients (`cd mods\industry`, then `.\gradlew.bat neoforge:runClient` in the background). Never rebuild the mod tree a running client uses.
- Run clients one at a time, after the server suite is green. Kill only this session's `java.exe` processes: another session may run its own client on its own ports and folders.
- Rehearsal is shared with another session. To change it, work in a git worktree of its checkout (branch from `origin/main`), never in the main checkout. Rehearsal pushes straight to `main` with a linear history.
- Write `rehearsal.dir` in `local.properties` as a plain path (`rehearsal.dir=C:/...`). An escaped colon is read as a broken path, and the run stops before it starts.
- A fresh worktree lacks the gitignored `local.properties` (it holds `rehearsal.dir` and a user token), so a run from it fails until the file is copied from the main checkout. Copy it, never print its contents, and say in the reply that it was copied.
- Pre-fetch the game once with `uvx --from 'portablemc<5' portablemc ... start --dry <loader:version> --jvm <JDK 21 javaw.exe>` into a private main dir, so the timed run does not spend its window downloading.
- The Claude Code shell sets `NoDefaultCurrentDirectoryInExePath=1`, so `tools\run-client.bat` fails at `call gradlew.bat`. Launch from the mod folder instead, and do not retry `run-client.bat` until it calls `call .\gradlew.bat`.
- To know a dev client is up, poll its background output for `Setting user:` with a deadline, and fail fast on `BUILD FAILED` or `Exception in thread`.
- Keep the default `background` window. `--window minimized` breaks EMI (screens opened by key never show). Warn the user not to click in the window during a run.
- A client run longer than about 4 minutes goes to `run_in_background`; read its output file only when asked for progress.
- `--server local` makes the player operator through `ops.json` with the offline UUID, never `op <name>` over RCON (it resolves the real account). On a Fabric dev run dir, `online-mode=true` in `server.properties` gives "Failed to Quick Play"; the tool sets it to false and restores `ops.json` and `server.properties` afterwards. Verify the restore by md5 before and after.

## Mods folder and jars

- Name each viewer jar exactly (`jei-<mc>-<loader>-*.jar`, `mezz_config-...`, `mezz_config_gui-...`). Never a broad glob such as `*mezz*`.
- Empty the game's mods folder before copying the run's jars, so a previous viewer does not leak in.
- Before a viewer run from the main checkout, check Rehearsal's `output/` jars come from the commit the scenarios need: `git -C <rehearsal.dir> log -1 --oneline`, the jar's timestamp, and `unzip -l <jar> | grep <new class>`. A jar can sit on the right HEAD and still be stale.
- Never write a journal note that a shared checkout was "left on" a commit until its HEAD and jars were read in this session.
- To test an unmerged Rehearsal change: build it with `gradlew.bat build --no-daemon` in its worktree (jars land in `output/`), point `rehearsal.dir` in the worktree's `local.properties` at it, and restore the original value afterwards.

## Reading logs and waits

- Read errors only from the log before the stop marker `Rehearsal: the game was asked to stop`. Everything after it is the expected connection-closed exception.
- Count only `/ERROR]`, `/FATAL]` and `at io.lakio` frames. Drop known non-Krios noise: EMI duplicate-id warnings, ConfigSerializer, SoundSystem, OpenAL.
- Every wait (log line, screen, world loaded) gets an explicit deadline and fails fast on known signatures: the disconnect screen (`Rehearsal: screen ... DisconnectedScreen (...)`; production Fabric logs use the intermediary name `net.minecraft.class_419`, match both), `Kicked`, `/FATAL]`.
- Commands sent in a burst kick the player for spamming. Rehearsal >= 4d8d275 paces them; if a run kicks with "Kicked for spamming", check pacing before blaming the mod.
- Sweep leftover `java.exe` processes after any automated client or server run.
- A viewer run whose fill clicks all land nowhere is flaky, not a failed fix: rerun that suite once; a second green run settles it.

## Scenario steps

- Terminals are driven by name: `state` reads the readout, `krios set <control> on|off` and `krios press <control>` act on controls, `#expect state <path> <value>` asserts. A control scrolled out of view is brought in by the screen's `reveal()`.
- Set panel open state with `krios set`, not a pixel click: a panel's open state persists between runs in one game directory.
- Drag through the game's own mouse path: `cursor point <control>`, then `drag <dx> <dy>`; `cursor off` gives the mouse back. Check the checkout has these verbs first.
- Assert slots with `#expect slot <n> <item id> x<count>` (or `#expect slot <n> empty`) on the line after a `screen` or `wait screen`. A transfer that deposits nothing then fails the run.
- An item-moving step gets an `#expect` on both sides: source emptied, destination filled. `click shift` moves all that fits, so assert the leftover in the source too.
- Put a test item in a known slot with `command item replace entity @s hotbar.<n> with <item>`, then select it and assert it. Never `command give`: an empty bucket already in the hotbar takes the stack first.
- A machine on the conduit network keeps working while a scenario waits. Fill its input slots with an item no recipe of that machine matches (sticks for a grinder), never a raw ore it would consume.
- A carried stack is asserted with `#expect carried <item> x<n>` or `#expect carried empty`, before and after the click.
- A `screen` or `wait screen` reply is one outbox line with `title`, `class`, `menu`, `slots` and `items` (keyed by slot index). Read slot contents there, not from the screenshot.
- Calibrate GUI coordinates before writing a viewer scenario: a throwaway scenario in the scratchpad builds the machines in a forceloaded area, uses each one, screenshots every screen, and the positions are read off the PNGs. Never guess a tab's x/y.
- A viewer's layout can differ between the dev client and `--prod` (the pinned current JEI). Scenario lines take `@dev` / `@prod` prefixes: put per-kind coordinates there, run both, and expect a prod failure first to be a layout mismatch.
- Scenario `.cmd` files are CRLF. Edit them with a Python script that reads bytes, detects CRLF, edits the LF text and writes CRLF back, anchoring each edit on an exact string that must match exactly once. Never a PowerShell text cmdlet.
- A gesture the scenario cannot reach (dragging from JEI's or EMI's list onto a window) is a manual check: name it in the PR body and the report as an item for the user's play test, never as covered.
- A new machine touches three acceptance places in the same change: its `setblock` plus `use`, `wait screen`, `state` and `#expect state krios.title ...` block in `tools/acceptance/client/screens.cmd`; its id in the `krios.codex.entries` expectation once it has a Codex entry; its entry in `PLACED_ONLY` in `tools/acceptance/server_acceptance.py`. A machine placed past the end of the conduit trunk's `fill` never joins the network: extend that `fill` to the machine's x in the same edit.
- A new viewer scenario is also checked on the built jars (`--prod`), since the layouts differ.

## Proof and tool edits

- A new check is proven red first: run it against the unfixed build or a tampered jar, see it fail, then run the fix. For a Java fix, switch the fix off with a byte-safe toggle (rename the override, drop its `@Override`, return the base behaviour), expect exactly the new line to fail, restore the file and check `git diff --stat`.
- After editing the acceptance tool, grep every caller of a changed function across `tools/acceptance/*.py` (the bare name and `sa.<name>`), then re-run one case through each caller script.
- Screenshots land in `build/acceptance/client/`. Read them after a run and say what they show.
