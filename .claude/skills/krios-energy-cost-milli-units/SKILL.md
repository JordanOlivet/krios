---
name: krios-energy-cost-milli-units
description: Use when a small Krios energy cost rounds to zero.
category: game-balance
---

# Small energy costs go in thousandths of E

Whole-E rounding under an `energy_cost` below one erases any cost of one E or less. Scale a small cost with `KoiosBalance.scaledEnergyCostMilli` (Core), which returns thousandths of E, and count the cost in milli units.

- Every cost still goes through `KoiosBalance`, never through a raw multiplication in a mod's code.
- Cover the case with a unit test in `KoiosBalanceTest` (`aCostInThousandthsKeepsWhatWholeEnergyWouldRoundAway`), seen failing on a planted bug first.
- Architecture reasoning: `docs/adr/057-how-transport-is-built.md`.
