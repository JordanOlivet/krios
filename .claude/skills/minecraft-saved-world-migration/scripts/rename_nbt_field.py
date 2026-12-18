"""Renames a TAG_Byte field in every chunk of the region files of a world copy.

Usage: uv run python rename_nbt_field.py <world dir> <old name> <new name>
Run it on a copy of the world only. The field keeps its value; only its name changes.
A chunk that would grow past its sectors stops the run instead of being moved.
"""
import sys
import zlib
from pathlib import Path


def header(name: str) -> bytes:
    """The tag header of a TAG_Byte called name: type 1, a 2-byte length, the name."""
    raw = name.encode("utf-8")
    return b"\x01" + len(raw).to_bytes(2, "big") + raw


def rename_in_chunk(data: bytearray, at: int, sectors: int, before: bytes, after: bytes) -> int:
    """Renames the header in one chunk; returns how many headers it changed."""
    size = int.from_bytes(data[at:at + 4], "big")
    if data[at + 4] != 2:
        raise SystemExit("not a zlib chunk")
    raw = zlib.decompress(bytes(data[at + 5:at + 4 + size]))
    hits = raw.count(before)
    if not hits:
        return 0
    packed = zlib.compress(raw.replace(before, after), 9)
    if len(packed) + 5 > sectors * 4096:
        raise SystemExit("the chunk grew past its sectors")
    data[at:at + 4] = (len(packed) + 1).to_bytes(4, "big")
    data[at + 5:at + 5 + len(packed)] = packed
    return hits


def main() -> None:
    world, old, new = Path(sys.argv[1]), sys.argv[2], sys.argv[3]
    before, after = header(old), header(new)
    for region in sorted((world / "region").glob("*.mca")):
        data = bytearray(region.read_bytes())
        if len(data) < 8192:
            continue
        changed = 0
        for i in range(1024):
            entry = int.from_bytes(data[4 * i:4 * i + 4], "big")
            if entry == 0:
                continue
            hits = rename_in_chunk(data, (entry >> 8) * 4096, entry & 0xFF, before, after)
            if hits:
                print(region.name, i, hits, "renamed")
                changed += hits
        if changed:
            region.write_bytes(data)


if __name__ == "__main__":
    main()
