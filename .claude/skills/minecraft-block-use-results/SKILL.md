---
name: minecraft-block-use-results
description: Use when a right click must refuse the held item.
category: minecraft-modding
---

# Block use results and the client/server split

A refused right click returns `ItemInteractionResult.CONSUME` (or `InteractionResult.CONSUME`), never `FAIL`: `FAIL` hands the click on to the item in hand, which places its own block beyond the refused spot.

1. The client answers what the server answers. A client `SUCCESS` where the server passes shows a swing or a screen the server never opens. Let the server act, then return `InteractionResult.sidedSuccess(level.isClientSide)`; guard only the side effects with `!level.isClientSide`.
2. Decide "this click has a screen" from data both sides hold (ask the piece on each side), so an empty-hand click on a piece with no screen gives `PASS` on both.
3. A block entity's `loadAdditional` runs on the client too, on each copy the server sends. A `LOG.warn` there prints once per client. Gate it on the server (`!level.isClientSide`) or log it from the server's load only.
4. Each rule gets a GameTest that drives the click on the server path and is seen red on the unfixed code first (`minecraft-mod-tests`, rule 12).

Krios case: `cable/PieceMounting.java` (refusal), `cable/MountedConduitBlock.java` (client claim), `cable/MountedConduitBlockEntity.java` (load warning).
