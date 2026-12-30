# Scenes

`main/Main.tscn` is the only Godot scene file. It contains a single `Node3D` with
`scripts/Core/Main.cs`, which creates the `GameManager` and all runtime objects
from code:

- 3D world, terrain and entities: `scripts/Terrain/TerrainBuilder.cs`,
  `scripts/Entities/*`, `scripts/Combat/Projectile.cs`, `scripts/World/*`
- UI canvases (`Control` nodes with custom `_Draw`): `scripts/UI/HudLayer.cs`,
  `MenuUI.cs`, `RepairBayUI.cs`, `UiUtil.cs`

Player ships, enemies, the boss and projectiles are procedural meshes built with
`scripts/Core/Models.cs` (the original `.wsad`/`.wsgo`/`.wsbm` actor models cannot
be decoded by the asset pipeline, so only `.wt` static models are loaded as OBJ).
This is why the folders `player/`, `enemies/`, `weapons/`, `world/` and `ui/` do
not contain separate `.tscn` files: every object is assembled at runtime.
