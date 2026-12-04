"""Krios's ores in a freshly generated world, counted over RCON (server acceptance, phase core)."""

from __future__ import annotations

import re
from typing import TYPE_CHECKING

if TYPE_CHECKING:
    from server_acceptance import Checks, Rcon

# Each ore: its blocks, the Y range its placed feature covers, as in the worldgen JSONs of core.
ORES = {
    "chronite": (("chronite_ore", "deepslate_chronite_ore"), -64, 0),
    "neurite": (("neurite_ore", "deepslate_neurite_ore"), -8, 72),
}
# The chunks counted: the four of the force-loaded area at 0 0.
CHUNKS = [(cx, cz) for cx in (0, 16) for cz in (0, 16)]


def filled(out: str) -> int:
    m = re.search(r"filled (\d+) block", out)
    return int(m.group(1)) if m else 0


def ore_checks(c: Checks, r: Rcon) -> None:
    """Counts each ore by replacing it with stone in the four loaded chunks (the world is thrown away)."""
    for ore, (blocks, low, high) in ORES.items():
        counts = {
            block: sum(filled(r.cmd(f"fill {cx} {low} {cz} {cx + 15} {high} {cz + 15} "
                                    f"minecraft:stone replace krios_core:{block}"))
                       for cx, cz in CHUNKS)
            for block in blocks}
        c.check(f"{ore} ore generates (4 chunks)", sum(counts.values()) > 0, counts)
