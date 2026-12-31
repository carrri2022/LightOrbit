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


def _decode_vipm(d: bytes, vip: int, normals_present: bool = None, skin_bones: int = None):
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
    skin = []
    # Skinned actor geoms store per-vertex skin records directly after the
    # triangle block (1 byte influence count + 2 bytes per influence).  The
    # EHider geom has no reliable header flag, so accept a clean parse that
    # consumes the remaining bytes exactly.
    if tris_end < len(d) or skin_flag == 1:
        q = tris_end
        recs = []
        ok = True
        for _ in range(n):
            if q >= len(d):
                ok = False
                break
            cnt = d[q]
            q += 1
            if cnt < 1 or cnt > 8 or q + 2 * cnt > len(d):
                ok = False
                break
            rec = []
            for k in range(cnt):
                rec.append((d[q + 2 * k], d[q + 2 * k + 1] / 255.0))
            q += 2 * cnt
            recs.append(rec)
        if ok and q == len(d) and (skin_flag == 1 or len(d) - tris_end == n * 3):
            if skin_bones is not None and any(b < 0 or b >= skin_bones for rec in recs for b, _ in rec):
                ok = False
            if ok:
                skin = recs
                p = q
    mesh = {
        "N": n,
        "pos": np.stack(comps[0:3], 1),
        "rgb": np.stack(comps[3:6], 1),
        "a": comps[6],
        "uv": np.stack(comps[7:9], 1),
        "normals": np.stack(normals, 1) if normals else None,
        "tris": tris,
        "skin": skin,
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
        local = mat_rows(d, o)
        o += 64
        chunks.append({"name": name, "parent": parent, "local": local})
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
        mesh, o = _decode_vipm(d, vip, norm_flag != 0, skin_bones=a)
        meshes.append(mesh)
    return {"chunks": chunks, "matnames": matnames, "meshes": meshes, "invbind": invbind}


def _parse_wsmo_track(c: bytes, off: int, cnt: int, comps: int):
    """Decodes one WSMO v6 motion track (time bytes + split high/low byte data)."""
    times = np.frombuffer(c[off + 14:off + 14 + cnt], dtype=np.uint8).astype(float) / 255.0
    dta = c[off + 14 + cnt:off + 14 + cnt + (2 * comps + 1) * cnt]
    hi = np.frombuffer(dta[:comps * cnt], dtype=np.uint8).reshape(cnt, comps).astype(np.int32)
    lo = np.frombuffer(dta[(comps + 1) * cnt:], dtype=np.uint8).reshape(cnt, comps).astype(np.int32)
    return times, ((hi << 8) | lo)


def parse_wsmo_motion(d: bytes) -> Dict[str, tuple]:
    """Decodes a WTStudio WSMO v6 skeletal motion clip into per-bone tracks.

    Each bone chunk stores a translation track (3 components) and a rotation
    quaternion track (WXYZ, 4 components).  Static bones are stored as short
    identity chunks.  Returns {bone_name: (times1, U1, times2, quats)}.
    """
    import re
    end_marker = b"FrontRightLegFoot\0"
    e = d.find(end_marker)
    if e < 0:
        raise ValueError("WSMO: missing skeleton name table")
    e += len(end_marker)
    names = [m.group()[:-1].decode("latin1") for m in re.finditer(rb"[A-Za-z][A-Za-z0-9_]{3,30}\x00", d[:e])][1:]
    tag = bytes.fromhex("26040620")
    tags = [e + m.start() for m in re.finditer(re.escape(tag), d[e:])]
    tracks: Dict[str, tuple] = {}
    for ci, nm in enumerate(names):
        if ci >= len(tags):
            break
        c = d[tags[ci]:(tags[ci + 1] if ci + 1 < len(tags) else len(d))]
        if len(c) == 58:
            tracks[nm] = (np.zeros(1), np.zeros((1, 3)), np.zeros(1), np.array([[1.0, 0.0, 0.0, 0.0]]))
            continue
        cnt1 = struct.unpack_from("<H", c, 8)[0]
        t1, u1 = _parse_wsmo_track(c, 4, cnt1, 3)
        off2 = 18 + 8 * cnt1
        if off2 + 6 > len(c):
            raise ValueError("WSMO: bad rotation track offset for %s" % nm)
        cnt2 = struct.unpack_from("<H", c, off2 + 4)[0]
        t2, u2 = _parse_wsmo_track(c, off2, cnt2, 4)
        q = u2.astype(float)
        q /= np.maximum(1e-9, np.linalg.norm(q, axis=1))[:, None]
        tracks[nm] = (t1, u1.astype(float) / 65535.0, t2, q)
    return tracks


def _quat_mat(w: float, x: float, y: float, z: float):
    n2 = w * w + x * x + y * y + z * z
    s = 2.0 / max(1e-12, n2)
    return np.array([
        [1.0 - s * (y * y + z * z), s * (x * y - z * w), s * (x * z + y * w)],
        [s * (x * y + z * w), 1.0 - s * (x * x + z * z), s * (y * z - x * w)],
        [s * (x * z - y * w), s * (y * z + x * w), 1.0 - s * (x * x + y * y)],
    ], dtype=float)


def pose_mesh(geom: Dict[str, Any], mesh: Dict[str, Any], motion: bytes, key: int = -1) -> Dict[str, Any]:
    """Returns a skinned copy of mesh posed at a WSMO key (default last key)."""
    chunks = geom.get("chunks") or []
    invbind = geom.get("invbind") or []
    skin = mesh.get("skin") or []
    if not chunks or not invbind or not skin:
        raise ValueError("pose_mesh: geom/mesh has no skeleton or skin data")
    tracks = parse_wsmo_motion(motion)
    worlds: Dict[int, np.ndarray] = {}

    def world(i: int) -> np.ndarray:
        if i in worlds:
            return worlds[i]
        if i == 0:
            worlds[i] = np.linalg.inv(invbind[0])
            return worlds[i]
        par = chunks[i]["parent"]
        par_m = world(par) if 0 <= par < len(chunks) else np.eye(4)
        local = chunks[i].get("local")
        if local is None:
            local = np.eye(4)
        sample = np.eye(4)
        tr = tracks.get(chunks[i]["name"])
        if tr is not None:
            t1, u1, t2, q = tr
            ki = min(max(0, key if key >= 0 else len(q) + key), len(q) - 1)
            kt = min(max(0, key if key >= 0 else len(u1) + key), len(u1) - 1)
            w, x, y, z = q[ki]
            sample[:3, :3] = _quat_mat(w, x, y, z)
            sample[:3, 3] = u1[kt]
        worlds[i] = par_m @ local @ sample
        return worlds[i]

    pos = np.asarray(mesh["pos"], dtype=float)
    out = np.zeros_like(pos)
    nrm = mesh.get("normals")
    out_n = np.zeros_like(nrm, dtype=float) if nrm is not None else None
    for vi, rec in enumerate(skin):
        total = sum(max(0.0, wt) for _, wt in rec) or 1.0
        for bi, wt in rec:
            if bi < 0 or bi >= len(chunks):
                continue
            m = world(bi) @ invbind[bi]
            out[vi] += (wt / total) * (m[:3, :3] @ pos[vi] + m[:3, 3])
            if out_n is not None:
                out_n[vi] += wt * (m[:3, :3] @ nrm[vi])
    if out_n is not None:
        lens = np.linalg.norm(out_n, axis=1)
        out_n = out_n / np.maximum(1e-9, lens)[:, None]
    posed = dict(mesh)
    posed["pos"] = out.astype(np.float32)
    posed["normals"] = out_n.astype(np.float32) if out_n is not None else None
    return posed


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
