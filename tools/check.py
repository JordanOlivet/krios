# /// script
# requires-python = ">=3.11"
# dependencies = []
# ///
"""The project's check (ADR-045, ADR-046): what every commit passes, and what CI runs after the build.

    uv run tools/check.py                    # the check
    uv run tools/check.py --format           # apply the formatters (Java in both mods, Python)
    uv run tools/check.py --update-baseline  # after a listed file shrank: lower its entry

Six steps, all run even when one fails, so one run shows everything to fix: the asset
check, the file size ratchet, the ADR numbers, the Python format, and for core then for
Industry the Java format and the unit tests. Exit code 1 when a step failed.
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

# The Python formatter, pinned: another version may lay the same code out differently.
# Its settings are in ruff.toml.
RUFF = ["uvx", "ruff@0.17.6"]


def gradle(mod: str, *tasks: str) -> tuple[list[str], Path]:
    directory = REPO / "mods" / mod
    # Windows: by its full path, since cmd does not look in the current folder when
    # NoDefaultCurrentDirectoryInExePath is set (some shells set it). Elsewhere through sh:
    # the wrapper's executable bit is not set in every checkout.
    launcher = [str(directory / "gradlew.bat")] if os.name == "nt" else ["sh", "gradlew"]
    return [*launcher, *tasks, "--no-daemon"], directory


Step = tuple[str, list[str], Path]

# The Java format and the unit tests of a mod share one Gradle run: starting it is the slow part.
STEPS: list[Step] = [
    ("assets", ["uv", "run", "tools/check_assets.py"], REPO),
    ("file sizes", [*RATCHET, "sizes", "--baseline", BASELINE, *SOURCE_PATHSPECS], REPO),
    ("ADR numbers", [*RATCHET, "adr", "docs/adr"], REPO),
    ("format, Python", [*RUFF, "format", "--check", "."], REPO),
    ("format and unit tests, core", *gradle("core", "spotlessCheck", ":common:test")),
    ("format and unit tests, industry", *gradle("industry", "spotlessCheck", ":common:test")),
]

FORMAT_STEPS: list[Step] = [
    ("format, Python", [*RUFF, "format", "."], REPO),
    ("format, Java, core", *gradle("core", "spotlessApply")),
    ("format, Java, industry", *gradle("industry", "spotlessApply")),
]


def passed(command: list[str], directory: Path) -> bool:
    try:
        return subprocess.run(command, cwd=directory).returncode == 0
    except OSError as error:
        # A tool that is not installed (uv, sh) fails its step; the other steps still run.
        print(f"check: cannot start {command[0]}: {error}", flush=True)
        return False


def run(steps: list[Step]) -> int:
    failed = []
    for name, command, directory in steps:
        print(f"check: {name}...", flush=True)
        if not passed(command, directory):
            failed.append(name)
            print(f"check: {name} FAILED", flush=True)
    if failed:
        print(f"check: {len(failed)} of {len(steps)} steps failed: {', '.join(failed)}")
        return 1
    print(f"check: {len(steps)} steps passed")
    return 0


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    mode = parser.add_mutually_exclusive_group()
    mode.add_argument("--format", action="store_true", help="apply the formatters instead of checking")
    mode.add_argument(
        "--update-baseline",
        action="store_true",
        help="lower and remove baseline entries; never adds or raises one",
    )
    arguments = parser.parse_args()

    if arguments.update_baseline:
        update = [*RATCHET, "sizes", "--baseline", BASELINE, "--update", *SOURCE_PATHSPECS]
        return subprocess.run(update, cwd=REPO).returncode
    return run(FORMAT_STEPS if arguments.format else STEPS)


if __name__ == "__main__":
    sys.exit(main())
