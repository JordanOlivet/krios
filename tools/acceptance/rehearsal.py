"""Rehearsal's jar for a client acceptance run (ADR-048, see client_acceptance.py).

The jar is the release versions.toml pins, downloaded once under a name that carries
its version: no machine setting, and no jar that can be older than what the scenarios
are written against. A checkout's own build is taken only when the run names it, for a
Rehearsal change that is not released yet.
"""

import os
import subprocess
import sys
import time
import urllib.error
import zipfile
from pathlib import Path

from provisioning import download
from server_process import WORK


def rehearsal_jar(versions: dict, loader: str, checkout: str | None) -> Path:
    """The jar a client run loads: the pinned release, or the build of the checkout given."""
    minecraft = versions["minecraft"]
    if checkout:
        return checkout_jar(Path(checkout), loader, minecraft)
    pinned = versions["rehearsal"]
    name = f"rehearsal-{loader}-{minecraft}-{pinned['version']}.jar"
    url = f"{pinned['releases']}/v{pinned['version']}/{name}"
    try:
        jar = download(url, WORK / "downloads" / name)
    except OSError as error:
        # Only a 404 speaks of the pin; a refused connection or a timeout leaves it unjudged.
        missing = isinstance(error, urllib.error.HTTPError) and error.code == 404
        sys.exit(f"Rehearsal {pinned['version']}: {url}: {error}: "
                 + ("[rehearsal] of versions.toml must name a released version" if missing
                    else "the download failed, which says nothing of the pin"))
    if not zipfile.is_zipfile(jar):
        # A download cut short is a file like another for the cache: it would be kept, and
        # the game would fail on it at every run.
        jar.unlink()
        sys.exit(f"Rehearsal {pinned['version']}: {name} came incomplete and was removed: run again")
    print(f"Rehearsal {pinned['version']}: {jar.name}")
    return jar


def checkout_jar(checkout: Path, loader: str, minecraft: str) -> Path:
    """The newest jar of a checkout's output/. The run goes on with it, and says when a
    tracked file is newer: a refusal there could not be told from a build that had nothing
    to redo, which leaves the jar its date."""
    top = subprocess.run(["git", "-C", str(checkout), "rev-parse", "--show-toplevel", "--short", "HEAD"],
                         check=False, capture_output=True, text=True)
    if top.returncode != 0 or not os.path.samefile(top.stdout.splitlines()[0], checkout):
        sys.exit(f"--rehearsal-dir: {checkout} is not the root of a git checkout")
    commit = top.stdout.splitlines()[1]
    jars = sorted((checkout / "output").glob(f"rehearsal-{loader}-{minecraft}-*.jar"), key=lambda p: p.stat().st_mtime)
    if not jars:
        sys.exit(f"{checkout}/output has no rehearsal-{loader}-{minecraft} jar: run gradlew build there")
    jar = jars[-1]
    built_at = jar.stat().st_mtime
    built = time.strftime("%Y-%m-%d %H:%M", time.localtime(built_at))
    print(f"Rehearsal from a checkout, not a release: {jar.name}, built {built}, HEAD {commit}")
    tracked = subprocess.run(["git", "-C", str(checkout), "ls-files", "-z"], check=True, capture_output=True, text=True)
    newer = [name for name in tracked.stdout.split("\0")
             if name and (checkout / name).is_file() and (checkout / name).stat().st_mtime > built_at]
    if newer:
        print(f"WARNING: {len(newer)} tracked file(s) of that checkout changed after this jar was built "
              f"({', '.join(newer[:3])}{', ...' if len(newer) > 3 else ''}): it may not hold them, run gradlew build there")
    return jar
