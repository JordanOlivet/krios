# ADR-024 — Autonomous machines take no consumable prerequisite; tool enchantments become modules

**Date**: 2026-10-09 · **Status**: accepted

The roadmap gave the Quantum Lure a rod slot whose enchantments apply and whose durability wears. The user rejected it at design time: a line machine exists to make a process autonomous, and one that must be refilled with a tool on a schedule loses most of its point.

- **No consumable is indispensable to run a machine.** Inputs that ARE the process (seeds, a generator's fuel, ores) stay; a tool the machine wears out to function does not.
- **A tool's enchantments become machine modules** on the existing points model (Mk I = 1 pt, Mk II = 2), unlocked on the KOIOS ladder like every module. The player's effort moves from refilling to crafting upgrades. First instance: the Lure and Luck modules of the Quantum Lure (enchantments with no effect once there is no tool, such as Unbreaking or Mending, get no module).
- **Machine-specific axes share the one module bay** (user call: choosing what to slot is part of the game) and are refused elsewhere by the server-side `mayPlace` gate — the energy-module precedent.
- Applies to future lines with a natural tool (Mining Rig, Reaper Array...): their enchantments come as modules, never a tool slot. Supersedes the design doc's rod-slot line and the Cyclic Forester's "shears/silk slot may come later" note.
