#!/usr/bin/env python3
"""Decode WildTangent .wsgo/.wbgo "geom" meshes (VIPM format).

Format reverse-engineered by the Cannonballs-Resurrection project
(format-research/GEOM_MESH_FORMAT_SOLVED.md). Ported for Dark Orbit's
WLD3-wrapped .wsgo/.wbgo files so the original enemy geometry can be
exported to OBJ and loaded by the Godot port at runtime.
"""
import struct
from typing import Any, Dict, List, Optional

import numpy as np

import wld3

GEOM_MAGIC = bytes.fromhex("17fc8e07")
EPS = 0.000797


def read_component(d: bytes, o: int, n: int):
    mn, mx = struct.unpack_from("<ff", d, o)
    o += 8
    if mx - mn < EPS:
        return np.full(n, mn, np.float32), o + 4
    vals = np.empty(n, np.float32)
    done = 0
    while done < n:
        c = min(8192, n - done)
        hi = np.frombuffer(d[o:o + c], np.uint8).astype(np.uint32)
        lo = np.frombuffer(d[o + c:o + 2 * c], np.uint8)
        vals[done:done + c] = mn + (hi * 256 + lo) / 65535.0 * (mx - mn)
        done += c
        o += 2 * c
    return vals, o


def readstr(d: bytes, o: int):
    ln = struct.unpack_from("<I", d, o)[0]
    return d[o + 4:o + 4 + ln].split(b"\0")[0].decode("latin1"), o + 4 + ln


def mat_rows(d: bytes, o: int):
    f = np.frombuffer(d[o:o + 64], np.float32)
    m = np.eye(4, dtype=np.float64)
    m[0, :3] = f[0:3]
    m[1, :3] = f[4:7]
    m[2, :3] = f[8:11]
    m[:3, 3] = f[12:15]
    return m


def _decode_vipm(d: bytes, vip: int, normals_present: bool = None):
    """Decodes one VIPM blob starting at vip. Returns (mesh dict, end offset)."""
    n, num_idx = struct.unpack_from("<II", d, vip + 8)
    _, collapse_cnt, _, extra_cnt = struct.unpack_from("<4I", d, vip + 48)
    norm_flag, skin_flag = struct.unpack_from("<II", d, vip + 116)
    if normals_present is None:
        normals_present = norm_flag not in (0,)
    p = vip + 132
    comps = []
    for _ in range(9):
        v, p = read_component(d, p, n)
        comps.append(v)
    normals = []
    if normals_present:
        for _ in range(3):
            v, p = read_component(d, p, n)
            normals.append(v)
    p += extra_cnt * 4 + collapse_cnt * 12
    tris_end = p + 2 * num_idx
    if tris_end > len(d):
        raise ValueError("VIPM triangle block past EOF")
    tris = np.frombuffer(d[p:tris_end], "<u2").astype(int)
    if len(tris) and tris.max() >= n:
        raise ValueError("VIPM triangle index out of range")
    p = tris_end
    if skin_flag == 1:
        for _ in range(n):
            cnt = d[p]
            p += 1 + 2 * cnt
    mesh = {
        "N": n,
        "pos": np.stack(comps[0:3], 1),
        "rgb": np.stack(comps[3:6], 1),
        "a": comps[6],
        "uv": np.stack(comps[7:9], 1),
        "normals": np.stack(normals, 1) if normals else None,
        "tris": tris,
    }
    return mesh, p


def parse_old_geom(d: bytes) -> Dict[str, Any]:
    """Version 3 actor geom (e.g. resources/landing pad.wsgo): header is older,
    so locate the single VIPM blob directly and probe normal presence."""
    vip = d.find(b"ViPm")
    if vip < 0:
        raise ValueError("missing ViPm")
    last_err = None
    for has_norm in (True, False):
        try:
            mesh, _ = _decode_vipm(d, vip, has_norm)
            return {"chunks": [], "matnames": ["Material #1"], "meshes": [mesh]}
        except Exception as exc:  # noqa: BLE001
            last_err = exc
    raise ValueError("bad old VIPM: %s" % last_err)


def parse_geom(d: bytes) -> Dict[str, Any]:
    if d[:4] != GEOM_MAGIC:
        raise ValueError("not a geom blob: %s" % d[:4].hex())
    if d[0xC:0x10] != b"moeg":
        raise ValueError("missing moeg header")
    ver, a, b, c = struct.unpack_from("<4I", d, 0x10)
    if ver <= 3:
        return parse_old_geom(d)
    invbind = [mat_rows(d, 0x34 + 64 * i) for i in range(a)]
    o = 0x34 + 64 * a
    matnames: List[str] = []
    for _ in range(b):
        s, o = readstr(d, o)
        matnames.append(s)
    chunks = []
    for _ in range(a):
        name, o = readstr(d, o)
        o += 32
        _, parent = struct.unpack_from("<Ii", d, o)
        o += 8
        chunks.append({"name": name, "parent": parent})
        o += 64
    materials = []
    for _ in range(c):
        k, = struct.unpack_from("<I", d, o)
        o += 4
        palette = list(struct.unpack_from("<%dI" % k, d, o))
        o += 4 * k + 4
        materials.append(palette)

    meshes = []
    for _palette in materials:
        vip = d.find(b"ViPm", o)
        if vip < 0:
            raise ValueError("missing ViPm")
        norm_flag = struct.unpack_from("<I", d, vip + 116)[0]
        mesh, o = _decode_vipm(d, vip, norm_flag != 0)
        meshes.append(mesh)
    return {"chunks": chunks, "matnames": matnames, "meshes": meshes}


def decode_wsgo_file(path: str) -> bytes:
    _, files = wld3.decode_and_unpack(open(path, "rb").read())
    if not files:
        raise ValueError("empty WLD3 payload")
    return files[0][1]


def decode_meshes(gb: bytes):
    geom = parse_geom(gb)
    out = []
    for m in geom["meshes"]:
        tris = m["tris"].reshape(-1, 3)
        tris = tris[(tris[:, 0] != tris[:, 1]) & (tris[:, 1] != tris[:, 2]) &
                    (tris[:, 0] != tris[:, 2])]
        out.append({
            "V": m["pos"], "UV": m["uv"], "N": m["normals"], "faces": tris,
            "vcount": m["N"],
        })
    return geom, out


def write_obj(path: str, meshes: List[Dict[str, Any]], name: str = "mesh"):
    """Writes a single OBJ with v/vt/vn and all material groups (positions merged)."""
    lines = ["# Dark Orbit original %s" % name]
    v_off = 0
    vt_off = 0
    vn_off = 0
    faces_lines = []
    for m in meshes:
        v = m["V"]
        uv = m["UV"]
        nrm = m["N"]
        faces = m["faces"]
        for p in v:
            lines.append("v %.5f %.5f %.5f" % (p[0], p[1], p[2]))
        for t in uv:
            lines.append("vt %.5f %.5f" % (t[0], t[1]))
        has_n = nrm is not None
        if has_n:
            for nn in nrm:
                lines.append("vn %.5f %.5f %.5f" % (nn[0], nn[1], nn[2]))
        for a, b, c in faces:
            # v/vt/vn arrays share the same vertex indices; the runtime OBJ loader
            # aligns texture/normal arrays by vertex index.
            ia, ib, ic = a + 1 + v_off, b + 1 + v_off, c + 1 + v_off
            if has_n:
                faces_lines.append("f %d/%d/%d %d/%d/%d %d/%d/%d" % (
                    ia, ia, ia, ib, ib, ib, ic, ic, ic))
            else:
                faces_lines.append("f %d/%d %d/%d %d/%d" % (
                    ia, ia, ib, ib, ic, ic))
        v_off += len(v)
        vt_off += len(uv)
        if has_n:
            vn_off += len(nrm)
    lines += faces_lines
    with open(path, "w", encoding="ascii") as fh:
        fh.write("\n".join(lines) + "\n")
