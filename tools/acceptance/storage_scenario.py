"""Storage & Logistics on a dedicated server, with Core and Industry beside it (server acceptance, storage targets).

Pieces are set with `setblock` and their saved form, as a world that holds them is loaded: the gesture
itself, the screens and the packets are the client scenarios' (storage/*.cmd).

Layout: the KOIOS shell is the 3x3x3 at 4..6 (y 200), a run of conduits leaves its east side at y 201,
each served block stands on its conduit. From west to east: the chest an input empties, the chest the
Storage Indexer gives to the network, the chest an output fills with iron, then a Fractal Grinder that is
fed from the storage by one Quantum Transceiver and emptied into it by another.

phase_storage_build and phase_storage_verify will be called by the upgrade targets of later releases,
through this file as it was at a release's tag: keep their signatures, and what they use of their
arguments (c.check, server.log_text, r.cmd).
"""

from __future__ import annotations

import re
from typing import TYPE_CHECKING

from world_inspection import block_data, item_count, sprint, wait_loaded

if TYPE_CHECKING:
    from checks import Checks
    from rcon_client import Rcon
    from server_process import Server

CORE = "5 201 5"
SOURCE, INPUT = "8 202 5", "8 201 5"
STORE, INDEXER = "10 202 5", "10 201 5"
TARGET, OUTPUT = "12 202 5", "12 201 5"
GRINDER, GRINDER_OUT, GRINDER_IN = "15 202 5", "15 201 5", "16 202 5"
CONSOLE = "17 201 5"
# The core's generator alone does not carry a machine: the grinder fills its own buffer first, and the pieces wait.
REACTOR = "13 202 5"
COBBLESTONE, GRAVEL, IRON = "minecraft:cobblestone", "minecraft:gravel", "minecraft:iron_ingot"


def piece(r: Rcon, pos: str, face: str, kind: str, data: str = "") -> bool:
    out = r.cmd(f"setblock {pos} krios_core:mounted_conduit[{face}=piece]"
                f'{{pieces:{{{face}:{{type:"krios_storage:{kind}",data:{{{data}}}}}}}}}')
    return "Changed the block" in out


def output_of(item: str) -> str:
    """The saved form of a Quantum Transceiver that pushes one item out of the storage."""
    return f'Output:1b,Enabled:1b,Filter:[{{Line:0b,Identical:0b,Item:{{id:"{item}",count:1}}}}]'


def held(r: Rcon, pos: str, item: str) -> int:
    return item_count(block_data(r, pos, "Items"), item)


def stored_energy(r: Rcon) -> str:
    return r.cmd(f"execute positioned {CORE} run koios energy")


def phase_storage_build(c: Checks, server: Server, r: Rcon) -> int:
    """Builds the base and moves items through it; returns the iron the output chest holds."""
    r.cmd("forceload add 0 0 31 31")
    c.check("the force-loaded chunks are ticking", wait_loaded(r, ("0 0 0", "31 0 0", "0 0 31", "31 0 31")))
    r.cmd("fill 3 199 2 20 206 8 minecraft:air")
    r.cmd("fill 4 200 4 6 202 6 krios_core:neural_casing")
    r.cmd(f"setblock {CORE} krios_core:koios_core")
    r.cmd("fill 7 201 5 17 201 5 krios_core:neural_conduit")
    c.check("core is FORMED", "passed" in r.cmd(f"execute if block {CORE} krios_core:koios_core[formed=true]"))
    for pos in (SOURCE, STORE, TARGET):
        r.cmd(f"setblock {pos} minecraft:chest")
    # The core's generator fills its reserve first: every item moved is paid.
    c.check("sprint 1000 ticks completes", sprint(server, r, 1000))

    c.check("the pieces are set on their conduits",
            piece(r, INDEXER, "up", "storage_indexer") and piece(r, CONSOLE, "up", "storage_console")
            and piece(r, OUTPUT, "up", "quantum_transceiver", output_of(IRON)))
    r.cmd(f"item replace block {SOURCE} container.0 with {COBBLESTONE} 64")
    r.cmd(f"item replace block {SOURCE} container.1 with {IRON} 32")
    c.check("the chest to empty holds its items",
            held(r, SOURCE, COBBLESTONE) == 64 and held(r, SOURCE, IRON) == 32, block_data(r, SOURCE, "Items"))
    c.check("the input is set", piece(r, INPUT, "up", "quantum_transceiver", "Output:0b,Enabled:1b"))
    c.check("sprint 800 ticks completes", sprint(server, r, 800))
    source, store, target = (block_data(r, pos, "Items") for pos in (SOURCE, STORE, TARGET))
    c.check("the input emptied its chest", item_count(source, COBBLESTONE) + item_count(source, IRON) == 0, source)
    c.check("the storage holds the cobblestone", item_count(store, COBBLESTONE) == 64, store)
    c.check("the output filled its chest with what its filter names, and nothing else",
            item_count(target, IRON) == 32 and item_count(target, COBBLESTONE) == 0, target)
    c.check("no item is lost or made", item_count(store, IRON) == 0, store)

    # Industry's machine on the storage (cases 19 and 20 of the design).
    r.cmd(f"setblock {REACTOR} krios_industry:thermal_reactor")
    c.check("the reactor is fuelled", "Replaced a slot" in r.cmd(f"item replace block {REACTOR} container.0 with minecraft:coal 16"))
    r.cmd(f"setblock {GRINDER} krios_industry:fractal_grinder")
    c.check("the grinder's two pieces are set",
            piece(r, GRINDER_IN, "west", "quantum_transceiver", output_of(COBBLESTONE))
            and piece(r, GRINDER_OUT, "up", "quantum_transceiver", "Output:0b,Enabled:1b"))
    c.check("sprint 1600 ticks completes", sprint(server, r, 1600))
    store, grinder = block_data(r, STORE, "Items"), block_data(r, GRINDER, "Items")
    c.check("the storage fed the grinder", item_count(store, COBBLESTONE) < 64, store)
    c.check("the grinder poured its gravel into the storage", item_count(store, GRAVEL) > 0, f"{store} / {grinder}")

    c.check("the network is valid with one controller", "valid true" in (energy := stored_energy(r))
            and "controllers 1" in energy, energy[-160:])
    return held(r, TARGET, IRON)


def phase_storage_verify(c: Checks, server: Server, r: Rcon, iron_saved: int) -> None:
    """After a restart: the pieces and their settings are there, and the transport resumes by itself."""
    for pos, kind in ((INPUT, "quantum_transceiver"), (INDEXER, "storage_indexer"), (OUTPUT, "quantum_transceiver"),
                      (CONSOLE, "storage_console")):
        saved = block_data(r, pos, "pieces.up")
        c.check(f"the {kind} at {pos} is still there", f'"krios_storage:{kind}"' in saved, saved)
    kept = block_data(r, OUTPUT, "pieces.up.data")
    c.check("the output kept its mode and its filter", re.search(r"Output: 1b", kept) and IRON in kept, kept)
    c.check("the output chest kept its iron", held(r, TARGET, IRON) == iron_saved > 0, block_data(r, TARGET, "Items"))
    r.cmd(f"item replace block {SOURCE} container.0 with {IRON} 16")
    c.check("sprint 800 ticks completes", sprint(server, r, 800))
    target = block_data(r, TARGET, "Items")
    c.check("the transport works again by itself", item_count(target, IRON) == iron_saved + 16, target)
