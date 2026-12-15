"""What a server's log must show: every file the mods ship loaded, no error, no unknown id."""

from __future__ import annotations

import re
from typing import TYPE_CHECKING

from provisioning import MODS

if TYPE_CHECKING:
    from checks import Checks
    from server_process import Server

# What an unmodded Minecraft 1.21.1 server loads. Neither loader, JEI nor EMI
# adds to them; the mods' own counts are read from the repository.
VANILLA_RECIPES = 1290
VANILLA_ADVANCEMENTS = 1399


def shipped_count(mods: list[str], kind: str, loader: str) -> int:
    total = 0
    for mod in mods:
        for project in ("common", loader):
            data = MODS[mod] / project / "src" / "main" / "resources" / "data"
            for folder in data.glob(f"*/{kind}"):
                total += sum(1 for _ in folder.rglob("*.json"))
    return total


def log_checks(c: Checks, server: Server, mods: list[str], loader: str, counts: bool = True) -> None:
    """`counts` is off for a server running released jars: the files counted
    are the repository's, which may have gained some since."""
    text = server.log_text()
    for kind, word, vanilla in (("recipe", "recipes", VANILLA_RECIPES),
                                ("advancement", "advancements", VANILLA_ADVANCEMENTS)) if counts else ():
        want = vanilla + shipped_count(mods, kind, loader)
        got = re.findall(rf"Loaded (\d+) {word}", text)
        c.check(f"every {kind} file is loaded ({want})", bool(got) and int(got[-1]) == want,
                f"loaded={got[-1] if got else 'no such line'}, vanilla {vanilla} + {want - vanilla} shipped")
    bad = [line for line in text.splitlines()
           if re.search(r"/ERROR\]|\[(Server thread|main)/ERROR|Exception|Caused by|\tat io\.lakio", line)
           and "RCON" not in line]
    c.check("no error or exception in the server log", not bad, " | ".join(line[-160:] for line in bad[:4]))


def upgrade_log_checks(c: Checks, server: Server) -> None:
    """What a loader or the game says about an id it no longer knows is a
    warning or an error naming it; a healthy load names none."""
    bad = [line for line in server.log_text().splitlines()
           if re.search(r"/(WARN|ERROR)\]", line) and re.search(r"krios_\w+:\w", line)]
    c.check("no warning or error names a Krios id", not bad, " | ".join(line[-200:] for line in bad[:4]))
