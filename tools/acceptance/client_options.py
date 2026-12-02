"""The options.txt of a client acceptance run (see client_acceptance.py)."""
from __future__ import annotations

from pathlib import Path

# What a quiet, unattended client needs in options.txt. guiScale 2 on the
# 1280x720 window the run asks for gives a 640x360 GUI: a terminal (256 wide)
# with its annex panels on both sides fits, and so does a recipe viewer's list.
OPTIONS = {
    "soundCategory_master": "0.0",
    "onboardAccessibility": "false",
    "pauseOnLostFocus": "false",
    "skipMultiplayerWarning": "true",
    "tutorialStep": "none",
    "narrator": "0",
    "guiScale": "2",
}


def write_options(run_dir: Path) -> None:
    """Sets OPTIONS in the run dir's options.txt, keeping every other line. ASCII, no BOM."""
    file = run_dir / "options.txt"
    lines = file.read_text(encoding="utf-8").splitlines() if file.exists() else []
    seen: set[str] = set()
    out = []
    for line in lines:
        key = line.split(":", 1)[0]
        if key in OPTIONS:
            out.append(f"{key}:{OPTIONS[key]}")
            seen.add(key)
        else:
            out.append(line)
    out += [f"{key}:{value}" for key, value in OPTIONS.items() if key not in seen]
    file.write_text("\n".join(out) + "\n", encoding="ascii", newline="\n")
