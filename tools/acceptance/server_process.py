"""One launched Minecraft server: its ports, its log, its boot, its stop and its process tree."""

from __future__ import annotations

import os
import re
import signal
import socket
import subprocess
import time
from pathlib import Path
from typing import ClassVar

WORK = Path(__file__).resolve().parents[2] / "build" / "acceptance"
BOOT_TIMEOUT = 600
STOP_TIMEOUT = 120


def say(text: str = "") -> None:
    print(text, flush=True)


class Net:
    """What one server listens on, as its server.properties says."""

    def __init__(self, rcon_port: int, rcon_password: str, game_port: int, level: str):
        self.rcon_port = rcon_port
        self.rcon_password = rcon_password
        self.game_port = game_port
        self.level = level

    @property
    def ports(self) -> tuple[int, int]:
        return self.rcon_port, self.game_port


def port_open(port: int) -> bool:
    with socket.socket(socket.AF_INET, socket.SOCK_STREAM) as s:
        s.settimeout(1)
        return s.connect_ex(("127.0.0.1", port)) == 0


def pid_listening(port: int) -> int | None:
    """The process listening on a local TCP port, when the system can tell."""
    try:
        if os.name == "nt":
            # Bytes, and no state word: netstat's text follows the system language
            # and code page. A listening socket has no remote end.
            out = subprocess.run(["netstat", "-ano", "-p", "TCP"], check=False, capture_output=True).stdout
            for line in out.decode("ascii", "replace").splitlines():
                parts = line.split()
                if (len(parts) >= 5 and parts[0] == "TCP" and parts[1].endswith(f":{port}")
                        and parts[2] in ("0.0.0.0:0", "[::]:0")):
                    return int(parts[-1])
        else:
            out = subprocess.run(["ss", "-ltnpH", f"sport = :{port}"], check=False, capture_output=True).stdout.decode("utf-8", "replace")
            m = re.search(r"pid=(\d+)", out)
            if m:
                return int(m.group(1))
    except (OSError, ValueError):
        pass
    return None


def pid_alive(pid: int) -> bool:
    if os.name == "nt":
        out = subprocess.run(["tasklist", "/FI", f"PID eq {pid}", "/NH", "/FO", "CSV"], check=False, capture_output=True).stdout
        return f'"{pid}"' in out.decode("ascii", "replace")
    try:
        os.kill(pid, 0)
    except OSError:
        return False
    return True


class Server:
    """One launched server process: its log, its stop, its process tree."""
    launched: ClassVar[list[Server]] = []

    def __init__(self, target: str, phase: str, command: list[str], cwd: Path, run_dir: Path, net: Net):
        self.target = target
        self.run_dir = run_dir
        self.net = net
        self.log = run_dir / "logs" / "latest.log"
        self.server_pid: int | None = None
        (WORK / "logs").mkdir(parents=True, exist_ok=True)
        self.console = WORK / "logs" / f"{target}-{phase}.console.log"
        self.started = time.time()
        self._out = open(self.console, "wb")  # noqa: SIM115 (the server writes to it until stop() closes it)
        flags = {"creationflags": subprocess.CREATE_NEW_PROCESS_GROUP} if os.name == "nt" else {"start_new_session": True}
        self.proc = subprocess.Popen(command, cwd=cwd, stdout=self._out, stderr=subprocess.STDOUT,
                                     stdin=subprocess.DEVNULL, **flags)
        Server.launched.append(self)

    def log_text(self) -> str:
        # The previous run's log stays there until this run rewrites it.
        try:
            if self.log.stat().st_mtime < self.started - 2:
                return ""
            return self.log.read_text(encoding="utf-8", errors="replace")
        except OSError:
            return ""

    def console_tail(self, lines: int = 12) -> str:
        try:
            text = self.console.read_text(encoding="utf-8", errors="replace")
        except OSError:
            return ""
        return " | ".join(text.strip().splitlines()[-lines:])

    def wait_boot(self) -> tuple[bool, str]:
        deadline = self.started + BOOT_TIMEOUT
        while time.time() < deadline:
            text = self.log_text()
            if re.search(r"Done \(\d", text):
                self.server_pid = pid_listening(self.net.rcon_port) or pid_listening(self.net.game_port)
                return True, ""
            if "Failed to start" in text or "Crash report" in text or "crash-reports" in text:
                return False, "the log reports a failed start: " + self.console_tail()
            if self.proc.poll() is not None:
                return False, f"the process exited with code {self.proc.returncode}: " + self.console_tail()
            time.sleep(2)
        return False, f"no 'Done' line after {BOOT_TIMEOUT} s"

    def wait_exit(self, timeout: float) -> bool:
        deadline = time.time() + timeout
        while time.time() < deadline:
            gone = self.proc.poll() is not None and not any(port_open(port) for port in self.net.ports)
            if gone and (self.server_pid is None or not pid_alive(self.server_pid)):
                return True
            time.sleep(1)
        return False

    def kill(self) -> None:
        """Kills the whole tree: a dev server is a grandchild of the Gradle wrapper."""
        if os.name == "nt":
            if self.proc.poll() is None:
                subprocess.run(["taskkill", "/T", "/F", "/PID", str(self.proc.pid)], check=False, capture_output=True)
            if self.server_pid is not None and pid_alive(self.server_pid):
                subprocess.run(["taskkill", "/T", "/F", "/PID", str(self.server_pid)], check=False, capture_output=True)
        else:
            try:
                os.killpg(self.proc.pid, signal.SIGKILL)
            except OSError:
                pass
            if self.server_pid is not None and pid_alive(self.server_pid):
                try:
                    os.kill(self.server_pid, signal.SIGKILL)
                except OSError:
                    pass
        try:
            self.proc.wait(timeout=30)
        except subprocess.TimeoutExpired:
            pass

    def close(self) -> None:
        self._out.close()

    def alive(self) -> bool:
        return self.proc.poll() is None or (self.server_pid is not None and pid_alive(self.server_pid))
