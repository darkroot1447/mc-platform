"""
Minimal implementation of the Minecraft RCON protocol (Source RCON).

Spec reference: https://wiki.vg/RCON

Packet format (little-endian):
    int32 length      (of the rest of the packet, not including itself)
    int32 request_id
    int32 type         (3 = SERVERDATA_AUTH, 2 = SERVERDATA_EXECCOMMAND,
                         0 = SERVERDATA_RESPONSE_VALUE,
                         2 = SERVERDATA_AUTH_RESPONSE, reuses type 2)
    bytes body         (null-terminated)
    byte  pad           (extra null terminator)

We implement just enough of this to authenticate once and send/execute
commands over a persistent TCP socket, which is all the panel backend needs
to relay admin commands and poll the core-plugin's data-bridge commands
(papi-balance / papi-online / papi-playtime — see core-plugin/README.md).
"""
from __future__ import annotations

import socket
import struct
from dataclasses import dataclass

SERVERDATA_AUTH = 3
SERVERDATA_AUTH_RESPONSE = 2
SERVERDATA_EXECCOMMAND = 2
SERVERDATA_RESPONSE_VALUE = 0


class RconError(Exception):
    pass


class RconAuthError(RconError):
    pass


@dataclass
class RconPacket:
    request_id: int
    type_: int
    body: str


def _pack(request_id: int, type_: int, body: str) -> bytes:
    payload = struct.pack("<ii", request_id, type_) + body.encode("utf-8") + b"\x00\x00"
    return struct.pack("<i", len(payload)) + payload


def _unpack(sock: socket.socket) -> RconPacket:
    raw_len = _recv_exact(sock, 4)
    (length,) = struct.unpack("<i", raw_len)
    payload = _recv_exact(sock, length)
    request_id, type_ = struct.unpack("<ii", payload[:8])
    body = payload[8:-2].decode("utf-8", errors="replace")
    return RconPacket(request_id=request_id, type_=type_, body=body)


def _recv_exact(sock: socket.socket, n: int) -> bytes:
    buf = b""
    while len(buf) < n:
        chunk = sock.recv(n - len(buf))
        if not chunk:
            raise RconError("Connection closed while reading from RCON socket")
        buf += chunk
    return buf


class RconClient:
    """A small synchronous RCON client with context-manager support.

    Usage:
        with RconClient(host, port, password) as rcon:
            response = rcon.command("papi-online")
    """

    def __init__(self, host: str, port: int, password: str, timeout: float = 5.0):
        self.host = host
        self.port = port
        self.password = password
        self.timeout = timeout
        self._sock: socket.socket | None = None
        self._next_id = 1

    def connect(self) -> None:
        self._sock = socket.create_connection((self.host, self.port), timeout=self.timeout)
        self._authenticate()

    def _authenticate(self) -> None:
        assert self._sock is not None
        req_id = self._next_request_id()
        self._sock.sendall(_pack(req_id, SERVERDATA_AUTH, self.password))
        # The server may send an empty SERVERDATA_RESPONSE_VALUE before the
        # actual SERVERDATA_AUTH_RESPONSE packet; read until we get the auth ack.
        packet = _unpack(self._sock)
        if packet.type_ == SERVERDATA_RESPONSE_VALUE:
            packet = _unpack(self._sock)
        if packet.request_id == -1:
            raise RconAuthError("RCON authentication failed: invalid password")

    def command(self, cmd: str) -> str:
        if self._sock is None:
            raise RconError("Not connected. Call connect() first (or use as a context manager).")
        req_id = self._next_request_id()
        self._sock.sendall(_pack(req_id, SERVERDATA_EXECCOMMAND, cmd))
        packet = _unpack(self._sock)
        return packet.body

    def _next_request_id(self) -> int:
        self._next_id += 1
        return self._next_id

    def close(self) -> None:
        if self._sock is not None:
            try:
                self._sock.close()
            finally:
                self._sock = None

    def __enter__(self) -> "RconClient":
        self.connect()
        return self

    def __exit__(self, exc_type, exc_val, exc_tb) -> None:
        self.close()


# ---------------------------------------------------------------------------
# Parsers for the core-plugin's data-bridge command output
# (see core-plugin/README.md "RCON data bridge" section for the exact format)
# ---------------------------------------------------------------------------

def parse_player_data(line: str) -> dict | None:
    """Parses `PLAYER_DATA|<uuid>|<username>|<balance>|<playtime_minutes>`."""
    parts = line.strip().split("|")
    if len(parts) != 5 or parts[0] != "PLAYER_DATA":
        return None
    return {
        "uuid": parts[1],
        "username": parts[2],
        "balance": float(parts[3]),
        "playtime_minutes": int(parts[4]),
    }


def parse_online_list(line: str) -> dict | None:
    """Parses `ONLINE_LIST|<count>|<name1,name2,...>`."""
    parts = line.strip().split("|")
    if len(parts) != 3 or parts[0] != "ONLINE_LIST":
        return None
    names = [n for n in parts[2].split(",") if n]
    return {"count": int(parts[1]), "players": names}


def parse_playtime(line: str) -> dict | None:
    """Parses `PLAYTIME|<uuid>|<username>|<playtime_minutes>`."""
    parts = line.strip().split("|")
    if len(parts) != 4 or parts[0] != "PLAYTIME":
        return None
    return {"uuid": parts[1], "username": parts[2], "playtime_minutes": int(parts[3])}
