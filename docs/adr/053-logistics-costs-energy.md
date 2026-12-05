# ADR-053 — Logistics costs energy; the core has a miniature generator and Core lets the energy of other mods in

**Date**: 2026-12-05 · **Status**: accepted · **Amends**: ADR-005

Krios machines draw from the energy pool of their network. Until now only Industry produced energy on it: Core has no generator, and the platform adapters of ADR-005 only let energy out to other mods. Storage & Logistics depends on Core alone (ADR-051) and serves bases with no Krios machine. Settled with the user at the design session of 2026-12-05.

- **Moving an item costs energy.** Each item moved by a Node, and each item put in by hand, draws from the pool of the network. The number goes through the difficulty multiplier (`energy_cost`, ADR-015).
- **Taking out by hand is always free**, with or without energy.
- **With no energy**: nothing automatic, no deposit, and taking out by hand still works. The player keeps a network to manage, and is never locked out of the items needed to start it again.
- **The KOIOS core has a miniature generator.** It powers the core itself and serves in an emergency: a small base runs on it, a larger one needs real generation. With it, Storage works with Core alone, on a game with no other tech mod.
- **Core gains an energy inlet block.** It receives the energy of other mods (FE on NeoForge, TRE on Fabric) and pours it into the pool of the network, for everything on the network, with no cap on the rate. It keeps a small reserve and is no battery: batteries stay Industry's (ADR-018).
- **The conversion rate is a server setting of Core**, one for one by default.
- **Accepted cost**: in a modpack, a generator of another mod can replace Industry's reactors. The user chose no cap with that cost stated; the conversion rate is what a pack maker has to correct the gap.
- Rejected: free transport (Claude's recommendation: Storage would have needed nothing but the core). An inlet rate capped by the tier of the core. Energy from the inlet for logistics only (two pools on one network). One battery for the whole ecosystem, in Core. Everything costing while there is energy, taking out by hand included (an empty network would be the cheap way to take items out). Requiring Industry or a tech mod (Storage would be useless alone). An inlet that burns fuel (a generator in Core, doubling Industry's Thermal Reactor).
