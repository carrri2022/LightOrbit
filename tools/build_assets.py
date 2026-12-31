"""Asset conversion pipeline for the Dark Orbit Godot port.

Reads the original 2001 setup archive (Wildtangent_Dark_Orbit_1.0_Setup.zip),
decodes every WLD3 container with tools/wld3.py and writes game-ready assets to
DarkOrbitPort/assets:

    textures/  PNG/JPEG textures (original names, .wjp -> .jpg, .wpg -> .png)
               plus RGBA projectile sprites merged from <image> + <image>_alpha
    audio/     WAV sound effects (from .wwv containers)
    models/    Wavefront OBJ + MTL for every .wt model (PWT bitfield format) and
               the original .wsgo enemy/boss/landing-pad meshes (VIPM format)
    data/      decoded game configs (items.dat, bayconfig.dat, baybmps.dat,
               messages.cfg, dark.cfg, orbit.cfg, objects.cfg) and binary
               terrain maps (maps/*.dat, DAT101A)

Usage:
    python3 tools/build_assets.py [--zip PATH] [--out DIR]
"""
from __future__ import annotations

import argparse
import io
import json
import os
import shutil
import sys
import zipfile
from typing import Dict, List, Optional, Tuple

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import wld3  # noqa: E402
import pwt  # noqa: E402
import wsgo_mesh  # noqa: E402
import wssc_scene  # noqa: E402
import font_medium  # noqa: E402
import terrain_bake  # noqa: E402

from PIL import Image  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DEFAULT_ZIP = os.path.join(ROOT, "Wildtangent_Dark_Orbit_1.0_Setup.zip")
DEFAULT_OUT = os.path.join(ROOT, "DarkOrbitPort", "assets")

TEXTURE_EXT = {".png", ".jpg", ".jpeg", ".bmp", ".gif"}

# Original texture names whose on-disk casing is mixed case
# (assets/textures/models/paintB3.jpg, Catwalk.jpg, WallX.jpg).  Exporting with
# this exact casing keeps manifests/tools in sync with the files on disk so
# Godot emits no case-mismatch warnings and Linux case-sensitive loads succeed.
CANONICAL_TEXTURE_CASE = {
    "paintb3.jpg": "paintB3.jpg",
    "catwalk.jpg": "Catwalk.jpg",
    "wallx.jpg": "WallX.jpg",
}


def canonical_texture_rel(rel: str) -> str:
    """Normalise the basename casing of known mixed-case textures (case-insensitive,
    with or without the file extension)."""
    d, b = os.path.split(rel.replace("\\", "/"))
    low = b.lower()
    cb = CANONICAL_TEXTURE_CASE.get(low)
    if cb is None:
        stem, ext = os.path.splitext(low)
        for k, v in CANONICAL_TEXTURE_CASE.items():
            if k.rsplit(".", 1)[0] == stem:
                cb = v.rsplit(".", 1)[0] + os.path.splitext(b)[1]
                break
    if cb:
        b = cb
    return (d + "/" + b) if d else b
SKIP_DIRS = ("low/",)


def is_skipped(rel: str) -> bool:
    low = rel.lower()
    return any(low.startswith(d) for d in SKIP_DIRS) or low.startswith("images/")


def load_localver(zip_path: str) -> Dict[str, bytes]:
    """Return {relative_path_under_localver: bytes} for all localver members."""
    files: Dict[str, bytes] = {}
    with zipfile.ZipFile(zip_path) as zf:
        for name in zf.namelist():
            if name.endswith("/"):
                continue
            norm = name.replace("\\", "/")
            marker = "/localver/"
            if marker not in norm:
                continue
            rel = norm.split(marker, 1)[1]
            files[rel] = zf.read(name)
    return files


IMA_INDEX_TABLE = [-1, -1, -1, -1, 2, 4, 6, 8]
IMA_STEP_TABLE = [
    7, 8, 9, 10, 11, 12, 13, 14, 16, 17, 19, 21, 23, 25, 28, 31,
    34, 37, 41, 45, 50, 55, 60, 66, 73, 80, 88, 97, 107, 118, 130, 143,
    157, 173, 190, 209, 230, 253, 279, 307, 337, 371, 408, 449, 494, 544, 598, 658,
    724, 796, 876, 963, 1060, 1166, 1282, 1411, 1552, 1707, 1878, 2066, 2272, 2499, 2749, 3024,
    3327, 3660, 4026, 4428, 4871, 5358, 5894, 6484, 7132, 7845, 8630, 9493, 10442, 11487, 12635, 13899,
    15289, 16818, 18500, 20350, 22385, 24623, 27086, 29794, 32767,
]


MS_ADPCM_COEFS = [
    (256, 0), (512, -256), (0, 0), (192, 64),
    (240, 0), (460, -208), (392, -232),
]
MS_ADPCM_ADAPT = [230, 230, 230, 230, 307, 409, 512, 614, 768, 614, 512, 409, 307, 230, 230, 230]


def decode_ms_adpcm_wav(payload: bytes) -> Optional[bytes]:
    """Decode a Microsoft ADPCM (fmt tag 2) RIFF WAV to 16-bit PCM WAV.

    The original .wwv streams use WAVE_FORMAT_ADPCM with the standard 7
    predictor coefficient pairs (not IMA ADPCM).  Blocks carry a 7-byte
    header per channel: predictor index, signed delta, sample1, sample2;
    nibbles are high-first in 4-byte channel chunks for stereo.
    """
    import struct as _struct
    if payload[:4] != b"RIFF" or payload[8:12] != b"WAVE":
        return None
    pos = 12
    fmt = None
    data = None
    while pos + 8 <= len(payload):
        cid = payload[pos:pos + 4]
        size = _struct.unpack_from("<I", payload, pos + 4)[0]
        body = payload[pos + 8:pos + 8 + size]
        if cid == b"fmt ":
            fmt = body
        elif cid == b"data":
            data = body
        pos += 8 + size + (size & 1)
    if fmt is None or data is None or len(fmt) < 16:
        return None
    tag, channels, rate, _avg, block_align, bits = _struct.unpack_from("<HHIIHH", fmt, 0)
    if tag == 1:
        return payload
    if tag != 2 or bits != 4 or channels < 1:
        return None
    header = 7 * channels
    out = bytearray()

    def decode_nibble(state, nib):
        pred, delta, s1, s2 = state
        c1, c2 = MS_ADPCM_COEFS[pred]
        signed = nib if nib < 8 else nib - 16
        val = ((s1 * c1 + s2 * c2) >> 8) + signed * delta
        val = max(-32768, min(32767, val))
        delta = max(16, (MS_ADPCM_ADAPT[nib] * delta) >> 8)
        return [pred, delta, val, s1], val

    for off in range(0, len(data), block_align):
        block = data[off:off + block_align]
        if len(block) < header:
            break
        states = []
        for c in range(channels):
            pred = block[c * 7] & 0x7F
            if pred >= len(MS_ADPCM_COEFS):
                pred = 0
            delta = _struct.unpack_from("<h", block, c * 7 + 1)[0]
            if delta < 16:
                delta = 16
            s1 = _struct.unpack_from("<h", block, c * 7 + 3)[0]
            s2 = _struct.unpack_from("<h", block, c * 7 + 5)[0]
            states.append([pred, delta, s1, s2])
        chans = [[st[3], st[2]] for st in states]
        if channels == 1:
            st = states[0]
            for b in block[header:]:
                for nib in ((b >> 4) & 0x0F, b & 0x0F):
                    st, val = decode_nibble(st, nib)
                    chans[0].append(val)
            out.extend(_struct.pack("<%dh" % len(chans[0]), *chans[0]))
        else:
            p = header
            while p + 4 * channels <= len(block):
                for c in range(channels):
                    chunk = block[p:p + 4]
                    p += 4
                    st = states[c]
                    for b in chunk:
                        for nib in ((b >> 4) & 0x0F, b & 0x0F):
                            st, val = decode_nibble(st, nib)
                            chans[c].append(val)
                    states[c] = st
            nframes = min(len(ch) for ch in chans)
            for i in range(nframes):
                for c in range(channels):
                    out.extend(_struct.pack("<h", chans[c][i]))
    pcm = bytes(out)
    out_ch = channels
    byte_rate = rate * out_ch * 2
    header_bytes = b"RIFF" + _struct.pack("<I", 36 + len(pcm)) + b"WAVEfmt " + _struct.pack("<IHHIIHH", 16, 1, out_ch, rate, byte_rate, out_ch * 2, 16) + b"data" + _struct.pack("<I", len(pcm)) + pcm
    return header_bytes


def decode_ima_adpcm_wav(payload: bytes) -> Optional[bytes]:
    """Decode a mono/stereo Microsoft IMA ADPCM RIFF WAV to 16-bit PCM WAV.

    The original .wwv streams copied into audio/ are raw 4-bit IMA ADPCM
    (format tag 0x0002) blocks; Godot's AudioStreamWav only plays PCM, so
    convert at asset build time.
    """
    import struct as _struct
    if payload[:4] != b"RIFF" or payload[8:12] != b"WAVE":
        return None
    pos = 12
    fmt = None
    data = None
    while pos + 8 <= len(payload):
        cid = payload[pos:pos + 4]
        size = _struct.unpack_from("<I", payload, pos + 4)[0]
        body = payload[pos + 8:pos + 8 + size]
        if cid == b"fmt ":
            fmt = body
        elif cid == b"data":
            data = body
        pos += 8 + size + (size & 1)
    if fmt is None or data is None or len(fmt) < 16:
        return None
    tag, channels, rate, _avg, block_align, bits = _struct.unpack_from("<HHIIHH", fmt, 0)
    if tag == 1:
        return payload  # already PCM
    if tag != 2 or bits != 4 or channels < 1:
        return None
    if channels == 1:
        out = bytearray()
        hdr = 4
        for off in range(0, len(data), block_align):
            block = data[off:off + block_align]
            if len(block) < hdr:
                break
            pred, idx, _res = _struct.unpack_from("<hBB", block, 0)
            idx = max(0, min(88, idx))
            samples = [pred]
            for b in block[hdr:]:
                for nib in (b & 0x0F, (b >> 4) & 0x0F):
                    step = IMA_STEP_TABLE[idx]
                    diff = step >> 3
                    if nib & 4: diff += step
                    if nib & 2: diff += step >> 1
                    if nib & 1: diff += step >> 2
                    if nib & 8:
                        pred -= diff
                    else:
                        pred += diff
                    if pred > 32767: pred = 32767
                    elif pred < -32768: pred = -32768
                    idx = max(0, min(88, idx + IMA_INDEX_TABLE[nib & 7]))
                    samples.append(pred)
            out.extend(_struct.pack("<%dh" % len(samples), *samples))
        pcm = bytes(out)
        out_ch = 1
    else:
        # IMA ADPCM stereo: each block has one 4-byte header per channel,
        # followed by 4-byte (low/high nibble) chunks alternating channels.
        hdr = 4 * channels
        out = bytearray()
        for off in range(0, len(data), block_align):
            block = data[off:off + block_align]
            if len(block) < hdr:
                break
            states = []
            for c in range(channels):
                pred, idx, _res = _struct.unpack_from("<hBB", block, c * 4)
                states.append([pred, max(0, min(88, idx))])
            chans = [[st[0]] for st in states]
            pos = hdr
            while pos + 4 * channels <= len(block):
                for c in range(channels):
                    pred, idx = states[c]
                    for b in block[pos:pos + 4]:
                        for nib in (b & 0x0F, (b >> 4) & 0x0F):
                            step = IMA_STEP_TABLE[idx]
                            diff = step >> 3
                            if nib & 4: diff += step
                            if nib & 2: diff += step >> 1
                            if nib & 1: diff += step >> 2
                            if nib & 8: pred -= diff
                            else: pred += diff
                            if pred > 32767: pred = 32767
                            elif pred < -32768: pred = -32768
                            idx = max(0, min(88, idx + IMA_INDEX_TABLE[nib & 7]))
                            chans[c].append(pred)
                    states[c] = [pred, idx]
                    pos += 4
            nframes = min(len(ch) for ch in chans)
            for i in range(nframes):
                for c in range(channels):
                    out.extend(_struct.pack("<h", chans[c][i]))
        pcm = bytes(out)
        out_ch = channels
    byte_rate = rate * out_ch * 2
    header = b"RIFF" + _struct.pack("<I", 36 + len(pcm)) + b"WAVEfmt " + _struct.pack("<IHHIIHH", 16, 1, out_ch, rate, byte_rate, out_ch * 2, 16) + b"data" + _struct.pack("<I", len(pcm)) + pcm
    return header


def decode_wld(data: bytes, label: str) -> Tuple[Optional[wld3.Wld3File], List[Tuple[Optional[str], bytes]]]:
    try:
        wf, members = wld3.decode_and_unpack(data)
        members = [(m, b) for (m, b) in members if b is not None]
        return wf, members
    except Exception as exc:  # noqa: BLE001
        print("  ! failed to decode %s: %s" % (label, exc))
        return None, []


def save_image_bytes(data: bytes, dst_noext: str, stats: Dict[str, int]) -> Optional[str]:
    """Save PNG/JPEG/BMP/other image bytes as .png or .jpg; returns final path."""
    try:
        img = Image.open(io.BytesIO(data))
        img.load()
    except Exception as exc:  # noqa: BLE001
        print("  ! bad image (%s)" % exc)
        return None
    os.makedirs(os.path.dirname(dst_noext), exist_ok=True)
    # keep JPEGs as JPEG unless they carry an alpha channel
    if img.format == "JPEG" and img.mode in ("RGB", "L"):
        out = dst_noext + ".jpg"
        with open(out, "wb") as fh:
            fh.write(data)
    else:
        out = dst_noext + ".png"
        img.save(out, "PNG")
    stats["textures"] += 1
    return out


def convert(rel: str, raw: bytes, out_dir: str, stats: Dict[str, int], models_manifest: Dict[str, dict],
            files: Optional[Dict[str, bytes]] = None) -> None:
    low = rel.lower()
    base, ext = os.path.splitext(rel)

    if ext.lower() in TEXTURE_EXT:
        rel = canonical_texture_rel(rel)
        dst = os.path.join(out_dir, "textures", rel)
        os.makedirs(os.path.dirname(dst), exist_ok=True)
        if ext.lower() in (".png", ".jpg", ".jpeg"):
            shutil.copyfileobj(io.BytesIO(raw), open(dst, "wb"))
            stats["textures"] += 1
        else:
            save_image_bytes(raw, os.path.join(out_dir, "textures", base), stats)
        return

    if ext.lower() in (".wjp", ".wpg", ".wwv", ".wmd", ".wswv"):
        wf, members = decode_wld(raw, rel)
        if wf is None:
            stats["failed"] += 1
            return
        for _name, payload in members:
            if ext.lower() == ".wjp":
                outname = canonical_texture_rel(base + ".jpg")
                if payload[:8] == b"\x89PNG\r\n\x1a\n":
                    save_image_bytes(payload, os.path.join(out_dir, "textures", base), stats)
                else:
                    dst = os.path.join(out_dir, "textures", outname)
                    os.makedirs(os.path.dirname(dst), exist_ok=True)
                    with open(dst, "wb") as fh:
                        fh.write(payload)
                    stats["textures"] += 1
            elif ext.lower() == ".wpg":
                save_image_bytes(payload, os.path.join(out_dir, "textures", canonical_texture_rel(base)), stats)
            elif ext.lower() in (".wwv", ".wswv"):
                if payload[:4] == b"RIFF":
                    decoded = decode_ms_adpcm_wav(payload) or decode_ima_adpcm_wav(payload)
                    if decoded is not None:
                        dst = os.path.join(out_dir, "audio", base + ".wav")
                        os.makedirs(os.path.dirname(dst), exist_ok=True)
                        with open(dst, "wb") as fh:
                            fh.write(decoded)
                        stats["audio"] += 1
                    else:
                        stats["skipped"] += 1
            elif ext.lower() == ".wmd":
                # MIDI music is not supported by Godot's audio streams; skip it.
                stats["skipped"] += 1
        return

    if ext.lower() == ".wt":
        wf, members = decode_wld(raw, rel)
        if wf is None:
            stats["failed"] += 1
            return
        for _name, payload in members:
            if payload[:4] != b"\x00\x00\x00\x13":
                print("  ! not a PWT payload:", rel)
                stats["failed"] += 1
                continue
            try:
                model = pwt.parse_pwt(payload)
            except Exception as exc:  # noqa: BLE001
                print("  ! PWT parse error %s: %s" % (rel, exc))
                stats["failed"] += 1
                continue
            mrel = rel[len("models/"):] if rel.lower().startswith("models/") else rel
            mbase = os.path.splitext(mrel)[0]
            obj_rel = os.path.join("models", mbase + ".obj")
            obj_path = os.path.join(out_dir, "models", mbase + ".obj")
            os.makedirs(os.path.dirname(obj_path), exist_ok=True)
            mstats = pwt.export_obj(model, obj_path)
            models_manifest[mrel] = {
                "obj": obj_rel.replace("\\", "/"),
                "textures": mstats["textures"],
                "verts": mstats["verts"],
                "faces": mstats["faces"],
                "boundsMin": list(model["global_min"]),
                "boundsMax": list(model["global_max"]),
            }
            stats["models"] += 1
        return

    if ext.lower() == ".wcfg":
        wf, members = decode_wld(raw, rel)
        if wf is None:
            stats["failed"] += 1
            return
        for name, payload in members:
            fn = name or (os.path.splitext(os.path.basename(rel))[0] + ".cfg")
            dst = os.path.join(out_dir, "data", "cfg", os.path.basename(fn))
            os.makedirs(os.path.dirname(dst), exist_ok=True)
            with open(dst, "wb") as fh:
                fh.write(payload)
            stats["cfg"] += 1
        return

    if ext.lower() == ".wdat":
        wf, members = decode_wld(raw, rel)
        if wf is None:
            stats["failed"] += 1
            return
        is_map = rel.lower().startswith("maps/")
        for name, payload in members:
            if is_map:
                fn = name or (os.path.splitext(os.path.basename(rel))[0] + ".dat")
            else:
                fn = name or (os.path.splitext(os.path.basename(rel))[0] + ".dat")
            sub = "maps" if is_map else "."
            dst = os.path.join(out_dir, "data", sub, os.path.basename(fn))
            os.makedirs(os.path.dirname(dst), exist_ok=True)
            with open(dst, "wb") as fh:
                fh.write(payload)
            stats["dat"] += 1
        return

    # WTStudio .wsgo geometry (VIPM): original enemy/boss meshes, player ships,
    # engines, shield, repair bay arm and the repair bay landing pad.
    if ext.lower() == ".wsgo":
        lrel = rel.replace("\\", "/").lower()
        base_name = os.path.basename(lrel)
        enemy_names = ("efighter.wsgo", "ehider.wsgo", "ebonker.wsgo", "eturret.wsgo",
                       "esapper.wsgo", "ecarrier.wsgo")
        boss_names = ("ebosseggsac.wsgo", "ebosshead.wsgo", "ebossleftclaw.wsgo",
                      "ebossleftspawntube.wsgo", "ebossmain.wsgo", "ebossrightclaw.wsgo",
                      "ebossrightspawntube.wsgo")
        ship_names = ("ship1.wsgo", "ship2.wsgo", "ship3.wsgo", "ship4.wsgo")
        engine_names = ("engine1.wsgo", "engine2.wsgo", "engine4.wsgo",
                        "e3ship2.wsgo", "e3ship3.wsgo", "e3ship4.wsgo")
        out_rel = None
        if lrel.startswith("models/enemies/"):
            if base_name in enemy_names or base_name in boss_names:
                out_rel = os.path.join("models", "enemies", os.path.splitext(base_name)[0] + ".obj")
        elif lrel == "models/resources/landing pad.wsgo":
            out_rel = os.path.join("models", "buildings", "landingpad.obj")
        elif base_name == "repairbayarm.wsgo" and lrel.startswith("models/"):
            out_rel = os.path.join("models", "buildings", "repairbayarm.obj")
        elif base_name == "radardish.wsgo" and lrel.startswith("models/"):
            out_rel = os.path.join("models", "buildings", "radardish.obj")
        elif lrel.startswith("models/ships/resources/") and base_name in ship_names:
            out_rel = os.path.join("models", "ships", os.path.splitext(base_name)[0] + ".obj")
        elif lrel.startswith("models/ships/engines/resources/") and base_name in engine_names:
            out_rel = os.path.join("models", "ships", os.path.splitext(base_name)[0] + ".obj")
        elif lrel == "models/ships/shields/resources/shield.wsgo":
            out_rel = os.path.join("models", "ships", "shield.obj")
        if out_rel:
            wf, members = decode_wld(raw, rel)
            if wf is None or not members:
                stats["failed"] += 1
                return
            try:
                geom, meshes = wsgo_mesh.decode_meshes(members[0][1])
            except Exception as exc:  # noqa: BLE001
                print("  ! WSGO parse error %s: %s" % (rel, exc))
                stats["failed"] += 1
                return
            obj_path = os.path.join(out_dir, out_rel)
            os.makedirs(os.path.dirname(obj_path), exist_ok=True)
            wsgo_mesh.write_obj(obj_path, meshes, base_name)
            import numpy as np
            all_v = np.vstack([m["V"] for m in meshes])
            models_manifest[os.path.splitext(out_rel.replace("\\", "/"))[0]] = {
                "obj": out_rel.replace("\\", "/"),
                "textures": [],
                "verts": int(len(all_v)),
                "faces": int(sum(len(m["faces"]) for m in meshes)),
                "boundsMin": [float(x) for x in all_v.min(0)],
                "boundsMax": [float(x) for x in all_v.max(0)],
                "source": rel,
            }
            stats["models"] += 1
            # EHider (nmeHider) open-stance mesh: pose the skinned EHider.wsgo
            # skeleton at the final key of EHider_OPEN.wsmo (expanded legs, tail
            # and tentacles) and export it as a second mesh next to the closed egg.
            if base_name == "ehider.wsgo" and files:
                motion_rel = "models/enemies/resources/EHider_OPEN.wsmo"
                motion_raw = files.get(motion_rel)
                if motion_raw is None:
                    for k, v in files.items():
                        if k.lower() == motion_rel.lower():
                            motion_raw = v
                            motion_rel = k
                            break
                if motion_raw is not None:
                    mwf, mmembers = decode_wld(motion_raw, motion_rel)
                    if mwf is not None and mmembers:
                        posed = wsgo_mesh.pose_mesh(geom, geom["meshes"][0], mmembers[0][1], -1)
                        m = posed
                        tris = m["tris"].reshape(-1, 3)
                        tris = tris[(tris[:, 0] != tris[:, 1]) & (tris[:, 1] != tris[:, 2]) &
                                    (tris[:, 0] != tris[:, 2])]
                        open_mesh = {"V": m["pos"], "UV": m["uv"], "N": m["normals"],
                                     "faces": tris, "vcount": m["N"]}
                        open_rel = "models/enemies/nmeHider_open.obj"
                        open_path = os.path.join(out_dir, open_rel)
                        os.makedirs(os.path.dirname(open_path), exist_ok=True)
                        wsgo_mesh.write_obj(open_path, [open_mesh], "EHider_OPEN")
                        ov = open_mesh["V"]
                        models_manifest["enemies/nmeHider_open"] = {
                            "obj": open_rel,
                            "textures": [],
                            "verts": int(len(ov)),
                            "faces": int(len(tris)),
                            "boundsMin": [float(x) for x in ov.min(0)],
                            "boundsMax": [float(x) for x in ov.max(0)],
                            "source": motion_rel,
                        }
                        stats["models"] += 1
        else:
            stats["skipped"] += 1
        return

    # WTStudio .wssc building scenes: ModBay (repair bay interior shell),
    # ModTransporter (teleporter gates) and ModSpawn (spawn rings).
    if ext.lower() == ".wssc":
        lrel = rel.replace("\\", "/").lower()
        # Each .wssc mesh block is exported with its own authored 4x3 transform;
        # these offsets are only the extra scene-space shift needed where the map
        # object pivot differs from the authored scene pivot.  Most scenes used the
        # Default block's (8,0,2) translation as a manual offset before per-block
        # transforms were parsed; subtracting it here keeps Default in the same
        # place while Railing/clip/platforms/arms now land at their real positions.
        scene_map = {
            "models/buildings/modbay.wssc": ("modbay", (0.0, 0.0, 0.0)),
            "models/buildings/modtransporter.wssc": ("modtransporter", (0.0, 0.0, 0.0)),
            "models/buildings/modspawn.wssc": ("modspawn", (0.0, 0.0, 0.0)),
            "models/buildings/modspawn2.wssc": ("modspawn2", (0.0, 0.0, 0.0)),
            "models/buildings/moddoor.wssc": ("moddoor", (0.0, 0.0, 0.0)),
            "models/buildings/moddoor2.wssc": ("moddoor2", (0.0, 0.0, 0.0)),
            "models/buildings/moddoorb1.wssc": ("moddoorb1", (0.0, 0.0, 0.0)),
            "models/buildings/moddoorb2.wssc": ("moddoorb2", (0.0, 0.0, 0.0)),
            "models/buildings/modtower.wssc": ("modtower", (0.0, 0.0, 0.0)),
            "models/buildings/modtransporter2.wssc": ("modtransporter2", (0.0, 0.0, 0.0)),
            "models/buildings/modtransporter3.wssc": ("modtransporter3", (0.0, 0.0, 0.0)),
            "models/buildings/modtransporter4.wssc": ("modtransporter4", (0.0, 0.0, 0.0)),
            # Boss-sector corridor and loose tunnel pieces (Tunnel/Tunnel2/Tunnelpieces).
            "models/buildings/tunnel.wssc": ("tunnel", (0.0, 0.0, 0.0)),
            "models/buildings/tunnel2.wssc": ("tunnel2", (0.0, 0.0, 0.0)),
            "models/buildings/loose.wssc": ("loose", (0.0, 0.0, 0.0)),
            # Ending1.wssc in the retail archive has a corrupt chunk header; Ending2 is unused
            # by any map object, so both are skipped (the scripted ending uses generated Fx).
            # BaseAlpha's landing-pad part (local x77 y35 z-30) is authored around a
            # non-zero pivot; shift it so the pad sits on the RepairBay map object
            # (world 279, 18, 148) like the original base (height and floor aligned).
            "models/buildings/basealpha.wssc": ("basealpha", (0.0, -32.0, 0.0)),
            # Hub.wssc is authored with its repair-bay doorway at world z=-353;
            # the hub map places the RepairBay at z=163.5, so recentre by
            # +515 relative to the Default block translation (8,0,2).
            "models/buildings/hub.wssc": ("hub", (-8.0, 0.0, 513.0)),
        }
        info = scene_map.get(lrel)
        if not info:
            stats["skipped"] += 1
            return
        scene_name, offset = info
        wf, members = decode_wld(raw, rel)
        if wf is None or not members:
            stats["failed"] += 1
            return
        try:
            scene = wssc_scene.parse_scene_bytes(members[0][1], rel)
            manifest = wssc_scene.export_scene(scene, os.path.join(out_dir, "models"), scene_name,
                                               offset=offset)
            models_manifest["scenes/" + scene_name] = {
                "scene": "scenes/%s.json" % scene_name,
                "source": rel,
                "parts": len(manifest["parts"]),
                "faces": sum(p["faces"] for p in manifest["parts"]),
            }
            stats["models"] += 1
        except Exception as exc:  # noqa: BLE001
            print("  ! WSSC parse error %s: %s" % (rel, exc))
            stats["failed"] += 1
        return

    # WTStudio sub-mesh containers (.wsbm) carry the original bitmap skins
    # (enemy hulls, player ship hulls, engine and building textures).
    if ext.lower() == ".wsbm":
        wf, members = decode_wld(raw, rel)
        if wf is None:
            stats["failed"] += 1
            return
        for name, payload in members:
            if payload[:2] == b"\xff\xd8" or payload[:8] == b"\x89PNG\r\n\x1a\n":
                fn = name or (os.path.basename(base) + ".jpg")
                dst = os.path.join(out_dir, "textures", "models", os.path.splitext(fn)[0] + (".jpg" if payload[:2] == b"\xff\xd8" else ".png"))
                os.makedirs(os.path.dirname(dst), exist_ok=True)
                with open(dst, "wb") as fh:
                    fh.write(payload)
                stats["textures"] += 1
            elif payload[:2] == b"BM":
                save_image_bytes(payload, os.path.join(out_dir, "textures", "models", os.path.splitext(name or os.path.basename(base))[0]), stats)
            else:
                stats["skipped"] += 1
        return

    # .wsad / .wsmo (WTStudio actor/motion files), .cab
    stats["skipped"] += 1


def merge_alpha_textures(out_dir: str, stats: Dict[str, int]) -> None:
    """Merge projectile colour + alpha textures listed in items.dat into RGBA PNGs."""
    items_path = os.path.join(out_dir, "data", "items.dat")
    if not os.path.exists(items_path):
        return
    text = open(items_path, "r", encoding="latin1").read()
    tex_dir = os.path.join(out_dir, "textures")
    pairs = set()
    for line in text.splitlines()[1:]:
        cols = line.split(",")
        if len(cols) < 34:
            continue
        shot, alpha = cols[13], cols[14]
        if shot.endswith(".wjp") or shot.endswith(".wpg"):
            pairs.add((shot, alpha))
    # also merge effect sprites that follow the <name>_image + <name>_alpha convention
    for dirpath, _dirs, files in os.walk(tex_dir):
        for fn in files:
            base, ext = os.path.splitext(fn)
            if ext.lower() not in (".jpg", ".png") or not base.lower().endswith("_image"):
                continue
            prefix = base[:-len("_image")]
            for aext in (".jpg", ".png"):
                if os.path.exists(os.path.join(dirpath, prefix + "_alpha" + aext)):
                    pairs.add((os.path.relpath(os.path.join(dirpath, fn), tex_dir),
                               os.path.relpath(os.path.join(dirpath, prefix + "_alpha" + aext), tex_dir)))
                    break
    for shot, alpha in sorted(pairs):
        if alpha in ("", "0") or not alpha.lower().endswith((".wjp", ".wpg", ".jpg", ".png")):
            continue
        shot_base = os.path.splitext(shot)[0]
        alpha_base = os.path.splitext(alpha)[0]
        color_path = os.path.join(tex_dir, shot_base + os.path.splitext(shot)[1]) if os.path.splitext(shot)[1].lower() in (".jpg", ".png") and os.path.exists(os.path.join(tex_dir, shot)) else _find_texture(tex_dir, shot_base)
        alpha_path = os.path.join(tex_dir, alpha_base + os.path.splitext(alpha)[1]) if os.path.splitext(alpha)[1].lower() in (".jpg", ".png") and os.path.exists(os.path.join(tex_dir, alpha)) else _find_texture(tex_dir, alpha_base)
        if not color_path or not alpha_path:
            continue
        try:
            color = Image.open(color_path).convert("RGB")
            amask = Image.open(alpha_path).convert("L").resize(color.size)
            rgba = color.copy()
            rgba.putalpha(amask)
            name = os.path.basename(shot_base)
            if name.endswith("_color"):
                name = name[:-len("_color")]
            out_path = os.path.join(tex_dir, os.path.dirname(shot_base), name + ".png")
            os.makedirs(os.path.dirname(out_path), exist_ok=True)
            rgba.save(out_path, "PNG")
            stats["merged"] += 1
        except Exception as exc:  # noqa: BLE001
            print("  ! alpha merge failed for %s: %s" % (shot, exc))


BLACK_KEYED = ("art/fonts/", "art/bay/icon_", "art/hud/compassrose", "art/hud/compassarrow")


def apply_color_keys(out_dir: str, stats: Dict[str, int]) -> None:
    """Apply the original engine colour keys to UI art.

    The original code calls setColorKey(255, 0, 255) on the HUD/bay/menu bitmaps
    (magenta = transparent) and uses the black background of the font atlases,
    compass and bay icons as transparent.  Convert those pixels to real alpha so
    Godot draws the art the same way.
    """
    base = os.path.join(out_dir, "textures")
    art = os.path.join(base, "art")
    keyed = 0
    for root, _dirs, files in os.walk(art):
        for fn in files:
            if not fn.lower().endswith(".png"):
                continue
            path = os.path.join(root, fn)
            rel = os.path.relpath(path, base).replace("\\", "/")
            stem = os.path.splitext(rel)[0]
            im = Image.open(path)
            if im.mode == "RGBA":
                continue
            rgba = im.convert("RGBA")
            px = rgba.load()
            black_key = stem.startswith(BLACK_KEYED)
            changed = False
            w, h = rgba.size
            for y in range(h):
                for x in range(w):
                    r, g, b, a = px[x, y]
                    if r > 245 and g < 12 and b > 245:
                        px[x, y] = (0, 0, 0, 0)
                        changed = True
                    elif black_key and r < 8 and g < 8 and b < 8:
                        px[x, y] = (0, 0, 0, 0)
                        changed = True
            if changed:
                rgba.save(path, "PNG")
                keyed += 1
    stats["keyed"] = keyed
    print("colour-keyed UI textures:", keyed)


def _find_texture(tex_dir: str, rel_noext: str) -> Optional[str]:
    rel_noext = canonical_texture_rel(rel_noext)
    for ext in (".jpg", ".png"):
        p = os.path.join(tex_dir, rel_noext + ext)
        if os.path.exists(p):
            return p
    return None


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--zip", default=DEFAULT_ZIP)
    ap.add_argument("--out", default=DEFAULT_OUT)
    ap.add_argument("--clean", action="store_true", help="delete output asset dirs first")
    args = ap.parse_args()

    out_dir = args.out
    if args.clean:
        for sub in ("textures", "audio", "models", "data"):
            shutil.rmtree(os.path.join(out_dir, sub), ignore_errors=True)
    for sub in ("textures", "audio", "models", "data"):
        os.makedirs(os.path.join(out_dir, sub), exist_ok=True)

    files = load_localver(args.zip)
    print("localver files in archive:", len(files))
    stats = {"textures": 0, "audio": 0, "models": 0, "cfg": 0, "dat": 0, "skipped": 0, "failed": 0, "merged": 0, "keyed": 0}
    models_manifest: Dict[str, dict] = {}

    for rel in sorted(files):
        if is_skipped(rel):
            stats["skipped"] += 1
            continue
        convert(rel, files[rel], out_dir, stats, models_manifest, files)

    merge_alpha_textures(out_dir, stats)
    apply_color_keys(out_dir, stats)
    font_medium.write_cfg(os.path.join(out_dir, "data", "cfg", "medium.cfg"))
    tstats = terrain_bake.bake_all(out_dir, quiet=True)
    stats["terrain_sheets"] = sum(t["sheets"] for t in tstats)
    stats["terrain_tiles"] = sum(t["unique"] for t in tstats)

    with open(os.path.join(out_dir, "models", "manifest.json"), "w", encoding="utf-8") as fh:
        json.dump(models_manifest, fh, indent=1, sort_keys=True)
        fh.write("\n")
    with open(os.path.join(out_dir, "data", "asset_manifest.json"), "w", encoding="utf-8") as fh:
        json.dump(stats, fh, indent=1, sort_keys=True)

    print("asset build complete:", stats)
    return 0 if stats["failed"] == 0 else 1


if __name__ == "__main__":
    raise SystemExit(main())
