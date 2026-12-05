# ADR-050 — One conduit for every use, with pieces mounted on it

**Date**: 2026-12-05 · **Status**: accepted · **Amends**: ADR-018

On 2026-10-01 the item routing over the network was withdrawn from Industry, and the brief handed to `krios_storage` asked for a second, transport-capable cable beside the Neural Conduit ("two cable kinds forever"). ADR-018 wrote it into the ownership map: "transport cable, run-scoped routing". The second cable settled two problems: the scope of the routing (a freshly placed machine had been filled from across the factory) and the opt-in (touching a cable for energy must never opt a machine into items). At the design session of Storage & Logistics (2026-12-05) the user refused it: one cable must serve every use, so that the mechanics that need a cable stay simple.

- **The Neural Conduit is the only cable of the ecosystem.** Every use that this mod or a later one adds rides it. ADR-018's "transport cable, run-scoped routing" is withdrawn.
- **A use is added by a piece mounted on a face of a conduit segment.** A piece is an item; it takes no block of its own. One piece per free face of a segment, up to six: a face that links another conduit carries none.
- **The mechanism lives in Core and is generic.** Each mod declares its pieces. A conduit without a piece keeps no block entity, so a plain conduit costs what it costs today. Removing the mod that owns a piece leaves the conduit and the network in place.
- **Gestures.** A right click on the conduit with the piece in hand sets it on the face clicked. A right click on the piece with an empty hand opens its screen, which holds every setting. The Calibrator adds shortcuts and never the only way to a setting: a sneak right click takes the piece off. Breaking the conduit drops the conduit and its pieces.
- **What the second cable settled is settled otherwise**: the scope by the storage model (ADR-051), the opt-in by the piece, since nothing moves through a block that has no Node.
- **The forbidden axis does not change**: no rate tier on a cable. Limits live at the ends.
- The shape of the contract between Core and a piece is settled against the code of its first consumer (the plan of R-8.2), as ADR-013 asks.
- Rejected: the second cable. A full connector block between the conduit and the inventory (one block per end, tight builds become impossible). A conduit configured with the Calibrator and no item (no cost, nothing to carry an improvement, an end that does not show). A block of Storage's own replacing the conduit segment (removing the mod would cut the network, and the next mod would copy it all again).
