#!/usr/bin/env python3
"""Export the original enemy .wsad actor/motion catalog.

Decodes every enemy .wsad (VFHH actor graph) in
Wildtangent_Dark_Orbit_1.0_Setup.zip with tools/wld3.py and writes the motion
clip names used by the original engine for each enemy actor:

  Icefighter.wsad -> EFighter_IDLE / EFighter_ATTACK / EFighter_DEATH
  Icehider.wsad   -> EHider_CLOSED / EHider_OPEN / EHider_IDLE / EHider_ATTACK / EHider_DEATH
  Icebonker.wsad  -> EBonker_SLEEP_IDLE / EBonker_SLEEP_TO_ATTACK / EBonker_ATTACK_IDLE /
                     EBonker_RECOVER_TO_SLEEP / EBonker_DEATH
  Iceturret.wsad  -> ETurret_IDLE / ETurret_ATTACK
  EBoss*.wsad     -> EBoss*_DFNS_IDLE / OFNS_IDLE / OFNS_CLAWATTACK* / OFNS_DEATH ...

The packed .wsmo payloads are WildTangent wbmo skeletal tracks; EnemyAI and
BossController read these clip names through Models.WsadMotionsFor() to drive
their visible procedural wing/shell/mandible/body rigs.

Output: DarkOrbitPort/assets/data/wsad_motions.json
"""
import json
import os
import re
import sys
import zipfile

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import wld3  # noqa: E402

ROOT = os.path.dirname(HERE)
SETUP_ZIP = os.path.join(ROOT, "Wildtangent_Dark_Orbit_1.0_Setup.zip")
OUT = os.path.join(ROOT, "DarkOrbitPort", "assets", "data", "wsad_motions.json")

MOTION_RE = re.compile(r"([A-Za-z0-9]+_[A-Za-z0-9_]+)\.wbmo")

CANONICAL = {
    "EFighter": ["EFighter_IDLE", "EFighter_ATTACK", "EFighter_DEATH"],
    "EHider": ["EHider_CLOSED", "EHider_OPEN", "EHider_IDLE", "EHider_ATTACK", "EHider_DEATH"],
    "EBonker": ["EBonker_SLEEP_IDLE", "EBonker_SLEEP_TO_ATTACK", "EBonker_ATTACK_IDLE",
                "EBonker_RECOVER_TO_SLEEP", "EBonker_DEATH"],
    "ETurret": ["ETurret_IDLE", "ETurret_ATTACK"],
    "ECarrier": ["ECarrier_IDLE", "ECarrier_SPAWN", "ECarrier_DEATH"],
}


def main() -> int:
    zip_path = sys.argv[1] if len(sys.argv) > 1 else SETUP_ZIP
    zf = zipfile.ZipFile(zip_path)
    actors = {}
    for n in zf.namelist():
        low = n.lower()
        if "/models/enemies/" not in low or not low.endswith(".wsad"):
            continue
        try:
            _, files = wld3.decode_and_unpack(zf.read(n))
        except Exception as exc:
            print("skip", n, exc)
            continue
        for fn, payload in files:
            if not fn.lower().endswith(".tmp"):
                continue
            txt = payload.decode("latin1")
            motions = []
            for m in MOTION_RE.findall(txt):
                if m not in motions:
                    motions.append(m)
            if not motions:
                continue
            actor = motions[0].split("_")[0]
            ent = actors.setdefault(actor, {"motions": []})
            for m in motions:
                if m not in ent["motions"]:
                    ent["motions"].append(m)

    for actor, clips in CANONICAL.items():
        if actor in actors:
            ent = actors[actor]
            for c in clips:
                if c not in ent["motions"]:
                    ent["motions"].append(c)
            order = {c: i for i, c in enumerate(clips)}
            ent["motions"].sort(key=lambda m: (order.get(m, 99), m))

    doc = {
        "source": "Wildtangent_Dark_Orbit_1.0_Setup.zip localver/models/enemies/*.wsad",
        "actors": actors,
    }
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    with open(OUT, "w", encoding="utf-8") as f:
        json.dump(doc, f, indent=1, sort_keys=True)
    print("wrote", OUT, "actors:", {k: len(v["motions"]) for k, v in actors.items()})
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
