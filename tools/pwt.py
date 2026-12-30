"""PWT (WildTangent model) decoder and Wavefront OBJ exporter.

Port of the PWT bitfield format read by WTExtractor (libwld3/src/pwt_decode.c).
The decoded .wt files unpacked from the WLD3 containers start with the PWT
magic ``\\x00\\x00\\x00\\x13``.
"""
from __future__ import annotations

import math
import os
import struct
from typing import Any, Dict, List, Optional, Tuple


class PwtError(Exception):
    pass


class Reader:
    def __init__(self, data: bytes, pos: int = 0):
        self.d = data
        self.p = pos

    def read(self, n: int) -> bytes:
        if self.p + n > len(self.d):
            raise PwtError("read past end (%d+%d > %d)" % (self.p, n, len(self.d)))
        b = self.d[self.p:self.p + n]
        self.p += n
        return b

    def u8(self) -> int:
        return self.read(1)[0]

    def u32(self) -> int:
        return struct.unpack(">I", self.read(4))[0]

    def i32(self) -> int:
        return struct.unpack(">i", self.read(4))[0]

    def f32(self) -> float:
        return struct.unpack(">f", self.read(4))[0]

    def string8(self) -> str:
        n = self.u8()
        return self.read(n).decode("latin1") if n else ""


class BitReader:
    """LSB-first bitfield reader with lazy byte loading (matches bfr_* in C)."""

    def __init__(self, r: Reader):
        self.r = r
        self.bit = 0
        self.cur = 0

    def bits(self, n: int) -> int:
        val = 0
        shift = 0
        while n > 0:
            if self.bit == 0:
                self.cur = self.r.u8()
            take = min(n, 8 - self.bit)
            val |= ((self.cur >> self.bit) & ((1 << take) - 1)) << shift
            self.bit = (self.bit + take) % 8
            shift += take
            n -= take
        return val


def _fbits(v: int) -> float:
    return struct.unpack("<f", struct.pack("<I", v & 0xFFFFFFFF))[0]


def read_visuals(pwt: Dict[str, Any], r: Reader) -> Dict[str, Any]:
    vis: Dict[str, Any] = {}
    vis["vcount"] = r.u32()
    vis["ncount"] = r.u32()
    vis["fcount"] = r.u32()
    vis["texture_count"] = r.u8()

    gmin, gmax = pwt["global_min"], pwt["global_max"]
    max_dim = max(gmax[0] - gmin[0], gmax[1] - gmin[1], gmax[2] - gmin[2])
    vbits = pwt["vertex_bit_accuracy"]
    vmax = (1 << vbits) - 1

    br = BitReader(r)
    vcount = br.bits(32)
    vcomp = br.bits(32)
    if vcount != vcomp:
        raise PwtError("compressed vertices not supported")
    bmin = (_fbits(br.bits(32)), _fbits(br.bits(32)), _fbits(br.bits(32)))
    ux, uy, uz = br.bits(6), br.bits(6), br.bits(6)
    verts = []
    for _ in range(vcount):
        x = br.bits(vbits - ux) * max_dim / vmax + bmin[0]
        y = br.bits(vbits - uy) * max_dim / vmax + bmin[1]
        z = br.bits(vbits - uz) * max_dim / vmax + bmin[2]
        verts.append((x, y, z))
    vis["vertices"] = verts

    br = BitReader(r)
    ncount = br.bits(32)
    ncomp = br.bits(32)
    if ncount != ncomp:
        raise PwtError("compressed normals not supported")
    nbmin = (_fbits(br.bits(32)), _fbits(br.bits(32)), _fbits(br.bits(32)))
    nbmax = (_fbits(br.bits(32)), _fbits(br.bits(32)), _fbits(br.bits(32)))
    nux, nuy, nuz = br.bits(6), br.bits(6), br.bits(6)
    nbits = pwt["normal_bit_accuracy"]
    nmax = (1 << nbits) - 1
    nmax_dim = max(nbmax[0] - nbmin[0], nbmax[1] - nbmin[1], nbmax[2] - nbmin[2])
    normals = []
    for _ in range(ncount):
        x = br.bits(nbits - nux) * nmax_dim / nmax + nbmin[0]
        y = br.bits(nbits - nuy) * nmax_dim / nmax + nbmin[1]
        z = br.bits(nbits - nuz) * nmax_dim / nmax + nbmin[2]
        normals.append((x, y, z))
    vis["normals"] = normals

    br = BitReader(r)
    vb_len = int(math.ceil(math.log2(vis["vcount"]))) if vis["vcount"] > 1 else 1
    nb_len = int(math.ceil(math.log2(vis["ncount"]))) if vis["ncount"] > 1 else 1
    faces = []
    for _ in range(vis["fcount"]):
        tri = []
        for _j in range(3):
            ni = br.bits(nb_len)
            vi = br.bits(vb_len)
            tri.append((vi, ni))
        faces.append(tri)
    vis["faces"] = faces

    vis["texmapU"] = [r.f32() for _ in range(vis["vcount"])]
    vis["texmapV"] = [r.f32() for _ in range(vis["vcount"])]

    details = []
    for _ in range(vis["fcount"]):
        tex_name = r.u8()
        color = r.u32()
        power = r.f32()
        emis = (r.f32(), r.f32(), r.f32())
        spec = (r.f32(), r.f32(), r.f32())
        details.append({"tex": tex_name, "color": color, "power": power, "emis": emis, "spec": spec})
    vis["face_details"] = details

    paths = []
    for _ in range(vis["texture_count"]):
        paths.append(r.string8())
    vis["textures"] = paths
    return vis


def read_frame(pwt: Dict[str, Any], r: Reader) -> Dict[str, Any]:
    fr: Dict[str, Any] = {}
    fr["subframe_count"] = r.u32()
    fr["name"] = r.string8()
    fr["matrix"] = [r.f32() for _ in range(16)]
    has_anim = r.u8()
    has_vis = r.u8()
    fr["has_anim"] = has_anim
    fr["has_vis"] = has_vis
    if has_anim:
        acount = r.u32()
        r.u32()  # d3d options
        fr["animation"] = [
            (r.f32(), r.u32(), r.f32(), r.f32(), r.f32(), r.f32()) for _ in range(acount)
        ]
    if has_vis:
        fr["visuals"] = read_visuals(pwt, r)
    fr["subframes"] = [read_frame(pwt, r) for _ in range(fr["subframe_count"])]
    return fr


def parse_pwt(data: bytes) -> Dict[str, Any]:
    r = Reader(data)
    if r.read(4) != b"\x00\x00\x00\x13":
        raise PwtError("bad PWT magic")
    pwt: Dict[str, Any] = {}
    pwt["global_min"] = (r.f32(), r.f32(), r.f32())
    pwt["global_max"] = (r.f32(), r.f32(), r.f32())
    pwt["veryclose"] = r.u32()
    pwt["prettyclose"] = r.u32()
    pwt["dowrite_vertices"] = r.u32()
    pwt["dowrite_normals"] = r.u32()
    pwt["vertex_bit_accuracy"] = r.u32()
    pwt["vertex_bit_accuracy_1"] = r.u32()
    pwt["normal_bit_accuracy"] = r.u32()
    pwt["unk_f44"] = r.u32()
    pwt["unk_f48"] = r.u32()
    pwt["vertex_count"] = r.u32()
    pwt["normal_count"] = r.u32()
    pwt["face_count"] = r.u32()
    pwt["unk_f40"] = r.u32()
    pwt["root"] = read_frame(pwt, r)
    pwt["bytes_consumed"] = r.p
    pwt["bytes_total"] = len(data)
    return pwt


def _xform(m: List[float], v: Tuple[float, float, float]) -> Tuple[float, float, float]:
    x, y, z = v
    return (
        m[0] * x + m[1] * y + m[2] * z + m[3],
        m[4] * x + m[5] * y + m[6] * z + m[7],
        m[8] * x + m[9] * y + m[10] * z + m[11],
    )


def _xform_normal(m: List[float], v: Tuple[float, float, float]) -> Tuple[float, float, float]:
    x, y, z = v
    nx = m[0] * x + m[1] * y + m[2] * z
    ny = m[4] * x + m[5] * y + m[6] * z
    nz = m[8] * x + m[9] * y + m[10] * z
    ln = math.sqrt(nx * nx + ny * ny + nz * nz) or 1.0
    return (nx / ln, ny / ln, nz / ln)


def _collect(fr: Dict[str, Any], parent_m: List[float], out: List[Tuple[List[float], Dict[str, Any]]]):
    m = fr.get("matrix") or [1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1]
    # local * parent (row-major 4x4 with translation in m[3],m[7],m[11])
    comb = [0.0] * 16
    for i in range(4):
        for j in range(4):
            comb[i * 4 + j] = sum(m[i * 4 + k] * parent_m[k * 4 + j] for k in range(4))
    if fr.get("has_vis") and fr.get("visuals"):
        out.append((comb, fr["visuals"]))
    for sf in fr.get("subframes", []):
        _collect(sf, comb, out)


IDENTITY = [1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1]


def _flip_tris(faces):
    """Triangles in the source data are clockwise; reverse them for OBJ/Godot."""
    return [(a, c, b) for (a, b, c) in faces]


def export_obj(pwt: Dict[str, Any], obj_path: str, mtl_name: Optional[str] = None) -> Dict[str, Any]:
    """Write the model as Wavefront OBJ. Returns statistics."""
    meshes: List[Tuple[List[float], Dict[str, Any]]] = []
    _collect(pwt["root"], IDENTITY, meshes)
    obj_dir = os.path.dirname(obj_path)
    base = os.path.splitext(os.path.basename(obj_path))[0]
    if mtl_name is None:
        mtl_name = base + ".mtl"
    mtl_path = os.path.join(obj_dir, mtl_name)

    lines: List[str] = []
    lines.append("# Dark Orbit PWT export")
    lines.append("mtllib %s" % mtl_name)
    v_off = 1
    vt_off = 1
    vn_off = 1
    materials: Dict[str, str] = {}
    used_textures: List[str] = []
    stats = {"meshes": 0, "verts": 0, "faces": 0, "textures": []}
    mesh_idx = 0

    for m, vis in meshes:
        verts = [_xform(m, v) for v in vis["vertices"]]
        norms = [_xform_normal(m, n) for n in vis["normals"]]
        tex_paths = vis.get("textures") or []
        for t in tex_paths:
            if t not in used_textures:
                used_textures.append(t)
        lines.append("o %s_part%d" % (base, mesh_idx))
        mesh_idx += 1
        for (x, y, z) in verts:
            lines.append("v %.5f %.5f %.5f" % (x, y, z))
        for (u, v) in zip(vis["texmapU"], vis["texmapV"]):
            lines.append("vt %.5f %.5f" % (u, 1.0 - v))
        for (x, y, z) in norms:
            lines.append("vn %.5f %.5f %.5f" % (x, y, z))
        # group faces by material (texture index)
        by_tex: Dict[int, List[Tuple[Tuple[int, int], Tuple[int, int], Tuple[int, int]]]] = {}
        for tri, det in zip(vis["faces"], vis["face_details"]):
            by_tex.setdefault(det["tex"], []).append(tuple(tri))
        for tex_idx, tris in sorted(by_tex.items()):
            mat = "tex%d" % tex_idx
            if tex_idx < len(tex_paths):
                mat = os.path.splitext(os.path.basename(tex_paths[tex_idx].replace("\\", "/")))[0] or mat
            mat = "".join(ch if ch.isalnum() or ch in "_-" else "_" for ch in mat) or ("tex%d" % tex_idx)
            if mat not in materials:
                src = tex_paths[tex_idx] if tex_idx < len(tex_paths) else ""
                materials[mat] = src
            lines.append("usemtl %s" % mat)
            for tri in _flip_tris(tris):
                parts = []
                for (vi, ni) in tri:
                    parts.append("%d/%d/%d" % (v_off + vi, vt_off + vi, vn_off + ni))
                lines.append("f " + " ".join(parts))
                stats["faces"] += 1
        v_off += len(verts)
        vt_off += len(verts)
        vn_off += len(norms)
        stats["verts"] += len(verts)
        stats["meshes"] += 1
    stats["textures"] = used_textures

    with open(obj_path, "w", encoding="ascii") as fh:
        fh.write("\n".join(lines) + "\n")
    with open(mtl_path, "w", encoding="ascii") as fh:
        fh.write("# Dark Orbit materials\n")
        for mat, src in materials.items():
            fh.write("newmtl %s\nKd 0.85 0.85 0.85\nKa 0.2 0.2 0.2\nKs 0.3 0.3 0.3\nNs 32\n# source texture: %s\n\n" % (mat, src))
    return stats


if __name__ == "__main__":
    import sys
    total_ok = 0
    total = 0
    for p in sys.argv[1:]:
        total += 1
        try:
            data = open(p, "rb").read()
            pwt = parse_pwt(data)
            ok = pwt["bytes_consumed"] == pwt["bytes_total"]
            print("%s: %s consumed %d/%d" % (os.path.basename(p), "OK" if ok else "MISMATCH", pwt["bytes_consumed"], pwt["bytes_total"]))
            total_ok += 1 if ok else 0
        except Exception as e:  # noqa
            print("%s: FAIL %s" % (os.path.basename(p), e))
    print("decoded %d/%d" % (total_ok, total))
