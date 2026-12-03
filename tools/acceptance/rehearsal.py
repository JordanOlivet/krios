"""Rehearsal's jar for a client acceptance run (ADR-048, see client_acceptance.py).

The jar is the release versions.toml pins, downloaded once under a name that carries
its version: no machine setting, and no jar that can be older than what the scenarios
are written against. A checkout's own build is taken only when the run names it, for a
Rehearsal change that is not released yet.
"""

import subprocess
import sys
import time
import urllib.error
from pathlib import Path

import server_acceptance as sa


def rehearsal_jar(versions: dict, loader: str, checkout: str | None) -> Path:
    """The jar a client run loads: the pinned release, or the build of the checkout given."""
    minecraft = versions["minecraft"]
    if checkout:
        return checkout_jar(Path(checkout), loader, minecraft)
    pinned = versions["rehearsal"]
    name = f"rehearsal-{loader}-{minecraft}-{pinned['version']}.jar"
    url = f"{pinned['releases']}/v{pinned['version']}/{name}"
    try:
        jar = sa.download(url, sa.WORK / "downloads" / name)
    except urllib.error.URLError as error:
        sys.exit(f"Rehearsal {pinned['version']} could not be fetched ({url}: {error}): "
                 "[rehearsal] of versions.toml must name a released version")
    print(f"Rehearsal {pinned['version']}: {jar.name}")
    return jar


def checkout_jar(checkout: Path, loader: str, minecraft: str) -> Path:
    """The newest jar of a checkout's output/, refused when the checkout's last commit is newer."""
    jars = sorted((checkout / "output").glob(f"rehearsal-{loader}-{minecraft}-*.jar"), key=lambda p: p.stat().st_mtime)
    if not jars:
        sys.exit(f"{checkout}/output has no rehearsal-{loader}-{minecraft} jar: run gradlew build there")
    jar = jars[-1]
    head = subprocess.run(["git", "-C", str(checkout), "log", "-1", "--format=%h %ct"],
                          check=False, capture_output=True, text=True)
    if head.returncode != 0:
        sys.exit(f"{checkout} is not a git checkout: {head.stderr.strip()}")
    commit, committed_at = head.stdout.split()
    built_at = jar.stat().st_mtime
    if built_at < int(committed_at):
        sys.exit(f"{jar} was built before the last commit of its checkout ({commit}): run gradlew build there")
    built = time.strftime("%Y-%m-%d %H:%M", time.localtime(built_at))
    print(f"Rehearsal from a checkout, not a release: {jar.name}, built {built}, HEAD {commit}")
    return jar
