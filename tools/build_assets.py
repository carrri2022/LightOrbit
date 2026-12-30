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
import font_medium  # noqa: E402
import terrain_bake  # noqa: E402

from PIL import Image  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DEFAULT_ZIP = os.path.join(ROOT, "Wildtangent_Dark_Orbit_1.0_Setup.zip")
DEFAULT_OUT = os.path.join(ROOT, "DarkOrbitPort", "assets")

TEXTURE_EXT = {".png", ".jpg", ".jpeg", ".bmp", ".gif"}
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


def convert(rel: str, raw: bytes, out_dir: str, stats: Dict[str, int], models_manifest: Dict[str, dict]) -> None:
    low = rel.lower()
    base, ext = os.path.splitext(rel)

    if ext.lower() in TEXTURE_EXT:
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
                outname = base + ".jpg"
                if payload[:8] == b"\x89PNG\r\n\x1a\n":
                    save_image_bytes(payload, os.path.join(out_dir, "textures", base), stats)
                else:
                    dst = os.path.join(out_dir, "textures", outname)
                    os.makedirs(os.path.dirname(dst), exist_ok=True)
                    with open(dst, "wb") as fh:
                        fh.write(payload)
                    stats["textures"] += 1
            elif ext.lower() == ".wpg":
                save_image_bytes(payload, os.path.join(out_dir, "textures", base), stats)
            elif ext.lower() in (".wwv", ".wswv"):
                if payload[:4] == b"RIFF":
                    dst = os.path.join(out_dir, "audio", base + ".wav")
                    os.makedirs(os.path.dirname(dst), exist_ok=True)
                    with open(dst, "wb") as fh:
                        fh.write(payload)
                    stats["audio"] += 1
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

    # WTStudio .wsgo geometry (VIPM): original enemy/boss meshes and the
    # repair bay landing pad. Other .wsad/.wssc scenes remain unsupported.
    if ext.lower() == ".wsgo":
        lrel = rel.replace("\\", "/").lower()
        base_name = os.path.basename(lrel)
        enemy_names = ("efighter.wsgo", "ehider.wsgo", "ebonker.wsgo", "eturret.wsgo",
                       "esapper.wsgo", "ecarrier.wsgo")
        boss_names = ("ebosseggsac.wsgo", "ebosshead.wsgo", "ebossleftclaw.wsgo",
                      "ebossleftspawntube.wsgo", "ebossmain.wsgo", "ebossrightclaw.wsgo",
                      "ebossrightspawntube.wsgo")
        out_rel = None
        if lrel.startswith("models/enemies/"):
            if base_name in enemy_names or base_name in boss_names:
                out_rel = os.path.join("models", "enemies", os.path.splitext(base_name)[0] + ".obj")
        elif lrel == "models/resources/landing pad.wsgo":
            out_rel = os.path.join("models", "buildings", "landingpad.obj")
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
        else:
            stats["skipped"] += 1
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

    # .wsad / .wssc / .wsmo (WTStudio actor/scene/motion files), .cab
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
        convert(rel, files[rel], out_dir, stats, models_manifest)

    merge_alpha_textures(out_dir, stats)
    apply_color_keys(out_dir, stats)
    font_medium.write_cfg(os.path.join(out_dir, "data", "cfg", "medium.cfg"))
    tstats = terrain_bake.bake_all(out_dir, quiet=True)
    stats["terrain_sheets"] = sum(t["sheets"] for t in tstats)
    stats["terrain_tiles"] = sum(t["unique"] for t in tstats)

    with open(os.path.join(out_dir, "models", "manifest.json"), "w", encoding="utf-8") as fh:
        json.dump(models_manifest, fh, indent=1, sort_keys=True)
    with open(os.path.join(out_dir, "data", "asset_manifest.json"), "w", encoding="utf-8") as fh:
        json.dump(stats, fh, indent=1, sort_keys=True)

    print("asset build complete:", stats)
    return 0 if stats["failed"] == 0 else 1


if __name__ == "__main__":
    raise SystemExit(main())
