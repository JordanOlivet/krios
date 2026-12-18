# Industry: a face set by hand shows what it lets through, whatever its side

Found by the user on 2026-12-17, in the play test of Storage & Logistics before its release. A Plasma Forge fed from below (its bottom set to Input) and emptied by its west side (set to Output) did neither: the Quantum Transceiver below said that the block took no more while the forge was empty, and the 19 stones made stayed in.

## Cause

The Plasma Forge, the Fractal Grinder and the zone machines answered `getSlotsForFace` as a furnace does, whatever the face configuration said: the outputs on the bottom, the inputs on the top and the sides. A face set by hand could close those slots, never turn them round. So a bottom set to Input showed no slot at all, and so did a side set to Output. The design says the opposite since 2026-09-25: a face configured by hand is its complete contract. The Magma Reactor already followed it.

It is in every release, 0.1.0 to 0.3.0. Who met it: hoppers, other mods' pipes on Fabric (on NeoForge they see no machine at all, R-13), a touching machine, the machine's own pull from a chest (`ItemFlow.pullIntoMachine`), and Storage's pieces. What still worked: a machine pushes its output itself into a chest that touches an Output face, which reads no slot list. The acceptance tools missed it because every one of their setups used the default sides.

## Done

- The rule of the three machine kinds is in one class, `machine/FaceSlots` (extraction in a commit of its own), then fixed there: a face set by hand shows its inputs, its outputs, both or none. A face left alone or configured by a contact stays a furnace's.
- Industry's version is 0.3.1: the fix goes out with Core 0.4.0 and Storage 0.1.0 (the user, 2026-12-17). It still requires Core 0.3.0.

What changes in a world already built: a bottom set by hand to Input now lets items in, and the machine pulls from the chest below it as it already did from its sides. A bottom set to both takes what a touching machine, a pipe or a piece puts in; the machine itself does not pull through it. A side set to both now gives its outputs to whoever takes them there.

The last exception came from the review, by an agent without the session: the Manual button opens a face both ways, and a machine with a chest below would have drawn back its own products to process them again (gravel to sand, stone to smooth stone). Before the fix a bottom never pulled, so those chests keep what they get. A side set to both does draw back what its chest can feed it, as before: many bases feed a machine that way.

## Verified

- Unit tests `FaceSlotsTest` (4) and game tests `FaceGameTests` (5: the forge, the grinder and a zone machine fed from below and emptied by a side, a chest below that feeds a forge, a chest below that keeps what a bottom set to both gave it), on both loaders. Seen failing on the rule before the fix: the unit test on the faces set by hand, and the first four game tests. The fifth failed on the fix without its exception.
- The unit tests of a face left alone or configured by a contact pass before and after: that behavior does not change.
- Game tests of Industry with the fix: 70 on NeoForge, 71 on Fabric, all pass.
- Joined with Storage's branch, the built jars on production servers: dev, production and storage targets on both loaders, 0 failed check. The storage targets feed a forge from below, empty it by a side, then close the face; on the unfixed code that scenario failed on NeoForge. Core alone and the upgrade from 0.1.0 and 0.3.0 passed before the exception for a bottom set to both was added.
- Industry's `screens` client scenario on the production jars, on both loaders: 0 failed command, 0 expectation not met, 0 log error.
- A copy of the user's own world on a NeoForge production server: the forge and the grinder fill from below, the stone and the gravel go to their chests.
- Review, by an agent without the session: no item lost or made, no endless loop; its remarks are applied.

Not verified: ~~the user's second pass in game;~~ another mod's pipe on Fabric.

Merged on 2026-12-18 (pull request 41), by the user, after their second pass in game, on this branch joined with Storage's: the forge and the grinder of their world fill and empty through their Quantum Transceivers ("c'est nikel").
