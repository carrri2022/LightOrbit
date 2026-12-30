"""Bakes terrain tile atlases for DarkOrbitPort from the original map data.

Port of the original terrain renderer (terrain/TTILESET.java, terrain/TileTree.java,
terrain/TMAPDEF.java). Each 64x64 map cell shows one brush tile; blendable cells
combine the four corner brushes (cell itself + south, south-east and east neighbours)
with the 4x4 alpha-mask sheets. Unique tiles are packed into 512x512 sheets (8x8
tiles), with a half pixel UV inset exactly like TTILESET.AddTile.

Outputs (per map):
  assets/textures/terrain/<map>_<sheet>.png
  assets/data/maps/terrain_<map>.json  {"tile":64,"cols":W,"rows":H,"sheets":N,
                                       "cells":[sheet*64+slot or -1, ...]}
"""
from __future__ import annotations

import json
import os
import sys

import numpy as np
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, os.path.join(ROOT, "tools"))
from map_parser import parse_map  # noqa: E402

ASSETS = os.path.join(ROOT, "DarkOrbitPort", "assets")
MAPS = os.path.join(ASSETS, "data", "maps")
TEX = os.path.join(ASSETS, "textures")
OUT_TEX = os.path.join(TEX, "terrain")
TILE = 64
SHEET_TILES = 64
SHEET_COLS = 8
SHEET_SIZE = SHEET_COLS * TILE

_texture_index = None
_TEX_ROOT = TEX


def texture_index():
    global _texture_index
    if _texture_index is None:
        _texture_index = {}
        for base, _dirs, files in os.walk(_TEX_ROOT):
            for f in files:
                if f.lower().endswith((".png", ".jpg")):
                    rel = os.path.relpath(os.path.join(base, f), _TEX_ROOT).replace("\\", "/")
                    _texture_index[rel] = os.path.join(base, f)
    return _texture_index


def find_texture(rel: str):
    """Finds a texture by data path ('art/rock/foo.png' or '.wjp' etc.)."""
    idx = texture_index()
    rel = rel.replace("\\", "/")
    if rel in idx:
        return idx[rel]
    stem = os.path.splitext(rel)[0]
    for ext in (".png", ".jpg"):
        if stem + ext in idx:
            return idx[stem + ext]
    return None


def load_tile(rel: str):
    path = find_texture(rel)
    if path is None:
        raise FileNotFoundError("tile texture not found: " + rel)
    im = Image.open(path).convert("RGB")
    if im.size != (TILE, TILE):
        im = im.resize((TILE, TILE), Image.BILINEAR)
    return np.asarray(im, dtype=np.uint8).copy()


def load_alpha(rel: str):
    if not rel:
        return None
    path = find_texture(rel)
    if path is None:
        return None
    im = Image.open(path).convert("RGB")
    if im.size != (TILE * 4, TILE * 4):
        im = im.resize((TILE * 4, TILE * 4), Image.BILINEAR)
    return np.asarray(im, dtype=np.uint8)[:, :, 0].copy()


def blend_tile(ids, tiles, alphas):
    """TileTree.getTile: b=c2 (south), b2=c3 (south-east), b3=c (cell), b4=c4 (east)."""
    b, b2, b3, b4 = ids
    entries = [(b, 1 | (2 if b <= b2 else 0) | (4 if b <= b3 else 0) | (8 if b <= b4 else 0))]
    if b2 != b:
        entries.append((b2, 2 | (1 if b2 <= b else 0) | (4 if b2 <= b3 else 0) | (8 if b2 <= b4 else 0)))
    if b3 != b2 and b3 != b:
        entries.append((b3, 4 | (1 if b3 <= b else 0) | (2 if b3 <= b2 else 0) | (8 if b3 <= b4 else 0)))
    if b4 != b2 and b4 != b and b4 != b3:
        entries.append((b4, 8 | (1 if b4 <= b else 0) | (2 if b4 <= b2 else 0) | (4 if b4 <= b3 else 0)))
    entries.sort(key=lambda e: e[0])
    out = np.zeros((TILE, TILE, 3), dtype=np.float32)
    for i, (g, mask) in enumerate(entries):
        src = tiles[g].astype(np.float32)
        alpha = alphas.get(g)
        if alpha is not None:
            mx, my = mask & 3, mask >> 2
            a = alpha[my * TILE:(my + 1) * TILE, mx * TILE:(mx + 1) * TILE].astype(np.float32)
            a = a[:, :, None]
        else:
            a = None
        if i == 0 or mask == 15:
            out = src.copy()
        else:
            if a is None:
                a = np.ones((TILE, TILE, 1), dtype=np.float32)
            out = np.where(a == 255.0, src, np.where(a == 0.0, out, (src * a + out * (256.0 - a)) / 256.0))
    return np.clip(out + 0.5, 0, 255).astype(np.uint8)


def bake_map(dat_path: str, assets_dir: str, preview_dir: str | None = None):
    global _texture_index, _TEX_ROOT
    _TEX_ROOT = os.path.join(assets_dir, "textures")
    _texture_index = None
    out_tex_dir = os.path.join(_TEX_ROOT, "terrain")
    out_json_dir = os.path.join(assets_dir, "data", "maps")
    map_key = os.path.splitext(os.path.basename(dat_path))[0]
    m = parse_map(open(dat_path, "rb").read())
    tw, th = m["tilesWide"], m["tilesHigh"]
    brushes = {b["id"]: b for b in m["brushes"]}
    tiles = {bid: load_tile(b["name"]) for bid, b in brushes.items()}
    alphas = {bid: (load_alpha(b["alpha"]) if b["blend"] else None) for bid, b in brushes.items()}
    tile_ids = list(m["tiles"])
    blend_flag = {bid: bool(b["blend"]) for bid, b in brushes.items()}

    # The original editor marks cells under buildings as hidden (0xFFFF) and has
    # invisible "hidden.wpg" brushes.  Skipping them left black holes wherever a
    # building or Catwalk room did not cover the terrain.  Fill every hidden cell
    # with the brush of its nearest visible neighbour so the ground is continuous.
    hidden_brush = {bid for bid, b in brushes.items() if "hidden" in (b.get("name") or "").lower()}

    from collections import deque

    def dark_tile(t):
        b = brushes.get(t) or {}
        nm = (b.get("name") or "").lower()
        return "darkrock" in nm or "darklava" in nm or "lavafire" in nm

    # Fill hidden cells from the nearest visible NORMAL tile, never from the
    # near-black darkrock/darklava brush, otherwise large black rectangles show
    # up where buildings used to cover the terrain.
    filled = [None] * (tw * th)
    hidden_flags = [False] * (tw * th)
    q = deque()
    for fz in range(th):
        for fx in range(tw):
            idx = fx + fz * tw
            t = tile_ids[idx]
            is_hidden = t == 0xFFFF or t not in brushes or t in hidden_brush
            hidden_flags[idx] = is_hidden
            if not is_hidden and not dark_tile(t):
                filled[idx] = t
                q.append((fx, fz))
    while q:
        fx, fz = q.popleft()
        src = filled[fx + fz * tw]
        for nx, nz in ((fx - 1, fz), (fx + 1, fz), (fx, fz - 1), (fx, fz + 1)):
            if nx < 0 or nz < 0 or nx >= tw or nz >= th:
                continue
            idx = nx + nz * tw
            if filled[idx] is None:
                filled[idx] = src
                q.append((nx, nz))
    for i in range(tw * th):
        if hidden_flags[i] and filled[i] is not None:
            tile_ids[i] = filled[i]
    # Any hidden cell that still has no fill (unreachable normal tile) keeps its
    # previous neighbour brush instead of an invalid tile id.
    for fz in range(th):
        for fx in range(tw):
            idx = fx + fz * tw
            if hidden_flags[idx] and (tile_ids[idx] == 0xFFFF or tile_ids[idx] not in brushes):
                for nx, nz in ((fx - 1, fz), (fx + 1, fz), (fx, fz - 1), (fx, fz + 1)):
                    if 0 <= nx < tw and 0 <= nz < th:
                        nt = tile_ids[nx + nz * tw]
                        if nt in brushes and nt not in hidden_brush:
                            tile_ids[idx] = nt
                            break

    def tid_at(fx, fz):
        if fx < 0 or fz < 0 or fx >= tw or fz >= th:
            return 0xFFFF
        return tile_ids[fx + fz * tw]

    unique = {}       # key -> index
    order = []        # keys in first-use order
    cell_code = {}    # (fx,fz) -> index

    for fz in range(th):
        for fx in range(tw):
            c = tid_at(fx, fz)
            if c == 0xFFFF or c not in brushes:
                continue
            if not blend_flag[c]:
                key = ("N", c)
            else:
                i8 = 1 if fx + 1 < tw else 0
                i9 = 1 if fz + 1 < th else 0
                c2 = tid_at(fx, fz + i9)
                if c2 == 0xFFFF or c2 not in brushes or not blend_flag[c2]:
                    c2 = c
                c3 = tid_at(fx + i8, fz + i9)
                if c3 == 0xFFFF or c3 not in brushes or not blend_flag[c3]:
                    c3 = c
                c4 = tid_at(fx + i8, fz)
                if c4 == 0xFFFF or c4 not in brushes or not blend_flag[c4]:
                    c4 = c
                key = ("M", c2, c3, c, c4)
            if key not in unique:
                unique[key] = len(order)
                order.append(key)
            cell_code[(fx, fz)] = unique[key]

    # build tiles
    tile_imgs = []
    for key in order:
        if key[0] == "N":
            tile_imgs.append(tiles[key[1]])
        else:
            _, c2, c3, c, c4 = key
            tile_imgs.append(blend_tile((c2, c3, c, c4), tiles, alphas))

    sheets = (len(tile_imgs) + SHEET_TILES - 1) // SHEET_TILES
    os.makedirs(out_tex_dir, exist_ok=True)
    os.makedirs(out_json_dir, exist_ok=True)
    atlas = [np.zeros((SHEET_SIZE, SHEET_SIZE, 3), dtype=np.uint8) for _ in range(sheets)]
    for idx, img in enumerate(tile_imgs):
        sheet, slot = divmod(idx, SHEET_TILES)
        sx, sy = (slot % SHEET_COLS) * TILE, (slot // SHEET_COLS) * TILE
        atlas[sheet][sy:sy + TILE, sx:sx + TILE] = img
    for i, sheet in enumerate(atlas):
        Image.fromarray(sheet, "RGB").save(os.path.join(out_tex_dir, "%s_%d.png" % (map_key, i)))

    cells = [-1] * (tw * th)
    for (fx, fz), idx in cell_code.items():
        sheet, slot = divmod(idx, SHEET_TILES)
        cells[fx + fz * tw] = sheet * 64 + slot
    out = {"map": m["mapName"], "tile": TILE, "cols": tw, "rows": th, "sheets": sheets, "cells": cells}
    with open(os.path.join(out_json_dir, "terrain_%s.json" % map_key), "w", encoding="utf-8") as fh:
        json.dump(out, fh, separators=(",", ":"))

    if preview_dir:
        os.makedirs(preview_dir, exist_ok=True)
        # downscaled overview with vertex colour modulation
        scale = 8
        img = Image.new("RGB", (tw * scale, th * scale), (0, 0, 0))
        vw = m["vertsWide"]
        vh = m["vertsHigh"]
        cols = list(m["vertexColors"])
        # Fill black vertex colours (stored under hidden building cells) from neighbours.
        cq = deque(i for i in range(vw * vh) if (cols[i] & 0xFFFFFF) != 0)
        while cq:
            idx = cq.popleft()
            cx, cz = idx % vw, idx // vw
            for ni in ((idx - 1) if cx > 0 else -1, (idx + 1) if cx + 1 < vw else -1,
                       (idx - vw) if cz > 0 else -1, (idx + vw) if cz + 1 < vh else -1):
                if ni >= 0 and (cols[ni] & 0xFFFFFF) == 0:
                    cols[ni] = cols[idx]
                    cq.append(ni)
        for fz in range(th):
            for fx in range(tw):
                code = cells[fx + fz * tw]
                if code < 0:
                    continue
                sheet, slot = divmod(code, SHEET_TILES)
                sx, sy = (slot % SHEET_COLS) * TILE, (slot // SHEET_COLS) * TILE
                t = Image.fromarray(atlas[sheet][sy:sy + TILE, sx:sx + TILE], "RGB").resize((scale, scale), Image.BILINEAR)
                c = cols[fx + fz * vw]
                r, g, b = c & 255, (c >> 8) & 255, (c >> 16) & 255
                t = Image.fromarray((np.asarray(t, dtype=np.float32) * np.array([r, g, b], dtype=np.float32) / 255.0 + 0.5).astype(np.uint8), "RGB")
                img.paste(t, (fx * scale, fz * scale))
        img.save(os.path.join(preview_dir, "terrain_%s_overview.png" % map_key))
        # full-res crop near the map centre
        cx, cz = tw // 2 - 8, th // 2 - 8
        crop = Image.new("RGB", (16 * TILE, 16 * TILE))
        for dz in range(16):
            for dx in range(16):
                fx, fz = cx + dx, cz + dz
                if fx < 0 or fz < 0 or fx >= tw or fz >= th:
                    continue
                code = cells[fx + fz * tw]
                if code < 0:
                    continue
                sheet, slot = divmod(code, SHEET_TILES)
                sx, sy = (slot % SHEET_COLS) * TILE, (slot // SHEET_COLS) * TILE
                crop.paste(Image.fromarray(atlas[sheet][sy:sy + TILE, sx:sx + TILE], "RGB"), (dx * TILE, dz * TILE))
        crop.save(os.path.join(preview_dir, "terrain_%s_crop.png" % map_key))

    return {"map": map_key, "tiles": tw * th, "used": len(cell_code), "unique": len(tile_imgs), "sheets": sheets}


def bake_all(assets_dir: str, preview_dir: str | None = None, names=None, quiet: bool = False):
    maps_dir = os.path.join(assets_dir, "data", "maps")
    if not names:
        names = sorted(f for f in os.listdir(maps_dir) if f.endswith(".dat"))
    stats = []
    for n in names:
        p = n if os.path.isabs(n) else os.path.join(maps_dir, os.path.basename(n))
        stats.append(bake_map(p, assets_dir, preview_dir))
        if not quiet:
            print("terrain", stats[-1])
    return stats


def main(argv):
    preview_dir = None
    if "--preview" in argv:
        preview_dir = argv[argv.index("--preview") + 1]
    assets_dir = ASSETS
    if "--assets" in argv:
        assets_dir = argv[argv.index("--assets") + 1]
    names = [a for a in argv if a.endswith(".dat")]
    bake_all(assets_dir, preview_dir, names)
    return 0


if __name__ == "__main__":
    main(sys.argv[1:])
