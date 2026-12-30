# LightOrbit
Modern port/remake of abandonware Dark Orbit (2001) game

# Dark Orbit (2001) — Godot 4 / C# Standalone Port

A modern, cross-platform C# and Godot 4 re-implementation of WildTangent's 2001 single-player 3D space shooter **Dark Orbit**, eliminating the obsolete WildTangent WebDriver, Microsoft JVM, and IE/ActiveX dependencies.

---

## 1. Original Architecture Analysis (`darkorbit.cab`)

The original game consists of **138 Java `.class` files** organized into 6 clean packages [0.1.3]:

| Package | Key Original Classes | Responsibility | Godot 4 / C# Equivalent |
| :--- | :--- | :--- | :--- |
| `darkorbit.dark` | `game`, `player`, `camControl`, `nme*`, `I_Weapon`, `WP_*`, `WSP_*`, `Trigger`, `TSCRIPTEDSEQUENCE` | Core loop, player ship, camera, enemies (`nmeFighter`, `nmeBonker`, `nmeHider`, `nmeTurret`, `nmeBoss`), weapons, and scripted map triggers [0.1.3]. | `Node3D` / `CharacterBody3D` scenes + C# state machines & signals. |
| `darkorbit.terrain` | `scape`, `TMAPDEF`, `TMAPPATCH`, `TileTree`, `UberImage`, `TTILESET` | Heightmap/patch terrain loader (`maps/*.wdat`), tile blending, and spatial culling [0.1.1, 0.1.3]. | `MeshInstance3D` / `ArrayMesh` procedural terrain generator reading `.wdat` files. |
| `darkorbit.rbay` | `cRBay`, `cBuySell`, `cEquipped`, `cInventory`, `cDescPane` | Repair Bay & Equipment Shop UI [0.1.3]. | Godot `Control` / `CanvasLayer` UI scenes. |
| `darkorbit.menu` | `cMenu`, `MenuMain`, `MenuSave`, `MenuLoad`, `MenuOptions`, `MenuControls` | Main menu, keybindings, and save/load screens [0.1.3]. | Godot `Control` UI + JSON `FileAccess` save manager. |
| `darkorbit.pStats` | `config_t`, `cDarkItemStats`, `cEquipPlacementStats`, `cStatsManager` | Parser for `items.wdat`, `bayconfig.wdat`, and `messages.wcfg` [0.1.1, 0.1.3]. | C# `Resource` classes or JSON/`.wdat` parser. |
| `darkorbit.util` | `DataStorage`, `MATH`, `VEC3D`, `MATRIX4x3`, `PLANE3D` | Save-state key-value store (`DataStorage`) and 3D math helpers [0.1.3]. | Godot's built-in `Vector3`, `Transform3D`, `Plane`, and `System.Text.Json`. |

---

## 2. Recommended Godot 4 Project Structure

Mirror the original package separation so ported Java logic stays easy to cross-reference:

```text
DarkOrbitPort/
├── project.godot
├── DarkOrbitPort.csproj
├── assets_raw/                 # Unmodified files from Wildtangent_Dark_Orbit_1.0_Setup/localver/
├── assets/                     # Converted Godot-ready assets
│   ├── models/                 # .glb / .obj converted from .wt, .wssc, .wsbm
│   ├── textures/               # .png converted from .wjp, .wpg
│   ├── audio/                  # .wav / .ogg converted from .wswv / audio files
│   └── data/                   # Copied .wdat and .wcfg files (maps, items, bayconfig, messages)
├── scenes/
│   ├── main/                   # Main.tscn, GameWorld.tscn
│   ├── player/                 # PlayerShip.tscn, CameraRig.tscn
│   ├── enemies/                # Fighter.tscn, Bonker.tscn, Hider.tscn, Turret.tscn, Boss.tscn
│   ├── weapons/                # Projectile.tscn, Missile.tscn, Mortar.tscn, Mine.tscn
│   ├── world/                  # SlidingDoor.tscn, RepairBay.tscn, Collectible.tscn, TriggerZone.tscn
│   └── ui/                     # HUD.tscn, RepairBayUI.tscn, MainMenu.tscn, SaveLoadMenu.tscn
└── scripts/
    ├── Core/                   # GameManager.cs, SaveSystem.cs (replaces DataStorage.class)
    ├── Data/                   # WdatParser.cs, ItemStats.cs, BayConfig.cs (replaces pStats/)
    ├── Terrain/                # MapLoader.cs, TerrainBuilder.cs (replaces terrain/)
    ├── Entities/               # ShipBase.cs, PlayerController.cs, EnemyAI.cs, BossController.cs
    ├── Combat/                 # WeaponSystem.cs, ProjectileBase.cs, CollisionHelper.cs
    └── UI/                     # HudController.cs, RepairBayController.cs, MenuController.cs
