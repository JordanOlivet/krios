"""Rehearsal's jar for a client acceptance run (see client_acceptance.py)."""

import sys
from pathlib import Path

REPO = Path(__file__).resolve().parents[2]


def local_property(key: str) -> str | None:
    """A key of the repository's local.properties (gitignored, machine paths)."""
    file = REPO / "local.properties"
    if not file.exists():
        return None
    for line in file.read_text(encoding="utf-8").splitlines():
        if line.strip().startswith(key + "="):
            return line.split("=", 1)[1].strip()
    return None


def rehearsal_jar(loader: str) -> Path:
    checkout = local_property("rehearsal.dir")
    if not checkout:
        sys.exit("local.properties must name a Rehearsal checkout: rehearsal.dir=<path> (see local.properties.example)")
    jars = sorted(Path(checkout, "output").glob(f"rehearsal-{loader}-1.21.1-*.jar"), key=lambda p: p.stat().st_mtime)
    if not jars:
        sys.exit(f"{checkout}/output has no rehearsal-{loader}-1.21.1 jar: run gradlew build there")
    return jars[-1]
