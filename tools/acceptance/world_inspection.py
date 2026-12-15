"""Reading a server's world back over RCON, and passing time in it: what the server scenarios share.

The upgrade targets of later releases load server_acceptance.py as it was at a release's tag, and that
file imports this one, and the other modules beside it, as they are today: keep the names and the
signatures its phases use."""

from __future__ import annotations

import re
import time
from typing import TYPE_CHECKING

if TYPE_CHECKING:
    from rcon_client import Rcon
    from server_process import Server

SPRINT_TIMEOUT = 300


def number(text: str, default: int = 0) -> int:
    m = re.search(r"(-?\d+)\s*$", text.strip().rstrip("bsLdf"))
    return int(m.group(1)) if m else default


def block_data(r: Rcon, pos: str, path: str) -> str:
    out = r.cmd(f"data get block {pos} {path}")
    return out.split("data:", 1)[1].strip() if "data:" in out else out.strip()


def item_count(items: str, item_id: str) -> int:
    """Total count of one item in an `Items` NBT list as `data get` prints it."""
    total = 0
    for entry in re.findall(r"\{[^{}]*\}", items):
        if f'id: "{item_id}"' in entry:
            m = re.search(r"count: (\d+)", entry)
            total += int(m.group(1)) if m else 1
    return total


def count_filled(out: str) -> int:
    m = re.search(r"filled (\d+) block", out)
    return int(m.group(1)) if m else 0


def entity_count(r: Rcon, selector: str) -> int:
    m = re.search(r"count: (\d+)", r.cmd(f"execute if entity {selector}"))
    return int(m.group(1)) if m else 0


def wait_loaded(r: Rcon, positions: tuple[str, ...], timeout: float = 90) -> bool:
    """Waits until the chunks at these positions tick entities. A chunk that was
    force-loaded a moment ago takes blocks at once, but an entity summoned
    into it stays invisible to selectors until it gets there."""
    deadline = time.time() + timeout
    while time.time() < deadline:
        if all("passed" in r.cmd(f"execute if loaded {pos}") for pos in positions):
            return True
        time.sleep(0.5)
    return False


def sprint(server: Server, r: Rcon, ticks: int) -> bool:
    seen = server.log_text().count("Sprint completed")
    r.cmd(f"tick sprint {ticks}")
    deadline = time.time() + SPRINT_TIMEOUT
    while time.time() < deadline:
        if server.log_text().count("Sprint completed") > seen:
            return True
        time.sleep(1)
    return False
