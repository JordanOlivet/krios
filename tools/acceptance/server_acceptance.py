# /// script
# requires-python = ">=3.11"
# dependencies = []
# ///
"""Server acceptance tests for the Krios mods, driven over RCON.

    uv run tools/acceptance/server_acceptance.py <target>... [--build] [--java <path>] [--verbose]

Targets: neoforge-dev, fabric-dev (gradlew runServer in mods/industry),
neoforge-prod, fabric-prod (the built jars on real servers with the pinned
loaders and viewers), neoforge-core, fabric-core (core alone, production),
neoforge-upgrade, fabric-upgrade (a world saved by a release, loaded by the
built jars), neoforge-storage, fabric-storage (Storage beside core and
Industry, production). Groups: dev, prod, core, upgrade, storage, all.

No player is needed: every chunk used is force-loaded and time is sprinted.
One PASS/FAIL line per check, a summary per target, a table at the end, and
build/acceptance/report.md. Exit code 1 when anything failed. See README.md.
"""
from __future__ import annotations

import argparse
import importlib
import re
import shutil
import subprocess
import sys
from pathlib import Path

from checks import Checks, write_report
from ore_generation import ore_checks
from provisioning import (
    MODS,
    RELEASE_TAGS,
    RELEASED,
    REPO,
    build_mods,
    ensure_server_files,
    find_java,
    fresh_world,
    gradle,
    load_versions,
    mod_jar,
    provision,
    release_jar,
)
from rcon_client import Rcon
from server_log import log_checks, upgrade_log_checks
from server_process import (
    STOP_TIMEOUT,
    WORK,
    Net,
    Server,
    pid_listening,
    port_open,
    say,
)
from storage_scenario import phase_storage_build, phase_storage_verify
from world_inspection import (
    block_data,
    count_filled,
    entity_count,
    item_count,
    number,
    sprint,
    wait_loaded,
)

HERE = Path(__file__).resolve().parent
DEV_TARGETS = {"neoforge-dev": ("neoforge", "neoforge/run"), "fabric-dev": ("fabric", "fabric/runs/server")}
PROD_TARGETS = {"neoforge-prod": "neoforge", "fabric-prod": "fabric"}
CORE_TARGETS = {"neoforge-core": "neoforge", "fabric-core": "fabric"}
UPGRADE_TARGETS = {"neoforge-upgrade": "neoforge", "fabric-upgrade": "fabric"}
STORAGE_TARGETS = {"neoforge-storage": "neoforge", "fabric-storage": "fabric"}
GROUPS = {
    "dev": list(DEV_TARGETS),
    "prod": list(PROD_TARGETS),
    "core": list(CORE_TARGETS),
    "upgrade": list(UPGRADE_TARGETS),
    "storage": list(STORAGE_TARGETS),
    "all": [*DEV_TARGETS, *PROD_TARGETS, *CORE_TARGETS, *UPGRADE_TARGETS, *STORAGE_TARGETS],
}


# ------------------------------------------------------------------- scenario
#
# Layout (y 200, stone floor at 199). The KOIOS shell is the 3x3x3 at 4..6, a
# conduit trunk runs along z=3; line machines sit on z=2, zone machines on z=4
# facing north so their zones (9x9, behind the screen) spread south.
#
# phase_build and phase_verify are also called by the upgrade targets of later
# releases, through this file as it was at a release's tag: keep their
# signatures, (c, server, r) -> int and (c, server, r, xp), and what they use
# of their arguments (c.check, server.log_text, r.cmd).

CORE = "5 201 5"
REACTOR, PHOTON, GRINDER, GRINDER2, FORGE = "8 200 2", "10 200 2", "12 200 2", "14 200 2", "16 200 2"
FARMER, POD, FIELD = "14 200 4", "24 200 4", "34 200 4"
# A reactor away from the trunk, on no network: what it burns changes nothing in the base.
LONE_REACTOR = "8 200 -4"
# Two more, each over a hopper (in the floor): one burns a lava bucket, one coal with a
# module in its bay. A hopper may take what burning left behind, never the fuel or a module.
BUCKET_REACTOR, BUCKET_HOPPER = "10 200 -4", "10 199 -4"
FUEL_REACTOR, FUEL_HOPPER = "12 200 -4", "12 199 -4"
# A Magma Reactor off the network over a hopper, a lava cauldron against a virgin face:
# the bucket pours into the tank, the hopper takes the empty one, the cauldron stays full.
MAGMA, MAGMA_HOPPER, MAGMA_CAULDRON = "14 200 -4", "14 199 -4", "15 200 -4"
LINE_MACHINES = [
    (REACTOR, "krios_industry:thermal_reactor"),
    (PHOTON, "krios_industry:photon_array"),
    (GRINDER, "krios_industry:fractal_grinder"),
    (GRINDER2, "krios_industry:fractal_grinder_tier2"),
    (FORGE, "krios_industry:plasma_forge"),
]
# Placed and ticked, nothing more asserted about them than joining the network.
PLACED_ONLY = [
    ("20 200 2", "krios_industry:cyclic_forester[facing=south]"),
    ("22 200 2", "krios_industry:quantum_lure[facing=south]"),
    ("24 200 2", "krios_industry:breeding_pod[facing=south]"),
    ("26 200 2", "krios_industry:bio_synthesizer[facing=south]"),
    ("28 200 2", "krios_industry:thermal_reactor_tier2"),
    ("30 200 2", "krios_industry:plasma_forge_tier2"),
    ("32 200 2", "krios_industry:chrono_farmer_tier2[facing=south]"),
    ("34 200 2", "krios_industry:cyclic_forester_tier2[facing=south]"),
    ("36 200 2", "krios_industry:quantum_lure_tier2[facing=south]"),
    ("38 200 2", "krios_industry:breeding_pod_tier2[facing=south]"),
    ("40 200 2", "krios_industry:harvest_pod_tier2[facing=south]"),
    ("42 200 2", "krios_industry:phase_death_field_tier2[facing=south]"),
    ("44 200 2", "krios_industry:bio_synthesizer_tier2[facing=south]"),
    # Never started here: its zone would reach the bottom of the world.
    ("46 200 2", "krios_industry:quantum_mining_rig[facing=south]"),
]
ZONE_MACHINES = [
    (FARMER, "krios_industry:chrono_farmer[facing=north]"),
    (POD, "krios_industry:harvest_pod[facing=north]"),
    (FIELD, "krios_industry:phase_death_field[facing=north]"),
]
# Every machine plus the core itself.
NETWORK_MEMBERS = len(LINE_MACHINES) + len(PLACED_ONLY) + len(ZONE_MACHINES) + 1

# Wild animals live in the force-loaded chunks too: the test counts its own,
# by the zone they were summoned in (the floating base is far above ground).
POD_ZONE = "x=20,y=199,z=5,dx=9,dy=6,dz=9"
FIELD_ZONE = "x=30,y=199,z=5,dx=9,dy=6,dz=9"
FUEL = 16


def network_checks(c: Checks, r: Rcon, label: str) -> None:
    energy = r.cmd(f"execute positioned {CORE} run koios energy")
    m = re.search(r"members (\d+)", energy)
    members = int(m.group(1)) if m else 0
    c.check(f"{label}: the network holds the core and its {NETWORK_MEMBERS - 1} machines",
            members == NETWORK_MEMBERS, f"members={members} {energy[-140:]}")
    c.check(f"{label}: the network is valid with one controller",
            "valid true" in energy and "controllers 1" in energy, energy[-140:])


def farmer_checks(c: Checks, server: Server, r: Rcon) -> None:
    # A fill that changes nothing counts nothing: farmland is counted by
    # resetting its moisture, wheat by ripening it. The farmer then harvests
    # what is now mature.
    farmland = count_filled(r.cmd("fill 10 199 5 18 199 13 minecraft:farmland replace minecraft:farmland"))
    c.check("farmer tilled its zone", farmland > 0, f"farmland={farmland}")
    probe = r.cmd("execute if block 12 200 7 minecraft:wheat")
    ripened = count_filled(r.cmd("fill 10 200 5 18 200 13 minecraft:wheat[age=7] replace minecraft:wheat"))
    c.check("farmer planted wheat", ripened > 0 or "passed" in probe, f"ripened={ripened} probe={probe}")
    c.check("sprint 600 ticks completes", sprint(server, r, 600))
    harvest = block_data(r, FARMER, "Items")
    c.check("farmer harvested wheat into its buffer", item_count(harvest, "minecraft:wheat") > 0, harvest)


def penned_checks(c: Checks, r: Rcon) -> None:
    sheep = entity_count(r, f"@e[type=minecraft:sheep,{POD_ZONE}]")
    c.check("the three penned sheep are alive (hostile-only field next door)", sheep == 3,
            f"in the pod zone={sheep}, in the world={entity_count(r, '@e[type=minecraft:sheep]')}")
    moo = entity_count(r, f"@e[type=minecraft:mooshroom,{POD_ZONE}]")
    arma = entity_count(r, f"@e[type=minecraft:armadillo,{POD_ZONE}]")
    c.check("the mooshroom and the armadillo stand in the pod zone (mixin targets loaded)",
            moo == 1 and arma == 1, f"mooshroom={moo} armadillo={arma}")


def phase_build(c: Checks, server: Server, r: Rcon) -> int:
    """Builds the base, runs it, checks it. Returns the core's XP at the end."""
    r.cmd("forceload add -16 -16 47 31")
    c.check("the force-loaded chunks are ticking",
            wait_loaded(r, ("-16 200 -16", "47 200 -16", "-16 200 31", "47 200 31", "16 200 8", "32 200 8")))
    for command in ("gamerule doMobSpawning false", "gamerule doDaylightCycle false",
                    "gamerule doWeatherCycle false", "time set noon", "weather clear",
                    "fill 0 199 -12 47 210 15 minecraft:air", "fill 0 199 -12 47 199 15 minecraft:stone"):
        r.cmd(command)

    # KOIOS multiblock and the network trunk.
    r.cmd("fill 4 200 4 6 202 6 krios_core:neural_casing")
    out = r.cmd(f"setblock {CORE} krios_core:koios_core")
    c.check("core placed in its shell", "Changed the block" in out, out)
    c.check("core is FORMED", "passed" in r.cmd(f"execute if block {CORE} krios_core:koios_core[formed=true]"))
    c.check("casings are FORMED", "passed" in r.cmd("execute if block 4 200 4 krios_core:neural_casing[formed=true]"))
    r.cmd("fill 4 200 3 46 200 3 krios_core:neural_conduit")

    for pos, block in LINE_MACHINES + PLACED_ONLY + ZONE_MACHINES:
        out = r.cmd(f"setblock {pos} {block}")
        c.check(f"placed {block.split('[')[0]}", "Changed the block" in out, out)

    # Something for the zone machines to work on.
    r.cmd("fill 10 199 5 18 199 13 minecraft:dirt")
    r.cmd("setblock 14 199 9 minecraft:water")
    for i in range(3):
        r.cmd(f"summon minecraft:sheep {22 + 2 * i} 200 8 {{NoAI:1b,PersistenceRequired:1b}}")
        r.cmd(f"summon minecraft:husk {32 + 2 * i} 200 8 {{NoAI:1b,PersistenceRequired:1b}}")
    # The classes two mixins target: they must load, mixins applied, on this runtime.
    r.cmd("summon minecraft:mooshroom 24 200 10 {NoAI:1b,PersistenceRequired:1b}")
    r.cmd("summon minecraft:armadillo 26 200 10 {NoAI:1b,PersistenceRequired:1b}")
    # No machine has energy yet: the husks must all be there before the run,
    # or "none left" after it would prove nothing.
    husks = entity_count(r, f"@e[type=minecraft:husk,{FIELD_ZONE}]")
    c.check("three husks stand in the field zone before the run", husks == 3, f"husks={husks}")

    # Feed the machines the way a hopper would (Container.setItem).
    feeds = ((REACTOR, f"minecraft:coal_block {FUEL}"), (GRINDER, "minecraft:cobblestone 16"),
             (GRINDER2, "krios_core:chronite_ore 4"), (FORGE, "minecraft:raw_iron 8"),
             (FARMER, "minecraft:wheat_seeds 64"))
    fed: dict[str, bool] = {}
    for pos, stack in feeds:
        out = r.cmd(f"item replace block {pos} container.0 with {stack}")
        fed[pos] = c.check(f"fed {stack.split(' ')[0]} into the machine at {pos}", "Replaced a slot" in out, out)

    # A fuel that leaves something behind when it burns.
    out = r.cmd(f"setblock {LONE_REACTOR} krios_industry:thermal_reactor")
    c.check("placed a reactor off the network", "Changed the block" in out, out)
    out = r.cmd(f"item replace block {LONE_REACTOR} container.0 with minecraft:lava_bucket")
    fed_lava = c.check("fed it a lava bucket", "Replaced a slot" in out, out)
    hoppers = True
    for reactor, hopper in ((BUCKET_REACTOR, BUCKET_HOPPER), (FUEL_REACTOR, FUEL_HOPPER)):
        hoppers &= "Changed the block" in r.cmd(f"setblock {hopper} minecraft:hopper")
        hoppers &= "Changed the block" in r.cmd(f"setblock {reactor} krios_industry:thermal_reactor")
    hoppers &= "Replaced a slot" in r.cmd(f"item replace block {BUCKET_REACTOR} container.0 with minecraft:lava_bucket")
    hoppers &= "Replaced a slot" in r.cmd(f"item replace block {FUEL_REACTOR} container.0 with minecraft:coal_block 4")
    hoppers &= "Replaced a slot" in r.cmd(f"item replace block {FUEL_REACTOR} container.1 with krios_industry:speed_module")
    c.check("placed two reactors over hoppers, fed lava and coal with a module", hoppers)
    magma = "Changed the block" in r.cmd(f"setblock {MAGMA_HOPPER} minecraft:hopper")
    magma &= "Changed the block" in r.cmd(f"setblock {MAGMA} krios_industry:magma_reactor")
    magma &= "Changed the block" in r.cmd(f"setblock {MAGMA_CAULDRON} minecraft:lava_cauldron")
    magma &= "Replaced a slot" in r.cmd(f"item replace block {MAGMA} container.0 with minecraft:lava_bucket")
    c.check("placed a Magma Reactor over a hopper beside a lava cauldron, fed a lava bucket", magma)

    xp_before = number(block_data(r, CORE, "DataXp"))
    c.check("sprint 3000 ticks completes", sprint(server, r, 3000))

    info = r.cmd(f"execute positioned {CORE} run krios_core koios info")
    c.check("/krios_core koios info finds the core", "K.O.I.O.S." in info and "No formed" not in info, info)
    network_checks(c, r, "after the run")

    fuel = block_data(r, REACTOR, "Items")
    left = item_count(fuel, "minecraft:coal_block")
    c.check("reactor burned fuel", fed[REACTOR] and left < FUEL, f"coal blocks left={left} of {FUEL}")
    lava = block_data(r, LONE_REACTOR, "Items")
    c.check("the reactor burned the lava and kept the empty bucket",
            fed_lava and item_count(lava, "minecraft:lava_bucket") == 0 and item_count(lava, "minecraft:bucket") == 1,
            lava)
    taken = block_data(r, BUCKET_HOPPER, "Items")
    left = block_data(r, BUCKET_REACTOR, "Items")
    c.check("a hopper under the reactor took the empty bucket",
            item_count(taken, "minecraft:bucket") == 1 and item_count(left, "minecraft:bucket") == 0,
            f"hopper={taken} reactor={left}")
    taken = block_data(r, FUEL_HOPPER, "Items")
    kept = block_data(r, FUEL_REACTOR, "Items")
    c.check("a hopper under the reactor took neither its fuel nor its module",
            item_count(taken, "minecraft:coal_block") == 0 and item_count(taken, "krios_industry:speed_module") == 0
            and item_count(kept, "krios_industry:speed_module") == 1,
            f"hopper={taken} reactor={kept}")
    lava = number(block_data(r, MAGMA, "Lava"))
    c.check("the Magma Reactor poured the bucket into its tank and is burning it",
            magma and 0 < lava < 1000, f"Lava={lava}")
    taken = block_data(r, MAGMA_HOPPER, "Items")
    c.check("a hopper under the Magma Reactor took the empty bucket", item_count(taken, "minecraft:bucket") == 1, taken)
    c.check("a lava cauldron against a virgin face stays full",
            "passed" in r.cmd(f"execute if block {MAGMA_CAULDRON} minecraft:lava_cauldron"))
    gravel = block_data(r, GRINDER, "Items")
    c.check("grinder turned cobblestone into gravel", item_count(gravel, "minecraft:gravel") > 0, gravel)
    shards = block_data(r, GRINDER2, "Items")
    c.check("tier 2 grinder turned chronite ore into shards", item_count(shards, "krios_core:chronite_shard") > 0, shards)
    ingots = block_data(r, FORGE, "Items")
    c.check("forge smelted raw iron", item_count(ingots, "minecraft:iron_ingot") > 0, ingots)

    # A vanilla metal through both machines (ADR-037): raw iron ground into two
    # dusts each, a dust smelted into an ingot. The tier 2 grinder's first
    # output (container.2) is emptied of its shards so the dust has room.
    ingots_before = item_count(ingots, "minecraft:iron_ingot")
    chain = "Replaced a slot" in r.cmd(f"item replace block {GRINDER2} container.2 with minecraft:air")
    chain &= "Replaced a slot" in r.cmd(f"item replace block {GRINDER2} container.0 with minecraft:raw_iron 4")
    chain &= "Replaced a slot" in r.cmd(f"item replace block {FORGE} container.0 with krios_core:iron_dust 4")
    c.check("fed raw iron to the tier 2 grinder and iron dust to the forge", chain)
    c.check("sprint 800 ticks completes", sprint(server, r, 800))
    dusts = block_data(r, GRINDER2, "Items")
    c.check("the grinder turned 4 raw iron into 8 iron dusts", item_count(dusts, "krios_core:iron_dust") == 8, dusts)
    ingots = block_data(r, FORGE, "Items")
    ingots_after = item_count(ingots, "minecraft:iron_ingot")
    c.check("the forge smelted iron dust into ingots", ingots_after > ingots_before,
            f"iron ingots {ingots_before} -> {ingots_after} {ingots}")

    xp = number(block_data(r, CORE, "DataXp"))
    c.check("the core gained data XP", xp > xp_before, f"DataXp {xp_before} -> {xp}")

    farmer_checks(c, server, r)

    wool = block_data(r, POD, "Items")
    c.check("harvest pod sheared the sheep", "_wool" in wool, wool)
    husks = entity_count(r, f"@e[type=minecraft:husk,{FIELD_ZONE}]")
    c.check("phase death field killed the husks", husks == 0, f"husks left={husks}")
    penned_checks(c, r)

    # The core keeps its XP as an item: what mining it would drop.
    r.cmd("kill @e[type=minecraft:item]")
    r.cmd(f"loot spawn 5 206 5 mine {CORE} minecraft:netherite_pickaxe")
    drop = r.cmd("execute positioned 5 206 5 run data get entity @e[type=minecraft:item,distance=..4,limit=1] Item")
    c.check("mined core drops with its koios_data",
            "krios_core:koios_core" in drop and "krios_core:koios_data" in drop, drop)
    r.cmd("kill @e[type=minecraft:item]")

    conf = r.cmd("krios_core config")
    c.check("/krios_core config answers", "energy_cost" in conf and "xp_rate" in conf, conf)
    return number(block_data(r, CORE, "DataXp"))


def phase_verify(c: Checks, server: Server, r: Rcon, xp_saved: int) -> None:
    """After a restart: what must persist, and that work resumes by itself."""
    c.check("core still FORMED", "passed" in r.cmd(f"execute if block {CORE} krios_core:koios_core[formed=true]"))
    xp = number(block_data(r, CORE, "DataXp"))
    c.check("core kept its data XP", xp_saved > 0 and xp >= xp_saved, f"before the restart={xp_saved}, now={xp}")
    gravel_before = item_count(block_data(r, GRINDER, "Items"), "minecraft:gravel")
    c.check("grinder kept its output", gravel_before > 0, f"gravel={gravel_before}")
    if "passed" in r.cmd(f"execute if block {MAGMA} krios_industry:magma_reactor"):
        # Saved by this version's build (a release's world has no Magma Reactor).
        lava = number(block_data(r, MAGMA, "Lava"))
        c.check("the Magma Reactor kept its lava", lava > 0, f"Lava={lava}")
    # More work for the grinder: the network must re-form by itself after a load.
    out = r.cmd(f"item replace block {GRINDER} container.0 with minecraft:cobblestone 8")
    c.check("fed the grinder again", "Replaced a slot" in out, out)
    c.check("sprint 1200 ticks completes", sprint(server, r, 1200))
    network_checks(c, r, "after the restart")
    gravel_after = item_count(block_data(r, GRINDER, "Items"), "minecraft:gravel")
    c.check("grinder works again", gravel_after > gravel_before, f"gravel {gravel_before} -> {gravel_after}")
    xp2 = number(block_data(r, CORE, "DataXp"))
    c.check("core gains XP again", xp2 > xp, f"DataXp {xp} -> {xp2}")
    penned_checks(c, r)
    farmer_checks(c, server, r)


def phase_core(c: Checks, server: Server, r: Rcon) -> None:
    """Core installed alone: its content must work without any content mod."""
    r.cmd("forceload add 0 0 31 31")
    c.check("the force-loaded chunks are ticking", wait_loaded(r, ("0 0 0", "31 0 0", "0 0 31", "31 0 31")))
    ore_checks(c, r)
    r.cmd("fill 3 199 2 8 204 7 minecraft:air")
    r.cmd("fill 4 200 4 6 202 6 krios_core:neural_casing")
    out = r.cmd(f"setblock {CORE} krios_core:koios_core")
    c.check("core placed in its shell", "Changed the block" in out, out)
    c.check("core is FORMED", "passed" in r.cmd(f"execute if block {CORE} krios_core:koios_core[formed=true]"))
    out = r.cmd("setblock 5 200 3 krios_core:neural_conduit")
    c.check("conduit placed", "Changed the block" in out, out)
    info = r.cmd(f"execute positioned {CORE} run koios info")
    c.check("/koios info finds the core", "K.O.I.O.S." in info and "No formed" not in info, info)
    conf = r.cmd("krios_core config")
    c.check("/krios_core config answers", "energy_cost" in conf and "xp_rate" in conf, conf)
    r.cmd(f"loot spawn 5 206 5 mine {CORE} minecraft:netherite_pickaxe")
    drop = r.cmd("execute positioned 5 206 5 run data get entity @e[type=minecraft:item,distance=..4,limit=1] Item")
    c.check("mined core drops as its item", "krios_core:koios_core" in drop, drop)


# -------------------------------------------------------------------- running

def run_phase(c: Checks, phase: str, command: list[str], cwd: Path, run_dir: Path, net: Net, mods: list[str],
              loader: str, body, counts: bool = True, log_extra=None) -> object:
    """Launches the server, runs one phase in it, stops it. Returns what the phase returned."""
    c.phase = phase
    for port in net.ports:
        if port_open(port):
            c.check("the ports of the server are free", False, f"something already listens on {port}: stop it first")
            return None
    say(f"--- {c.target} / {phase}: starting the server")
    server = Server(c.target, phase, command, cwd, run_dir, net)
    result = None
    stopped = False
    try:
        booted, why = server.wait_boot()
        if not c.check("server boots", booted, why):
            return None
        rcon = Rcon(net)
        try:
            result = body(server, rcon)
        except Exception as e:  # noqa: BLE001 (a broken connection or an unexpected answer is a failed run, not a crash)
            c.check("the phase ran to its end", False, repr(e))
        try:
            rcon.cmd("save-all flush")
            rcon.stop()
            stopped = True
        except Exception as e:  # noqa: BLE001 (the same: a failed check, and the run goes on)
            c.check("the server took the stop command", False, repr(e))
        rcon.close()
        if stopped:
            stopped = server.wait_exit(STOP_TIMEOUT)
            c.check("the server stops and its process exits", stopped, f"still running after {STOP_TIMEOUT} s")
        log_checks(c, server, mods, loader, counts)
        if log_extra is not None:
            log_extra(c, server)
    finally:
        if not stopped or server.alive():
            server.kill()
        server.close()
    return result


# -------------------------------------------------------------------- upgrade
#
# A world saved by a release must load on the current jars: only a MAJOR bump
# may break it (ADR-009). The world is built by the released jars, with the
# scenario of this file as it was at the release's tag; the built jars then
# load it and that same scenario's restart phase checks it. What the release
# promised after a restart is what must still hold after an update.

def release_scenario(ref: str):
    """This file as it was at a git ref, loaded as a module for its phases, with the modules beside it at
    that ref: a later version of them may place what the release did not have, or lack a name it imports."""
    def git(*args: str) -> bytes:
        done = subprocess.run(["git", "-C", str(REPO), *args], check=False, capture_output=True)
        if done.returncode != 0:
            raise SystemExit(f"git {' '.join(args)} failed (are the tags fetched?): "
                             + done.stderr.decode("utf-8", "replace").strip())
        return done.stdout

    folder = WORK / "fixtures" / ("scenario_" + re.sub(r"\W+", "_", ref))
    folder.mkdir(parents=True, exist_ok=True)
    files = [Path(line) for line in git("ls-tree", "--name-only", ref, "tools/acceptance/").decode().splitlines()
             if line.endswith(".py")]
    for file in files:
        (folder / file.name).write_bytes(git("show", f"{ref}:{file.as_posix()}"))
    # Its imports must find the release's modules, not today's, which are loaded under the same names.
    today = {file.stem: sys.modules.pop(file.stem) for file in files if file.stem in sys.modules}
    sys.path.insert(0, str(folder))
    importlib.invalidate_caches()  # the files were written a moment ago
    try:
        return importlib.import_module("server_acceptance")
    finally:
        sys.path.remove(str(folder))
        for file in files:
            sys.modules.pop(file.stem, None)
        sys.modules.update(today)


def run_upgrade(c: Checks, loader: str, v: dict, java: str) -> None:
    mods = ["krios_core", "krios_industry"]
    current = [mod_jar(mod, loader) for mod in mods]
    for release in v["upgrade"]["from"]:
        core, industry = release["core"], release["industry"]
        label = industry if core == industry else f"core-{core}-industry-{industry}"
        scenario = release_scenario(release.get("scenario", f"{RELEASE_TAGS['krios_industry']}/v{industry}"))

        # The release's world is built once and kept: delete its folder to build it again.
        fixture = WORK / "fixtures" / f"{loader}-core-{core}-industry-{industry}"
        xp_file = fixture / "xp.txt"
        if xp_file.is_file():
            say(f"--- {c.target}: the world of {label} is kept in {fixture.relative_to(REPO)}")
        else:
            released = [release_jar(v, "krios_core", loader, core), release_jar(v, "krios_industry", loader, industry)]
            run_dir, command = provision(c.target, loader, released, True, v, java)
            net = ensure_server_files(run_dir)
            fresh_world(run_dir, net.level)
            failed = len(c.failed)
            xp = run_phase(c, f"release-{label}", command, run_dir, run_dir, net, mods, loader,
                           lambda s, r, scenario=scenario: scenario.phase_build(c, s, r), counts=False)
            if not isinstance(xp, int) or len(c.failed) > failed:
                c.phase = f"upgrade-{label}"
                c.check("the upgrade phase ran", False, "skipped: the release did not build its world cleanly")
                continue
            if fixture.is_dir():
                shutil.rmtree(fixture)
            shutil.copytree(run_dir / net.level, fixture / "world")
            xp_file.write_text(f"{xp}\n", encoding="ascii")

        xp = int(xp_file.read_text(encoding="ascii").strip())
        run_dir, command = provision(c.target, loader, current, True, v, java)
        net = ensure_server_files(run_dir)
        fresh_world(run_dir, net.level)
        shutil.copytree(fixture / "world", run_dir / net.level)
        run_phase(c, f"upgrade-{label}", command, run_dir, run_dir, net, mods, loader,
                  lambda s, r, scenario=scenario, xp=xp: scenario.phase_verify(c, s, r, xp), log_extra=upgrade_log_checks)


def run_target(target: str, v: dict, java: str | None) -> Checks:
    c = Checks(target)
    say(f"\n=== {target}")
    if target in UPGRADE_TARGETS:
        run_upgrade(c, UPGRADE_TARGETS[target], v, java or "java")
        say(f"=== {target}: {len(c.rows)} checks, {len(c.failed)} failed")
        return c
    if target in DEV_TARGETS:
        loader, rel = DEV_TARGETS[target]
        cwd = MODS["krios_industry"]
        run_dir = cwd / rel
        mods = ["krios_core", "krios_industry"]
        command = gradle(cwd, f"{loader}:runServer", "--no-daemon", "-q")
        build, verify = phase_build, phase_verify
    else:
        if target in STORAGE_TARGETS:
            loader, mods = STORAGE_TARGETS[target], list(MODS)
            build, verify = phase_storage_build, phase_storage_verify
        elif target in PROD_TARGETS:
            loader, mods = PROD_TARGETS[target], ["krios_core", "krios_industry"]
            build, verify = phase_build, phase_verify
        else:
            loader, mods = CORE_TARGETS[target], ["krios_core"]
            build = None
        run_dir, command = provision(target, loader, [mod_jar(mod, loader) for mod in mods], build is not None, v,
                                     java or "java")
        cwd = run_dir
    net = ensure_server_files(run_dir)
    fresh_world(run_dir, net.level)
    if build is not None:
        kept = run_phase(c, "build", command, cwd, run_dir, net, mods, loader, lambda s, r: build(c, s, r))
        if isinstance(kept, int):
            run_phase(c, "restart", command, cwd, run_dir, net, mods, loader, lambda s, r: verify(c, s, r, kept))
        else:
            c.phase = "restart"
            c.check("the restart phase ran", False, "skipped: the build phase did not finish")
    else:
        run_phase(c, "core", command, cwd, run_dir, net, mods, loader, lambda s, r: phase_core(c, s, r))
    say(f"=== {target}: {len(c.rows)} checks, {len(c.failed)} failed")
    return c


def main() -> int:
    parser = argparse.ArgumentParser(description="Server acceptance tests for the Krios mods (see README.md).")
    parser.add_argument("targets", nargs="+", help="targets or groups: " + ", ".join([*GROUPS["all"], *GROUPS]))
    parser.add_argument("--build", action="store_true", help="run gradlew build in mods/core, mods/industry and mods/storage first")
    parser.add_argument("--released-industry", action="store_true",
                        help="Industry's published jar of its current version instead of the built one, in every "
                             "production target: what players run when a core goes out alone")
    parser.add_argument("--java", help="the java (or its JDK home) running the production servers; 21 or newer")
    parser.add_argument("--verbose", action="store_true", help="print the details of the passes too")
    args = parser.parse_args()
    Checks.verbose = args.verbose
    if args.released_industry:
        RELEASED.add("krios_industry")
        for loader in ("neoforge", "fabric"):
            mod_jar("krios_industry", loader)  # before the first target: a version with no release stops here
    for stream in (sys.stdout, sys.stderr):
        stream.reconfigure(encoding="utf-8", errors="replace")

    targets: list[str] = []
    for name in args.targets:
        expanded = GROUPS.get(name, [name])
        for target in expanded:
            if target not in GROUPS["all"]:
                parser.error(f"unknown target '{target}'")
            if target not in targets:
                targets.append(target)

    versions = load_versions()
    if args.build:
        build_mods()
    java = find_java(args.java) if any(t not in DEV_TARGETS for t in targets) else None

    results: list[Checks] = []
    try:
        for target in targets:
            results.append(run_target(target, versions, java))
    finally:
        leftovers = []
        for server in Server.launched:
            if server.alive():
                server.kill()
            if server.alive():
                leftovers.append(f"{server.target}: pid {server.server_pid or server.proc.pid} survived the kill")
        for port in sorted({port for server in Server.launched for port in server.net.ports}):
            if port_open(port):
                leftovers.append(f"port {port} is still open (pid {pid_listening(port)})")

    table = write_report(results, leftovers)
    say("\n" + table)
    for text in leftovers:
        say("LEFT BEHIND: " + text)
    failed = sum(len(c.failed) for c in results)
    say(f"\n{failed} failed check(s); report: {(WORK / 'report.md').relative_to(REPO)}")
    return 1 if failed or leftovers or len(results) < len(targets) else 0


if __name__ == "__main__":
    sys.exit(main())
