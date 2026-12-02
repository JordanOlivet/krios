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
    # Krios binds no key by default: the scenarios press this one to move the Calibrator's hint.
    "key_key.krios_core.calibrator_hint": "key.keyboard.h",
}

# The data version of the game the suite runs (1.21.1), for an options.txt the tool creates.
OPTIONS_DATA_VERSION = 3955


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
    # A file with no version is read as one from before 1.13, where a key is a number:
    # the key line above then fails the whole load, and every option falls back to its default.
    if not any(line.startswith("version:") for line in out):
        out.insert(0, f"version:{OPTIONS_DATA_VERSION}")
    file.write_text("\n".join(out) + "\n", encoding="ascii", newline="\n")
