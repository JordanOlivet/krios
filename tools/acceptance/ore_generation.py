"""Krios's ores in a freshly generated world, counted over RCON (server acceptance, phase core)."""

from __future__ import annotations

import re
import time
from typing import TYPE_CHECKING

if TYPE_CHECKING:
    from checks import Checks
    from rcon_client import Rcon

# Each ore: its dimension, its blocks, the Y range its placed feature covers, as in the worldgen JSONs of core.
ORES = {
    "chronite": ("overworld", ("chronite_ore", "deepslate_chronite_ore"), -64, 0),
    "neurite": ("overworld", ("neurite_ore", "deepslate_neurite_ore"), -8, 72),
    "atlasium": ("overworld", ("atlasium_ore", "deepslate_atlasium_ore"), -24, 56),
    "hyperion": ("the_nether", ("nether_hyperion_ore",), 10, 117),
}
# The chunks counted: the four of the force-loaded area at 0 0 (the phase loads it in the overworld).
CHUNKS = [(cx, cz) for cx in (0, 16) for cz in (0, 16)]


def filled(out: str) -> int:
    m = re.search(r"filled (\d+) block", out)
    return int(m.group(1)) if m else 0


def load_nether(r: Rcon, timeout: float = 90) -> bool:
    """Force-loads the same four chunks in the Nether and waits until they are there."""
    r.cmd("execute in minecraft:the_nether run forceload add 0 0 31 31")
    deadline = time.time() + timeout
    while time.time() < deadline:
        if all("passed" in r.cmd(f"execute in minecraft:the_nether if loaded {x} 64 {z}")
               for x, z in ((0, 0), (31, 0), (0, 31), (31, 31))):
            return True
        time.sleep(0.5)
    return False


def ore_checks(c: Checks, r: Rcon) -> None:
    """Counts each ore by replacing it in the four loaded chunks (the world is thrown away)."""
    c.check("the Nether chunks are loaded", load_nether(r))
    for ore, (dimension, blocks, low, high) in ORES.items():
        filler = "minecraft:netherrack" if dimension == "the_nether" else "minecraft:stone"
        counts = {
            block: sum(filled(r.cmd(f"execute in minecraft:{dimension} run fill {cx} {low} {cz} {cx + 15} {high} "
                                    f"{cz + 15} {filler} replace krios_core:{block}"))
                       for cx, cz in CHUNKS)
            for block in blocks}
        c.check(f"{ore} ore generates (4 chunks)", sum(counts.values()) > 0, counts)
