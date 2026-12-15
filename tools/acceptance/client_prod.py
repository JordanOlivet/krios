"""The production client of the client tool: the Java it runs on, and portablemc, which installs and
launches the pinned game and loader with the built jars (client_acceptance.py --prod)."""
from __future__ import annotations

import os
import shutil
import subprocess
import sys
from pathlib import Path

from provisioning import java_major, third_parties

REPO = Path(__file__).resolve().parents[2]
PROD = REPO / "build" / "acceptance" / "client-prod"
WINDOWS = os.name == "nt"


def viewer_jars(versions: dict, loader: str, viewer: str) -> list[Path]:
    """The pinned third-party jars a production game of that viewer loads (Fabric API on Fabric)."""
    keep = []
    for jar in third_parties(versions, loader, viewer != "none"):
        name = jar.name
        if (name.startswith("fabric-api-")
                or (viewer in ("jei", "both") and name.startswith(("jei-", "mezz_config")))
                or (viewer in ("emi", "both") and name.startswith("emi-"))):
            keep.append(jar)
    return keep


def client_java(explicit: str | None) -> str:
    """Java 21+ for the production client; javaw on Windows, so no console window opens."""
    java = explicit or (str(Path(os.environ["JAVA_HOME"]) / "bin" / "java") if os.environ.get("JAVA_HOME") else
                        shutil.which("java") or "java")
    if Path(java).is_dir():
        java = str(Path(java) / "bin" / "java")
    if WINDOWS:
        javaw = Path(java).with_name("javaw.exe")
        if javaw.is_file():
            java = str(javaw)
    major, found = java_major(java.replace("javaw.exe", "java.exe"))
    if major < 21:
        sys.exit(f"the production client needs Java 21 or newer; {java} is: {found}. Pass --java <path>.")
    return java


def portablemc(loader: str) -> list[str]:
    # portablemc 5 rewrote its command line: pinned to the 4 series. Its own folders:
    # the launcher's (versions, libraries, assets) and the game's.
    return ["uvx", "--from", "portablemc<5", "portablemc", "--main-dir", str(PROD / "launcher"),
            "--work-dir", str(PROD / loader), "--output", "human"]


def game_version(versions: dict, loader: str) -> str:
    if loader == "neoforge":
        return f"neoforge:{versions['neoforge']['version']}"
    return f"fabric:{versions['minecraft']}:{versions['fabric']['loader']}"


def install_prod(loader: str, versions: dict, java: str) -> None:
    """Downloads the game and the loader once, outside a run's timeout (a dry start)."""
    log = PROD / f"install-{loader}.log"
    log.parent.mkdir(parents=True, exist_ok=True)
    print(f"Installing {game_version(versions, loader)} for the production client (once; see {log}) ...")
    with log.open("w", encoding="utf-8") as sink:
        done = subprocess.run([*portablemc(loader), "start", "--dry", game_version(versions, loader), "--jvm", java],
                              check=False, stdout=sink, stderr=subprocess.STDOUT, stdin=subprocess.DEVNULL)
    if done.returncode != 0:
        sys.exit(f"portablemc could not install {game_version(versions, loader)}: see {log}")
