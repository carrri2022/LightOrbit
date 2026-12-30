#!/usr/bin/env python3
"""Decode WildTangent Studio .wssc building scenes into textured OBJ meshes.

WLD3 -> cabinet -> VFHH container.  The VFHH directory gives object blocks:
material blocks (`taMg`), meshes (`GEMF`/`PSBW`/`IAPG`/`GEGA`/`VXET`/`AVEG`),
actor placements and the `ResIndex` resource table.

Geometry:
  * `AVEG` block: vertex array (12 bytes per vertex, float32 x/y/z).
  * face records: ff ff ff ff <tag> <u32 count> <count u32 vertex indices>
    <count * 5 floats: projected (u,v) + 3 zeros> <u16 ifeg index> ...
  * `ifeg` records (49 bytes): tag, version, flags, 8 floats and a ResIndex
    material index.  Floats 2..5 are uoff, voff, uscale, vscale.  UVs are
    `(u * uscale + uoff, v * vscale + voff)`.
  * ResIndex: `ISER`, version 2, count, then records with type/name/path.
    A material points at a Bitmap resource (material block u32 at offset 100).
    Names can be Windows paths; only the base name without extension is used.

The exporter writes one OBJ per material (geometry grouped by texture) plus a
JSON manifest that the Godot runtime loads directly from res://assets/models.
"""
from __future__ import annotations

import json
import os
import re
import struct
from typing import Dict, List, Optional, Tuple

import wld3

BASE_DIR = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ORIG_DIR = "/tmp/orig/Wildtangent_Dark_Orbit_1.0_Setup/localver"

# Material / bitmap names that do not map 1:1 to the exported texture files.
TEXTURE_ALIASES = {
    "repairbayarm_128.wbmt": "RepairBayArm_128",
    "repairbayarm_128.jpg": "RepairBayArm_128",
    "dam2": "dam2",
    "tamg": "panel_128",
}


def _dt_directory(b: bytes):
    p = 0x31
    out = []
    while b[p:p + 4] == b"DT03":
        n = struct.unpack_from("<I", b, p + 4)[0]
        name = b[p + 8:p + 8 + n].split(b"\0")[0].decode("latin1")
        q = b.find(b"DT02", p + 8 + n, p + 8 + n + 40)
        if q < 0:
            break
        size, off, flags = struct.unpack_from("<III", b, q - 12)
        out.append((name, size, off, flags))
        p = q + 4
    return out


def _clean(x: float) -> float:
    """Remove the tiny low-bit noise present in stored floats."""
    if x != x or abs(x) == float("inf"):
        return 0.0
    r = round(x * 64.0) / 64.0
    if abs(x - r) < 0.01:
        return r
    r = round(x * 16.0) / 16.0
    if abs(x - r) < 0.01:
        return r
    if abs(x) < 0.01:
        return 0.0
    return round(x, 4)


def _parse_resindex(ri: bytes) -> List[Tuple[str, str, str]]:
    p = 0

    def u32() -> int:
        nonlocal p
        v = struct.unpack_from("<I", ri, p)[0]
        p += 4
        return v

    def st() -> str:
        nonlocal p
        n = u32()
        s = ri[p:p + n].split(b"\0")[0].decode("latin1")
        p += n
        return s

    u32()
    u32()
    cnt = u32()
    res = []
    for _ in range(cnt):
        typ = st()
        name = st()
        path = ""
        if typ in ("Bitmap", "geGeometry", "Motion"):
            path = st()
            u32()
            u32()
        else:
            u32()
            u32()
            u32()
        res.append((typ, name, path))
    return res


def _texture_name(raw: str) -> str:
    """Normalize a Bitmap resource name/path to the exported texture base name."""
    s = raw.replace("\\", "/").split("/")[-1]
    low = s.lower()
    # Strip a known image extension only; keep dots that are part of the name.
    for ext in (".wsbm", ".jpg", ".jpeg", ".png", ".bmp", ".wbmt"):
        if low.endswith(ext):
            s = s[:-len(ext)]
            low = low[:-len(ext)]
            break
    if low in TEXTURE_ALIASES:
        return TEXTURE_ALIASES[low]
    return s


def _parse_scene_blocks(b: bytes) -> dict:
    entries = _dt_directory(b)
    if not entries:
        raise ValueError("no VFHH directory")
    base = len(b) - max(off + size for _n, size, off, _f in entries)
    blocks = {}
    for name, size, off, flags in entries:
        blocks[name] = b[base + off:base + off + size]
    return blocks


def parse_scene_bytes(b: bytes, label: str = "<bytes>") -> dict:
    blocks = _parse_scene_blocks(b)
    materials = {}
    for name, d in blocks.items():
        if len(d) >= 104 and d[:4] == b"taMg":
            # Offset 100 holds the Bitmap resource index (extra trailing
            # fields exist for some materials, so do not read the last u32).
            bitmap_idx = struct.unpack_from("<I", d, 100)[0]
            # Texture scale U/V at float slots 15/16 (byte offsets 68/72).
            su, sv = struct.unpack_from("<2f", d, 68)
            if abs(su) < 1e-6: su = 1.0
            if abs(sv) < 1e-6: sv = 1.0
            materials[name] = {"id": bitmap_idx, "block": d, "scale": (su, sv)}

    resindex = _parse_resindex(blocks.get("ResIndex", b"")) if "ResIndex" in blocks else []

    def resolve_material(idx: int) -> Tuple[str, Optional[str]]:
        """Return (material resource name, normalized texture base name)."""
        if idx >= len(resindex):
            return ("", None)
        typ, name, path = resindex[idx]
        if typ == "Bitmap":
            return (name, _texture_name(name or path))
        if typ == "Material":
            mat = None
            for bn, md in materials.items():
                if bn.lower() == name.lower():
                    mat = md
                    break
            if mat is not None:
                bi = mat["id"]
                if bi < len(resindex):
                    bt, bname, bpath = resindex[bi]
                    if bt == "Bitmap":
                        return (name, _texture_name(bname or bpath))
                # Fallback: the material resource name itself is the texture.
                tex = _texture_name(name)
                if name.lower() == "fadeout":
                    tex = "fadeout"
                if name.lower() == "cyanlight2":
                    tex = "paintR1"
                if name.lower() == "zapper2":
                    tex = "zapper"
                return (name, tex)
            low = name.lower()
            if low == "cyanlight2":
                return (name, "paintR1")
            if low == "zapper2":
                return (name, "zapper")
            return (name, _texture_name(name))
        return (name, None)

    material_names = {}
    for i, (typ, name, path) in enumerate(resindex):
        if typ in ("Material", "Bitmap"):
            material_names[i] = resolve_material(i)

    meshes = {}
    for name, d in blocks.items():
        if len(d) < 180 or b"GEMF" not in d or b"AVEG" not in d:
            continue
        try:
            m = parse_mesh_block(name, d)
        except Exception as exc:  # noqa: BLE001
            print("  ! mesh parse failed %s/%s: %s" % (os.path.basename(label), name, exc))
            continue
        if not m:
            continue
        for face in m["faces"]:
            _mat, tex = resolve_material(m["ifegs"][face["ifeg"]]["material_id"])
            face["texture"] = tex
            face["material"] = _mat
            face["matScale"] = (1.0, 1.0)
            for bn, md in materials.items():
                if bn.lower() == (_mat or "").lower():
                    face["matScale"] = md["scale"]
                    break
        meshes[name] = m

    return {
        "file": label,
        "blocks": blocks,
        "materials": materials,
        "resindex": resindex,
        "meshes": meshes,
    }


def parse_scene(path: str) -> dict:
    wf, members = wld3.decode_and_unpack(open(path, "rb").read())
    if not members:
        raise ValueError("empty scene payload: " + path)
    return parse_scene_bytes(members[0][1], path)


def _read_transform(d: bytes):
    """Read the 4x3 block transform stored in the geom header (after magic+version).

    Layout matches the .wsgo VIPM matrix: three 4-float rows, where the last
    component of row 3 is padding; rows use indices 0:3, 4:7, 8:11 and the
    translation is at 12:15.  Scene blocks carry identity rotation with a real
    per-block translation (e.g. Railing, clip, platform meshes and actors), so
    applying it is required to place every sub-mesh at its authored position.
    """
    if len(d) < 72 or d[:4] != b"\x17\xfc\x8e\x07":
        return ((1.0, 0.0, 0.0), (0.0, 1.0, 0.0), (0.0, 0.0, 1.0)), (0.0, 0.0, 0.0)
    f = struct.unpack_from("<16f", d, 8)
    rows = ((f[0], f[1], f[2]), (f[4], f[5], f[6]), (f[8], f[9], f[10]))
    trans = (f[12], f[13], f[14])
    return rows, trans


def parse_mesh_block(name: str, d: bytes) -> Optional[dict]:
    rows, trans = _read_transform(d)
    ga = d.find(b"GEGA")
    if ga < 0:
        return None
    _ver, n = struct.unpack_from("<HH", d, ga + 4)
    vals = struct.unpack_from("<%dH" % n, d, ga + 8)
    ifeg_count = vals[0] if vals else 0
    q = ga + 8 + 2 * n + 2
    ifegs = []
    for i in range(ifeg_count):
        rec = d[q + i * 49:q + i * 49 + 49]
        if len(rec) < 49 or rec[:4] != b"ifeg":
            break
        f = struct.unpack_from("<4sIBI8fI", rec)
        ifegs.append({
            "flags": f[3], "f1": f[4], "f2": f[5], "uoff": f[6], "voff": f[7],
            "uscale": f[8], "vscale": f[9], "f7": f[10], "f8": f[11],
            "material_id": f[12],
        })
    # second GEGA chunk: projection groups (2x4 affine per group)
    vx = d.find(b"VXET", ga)
    gb = d.find(b"GEGA", vx + 4) if vx >= 0 else -1
    groups = []
    if gb >= 0:
        _, n2 = struct.unpack_from("<HH", d, gb + 4)
        vals2 = struct.unpack_from("<%dH" % n2, d, gb + 8)
        ng = vals2[0] if vals2 else 0
        q2 = gb + 8 + 2 * n2 + 2
        for i in range(ng):
            rec = d[q2 + i * 32:q2 + i * 32 + 32]
            if len(rec) < 32:
                break
            fl = struct.unpack("<8f", rec)
            groups.append([_clean(x) for x in fl])

    av = d.find(b"AVEG")
    if av < 0:
        return None
    _u0, cnt = struct.unpack_from("<II", d, av + 4)
    vstart = av + 12 + cnt
    sig = d.find(bytes.fromhex("0100000040"), vstart)
    if sig < 0:
        return None
    nv = (sig - vstart) // 12
    if nv <= 0 or nv > 20000 or vstart + nv * 12 > len(d):
        return None
    verts = []
    for i in range(nv):
        x, y, z = struct.unpack_from("<3f", d, vstart + 12 * i)
        verts.append((_clean(x), _clean(y), _clean(z)))

    faces = []
    seen = set()
    # Face tags 0x10/0x11 and 0x50/0x51 both occur (low bit is a face flag);
    # BaseAlpha and Hub store many walls/details with the 0x11/0x51 variants.
    for m in re.finditer(rb"\xff\xff\xff\xff([\x10\x11\x50\x51])([\x03-\x40])\x00\x00\x00", d[sig:]):
        p = sig + m.start()
        tag = m.group(1)[0]
        c = m.group(2)[0]
        q0 = p + 4 + 1 + 4
        if q0 + 24 * c > len(d):
            continue
        idxs = struct.unpack_from("<%dI" % c, d, q0)
        if any(i >= nv for i in idxs):
            continue
        if len(set(idxs)) < 3:
            continue
        pp = q0 + 4 * c
        payload = []
        for j in range(c):
            uv = struct.unpack_from("<5f", d, pp + j * 20)
            payload.append((uv[0], uv[1], uv[2], uv[3], uv[4]))
        ep = pp + 20 * c
        if ep + 2 > len(d):
            continue
        ifeg = struct.unpack_from("<H", d, ep)[0]
        if ifeg >= len(ifegs):
            continue
        key = (idxs, tuple(round(x, 3) for x in payload[0][:2]), ifeg)
        if key in seen:
            continue
        seen.add(key)
        faces.append({
            "tag": tag,
            "idx": idxs,
            "uv": [(x[0], x[1]) for x in payload],
            "ifeg": ifeg,
        })
    if not faces:
        return None
    return {"name": name, "verts": verts, "faces": faces, "ifegs": ifegs,
            "groups": groups, "sig": sig, "rows": rows, "translation": trans}


def face_uv(mesh: dict, face: dict) -> List[Tuple[float, float]]:
    ifeg = mesh["ifegs"][face["ifeg"]]
    us = ifeg["uscale"]
    vs = ifeg["vscale"]
    uo = ifeg["uoff"]
    vo = ifeg["voff"]
    su, sv = face.get("matScale", (1.0, 1.0))
    return [((u * us + uo) / su, (v * vs + vo) / sv) for (u, v) in face["uv"]]


def _sub(a, b):
    return (a[0] - b[0], a[1] - b[1], a[2] - b[2])


def _cross(a, b):
    return (a[1] * b[2] - a[2] * b[1],
            a[2] * b[0] - a[0] * b[2],
            a[0] * b[1] - a[1] * b[0])


def _normal(vs):
    n = _cross(_sub(vs[1], vs[0]), _sub(vs[2], vs[0]))
    l = (n[0] * n[0] + n[1] * n[1] + n[2] * n[2]) ** 0.5
    if l < 1e-9:
        return (0.0, 1.0, 0.0)
    return (n[0] / l, n[1] / l, n[2] / l)


def export_scene(scene: dict, out_dir: str, name: str,
                 include_meshes: Optional[List[str]] = None,
                 skip_materials=("fadeout", "fadeout1", "zhift", "clip"),
                 material_filter=None,
                 face_filter=None,
                 offset: Optional[Tuple[float, float, float]] = None) -> dict:
    """Export every material group of a .wssc scene as OBJ files + manifest.

    Every mesh block is first transformed by its own 4x3 block matrix (the
    authored translation/rotation).  offset is an additional scene-space shift
    applied after that, used only where the map object pivot differs from the
    scene pivot (for example BaseAlpha's floor alignment and Hub's doorway z).
    out_dir is the assets/models directory.  Returns the manifest dict.
    """
    ox, oy, oz = offset or (0.0, 0.0, 0.0)
    def to_scene(v, mesh):
        r = mesh.get("rows") or ((1.0, 0.0, 0.0), (0.0, 1.0, 0.0), (0.0, 0.0, 1.0))
        t = mesh.get("translation") or (0.0, 0.0, 0.0)
        return (
            r[0][0] * v[0] + r[0][1] * v[1] + r[0][2] * v[2] + t[0] + ox,
            r[1][0] * v[0] + r[1][1] * v[1] + r[1][2] * v[2] + t[1] + oy,
            r[2][0] * v[0] + r[2][1] * v[1] + r[2][2] * v[2] + t[2] + oz,
        )
    meshes = scene["meshes"]
    if include_meshes is None:
        include_meshes = list(meshes.keys())
    groups: Dict[Tuple[str, str], dict] = {}
    for mn in include_meshes:
        m = meshes.get(mn)
        if not m:
            continue
        is_clip = mn.lower().startswith("clip")
        for face in m["faces"]:
            mat = face.get("material") or ""
            tex = face.get("texture") or ""
            low = (tex + "|" + mat).lower()
            # Repair bay roof/canopy: the ModBay Default/Catwalk mesh is one huge
            # room shell (walls + roof at y=160).  Export only its upward roof
            # faces and drop the giant outer walls, so the canopy renders at its
            # authored height without painting walls across the sector.
            if name == "modbay" and mat.lower() == "catwalk":
                rvs = [to_scene(m["verts"][i], m) for i in face["idx"]]
                rn = _normal(rvs)
                if min(v[1] for v in rvs) < 149.0 or rn[1] < 0.5:
                    continue
                mat = "CatwalkRoof"
                tex = "Catwalk"
                low = (tex + "|" + mat).lower()
            # BaseAlpha's BaseAlpha2 mesh is the matching station enclosure;
            # its roof sits at raw y=128 (y=96 after the scene's -32 offset,
            # world y=113 at BaseAlpha y=17).  Keep only the flat roof faces and
            # drop the huge outer walls, so the repair bay has its true canopy.
            if name == "basealpha" and mat.lower() == "basealpha2":
                rvs = [to_scene(m["verts"][i], m) for i in face["idx"]]
                rn = _normal(rvs)
                if min(v[1] for v in rvs) < 94.0 or rn[1] < 0.5:
                    continue
                mat = "BaseAlphaRoof"
                tex = "Catwalk"
                low = (tex + "|" + mat).lower()
            if not is_clip:
                if any(sk in low for sk in skip_materials):
                    continue
                if material_filter is not None and not material_filter(mn, mat, tex):
                    continue
                if face_filter is not None and not face_filter(mn, face, m):
                    continue
            key = (mn, tex or mat)
            g = groups.setdefault(key, {"mesh": mn, "texture": tex, "material": mat, "faces": [], "clip": is_clip})
            g["faces"].append(face)

    parts = []
    colliders = []
    os.makedirs(out_dir, exist_ok=True)
    scene_dir = os.path.join(out_dir, "scenes")
    os.makedirs(scene_dir, exist_ok=True)
    obj_dir = os.path.join(out_dir, "buildings")
    os.makedirs(obj_dir, exist_ok=True)

    for idx, ((mn, tkey), g) in enumerate(sorted(groups.items())):
        m = meshes[mn]
        safe_tex = re.sub(r"[^A-Za-z0-9_.-]+", "_", (g["texture"] or "none"))
        safe_mesh = re.sub(r"[^A-Za-z0-9_.-]+", "_", mn)
        fname = "%s_%s_%s.obj" % (name, safe_mesh, safe_tex)
        obj_path = os.path.join(obj_dir, fname)
        verts = m["verts"]
        mnv = [1e9, 1e9, 1e9]
        mxv = [-1e9, -1e9, -1e9]
        lines = ["# %s %s %s" % (name, mn, g["texture"]), "o %s" % fname[:-4]]
        out_verts = []
        out_uvs = []
        out_normals = []
        face_lines = []
        # per-triangle normals: build triangles then duplicate vertices for flat shading
        tri_verts = []
        tri_uvs = []
        tri_norms = []
        for face in g["faces"]:
            ids = face["idx"]
            vs = [to_scene(verts[i], m) for i in ids]
            uvs = face_uv(m, face)
            for v in vs:
                for k in range(3):
                    mnv[k] = min(mnv[k], v[k])
                    mxv[k] = max(mxv[k], v[k])
            nrm = _normal(vs)
            for k in range(1, len(ids) - 1):
                for j in (0, k, k + 1):
                    tri_verts.append(vs[j])
                    tri_uvs.append(uvs[j])
                    tri_norms.append(nrm)
        for (x, y, z) in tri_verts:
            lines.append("v %.5f %.5f %.5f" % (x, y, z))
        for (u, v) in tri_uvs:
            lines.append("vt %.6f %.6f" % (u, v))
        for (nx, ny, nz) in tri_norms:
            lines.append("vn %.5f %.5f %.5f" % (nx, ny, nz))
        for i in range(len(tri_verts) // 3):
            a = i * 3 + 1
            lines.append("f %d/%d/%d %d/%d/%d %d/%d/%d" % (a, a, a, a + 1, a + 1, a + 1, a + 2, a + 2, a + 2))
        with open(obj_path, "w", encoding="utf-8") as fh:
            fh.write("\n".join(lines) + "\n")
        rel = os.path.join("buildings", fname).replace("\\", "/")[:-4]
        target = colliders if g.get("clip") else parts
        target.append({
            "obj": rel,
            "mesh": mn,
            "material": g["material"],
            "texture": g["texture"],
            "faces": len(g["faces"]),
            "tris": len(tri_verts) // 3,
            "boundsMin": [round(x, 3) for x in mnv],
            "boundsMax": [round(x, 3) for x in mxv],
        })

    manifest = {
        "name": name,
        "parts": parts,
        "colliders": colliders,
        "actors": [],
    }
    # actor placements (e.g. RepairBayArm) stored in the scene as position + yaw
    for aname, d in scene["blocks"].items():
        if len(d) < 70 or b"tcag" not in d or d[:4] != b"\x17\xfc\x8e\x07":
            continue
        strs = [x.decode("latin1") for x in re.findall(rb"[ -~]{4,}", d)]
        wbgo = next((s for s in strs if s.lower().endswith(".wbgo")), None)
        if not wbgo:
            continue
        # Actor blocks use the same geom 4x3 header as mesh blocks: 3x3
        # rotation rows at floats 0:3/4:7/8:11 and translation at 12:15.
        rows, (tx, ty, tz) = _read_transform(d)
        if all(abs(v) < 1e6 for v in (tx, ty, tz)):
            manifest["actors"].append({
                "name": aname,
                "wbgo": wbgo,
                "position": [round(tx + ox, 3), round(ty + oy, 3), round(tz + oz, 3)],
                "rows": [[round(x, 6) for x in row] for row in rows],
            })

    with open(os.path.join(scene_dir, name + ".json"), "w", encoding="utf-8") as fh:
        json.dump(manifest, fh, indent=1, sort_keys=True)
    return manifest
