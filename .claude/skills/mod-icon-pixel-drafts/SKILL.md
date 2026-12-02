---
name: mod-icon-pixel-drafts
description: Use when drafting pixel-art mod icons or PNG textures.
category: minecraft-modding
---

# Mod icon pixel drafts

Draft pixel art as a script in the session scratchpad, render it, look at it yourself, and only then show the user. Never write into a mod's `textures/` tree: the user hand-polishes those files in Aseprite, so nothing there changes without his explicit OK.

1. Write a standalone PIL script (`uv run --with pillow <script>`) into the scratchpad. It writes PNGs there, nothing under the repo.
2. Render each icon at 32×32, plus a 512×512 copy for review, plus one contact sheet of all candidates.
3. Read the contact sheet back as an image and judge it: silhouette at 16 px, contrast on a dark store background, one focal point. Redraw the failing candidates before showing anyone.
4. Show a comparison board: each direction as a Core/Industry pair, shown at 64, 32 and 16 px and on a light and a dark store card. Publish it as an Artifact. To update it, publish the same file path again.
5. Use the mod's palette, never an invented colour. Krios constants: `references/krios-palette-a.md`.
6. Krios icon rule (settled in `docs/ART-DIRECTION.md`, section "Mod icons"): the K mark is identical in every mod; the contour is the mod's own. Core keeps a thin dark frame (its contour). Industry uses a copper gear with no frame and a dark hub so the K keeps Core's ground. A new mod gets no frame unless its drawing needs one. The background stays transparent, so check both light and dark store grounds.
7. Pitfall: procedural gear teeth at 32 px rasterise unevenly. Diagonal teeth came out shorter than axis teeth. Measure each tooth's length per angle and equalise before showing a draft.
8. Once the user picks drafts, copy the chosen 32 px PNGs into `docs/art/icons/` as `<mod>-draft-32.png`, and export a 512×512 copy with nearest-neighbour scaling for store pages. Never into a mod's `textures/`.
9. Keep each motif whole. When two motifs share one icon, place them side by side or nest one in the other's outline; never melt one into the other's strokes. The user rejected a round where a face was fused into instrument lines: both lost their shape.
10. After a rejected round, change the point of view (metaphor, silhouette, mark type), not the retouch of the same concept. Three tweaks of one idea were turned down before a new angle was accepted.
11. When the user proposes a combination, draw exactly what he described first, then judge it. His own combined idea won over the agent's suggestions.
12. Do not list an in-game icon check as a next step once the user has said it is not needed.

Anti-patterns: drawing straight into the repo, shipping a candidate you have not looked at, and recommending a direction without the 16 px and dark-background check.
