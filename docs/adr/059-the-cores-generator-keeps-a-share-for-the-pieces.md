# ADR-059 — The core's generator keeps a share for the pieces

**Date**: 2026-12-15 · **Status**: accepted · **Amends**: ADR-056

The KOIOS core's miniature generator makes 4 E per tick (ADR-056), and a small base is meant to run on it (ADR-053). A machine fills its own buffer from the network as fast as it can: a Fractal Grinder asks for 400 E per tick. On a base with no other generator, one machine took every E the core made, and the pieces on the conduit got some or none depending on the order of the ticks: the transport stopped with no visible reason. Seen on 2026-12-15 by the server tool's storage target, which failed once in two runs.

- **Machines leave the last 400 E of the core's reserve to the pieces** (`KoiosBalance.GENERATOR_KEPT_FOR_PIECES`, a tenth of the reserve). Pieces draw from the whole reserve. While the share is not full, what the generator makes refills it first, so the pieces are served before the machines up to 4 E per tick, 80 items a second at the default cost: more than a small base moves. With the share full, machines get everything the generator makes, as before. The share is kept on a network with no piece too: a core just placed gives machines nothing for its first 100 ticks.
- **Who is a piece**: the requester that is no machine (`NetworkNode.isMachine`, ADR-055), which is the mounted conduit. The network passes the requester to its ports through a default method of `EnergyPort`, so a port compiled against an older core (Industry 0.3.0) keeps working and keeps nothing back.
- **The core only.** Reactors and the Flux Resonator give to whoever asks: a base that has them has energy to share, and a shortage there is a factory short of generators, which the diagnostic says. On the generator alone, the diagnostic can show about 400 E stored beside machines out of power: that is the share.
- The numbers are starting numbers, to tune in play, with no server setting.
- The user's decision (2026-12-15), between this and leaving it as it was, the piece saying that it waits for energy.
- Rejected: a priority for pieces over the whole network (every producer would have to keep a share, Industry's included, for a case only the smallest base meets). Machines that ask for less (Industry would have to be released again).
