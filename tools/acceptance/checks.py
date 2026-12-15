"""The PASS/FAIL lines of the server acceptance tool, and its report."""

from __future__ import annotations

import time
from typing import ClassVar

from server_process import WORK, say


class Checks:
    """The PASS/FAIL lines of one target."""
    verbose: ClassVar[bool] = False

    def __init__(self, target: str):
        self.target = target
        self.phase = ""
        self.rows: list[tuple[str, str, bool, str]] = []

    def check(self, name: str, ok: object, detail: object = "") -> bool:
        ok = bool(ok)
        detail = " ".join(str(detail).split())
        self.rows.append((self.phase, name, ok, detail))
        shown = f"  [{detail[:200]}]" if detail and (Checks.verbose or not ok) else ""
        say(f"{'PASS' if ok else 'FAIL'}  {self.phase}: {name}{shown}")
        return ok

    @property
    def failed(self) -> list[tuple[str, str, bool, str]]:
        return [row for row in self.rows if not row[2]]


def write_report(results: list[Checks], leftovers: list[str]) -> str:
    lines = ["| Target | Checks | Failed | Result |", "|---|---|---|---|"]
    for c in results:
        lines.append(f"| {c.target} | {len(c.rows)} | {len(c.failed)} | {'FAIL' if c.failed else 'pass'} |")
    table = "\n".join(lines)
    out = [f"# Server acceptance — {time.strftime('%Y-%m-%d %H:%M')}", "", table, ""]
    if leftovers:
        out += ["## Processes left behind", ""] + [f"- {text}" for text in leftovers] + [""]
    for c in results:
        if c.failed:
            out += [f"## {c.target}: failures", ""]
            out += [f"- **{phase}: {name}** — {detail or 'no detail'}" for phase, name, _, detail in c.failed]
            out.append("")
    WORK.mkdir(parents=True, exist_ok=True)
    (WORK / "report.md").write_text("\n".join(out), encoding="utf-8")
    return table
