---
name: minecraft-gui-render-depth
description: Use when a GUI overlay is hidden or a chest ghost is gone.
category: minecraft-modding
---

# Minecraft GUI and ghost render depth

Lift a GUI overlay above the slot layer. Slots draw at z 100, their decorations at 200 and count text at 300, so an overlay translates to z 400 with `gui.pose().pushPose()` before it draws.

Blocks whose `RenderShape` is `ENTITYBLOCK_ANIMATED` (chests, shulker boxes, beds, banners, signs, decorated pots) draw through their block entity renderer on their own atlas sheet, not through the block model. A ghost preview that filters on `RenderShape.MODEL` drops them. Filter on `!= RenderShape.INVISIBLE` instead, and ghost them with `RenderType.entityTranslucent(sheet)` on the sheet they draw on, mapping each solid entity type to its translucent counterpart.

- Check sheet constants (`Sheets.CHEST_SHEET`, `SHULKER_SHEET`, ...) against the vanilla sources jar before naming one.
- Verify in a client scenario: `setblock` a chest beside the machine, open the faces panel, and read the screenshot.
- A panel frame hidden behind a terminal's header glyphs has the same fix: lift the overlay's z.
- Verify a depth fix with stacks in the player's inventory while the panel is open. Counts sit at z 300, so text drawn under 400 shows its digits through the panel. An empty-inventory screenshot proves nothing about counts.
