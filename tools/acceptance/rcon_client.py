"""One RCON connection to a Minecraft server, with whole answers to long commands."""

from __future__ import annotations

import socket
import struct
import time
from typing import TYPE_CHECKING

if TYPE_CHECKING:
    from server_process import Net


class Rcon:
    def __init__(self, net: Net) -> None:
        last: Exception | None = None
        for _ in range(20):
            try:
                self.sock = socket.create_connection(("127.0.0.1", net.rcon_port), timeout=120)
                break
            except OSError as e:  # the listener opens a moment after the "Done" line
                last = e
                time.sleep(1)
        else:
            raise ConnectionError(f"RCON port {net.rcon_port} never opened: {last}")
        self.next_id = 100
        self._send(1, 3, net.rcon_password)
        req_id, _ = self._recv()
        if req_id == -1:
            raise ConnectionError("RCON refused the password")

    def _send(self, req_id: int, ptype: int, body: str) -> None:
        payload = struct.pack("<ii", req_id, ptype) + body.encode("utf-8") + b"\x00\x00"
        self.sock.sendall(struct.pack("<i", len(payload)) + payload)

    def _read(self, n: int) -> bytes:
        data = b""
        while len(data) < n:
            chunk = self.sock.recv(n - len(data))
            if not chunk:
                raise ConnectionError("RCON closed the connection")
            data += chunk
        return data

    def _recv(self) -> tuple[int, str]:
        (length,) = struct.unpack("<i", self._read(4))
        data = self._read(length)
        req_id, _ = struct.unpack("<ii", data[:8])
        return req_id, data[8:-2].decode("utf-8", "replace")

    def cmd(self, command: str) -> str:
        """Runs one command and returns its whole answer.

        A long answer comes in several packets, so a sentinel command marks
        its end. The sentinel is only sent once the first packet of the
        answer is back: the vanilla RCON server reads one packet per socket
        read and drops (or chokes on) whatever arrives glued to it.
        """
        cid = self.next_id
        self.next_id += 2
        self._send(cid, 2, command)
        rid, out = self._recv()
        while rid != cid:
            rid, out = self._recv()
        self._send(cid + 1, 2, "list")
        while True:
            rid, body = self._recv()
            if rid == cid + 1:
                return out
            if rid == cid:
                out += body

    def stop(self) -> None:
        """Asks the server to stop; no answer is waited for."""
        self._send(self.next_id, 2, "stop")
        self.next_id += 2

    def close(self) -> None:
        try:
            self.sock.close()
        except OSError:
            pass
