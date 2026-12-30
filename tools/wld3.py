"""Reader for WildTangent WLD3 container files used by Dark Orbit (2001).

The WLD3 format ("WLD3.dat WildTangent 3D 300 Compressed and Patented") wraps an
asset in a small text header plus a header table.  The header table is used to
derive an XOR key table which decrypts the payload that follows.  Payloads are
either raw files (PNG, JPEG, MIDI) or Microsoft cabinet (MSCF) archives that
hold the real asset.

This is a clean-room Python implementation based on the format description
published with the WTExtractor project (diamondman/WTExtractor, libwld3).
"""
from __future__ import annotations

import datetime
import io
import struct
import uuid
from dataclasses import dataclass, field
from typing import Dict, List, Optional, Tuple

MAGIC_LINE = "WildTangent 3D 300 Compressed and Patented\r\n"

# base type in the WLD3 header -> (encryption class, default output extension)
TYPE_INFO: Dict[str, Tuple[str, str]] = {
    "png": ("media", "png"),
    "jpg": ("media", "jpg"),
    "wav": ("media", "wav"),
    "mid": ("media", "mid"),
    "rmi": ("media", "rmi"),
    "cab": ("media", "cab"),
    "tmp": ("media", "bin"),
    "wt": ("model", "pwt"),
    "cfg": ("data", "cfg"),
    "dat": ("data", "dat"),
    "ini": ("data", "ini"),
    "txt": ("data", "txt"),
}

FIELD_NAMES = [
    "copyright", "created", "valid_from", "expires", "wt_uuid", "resource_uuid",
    "license", "body_marker", "encode_type",
]


class Wld3Error(Exception):
    pass


@dataclass
class Wld3File:
    base_type: str
    out_ext: str
    comment: str
    fields: Dict[str, object]
    urls: List[str]
    payload: bytes
    encode_version: int


class _Reader:
    def __init__(self, data: bytes):
        self.data = data
        self.pos = 0

    def read(self, n: int) -> bytes:
        if self.pos + n > len(self.data):
            raise Wld3Error("unexpected end of file")
        out = self.data[self.pos:self.pos + n]
        self.pos += n
        return out

    def read_u8(self) -> int:
        return self.read(1)[0]

    def readline(self) -> bytes:
        nl = self.data.find(b"\n", self.pos)
        if nl < 0:
            raise Wld3Error("unexpected end of header")
        out = self.data[self.pos:nl + 1]
        self.pos = nl + 1
        return out


def _rev_offset(value: int, offset: int) -> int:
    tmp = value - offset
    return 256 - tmp if tmp < 0 else tmp


def _hash_byte(raw_fields: List[bytes], model_class: bool) -> int:
    maxlen = max(len(f) for f in raw_fields)
    enc = 0
    for i, data in enumerate(raw_fields):
        if maxlen <= 0 or len(data) < 1:
            continue
        if model_class:
            for j in range(maxlen):
                enc ^= data[j % len(data)]
        else:
            for j in range(maxlen):
                enc ^= (i + j + data[j % len(data)] * (j + 1)) & 0xFF
    return enc & 0xFF


def _key_table(raw_fields: List[bytes], cls: str) -> List[int]:
    maxlen = max(len(f) for f in raw_fields)
    if maxlen <= 0:
        return [0]
    enc = _hash_byte(raw_fields, cls == "model")
    table = [enc] * maxlen
    for i in range(maxlen):
        key = enc
        if cls == "model":
            for f in raw_fields:
                if f:
                    key ^= f[i % len(f)]
        elif cls == "media":
            for j, f in enumerate(raw_fields):
                if f:
                    key ^= f[(j + i) % len(f)]
        else:  # data
            chr_index = i + 7
            for f in raw_fields:
                if f:
                    key ^= f[chr_index % len(f)]
                chr_index += 13
        table[i] = key & 0xFF
    return table


class _Decryptor:
    def __init__(self, table: List[int]):
        self.table = table
        self.index = 0
        self.last = 0

    def byte(self, inbyte: int) -> int:
        res = inbyte ^ self.last ^ self.table[self.index % len(self.table)]
        self.index += 1
        self.last = inbyte
        return res

    def int32(self, reader: _Reader) -> int:
        return struct.unpack("<I", bytes(self.byte(reader.read_u8()) for _ in range(4)))[0]

    def string(self, reader: _Reader, count: int) -> str:
        return bytes(self.byte(reader.read_u8()) for _ in range(count)).decode("latin1")


def decode_wld3(data: bytes) -> Wld3File:
    r = _Reader(data)
    if r.read(4) != b"WLD3":
        raise Wld3Error("not a WLD3 file")
    headline = r.readline().decode("latin1")
    if not headline.startswith("."):
        raise Wld3Error("bad WLD3 headline")
    base_type, _, rest = headline[1:].partition(" ")
    if rest != MAGIC_LINE:
        raise Wld3Error("unsupported WLD3 magic line: %r" % headline)
    if r.read(20) != b"Converted by XtoWT: ":
        raise Wld3Error("missing XtoWT line")
    created = r.readline().strip().decode("latin1")
    r.readline()  # empty line
    comment = ""
    while True:
        line = r.readline().decode("latin1")
        if line == ".START\n":
            break
        comment += line

    field_count = _rev_offset(r.read_u8(), 0xC5)
    if field_count not in (8, 9):
        raise Wld3Error("bad header count %d" % field_count)
    lengths = [_rev_offset(r.read_u8(), 0x39 + 13 * i) for i in range(field_count)]
    raw_fields = [r.read(n) for n in lengths]

    fields: Dict[str, object] = {}
    for i, raw in enumerate(raw_fields):
        name = FIELD_NAMES[i]
        if name in ("created", "valid_from", "expires"):
            fields[name] = struct.unpack("<I", raw[:4].ljust(4, b"\0"))[0]
        elif name in ("wt_uuid", "resource_uuid"):
            b = raw[:16].ljust(16, b"\0")
            fields[name] = str(uuid.UUID(bytes=b[0:4][::-1] + b[4:6][::-1] + b[6:8][::-1] + b[8:]))
        elif name == "license":
            fields[name] = raw[:4].decode("latin1", "replace")
        elif name == "copyright":
            fields[name] = raw.decode("latin1", "replace")
        elif name == "encode_type":
            fields[name] = struct.unpack("<I", raw[:4].ljust(4, b"\0"))[0]
        else:
            fields[name] = raw
    encode_version = int(fields.get("encode_type", 100))
    try:
        fields["created_str"] = datetime.datetime.utcfromtimestamp(int(fields["created"])).strftime("%Y-%m-%d")
    except Exception:
        fields["created_str"] = ""

    # encode version 300 files carry an extra string list (URLs) before the body
    urls: List[str] = []
    if encode_version >= 300:
        dec = _Decryptor(_key_table(raw_fields, "media"))
        while True:
            url_type = dec.byte(r.read_u8())
            url_len = dec.int32(r)
            dec.int32(r)
            dec.int32(r)
            if url_len == 0 and url_type == 0:
                break
            urls.append(dec.string(r, url_len))

    cls, out_ext = TYPE_INFO.get(base_type, (None, None))
    if cls is None:
        raise Wld3Error("unknown base type %r" % base_type)
    dec = _Decryptor(_key_table(raw_fields, cls))
    payload = bytes(dec.byte(b) for b in r.data[r.pos:])
    return Wld3File(base_type, out_ext, comment, fields, urls, payload, encode_version)


def unpack_cab(data: bytes) -> List[Tuple[str, bytes]]:
    """Return [(member_name, bytes)] for a Microsoft cabinet archive."""
    from cabarchive import CabArchive

    cab = CabArchive(data)
    return [(name, entry.buf) for name, entry in cab.items()]


def decode_and_unpack(data: bytes) -> Tuple[Wld3File, List[Tuple[str, bytes]]]:
    """Decode a WLD3 file and unpack its payload when it is a cabinet."""
    wf = decode_wld3(data)
    if wf.payload[:4] == b"MSCF":
        return wf, unpack_cab(wf.payload)
    return wf, [(None, wf.payload)]  # type: ignore[list-item]
