"""Parser for Dark Orbit terrain maps (decoded maps/*.dat, format DAT101A).

Mirrors terrain/TMAPDEF.java from the original game: header, tileset brush
lists, global objects and the per-patch grid of tiles / heightmap / objects.
"""
from __future__ import annotations

import json
import struct
import sys
from dataclasses import dataclass, field, asdict
from typing import Any, Dict, List, Optional


class Reader:
    def __init__(self, data: bytes):
        self.d = data
        self.p = 0

    def bytes(self, n: int) -> bytes:
        if self.p + n > len(self.d):
            raise EOFError("read %d at %d / %d" % (n, self.p, len(self.d)))
        b = self.d[self.p:self.p + n]
        self.p += n
        return b

    def u8(self) -> int:
        return self.bytes(1)[0]

    def i8(self) -> int:
        return struct.unpack("<b", self.bytes(1))[0]

    def u16(self) -> int:
        return struct.unpack("<H", self.bytes(2))[0]

    def i16(self) -> int:
        return struct.unpack("<h", self.bytes(2))[0]

    def i32(self) -> int:
        return struct.unpack("<i", self.bytes(4))[0]

    def f32(self) -> float:
        return struct.unpack("<f", self.bytes(4))[0]

    def bstr(self) -> str:
        # Wire layout mirrors TMAPDEF.FileIO.ReadBStr: u16 field marker,
        # u16 total length (including the CRLF), len-2 text bytes, u16 CRLF.
        self.u16()
        n = self.u16()
        s = self.bytes(max(0, n - 2))
        self.u16()
        return s.decode("latin1")

    def eof(self) -> bool:
        return self.p >= len(self.d)


def read_object(r: Reader, parts: List[str], data: List[str], meshes: List[str]) -> Dict[str, Any]:
    obj: Dict[str, Any] = {"id": r.i16(), "name": r.bstr()}
    obj["type"] = r.i16()
    obj["subtype"] = r.i16()
    obj["position"] = [r.f32(), r.f32(), r.f32()]
    obj["rotation"] = [r.f32(), r.f32(), r.f32()]
    obj["scaling"] = [r.f32(), r.f32(), r.f32()]
    obj["bboxMin"] = [r.f32(), r.f32(), r.f32()]
    obj["bboxMax"] = [r.f32(), r.f32(), r.f32()]
    obj["collisionMask"] = r.i32()
    if r.u8() == 1:
        obj["colorOverride"] = [r.u8(), r.u8(), r.u8(), r.u8()]
    if r.u8() == 1:
        obj["materialOverride"] = {
            "ambient": [r.u8(), r.u8(), r.u8()],
            "power": r.f32(),
            "specular": [r.u8(), r.u8(), r.u8()],
        }
    mesh_id = r.i16()
    obj["mesh"] = meshes[mesh_id] if 0 <= mesh_id < len(meshes) else None
    tcount = r.u8()
    parts_used = []
    textures_used = []
    for _ in range(tcount):
        pi = r.i16()
        ti = r.i16()
        parts_used.append(parts[pi] if 0 <= pi < len(parts) else pi)
        textures_used.append(ti)
    obj["parts"] = parts_used
    obj["textures"] = textures_used
    dcount = r.u8()
    values: Dict[str, Any] = {}
    for _ in range(dcount):
        name_idx = r.i16()
        dtype = r.u8()
        if dtype == 0:
            val: Any = r.bstr()
        elif dtype == 1:
            val = r.u8()
        elif dtype == 2:
            val = r.i16()
        elif dtype == 3:
            val = r.f32()
        elif dtype == 4:
            val = r.i32()
        else:
            raise ValueError("bad datatype %d" % dtype)
        name = data[name_idx] if 0 <= name_idx < len(data) else "data_%d" % name_idx
        values[name] = val
    obj["data"] = values
    return obj


def parse_map(data: bytes) -> Dict[str, Any]:
    r = Reader(data)
    m: Dict[str, Any] = {}
    w = r.i16()
    if w == 9999:
        m["version"] = r.bytes(7).decode("latin1")
        w = r.i16()
    else:
        m["version"] = "DAT0000"
    m["mapWidth"] = w
    m["mapHeight"] = r.i16()
    m["patchSize"] = r.u8()
    m["tileSize"] = r.i16()
    ps = m["patchSize"]
    m["tilesWide"] = m["mapWidth"] * ps
    m["tilesHigh"] = m["mapHeight"] * ps
    m["vertsWide"] = m["mapWidth"] * (ps + 1)
    m["vertsHigh"] = m["mapHeight"] * (ps + 1)
    m["worldWidth"] = m["mapWidth"] * m["tileSize"]
    m["worldHeight"] = m["mapHeight"] * m["tileSize"]
    m["faceWidth"] = m["tileSize"] / ps
    m["maxHeight"] = r.f32()
    m["minHeight"] = r.f32()
    m["playHeight"] = r.f32()
    m["mapName"] = r.bstr()
    m["tileSet"] = r.bstr()
    m["bstr3"] = r.bstr()
    m["resPath"] = r.bstr()
    brush_count = r.u16()
    brushes = []
    for _ in range(brush_count):
        bid = r.i16()
        bname = r.bstr()
        alpha = r.bstr()
        btype = r.u8()
        ext = {0: ".png", 1: ".wpg", 2: ".wjp"}.get(btype, "")
        brushes.append({"id": bid, "name": bname + ext, "alpha": alpha, "blend": btype == 0})
    brushes.sort(key=lambda b: b["id"])
    m["brushes"] = brushes
    m["weightMap"] = None
    if m["version"].startswith("DAT101") and r.u8() > 0:
        ww = r.u16()
        wh = r.u16()
        m["weightMap"] = {"width": ww + 1, "height": wh + 1,
                          "data": list(r.bytes((ww + 1) * (wh + 1)))}
    m["textures"] = [r.bstr() for _ in range(r.u16())]
    parts = [r.bstr() for _ in range(r.u16())]
    data_names = [r.bstr() for _ in range(r.u16())]
    meshes = [r.bstr() for _ in range(r.u16())]
    m["parts"] = parts
    m["dataNames"] = data_names
    m["meshes"] = meshes
    global_count = r.u16()
    m["globalObjects"] = [read_object(r, parts, data_names, meshes) for _ in range(global_count)]

    tiles_wide, tiles_high = m["tilesWide"], m["tilesHigh"]
    vw, vh = m["vertsWide"], m["vertsHigh"]
    tile_list = [0xFFFF] * (tiles_wide * tiles_high)
    heights = [0] * (vw * vh)
    colors = [0] * (vw * vh)
    patches: Dict[int, Any] = {}
    has_colors = m["version"].startswith("DAT101A")

    patch_id = r.i16()
    guard = 0
    while patch_id >= 0:
        guard += 1
        if guard > 100000:
            raise ValueError("patch loop runaway")
        px = patch_id % m["mapWidth"]
        py = patch_id // m["mapWidth"]
        north, east, south, west = r.f32(), r.f32(), r.f32(), r.f32()
        hidden = False
        if m["version"].startswith("DAT101") and r.u8() == 0:
            hidden = True
        tx, ty = px * ps, py * ps
        if hidden:
            for iy in range(ps):
                for ix in range(ps):
                    tile_list[tx + ix + (ty + iy) * tiles_wide] = 0xFFFF
        else:
            for iy in range(ps):
                for ix in range(ps):
                    tile_list[tx + ix + (ty + iy) * tiles_wide] = r.u8()
            for iy in range(ps + 1):
                for ix in range(ps + 1):
                    idx = tx + ix + (ty + iy) * vw
                    heights[idx] = r.u8()
                    if has_colors:
                        colors[idx] = r.i32()
                    else:
                        colors[idx] = -16777217
        obj_count = r.i16()
        objs = []
        # Object positions are stored relative to the patch origin (px*tileSize, py*tileSize).
        world_ox = px * m["tileSize"]
        world_oz = py * m["tileSize"]
        for _ in range(max(0, obj_count)):
            o = read_object(r, parts, data_names, meshes)
            o["localPosition"] = list(o["position"])
            o["position"] = [o["position"][0] + world_ox, o["position"][1], o["position"][2] + world_oz]
            objs.append(o)
        patches[patch_id] = {
            "id": patch_id, "x": px, "y": py,
            "north": int(north), "east": int(east), "south": int(south), "west": int(west),
            "hidden": hidden, "objects": objs,
        }
        if patch_id == 0:
            break
        patch_id = r.i16()
    m["tiles"] = tile_list
    m["heights"] = heights
    m["vertexColors"] = colors
    m["patches"] = [patches[k] for k in sorted(patches)]
    m["bytesConsumed"] = r.p
    m["bytesTotal"] = len(data)
    return m


if __name__ == "__main__":
    for path in sys.argv[1:]:
        m = parse_map(open(path, "rb").read())
        print(path, {k: m[k] for k in ("version", "mapWidth", "mapHeight", "patchSize", "tileSize",
                                       "maxHeight", "minHeight", "playHeight", "mapName", "tileSet", "resPath")})
        print("  brushes", len(m["brushes"]), "textures", len(m["textures"]), "parts", len(m["parts"]),
              "data", len(m["dataNames"]), "meshes", len(m["meshes"]),
              "global", len(m["globalObjects"]), "patches", len(m["patches"]),
              "consumed", m["bytesConsumed"], "/", m["bytesTotal"])
