# ADR-032 — Recipe transfer: vanilla clicks, routed by the machine's menu

**Date**: 2026-11-25 · **Status**: accepted · **Amends**: ADR-029 (its "not done" on transfer)

ADR-029 left recipe transfer out because the process columns vary with the tier. JEI's "+" button and EMI's fill button now move a recipe's input into the open machine: grinding into the Fractal Grinder, vanilla smelting into the Plasma Forge, vanilla fuels into the Thermal Reactor. A click moves one item (one operation), a shift-click all that fits.

- **The menu decides where an item goes.** `MachineMenu.workInputSlot(stack)` answers with the slot the next item lands in, by the same election as a shift-click (`InputDistribution`: the columns of the machine's tier, fill-first or balance). The viewers know nothing of tiers; that was the open question.
- **The move is ordinary slot clicks** (pick the stack up, place on the input, put the rest back), sent and predicted like a player's. No packet of ours (the rule since the KOIOS head: no custom networking), and neither viewer's own transfer packet: JEI's needs JEI on the server, and EMI falls back to clicks itself when the server has no EMI. A server therefore needs nothing, and validates each click as any other.
- **One mover, two adapters.** `integration/MachineTransfer` (client-only) checks and moves; `MachineTransferHandler` (JEI, a full `IRecipeTransferHandler`) and `MachineEmiHandler` (EMI, an `EmiRecipeHandler`) translate each viewer's recipe into "which items are accepted" and its errors: nothing to move (the viewer's own wording), no room in the inputs, a stack on the cursor.
- **One-input recipes only.** Every machine recipe has one input; a recipe with another count gets no button rather than a partial move.
- **Contracts read from the pinned versions**: JEI 19.21.2.313 (API sources) and EMI 1.1.24+1.21.1 (API jar and sources).
- **Tested** by the viewer scenarios of the client acceptance tool, which gained `#expect slot` lines: the input empty before, one item in it after, one less in the inventory, on both loaders and both viewers; then a shift-click (all that fits), a tier 2 grinder's two columns filled first then second, and a balance-mode grinder ending 16 and 16. The shift-click needed Rehearsal to hold a click's modifiers for code that asks the keyboard (`click shift`, its `main` of 2026-11-25).
