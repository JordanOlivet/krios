# ADR-060 — A Quantum Transceiver's mode is said from the block it serves

**Date**: 2026-12-17 · **Status**: accepted · **Amends**: ADR-051

ADR-051 named the two modes from the network: an input entered the storage, an output left it. In the play test before the release, the user set a Quantum Transceiver to "input" to feed a Plasma Forge, beside the forge's own face set to "Input" in its Face configuration panel, and nothing went in: the same word meant the opposite on the two sides of one face.

- **Input: from the storage into the block**, what the filter names, nothing without a filter. **Output: from the block into the storage**, everything or what the filter names. The words are the ones of a machine's face configuration: a face set to Input takes an input.
- **A new Quantum Transceiver is an input.** With no filter it moves nothing, so a piece just set on a machine waits for the player. As an output, it would start to empty the machine at once (the user, 2026-12-17).
- The rules of ADR-051 stand, with the two words exchanged. The saved tag is `Input`. Nothing is migrated: no version of Storage was released with the old meaning.
- The user's decision (2026-12-17).
- Rejected: keeping the network's side, as AE2 does with its import and export buses (its words name the network's gestures; ours would contradict the machines' own panel). Other words for the modes, "fill" and "empty" (two vocabularies for one face).
