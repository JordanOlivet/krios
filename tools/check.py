# /// script
# requires-python = ">=3.11"
# dependencies = []
# ///
"""The project's check (ADR-045 to ADR-047): what every commit passes, and what CI runs after the build.

    uv run tools/check.py                    # the check
    uv run tools/check.py --fix-whitespace   # repair what the white space step reports
    uv run tools/check.py --update-baseline  # after a listed file shrank: lower its entry

Nine steps, all run even when one fails, so one run shows everything to fix: the asset
check, the file size ratchet, the ADR numbers, the white space hygiene, the roadmap, the static
analysis of the Python tools, and the unit tests of core, of Industry and of Storage, whose
compilation runs the static analysis of the Java code. Exit code 1 when a step failed.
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
RATCHET_COMMIT = "d882ea5f6681fc2729d9cd257b9eb30283b76ab2"  # its tag v1.0.21
RATCHET = ["uvx", "--from", f"git+https://github.com/JordanOlivet/ci-workflows@{RATCHET_COMMIT}", "ratchet"]
BASELINE = "ratchet-baseline.txt"
# The source files held to the 600-line threshold. The check and the update share this list:
# an update with a pathspec missing would drop the entries it no longer matches.
SOURCE_PATHSPECS = ["*.java", "*.gradle", "*.py", "*.sh", "*.bat"]
# White space hygiene (no layout formatter, ADR-046) covers the same files, the pristine
# template left as its authors wrote it.
WHITESPACE_PATHSPECS = [*SOURCE_PATHSPECS, ":!templates/"]
# Static analysis of the Python tools (ADR-047), its files in ruff.toml. Pinned: a newer ruff
# can add rules that fail the check. The Java code's is Error Prone, in the mods' builds.
RUFF = ["uvx", "ruff@0.17.6"]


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
    ("white space", [*RATCHET, "whitespace", *WHITESPACE_PATHSPECS], REPO),
    ("roadmap", [*RATCHET, "roadmap", "docs/ROADMAP.md"], REPO),
    ("Python analysis", [*RUFF, "check", "."], REPO),
    ("Java analysis and unit tests, core", *gradle("core", ":common:test")),
    ("Java analysis and unit tests, industry", *gradle("industry", ":common:test")),
    # Without Industry beside it (mods/storage/settings.gradle): this step needs Core only.
    ("Java analysis and unit tests, storage", *gradle("storage", ":common:test", "-Pdev_industry=false")),
]


def passed(command: list[str], directory: Path) -> bool:
    try:
        return subprocess.run(command, check=False, cwd=directory).returncode == 0
    except OSError as error:
        # A tool that is not installed (uv, sh) fails its step; the other steps still run.
        print(f"check: cannot start {command[0]}: {error}", flush=True)
        return False


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    mode = parser.add_mutually_exclusive_group()
    mode.add_argument("--fix-whitespace", action="store_true", help="repair trailing white space, indentation tabs and missing final newlines")
    mode.add_argument("--update-baseline", action="store_true", help="lower and remove baseline entries; never adds or raises one")
    arguments = parser.parse_args()

    if arguments.fix_whitespace:
        return 0 if passed([*RATCHET, "whitespace", "--fix", *WHITESPACE_PATHSPECS], REPO) else 1
    if arguments.update_baseline:
        return 0 if passed([*RATCHET, "sizes", "--baseline", BASELINE, "--update", *SOURCE_PATHSPECS], REPO) else 1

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
