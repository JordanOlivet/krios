"""Storage & Logistics on a dedicated server, with Core and Industry beside it (server acceptance, storage targets).

Pieces are set with `setblock` and their saved form, as a world that holds them is loaded: the gesture
itself, the screens and the packets are the client scenarios' (storage/*.cmd).

Layout: the KOIOS shell is the 3x3x3 at 4..6 (y 200), a run of conduits leaves its east side at y 201,
each served block stands on its conduit. From west to east: the chest an output empties, the chest the
Storage Indexer gives to the network, the chest an input fills with iron, then a Fractal Grinder that is
fed from the storage by one Quantum Transceiver and emptied into it by another, and a Plasma Forge whose
faces are set by hand against a furnace's: fed from below, emptied by its east side.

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
SOURCE, OUTPUT = "8 202 5", "8 201 5"
STORE, INDEXER = "10 202 5", "10 201 5"
TARGET, INPUT = "12 202 5", "12 201 5"
GRINDER, GRINDER_OUT, GRINDER_IN = "15 202 5", "15 201 5", "16 202 5"
CONSOLE = "17 201 5"
FORGE, FORGE_IN, FORGE_OUT = "19 202 5", "19 201 5", "20 202 5"
# The saved faces of a machine, down to east (FaceConfig): set by hand, to nothing, to Input, to Output.
BY_HAND = 256 + 512
FACE_CLOSED, FACE_INPUT, FACE_OUTPUT = BY_HAND, BY_HAND + 1 + 4, BY_HAND + 8
COBBLESTONE, GRAVEL, IRON = "minecraft:cobblestone", "minecraft:gravel", "minecraft:iron_ingot"
SAND, GLASS = "minecraft:sand", "minecraft:glass"
# TransceiverStatus.NO_INVENTORY, as the piece saves it.
STATUS_NO_INVENTORY = "Status: 5b"


def piece(r: Rcon, pos: str, face: str, kind: str, data: str = "") -> bool:
    out = r.cmd(f"setblock {pos} krios_core:mounted_conduit[{face}=piece]"
                f'{{pieces:{{{face}:{{type:"krios_storage:{kind}",data:{{{data}}}}}}}}}')
    return "Changed the block" in out


def input_of(item: str) -> str:
    """The saved form of a Quantum Transceiver that pushes one item out of the storage."""
    return f'Input:1b,Enabled:1b,Filter:[{{Line:0b,Identical:0b,Item:{{id:"{item}",count:1}}}}]'


def held(r: Rcon, pos: str, item: str) -> int:
    return item_count(block_data(r, pos, "Items"), item)


def stored_energy(r: Rcon) -> str:
    return r.cmd(f"execute positioned {CORE} run koios energy")


def phase_storage_build(c: Checks, server: Server, r: Rcon) -> int:
    """Builds the base and moves items through it; returns the iron the input chest holds."""
    r.cmd("forceload add 0 0 31 31")
    c.check("the force-loaded chunks are ticking", wait_loaded(r, ("0 0 0", "31 0 0", "0 0 31", "31 0 31")))
    r.cmd("fill 3 199 2 22 206 8 minecraft:air")
    r.cmd("fill 4 200 4 6 202 6 krios_core:neural_casing")
    r.cmd(f"setblock {CORE} krios_core:koios_core")
    r.cmd("fill 7 201 5 20 201 5 krios_core:neural_conduit")
    c.check("core is FORMED", "passed" in r.cmd(f"execute if block {CORE} krios_core:koios_core[formed=true]"))
    for pos in (SOURCE, STORE, TARGET):
        r.cmd(f"setblock {pos} minecraft:chest")
    # The core's generator fills its reserve first: every item moved is paid.
    c.check("sprint 1000 ticks completes", sprint(server, r, 1000))

    c.check("the pieces are set on their conduits",
            piece(r, INDEXER, "up", "storage_indexer") and piece(r, CONSOLE, "up", "storage_console")
            and piece(r, INPUT, "up", "quantum_transceiver", input_of(IRON)))
    r.cmd(f"item replace block {SOURCE} container.0 with {COBBLESTONE} 64")
    r.cmd(f"item replace block {SOURCE} container.1 with {IRON} 32")
    c.check("the chest to empty holds its items",
            held(r, SOURCE, COBBLESTONE) == 64 and held(r, SOURCE, IRON) == 32, block_data(r, SOURCE, "Items"))
    c.check("the output is set", piece(r, OUTPUT, "up", "quantum_transceiver", "Input:0b,Enabled:1b"))
    c.check("sprint 800 ticks completes", sprint(server, r, 800))
    source, store, target = (block_data(r, pos, "Items") for pos in (SOURCE, STORE, TARGET))
    c.check("the output emptied its chest", item_count(source, COBBLESTONE) + item_count(source, IRON) == 0, source)
    c.check("the storage holds the cobblestone", item_count(store, COBBLESTONE) == 64, store)
    c.check("the input filled its chest with what its filter names, and nothing else",
            item_count(target, IRON) == 32 and item_count(target, COBBLESTONE) == 0, target)
    c.check("no item is lost or made", item_count(store, IRON) == 0, store)

    # Industry's machine on the storage (cases 19 and 20 of the design). No reactor: the grinder asks for all
    # the core's generator makes, and the pieces must work all the same (ADR-059).
    r.cmd(f"setblock {GRINDER} krios_industry:fractal_grinder")
    c.check("the grinder's two pieces are set",
            piece(r, GRINDER_IN, "west", "quantum_transceiver", input_of(COBBLESTONE))
            and piece(r, GRINDER_OUT, "up", "quantum_transceiver", "Input:0b,Enabled:1b"))
    c.check("sprint 1600 ticks completes", sprint(server, r, 1600))
    store, grinder = block_data(r, STORE, "Items"), block_data(r, GRINDER, "Items")
    c.check("the storage fed the grinder", item_count(store, COBBLESTONE) < 64, store)
    c.check("the grinder poured its gravel into the storage", item_count(store, GRAVEL) > 0, f"{store} / {grinder}")

    forge_faces_by_hand(c, server, r)

    c.check("the network is valid with one controller", "valid true" in (energy := stored_energy(r))
            and "controllers 1" in energy, energy[-160:])
    return held(r, TARGET, IRON)


def faces(down: int, east: int) -> str:
    return f"Faces:[I;{down},0,0,0,0,{east}]"


def forge_faces_by_hand(c: Checks, server: Server, r: Rcon) -> None:
    """The user's setup of 2026-12-17. The forge comes with its energy: the grinder takes the generator's."""
    r.cmd(f"setblock {FORGE} krios_industry:plasma_forge{{Energy:8000,{faces(FACE_INPUT, FACE_OUTPUT)}}}")
    c.check("the forge's two pieces are set",
            piece(r, FORGE_IN, "up", "quantum_transceiver", input_of(SAND))
            and piece(r, FORGE_OUT, "west", "quantum_transceiver", "Input:0b,Enabled:1b"))
    r.cmd(f"item replace block {SOURCE} container.0 with {SAND} 4")
    c.check("sprint 1600 ticks completes", sprint(server, r, 1600))
    store, forge = block_data(r, STORE, "Items"), block_data(r, FORGE, "Items")
    c.check("a forge is fed from below and emptied by a side, its faces set by hand",
            item_count(store, GLASS) == 4 and item_count(store, SAND) == 0, f"{store} / {forge}")

    r.cmd(f"data merge block {FORGE} {{{faces(FACE_CLOSED, FACE_OUTPUT)}}}")
    r.cmd(f"item replace block {SOURCE} container.0 with {SAND} 4")
    c.check("sprint 800 ticks completes", sprint(server, r, 800))
    store, forge = block_data(r, STORE, "Items"), block_data(r, FORGE, "Items")
    c.check("a face closed by hand lets nothing in",
            item_count(store, SAND) == 4 and item_count(store, GLASS) == 4, f"{store} / {forge}")
    said = block_data(r, FORGE_IN, "pieces.up.data")
    c.check("the piece on the closed face says so", STATUS_NO_INVENTORY in said, said)


def phase_storage_verify(c: Checks, server: Server, r: Rcon, iron_saved: int) -> None:
    """After a restart: the pieces and their settings are there, and the transport resumes by itself."""
    for pos, kind in ((OUTPUT, "quantum_transceiver"), (INDEXER, "storage_indexer"), (INPUT, "quantum_transceiver"),
                      (CONSOLE, "storage_console")):
        saved = block_data(r, pos, "pieces.up")
        c.check(f"the {kind} at {pos} is still there", f'"krios_storage:{kind}"' in saved, saved)
    kept = block_data(r, INPUT, "pieces.up.data")
    c.check("the input kept its mode and its filter", re.search(r"Input: 1b", kept) and IRON in kept, kept)
    c.check("the input chest kept its iron", held(r, TARGET, IRON) == iron_saved > 0, block_data(r, TARGET, "Items"))
    r.cmd(f"item replace block {SOURCE} container.0 with {IRON} 16")
    c.check("sprint 800 ticks completes", sprint(server, r, 800))
    target = block_data(r, TARGET, "Items")
    c.check("the transport works again by itself", item_count(target, IRON) == iron_saved + 16, target)
