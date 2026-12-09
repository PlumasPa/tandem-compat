#!/usr/bin/env python3
"""Tiny RCON client for the tandem dev server (127.0.0.1:25585, tandem-test)."""
from __future__ import annotations

import socket
import struct
import sys


class Rcon:
    def __init__(self, host="127.0.0.1", port=25585, password="tandem-test"):
        self.s = socket.create_connection((host, port), timeout=30)
        self.i = 0
        self._send(3, password)
        self._recv()

    def _send(self, typ, body):
        self.i += 1
        data = struct.pack("<ii", self.i, typ) + body.encode("utf-8") + b"\x00\x00"
        self.s.sendall(struct.pack("<i", len(data)) + data)
        return self.i

    def _recv(self):
        raw = self._read(4)
        (ln,) = struct.unpack("<i", raw)
        data = self._read(ln)
        rid, typ = struct.unpack("<ii", data[:8])
        return rid, typ, data[8:-2].decode("utf-8", "replace")

    def _read(self, n):
        buf = b""
        while len(buf) < n:
            chunk = self.s.recv(n - len(buf))
            if not chunk:
                raise OSError("rcon closed")
            buf += chunk
        return buf

    def cmd(self, command):
        self._send(2, command)
        _, _, out = self._recv()
        return out

    def close(self):
        try:
            self.s.close()
        except Exception:
            pass


if __name__ == "__main__":
    rc = Rcon()
    for c in sys.argv[1:]:
        print(f"$ {c}\n{rc.cmd(c)}")
    rc.close()
