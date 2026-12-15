"""The server a client run joins (client_acceptance.py --server local): the matching dev or production
server, started for the run, its player made an operator."""
from __future__ import annotations

import hashlib
import json
import re
import shutil
import sys
import uuid
from pathlib import Path

from client_prod import viewer_jars
from provisioning import (
    ensure_server_files,
    fresh_world,
    gradle,
    mod_jar,
    provision,
    write_ascii,
)
from rcon_client import Rcon
from server_process import STOP_TIMEOUT, Server, port_open

REPO = Path(__file__).resolve().parents[2]
# The player of every client the tool starts: NeoForge's dev name, set on the Fabric dev
# client and on the production one, so a server can make it an operator before it joins.
PLAYER = "Dev"


def offline_uuid(name: str) -> str:
    """The UUID an offline-mode server gives a player name (Java's nameUUIDFromBytes)."""
    digest = bytearray(hashlib.md5(("OfflinePlayer:" + name).encode("utf-8")).digest())
    digest[6] = (digest[6] & 0x0F) | 0x30
    digest[8] = (digest[8] & 0x3F) | 0x80
    return str(uuid.UUID(bytes=bytes(digest)))


def grant_operator(run_dir: Path) -> None:
    """Makes PLAYER an operator in ops.json before the server starts, by its offline UUID.

    Not `op Dev` over RCON: for a name the server has not seen, it asks Mojang and makes the
    real account of that name an operator; the offline client is then no operator, its
    commands fail, and the chat spam guard kicks it. Other entries are kept."""
    path = run_dir / "ops.json"
    try:
        ops = json.loads(path.read_text(encoding="utf-8")) if path.is_file() else []
    except json.JSONDecodeError:
        ops = []
    ops = [op for op in ops if str(op.get("name", "")).lower() != PLAYER.lower()]
    ops.append({"uuid": offline_uuid(PLAYER), "name": PLAYER, "level": 4, "bypassesPlayerLimit": False})
    write_ascii(path, json.dumps(ops, indent=2) + "\n")


def offline_mode(path: Path) -> None:
    """online-mode=false in a server.properties, every other line kept. ASCII, no BOM."""
    lines = [line for line in path.read_text(encoding="utf-8", errors="replace").splitlines()
             if line.split("=", 1)[0].strip() != "online-mode"]
    write_ascii(path, "\n".join(lines + ["online-mode=false"]).encode("ascii", "replace").decode("ascii") + "\n")


class LocalServer:
    """The server a --server local run joins: started, its player made an operator, stopped."""

    def __init__(self, mod_dir: Path, mods: list[str], loader: str, prod: bool, viewer: str, versions: dict,
                 java: str | None):
        self.loader = loader
        if prod:
            server_java = java.replace("javaw.exe", "java.exe") if java else "java"
            jars = [mod_jar(mod, loader) for mod in mods]
            self.run_dir, command = provision(f"{loader}-prod", loader, jars, False, versions, server_java)
            # The client's viewer on the server too (provision put Fabric API there already).
            for jar in viewer_jars(versions, loader, viewer):
                shutil.copyfile(jar, self.run_dir / "mods" / jar.name)
            cwd = self.run_dir
        else:
            self.run_dir = mod_dir / ("neoforge/run" if loader == "neoforge" else "fabric/runs/server")
            command = gradle(mod_dir, f"{loader}:runServer", "--no-daemon", "-q", f"-Pdev_recipe_viewer={viewer}")
            cwd = mod_dir
        self.net = ensure_server_files(self.run_dir)
        for port in self.net.ports:
            if port_open(port):
                sys.exit(f"something already listens on port {port}: stop it first")
        fresh_world(self.run_dir, self.net.level)
        # For the run only, put back by stop(): the player's operator entry, and offline mode
        # (the client has no Mojang session; a dev run dir may say online-mode=true).
        self.saved = {path: path.read_bytes() if path.is_file() else None
                      for path in (self.run_dir / "ops.json", self.run_dir / "server.properties")}
        grant_operator(self.run_dir)
        offline_mode(self.run_dir / "server.properties")
        target = f"client-{'prod' if prod else 'dev'}-{loader}"
        print(f"{target}: starting the server in {self.run_dir.relative_to(REPO)} ...")
        self.server = Server(target, "server", command, cwd, self.run_dir, self.net)
        booted, why = self.server.wait_boot()
        if not booted:
            self.stop()
            sys.exit(f"the server did not start: {why}")
        print(f"{target}: server up on port {self.net.game_port}")

    @property
    def address(self) -> str:
        return f"localhost:{self.net.game_port}"

    def errors(self) -> list[str]:
        return [line for line in self.server.log_text().splitlines()
                if re.search(r"/(ERROR|FATAL)\]|\tat io\.lakio", line)]

    def stop(self) -> None:
        stopped = False
        try:
            rcon = Rcon(self.net)
            rcon.stop()
            rcon.close()
            stopped = self.server.wait_exit(STOP_TIMEOUT)
        except Exception as e:  # noqa: BLE001 - any failure ends in the kill below
            print(f"the server did not take the stop command: {e!r}")
        if not stopped or self.server.alive():
            self.server.kill()
        self.server.close()
        for path, content in self.saved.items():
            if content is None:
                path.unlink(missing_ok=True)
            else:
                path.write_bytes(content)
