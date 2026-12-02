# /// script
# requires-python = ">=3.11"
# dependencies = []
# ///
"""The project's check (ADR-045): what every commit passes, and what CI runs after the build.

    uv run tools/check.py                    # the check
    uv run tools/check.py --update-baseline  # after a listed file shrank: lower its entry

Five steps, all run even when one fails, so one run shows everything to fix: the asset
check, the file size ratchet, the ADR numbers, and the unit tests of core and of Industry.
Exit code 1 when a step failed.
"""

from __future__ import annotations

import argparse
import os
import subprocess
import sys
from pathlib import Path

REPO = Path(__file__).resolve().parents[1]

# The ratchet comes from the shared CI workflows repository through uv, pinned to a commit, so
# a run needs the network only until uv has cached it.
RATCHET_COMMIT = "340bbf3e60f1d66212af3b55dd8c477b22132969"  # its tag v1.0.19
RATCHET = ["uvx", "--from", f"git+https://github.com/JordanOlivet/ci-workflows@{RATCHET_COMMIT}", "ratchet"]
BASELINE = "ratchet-baseline.txt"
# The source files held to the 600-line threshold. The check and the update share this list:
# an update with a pathspec missing would drop the entries it no longer matches.
SOURCE_PATHSPECS = ["*.java", "*.gradle", "*.py", "*.sh", "*.bat"]


def gradle(mod: str, *tasks: str) -> tuple[list[str], Path]:
    directory = REPO / "mods" / mod
    # Windows: by its full path, since cmd does not look in the current folder when
    # NoDefaultCurrentDirectoryInExePath is set (some shells set it). Elsewhere through sh:
    # the wrapper's executable bit is not set in every checkout.
    launcher = [str(directory / "gradlew.bat")] if os.name == "nt" else ["sh", "gradlew"]
    return [*launcher, *tasks, "--no-daemon"], directory


STEPS: list[tuple[str, list[str], Path]] = [
    ("assets", ["uv", "run", "tools/check_assets.py"], REPO),
    ("file sizes", [*RATCHET, "sizes", "--baseline", BASELINE, *SOURCE_PATHSPECS], REPO),
    ("ADR numbers", [*RATCHET, "adr", "docs/adr"], REPO),
    ("unit tests, core", *gradle("core", ":common:test")),
    ("unit tests, industry", *gradle("industry", ":common:test")),
]


def passed(command: list[str], directory: Path) -> bool:
    try:
        return subprocess.run(command, cwd=directory).returncode == 0
    except OSError as error:
        # A tool that is not installed (uv, sh) fails its step; the other steps still run.
        print(f"check: cannot start {command[0]}: {error}", flush=True)
        return False


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument(
        "--update-baseline", action="store_true", help="lower and remove baseline entries; never adds or raises one"
    )
    arguments = parser.parse_args()

    if arguments.update_baseline:
        return subprocess.run(
            [*RATCHET, "sizes", "--baseline", BASELINE, "--update", *SOURCE_PATHSPECS], cwd=REPO
        ).returncode

    failed = []
    for name, command, directory in STEPS:
        print(f"check: {name}...", flush=True)
        if not passed(command, directory):
            failed.append(name)
            print(f"check: {name} FAILED", flush=True)
    if failed:
        print(f"check: {len(failed)} of {len(STEPS)} steps failed: {', '.join(failed)}")
        return 1
    print(f"check: {len(STEPS)} steps passed")
    return 0


if __name__ == "__main__":
    sys.exit(main())
