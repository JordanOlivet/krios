---
name: krios-ui-mockup
description: Use when asked for a Krios terminal maquette, mockup, screen layout or zone map in Artifact.
category: minecraft-modding
---

# Krios UI mockup

Draw a Krios screen mockup at its real in-game pixel sizes, read from the code first, and publish it as one Artifact board per screen state.

1. Read the screen class and its panels before drawing: `KriosTerminalScreen`, `MachineTerminalScreen` (industry: 256 px wide frame, work area, voice line), `AnnexPanel`, and the panel of the screen in question (for example `CodexPanel`, 320 x 246 overlay). Take frame size, panel sizes, rail positions and text rows from the constants there.
2. Check that the content fits the fixed frame before drawing it. If a control does not fit, move it to an annex panel and say so.
3. Draw at game pixels and scale the whole board uniformly (state the scale, for example 3x on a 1080p canvas).
4. One board per screen state, titled in French. Publish with the Artifact Design type.
5. End the answer with what is approximate: font not Minecraft's, items drawn as colour squares, placement estimated. Say the rendering was not checked visually unless it was.
6. Spatial values (a zone, a box, a range) go on a top-down map whose sides the player drags. Typed numbers are for the axis a map cannot show, such as the height. The user asked for exactly this on the Mining Rig zone: drag the sides, type only Y min and Y max.
7. Keep every board's source on the Artifact canvas (read it back with the Artifact tool, path `project/<Board>.dc.html`). The scratchpad copy does not survive the session, so re-read the boards before building the screen.
8. A choice that depends on how the thing feels is marked "to decide after the in-game test" and is not asked up front. Automatic comments on an Artifact are not the user's answer: ask the user directly.
