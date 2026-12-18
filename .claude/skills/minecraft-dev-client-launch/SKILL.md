---
name: minecraft-dev-client-launch
description: Use when launching a Krios dev client for a play test.
category: workflow
---

# Launch a Krios dev client for a play test, and prove it reached the menu

Start the client in background, then wait on `scripts/wait-client.sh` instead of a sleep. Report only what the log proves.

1. Prove the worktree holds the code under test: `git merge-base --is-ancestor origin/<branch> HEAD` must exit 0 for each branch in the test. List leftover JVMs with the `java.exe` filter on `krios` from the project gotchas.
2. In one call, take the start epoch (`date +%s`) and launch from the worktree's `mods\storage` folder: `.\gradlew.bat neoforge:runClient`, in background. Storage's dev run also loads Industry, as the play test of the three mods needs.
3. Announce the step and the end time, as the clock rule requires. Run `bash -n` on the copy of `scripts/wait-client.sh`, then `bash scripts/wait-client.sh LOG GRADLE_OUT START_EPOCH`. It prints CLIENT READY, CLIENT FAILED, GRADLE FAILED or TIMEOUT. It judges the log by its modification time, so a previous run's line cannot answer.
4. Confirm the run: the first line of `logs/latest.log` is dated now, and `grep` on `Krios: ` gives the mod versions the test expects.
5. When the user closes the client, read `logs/latest.log` as the playtest-handoff step on logs says. Ask the user for one ok/ko per point: the log cannot show the screen.
6. Never relaunch the client while the user is testing. Wait for their word.
7. A first install of the game can outlast the 300 s deadline; raise it in the script rather than declare a failure.

The script is in `scripts/wait-client.sh`.
