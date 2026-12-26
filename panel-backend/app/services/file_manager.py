"""
File manager service: list/read/write files inside a server's mounted data
directory, with strict path-traversal protection.

Every path the caller supplies is resolved relative to the server's data
root and then checked with os.path.commonpath to guarantee the resolved,
real (symlink-free) path is still inside that root before any filesystem
operation is performed.
"""
from __future__ import annotations

import os

from app.core.config import settings


class PathTraversalError(Exception):
    pass


def _server_root(server_id: int) -> str:
    root = os.path.abspath(os.path.join(settings.servers_data_dir, str(server_id)))
    os.makedirs(root, exist_ok=True)
    return root


def safe_resolve(server_id: int, relative_path: str) -> str:
    """Resolves `relative_path` under the server's root, raising
    PathTraversalError if the result would escape that root."""
    root = _server_root(server_id)
    # Strip any leading slashes so os.path.join cannot treat it as absolute.
    cleaned = relative_path.lstrip("/\\")
    candidate = os.path.abspath(os.path.join(root, cleaned))
    real_root = os.path.realpath(root)
    real_candidate = os.path.realpath(candidate)
    if os.path.commonpath([real_root, real_candidate]) != real_root:
        raise PathTraversalError(f"Path escapes server root: {relative_path}")
    return candidate


def list_dir(server_id: int, relative_path: str = ""):
    target = safe_resolve(server_id, relative_path)
    if not os.path.isdir(target):
        raise FileNotFoundError(f"Not a directory: {relative_path}")
    entries = []
    for entry in sorted(os.scandir(target), key=lambda e: (not e.is_dir(), e.name.lower())):
        entries.append(
            {
                "name": entry.name,
                "path": os.path.join(relative_path, entry.name).replace("\\", "/"),
                "is_dir": entry.is_dir(),
                "size": None if entry.is_dir() else entry.stat().st_size,
            }
        )
    return entries


MAX_READ_BYTES = 2 * 1024 * 1024  # 2 MB guard so the API never dumps huge binaries


def read_file(server_id: int, relative_path: str) -> str:
    target = safe_resolve(server_id, relative_path)
    if not os.path.isfile(target):
        raise FileNotFoundError(f"Not a file: {relative_path}")
    size = os.path.getsize(target)
    if size > MAX_READ_BYTES:
        raise ValueError(f"File too large to read via API ({size} bytes, limit {MAX_READ_BYTES})")
    with open(target, "r", encoding="utf-8", errors="replace") as fh:
        return fh.read()


def write_file(server_id: int, relative_path: str, content: str) -> None:
    target = safe_resolve(server_id, relative_path)
    os.makedirs(os.path.dirname(target), exist_ok=True)
    with open(target, "w", encoding="utf-8") as fh:
        fh.write(content)


def delete_file(server_id: int, relative_path: str) -> None:
    target = safe_resolve(server_id, relative_path)
    if os.path.isdir(target):
        os.rmdir(target)  # only empty dirs, intentionally conservative
    elif os.path.isfile(target):
        os.remove(target)
    else:
        raise FileNotFoundError(f"Not found: {relative_path}")
