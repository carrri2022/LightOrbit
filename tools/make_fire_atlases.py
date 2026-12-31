#!/usr/bin/env python3
"""Rebuild the 2001 explosion fire atlases (RGBA) from the shipped image/alpha pairs.

Source in  DarkOrbitPort/assets/textures/art/effects/:
    exp1_image.png / exp1_alpha.jpg  (also exp2, exp3)
Output:
    exp1_fire.png / exp2_fire.png / exp3_fire.png
The flash sheet uses the already-RGBA art/effects/flash.png directly.
Run from the repository root: python3 tools/make_fire_atlases.py
"""
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
FX = ROOT / "DarkOrbitPort" / "assets" / "textures" / "art" / "effects"

for name in ("exp1", "exp2", "exp3"):
    rgb = Image.open(FX / f"{name}_image.png").convert("RGB")
    alpha = Image.open(FX / f"{name}_alpha.jpg").convert("L")
    if alpha.size != rgb.size:
        alpha = alpha.resize(rgb.size, Image.LANCZOS)
    rgba = rgb.convert("RGBA")
    rgba.putalpha(alpha)
    out = FX / f"{name}_fire.png"
    rgba.save(out)
    print(f"wrote {out.relative_to(ROOT)} {rgba.size}")
