---
name: minecraft-terminal-screen-clicks
description: Use when a terminal click drops the held stack.
category: minecraft-modding
---

# Terminal screens keep the carried stack on panel clicks

Override `hasClickedOutside` in `KriosTerminalScreen` to answer no inside `extraAreas()`. Vanilla `AbstractContainerScreen` treats any click outside the main frame as a throw-out and drops the stack on the cursor to the ground.

- Every off-frame area a screen draws (side panels, the open Codex) belongs in `extraAreas()`. The override then covers it without touching the screen.
- Each open panel declares a blank point as control `panel.<name>.body`, so a scenario presses it by name and asserts the stack survives with `#expect carried <item> x<n>`.
- Prove it red first: switch the override off and expect only the carried-stack line to fail. Procedure in `minecraft-client-acceptance`.
- A click on a slot still acts on the slot; the override only changes the outside-frame case.
