# LightOrbit — Dark Orbit (2001) Godot 4 / C# port

A standalone, cross-platform remake of WildTangent's 2001 single-player 3D space
shooter **Dark Orbit**, built with **Godot 4.3 (.NET / C#)**. It runs the original
game data (maps, item stats, enemy definitions, scripts, textures, audio and `.wt`
models) without the WildTangent WebDriver, the Microsoft JVM, ActiveX or Internet
Explorer.

---

## 1. Build and run

Requirements:

- .NET SDK 8.0
- Godot 4.3 stable, .NET (mono) build — `Godot_v4.3-stable_mono_win64` / `..._mono_linux_x86_64`

```bash
# 1. Build the C# assembly
cd DarkOrbitPort
dotnet build

# 2. Launch the game (or open project.godot in the Godot editor and press F5)
godot --path DarkOrbitPort
```

Headless smoke test (boots the title screen, starts a new game, docks, buys and
equips items, fires every weapon family, saves, loads all five maps, defeats the
boss, checks pause/victory/title and reloads the save):

```bash
godot --headless --path DarkOrbitPort -- smoke
```

Saved game: `user://savegame.json`
(Windows: `%APPDATA%\Godot\app_userdata\Dark Orbit (Godot Port)\savegame.json`,
Linux: `~/.local/share/godot/app_userdata/Dark Orbit (Godot Port)/savegame.json`).

---

## 2. Controls (read from the original `dark.cfg`)

| Action | Keys |
| :--- | :--- |
| Thrust forward | `E` or `Up` |
| Brake / slow down | `D` or `Down` |
| Strafe left / right | `S` / `F` (or `Left` / `Right`) |
| Aim / turn | Mouse cursor (the ship turns toward it) |
| Fire primary weapons | `Space` or Left Mouse |
| Fire secondary weapon | Right Mouse |
| Cycle secondary launcher | `W` (or `Q`) |
| Toggle gun slot 1–4 | `1` `2` `3` `4` (or click the HUD slot) |
| Zoom camera in / out | `A` / `Z` |
| Recenter camera | `R` |
| Pause menu | `P` |
| Advance briefing text | `Enter` or Middle Mouse (`Space` is primary fire) |
| Toggle fullscreen | `Backslash` |

Buttons are bound by `scripts/Core/Controls.cs` from the `keys` section of
`assets/data/cfg/dark.cfg`, so the classic bindings are preserved.

---

## 3. What is implemented

### Game flow
- Title screen (`art/menu/dosplash.jpg`), difficulty select (Cadet, Pilot, Ace,
  Hero with the original scalers), Load screen, Controls screen, Pause overlay,
  Victory screen; the in-flight HUD is rebuilt from the original `hud.java`
  layout: original `art/hud` bitmaps, the original 10pt and medium bitmap fonts,
  fog-of-war minimap, compass, briefing banner and weapon icon slots.
- Game dialog text comes from the original `messages.cfg`: every trigger
  briefing (77 in the four later maps, all resolved), the HUD advance/death/
  pause strings, Repair Bay labels, the load-screen story captions (also shown
  longer and skippable with the advance key or a click), and the original
  random quit questions from `menus/quit`. Short status notices (pickups,
  purchases, unlocks) are still port-written helper text. Like the original `hud.out()`, the
  briefing pane stays open until the player presses the advance-text key
  (`Enter` or middle mouse); later messages queue and the pane shows
  `Queued: N`. `\p`/`\P` in the message file becomes a paragraph break.
  Menu buttons, the pause list and the Controls screen use the original
  `messages.cfg` / `dark.cfg` labels, and menus play `beep4` on click and
  `beep6` on hover like the original `cMenu`.
- Five sectors with the original names and map data:
  1. **Awakenings** (`ice`) — 173 enemies, 66 resource patches, 70 triggers
  2. **Transitions** (`hub`) — station map, 4 teleport gates, repair bay
  3. **ISR** (`maze`) — 157 enemies, key/hull/engine/weapon unlocks
  4. **StarTech** (`ravines`) — 197 enemies, elites (`L3HiderBoss`)
  5. **Derailed!** (`boss`) — 69 enemies + the seven-part **IceBug** boss
     (body, head, two claws, two spawn tubes, egg sac)
- Loading screens from `art/load/*` and a progress bar between levels.

### Flight and combat
- Player flight ported from `player.java`: thrust/brake with energy drain,
  strafing momentum, mass factor, turn rate toward the mouse, banking, speed
  clamp, camera zoom/recenter, safe terrain slide instead of instant death.
- Hull / shield / energy model: shield absorbs damage first, shield recharge
  after 1.3 s without damage (recharge column ×3 per second), energy drains on
  thrust, strafe and weapon fire and regenerates at the engine recharge rate.
- All 9 primary weapons from `items.dat`: Pulse Laser, Fusion Beam (piercing
  beam), Hell Cannon, Rail Gun (instant piercing line), Ripper Discs, Plasmoid
  (hold to charge, release to fire), Phase Field (area blast), Lightning Gun
  (chains to the target nearest the cursor), The Reaper (splash warhead).
- All 10 secondary items: Stinger, Seeker (homing), Swarmer (×4), Flares (×4
  random), Torpedo, Mortar (lobbed shell that lands on the cursor), Mine,
  The Bomb (big splash), Translocator (return to respawn point when >50 units
  away), Mercuroboost (+50 hull).
- Enemy roster from `objects.cfg` with level and difficulty scalers:
  - **Bloodwasp** fighters (`IFighter`, `IFighter2-4`, `superfighter`,
    `Fighterfusion` with fusion beam) — flank and shoot.
  - **Bruiser** bonkers (`IBonker` 1-4, `L4BonkerBoss`, `MiniBonker`) — chase,
    charge and ram with knockback.
  - **Demonseed** hiders (`IHider`, `IHiderb`, `IHider2-4`, `L3HiderBoss`) — hide
    underground, rise, hover and zap with lightning, sink when hurt.
  - **Turrets** (`ITurret` 1-4) — static emplacements that track and fire.
  - Enemy weapon stats, pain/attack/activate/death sounds and drop tables come
    from `objects.cfg`. On death the game rolls the drop list once and spawns at
    most one collectible or `DroppedRes` crystal patch at the kill point, like
    `nme.DropStuff`. Energy, shield and health pickups use their original
    `enginepowerup` / `shieldpowerup` / `healthpowerup` models, rise to the
    flight plane, spin, and only give their bonus when the player flies into
    them. Kills do not add cargo directly.
- **IceBug boss** (`/Bosses/IceBug`): body, head, two claws, two spawn tubes,
  egg sac. Independent hit zones, head bolts, claw swipes, larva spawning,
  egg-sac healing; destroying the body ends the fight and unlocks the launch
  pads. Uses the original decoded `EBoss*` `.wsgo` meshes and textures.
- Enemy fighters, bonkers, hiders, turrets and the boss use the original
  decoded `.wsgo` VIPM geometry from `models/enemies/resources` and
  `models/enemies/bugboss/resources` with the original per-tier skins.
- Pickups: Key cards, hull blueprints (`Hull2-4`), engines (`Engine3/4`),
  power cells, techno relic, canister, fusion drop, explosives cache, abandoned
  processor. Unlock triggers (`action 15`) and the hub Hell Cannon gift
  (`action 23`) work as in the original scripts.
- Ground resources (`gResource`, `bigResource`, `DroppedRes`) are mined by
  flying close; cargo is capped by hull cargo space plus cargo pods.

### Repair Bay and economy
- Fly within about 12 units of the **Repair Bay** map point to dock as in
  `repairBay.update` (no key press). The pad uses the original map model
  (`models/landing pad.wsad` -> `landing pad.wsgo` VIPM mesh) with the original
  `RepairbayFloor` texture. The ship is pulled in and turns to the bay heading,
  then hull, shield and energy are fully restored and cargo is banked into
  Malidium (the single shop currency). Leaving places the ship at the original
  `shipLeavingOffset` (10, 0, 10) from the bay.
- Shop categories: Primary, Secondary, Shields, Engines, Hulls, Cargo pods.
  Buy items that were unlocked by pickups/triggers, equip weapons into allowed
  gun mounts (mount count from `bayconfig.dat`), remove a gun from slot 2-4,
  load secondary launchers with 10-round packs, switch shields/engines/hulls,
  and leave the bay.
- Starting loadout: MC Skimmer (601), engine 501, shield 401, Pulse Laser,
  10 Stinger rounds; initial shop unlocks 101, 201, 202, 209, 210, 401, 402,
  501, 502, 601, 801, 802.

### Persistence
- `System.Text.Json` save in `user://savegame.json` (replaces `DataStorage`):
  difficulty, level, position, heading, equipped hull/engine/shield, primary
  slots and enabled flags, secondary slots with ammo, unlock/owned lists, cargo
  bonus, Malidium bank, hull/shield/energy, flags, kill counters, deaths, time
  played and boss-defeated flag. Autosave at new game, on leaving a Repair Bay
  and on victory; manual save from the Pause menu; load from title or pause.

---

## 4. Project layout

```text
DarkOrbitPort/
├── project.godot              # 1280x720, GL Compatibility, main scene Main.tscn
├── DarkOrbitPort.csproj       # Godot.NET.Sdk 4.3.0, net8.0
├── assets/
│   ├── data/                  # items.dat bayconfig.dat maps/*.dat cfg/*.cfg
│   │                          # + baked terrain_<map>.json tile maps
│   ├── models/                # 64 .wt models + 14 original .wsgo meshes as OBJ + manifest.json
│   ├── textures/              # 369 original textures (PNG/JPG) + merged RGBA shots
│   │   └── terrain/           # baked 512x512 terrain tile atlases (8x8 tiles)
│   └── audio/                 # 102 WAV sounds decoded from .wwv + music/*.wav
├── scenes/main/Main.tscn      # root scene (see scenes/README.md)
└── scripts/
    ├── Core/    Assets, AudioManager, Controls, GameManager, Main, Models, SaveSystem
    ├── Data/    ConfigScript, WdatParser, ItemDatabase, GameScripts
    ├── Terrain/ MapLoader, TerrainBuilder
    ├── Entities/ PlayerController, EnemyAI, BossController
    ├── Combat/  Projectile
    ├── World/   TriggerZone, Pickup, GroundResource, RepairBay, TransporterGate
    └── UI/      UiUtil, BitmapFont, HudLayer, MenuUI, RepairBayUI
```

Assets are loaded directly at runtime with `FileAccess` / `Image` /
`AudioStreamWav` (no editor import step is required).

---

## 5. Asset pipeline (`tools/`)

| Tool | Purpose |
| :--- | :--- |
| `tools/wld3.py` | Decoder for the WLD3 XOR-obfuscated WildTangent container format |
| `tools/pwt.py` | Decoder for PWT `.wt` model files and Wavefront OBJ exporter |
| `tools/wsgo_mesh.py` | Decoder for `.wsgo`/`.wbgo` geom VIPM meshes and OBJ exporter |
| `tools/render_music.py` | Decodes `.wmd` MIDI containers and renders them to WAV with TinySoundFont + a GM SoundFont |
| `tools/map_parser.py` | Decoder for `maps/*.wdat` (DAT101A terrain) with world-space object positions |
| `tools/terrain_bake.py` | Reproduces the original `TileTree.getTile` brush blend and bakes 8x8 tile atlases per map |
| `tools/cfgscript.py` | Python parser for the Dark Orbit config scripts |
| `tools/font_medium.py` | Built-in "medium" font glyph table (from `TFONT.java`), written as `medium.cfg` |
| `tools/build_assets.py` | Batch conversion of the 2001 setup archive into `DarkOrbitPort/assets` |

Rebuild every asset from the original archive:

```bash
python3 tools/build_assets.py            # reads Wildtangent_Dark_Orbit_1.0_Setup.zip
```

Output of the last run: 369 textures, 102 audio files, 64 `.wt` + 14 `.wsgo`
models, 13 configs (plus the generated `medium.cfg`), 9 data/map files,
13 merged RGBA effect/projectile sprites, 77 colour-keyed UI textures, terrain
tile atlases (15 sheets, 767 tiles) and 6 `terrain_<map>.json` files, 0
failures. The 5 `.wmd` songs live in `assets/audio/music/` (rendered
separately by `tools/render_music.py`).

Music tracks are rendered separately from the original `.wmd` MIDI files
(requires `tinysoundfont` and a GM SoundFont such as GeneralUser GS):

```bash
PYTHONPATH=/tmp/pylib python3 tools/render_music.py --out /tmp/music16 \
  --rate 16000 --sf2 /tmp/sf/GeneralUser-GS.sf2
cp /tmp/music16/*.wav DarkOrbitPort/assets/audio/music/
```

Notes on formats:

- `.wt` models use the PWT bitfield format; all 64 models parse with
  `consumed == total`.
- `.wsgo` files use the WildTangent VIPM geometry format. The decoder reads
  the bone/material header, byte-planar 16-bit quantized positions/normals/UVs
  and triangle list. Enemies (`EFighter`, `EHider`, `EBonker`, `ETurret`), the
  IceBug boss parts (`EBossMain`, `EBossHead`, claws, tubes, egg sac), the
  player ships (`ship1-4`), engines (`engine1/2/4`, `e3ship2/3/4`), shield,
  Repair Bay arm and landing pad (`models/resources/landing pad.wsgo`) are
  converted to OBJ and rendered with their original skins.
- `.wssc` Studio building scenes are decoded by `tools/wssc_scene.py` (VFHH
  directory, `ResIndex` material table, `taMg` texture scales, `ifeg` texture
  transforms, `AVEG` vertices and BSP face lists). `ModBay` (repair bay shell),
  `ModTransporter` (gates), `ModSpawn`/`ModSpawn2` (spawn rooms and rings),
  `ModDoor*`, `ModTower`, `BaseAlpha` and the hub station `Hub.wssc` are
  exported as one OBJ per texture with a JSON manifest and placed at their
  exact map position and rotation.
- Sound effects in `.wwv` are Microsoft IMA ADPCM (format tag 2); the asset
  builder decodes every block to 16-bit PCM WAV (all 101 original sound files
  plus 5 rendered music tracks).
- Static `.wt` models are rendered directly at true scale from the map data:
  spires, steel doors, fake walls, power buttons and icons, pickups (keys,
  canisters, power cells, ship/engine blueprints, the abandoned processor wreck,
  the original engine/shield/health power-up drops), the ground resource pile /
  crystal models, the hull 602-604 ship pickup meshes and the repair bay parts.
- Enemy skins are the exact original ones from each enemy's `.wsad` actor
  definition (e.g. `IFighter` -> `EFighter_pink`, `IHider2` -> `EHider_green`,
  `ITurret3` -> `ETurret_red`, `MiniBonker` -> `EBonker_yellow`).
- The Repair Bay screen uses the original `art/inv/composite.wpg` sprite sheet:
  the `baybmps.dat` sprite rectangles, the `bayconfig.dat` hull slot layouts and
  the original `cRBay` screen-anchored 640x480 positions: equipped panel at
  `(25, screenY-475)`, inventory right-aligned at `(screenX-w-25, screenY-475)`,
  Build/Reclaim at `(inventoryX-101, screenY-220)` and Exit centred at
  `(screenX/2-45, screenY-168)`. It has no painted backdrop: the live 3D view and
  the original HUD strip stay visible, and a rotating 3D model of the current
  hull is drawn in the centre gap.
- Rendering quality: 4x MSAA, anisotropic texture filtering, higher-polygon
  procedural primitives (spheres 28x14, ellipsoids 32x16, cylinders 22 segments,
  cones 18 segments) and an original `models/shield.jpg` energy shield around
  the ship.
  A warm key light with PCF shadows lights the 3D models (hulls, enemies, props,
  pickups) for depth; only solid lit parts cast shadows, and the terrain stays
  unshaded so its original tile colours and vertex colours are exact. The ship
  shield bubble uses the original `models/shield.jpg` swirl skin. Fog and background follow `game.java`: black space
  and no fog on every level except `boss`, which uses the `orbit.cfg` fog values
  (start 110, end 200, RGB 90,90,230) with the background set to the fog colour.
- Terrain is baked with the original renderer algorithm: each 64x64 map cell
  is blended from its four corner brushes with the 4x4 alpha masks (lowest
  brush first, `(src*a + out*(256-a))/256`), packed into 8x8-tile 512x512
  atlases and drawn in one mesh per sheet with raw vertex colours. Maps with
  all patches hidden (the hub) get a station floor plane instead.
- Paired effect/weapon textures (`*_image` + `*_alpha`, `*_color` + `*_alpha`)
  are merged into RGBA PNGs.
- UI art is colour-keyed exactly like the original engine: magenta `#FF00FF`
  becomes transparent in the `art/` bitmaps (HUD, bay, menu, load screens,
  composite bay art) and the black background of the font atlases, compass
  and bay item icons becomes transparent.
- Fonts: `assets/data/cfg/{10pt,12ptblue,12ptgrey,18ptblue,18ptgrey,...}.cfg`
  are the original `.wcfg` glyph tables, and `medium.cfg` is generated from the
  hard-coded glyph table in `TFONT.java`. `UI/BitmapFont.cs` renders text from
  these atlases, like the original `TFONT.RenderText`.
- Sound uses the original `orbit.cfg` `/Sounds` map and decoded WAVs:
  - World ambience per level sound set (`ice`, `hub`, `side`, `boss`): the
    `BGLOOP` background loop, timed random sounds every `Delay` ms (+0-50%
    random) and the `rattle` camera shake amounts/durations.
  - Player: continuous engine loop (`/Sounds/Player/engine`, volume scaled by
    speed like `player.java`), random shield hit (2) and hull hit (4) sounds,
    power-up pickup (`powerboost`), ammo warning (`beep2`) for empty secondary
    weapons, low energy and empty cycling, and `beep` / `beep2` when switching
    secondary weapons.
  - Weapons use each item's `Sound1`/`Sound2` from `items.dat`; mining uses the
    `miningLaser` (crystalbeam) sound; explosions pick one of `explosion1..5`.
  - Enemies use their `objects.cfg` `chatter` (every 6-10 s, max once per second),
    `activate`, `attack`, `pain` (only for hits over 2 damage, max every 0.5 s)
    and `die` sounds; the boss uses its own set. Enemy and explosion sounds are
    attenuated by distance to the player (original positional `playSound`).
  - Entering a level teleporter runs a warp sequence before the load screen, built
    from the original tunnel code and sounds:
    `/Sounds/Effects/teleport` (teleport3), `telering` (swosh), the `telehum`
    (hum) loop, three shrinking phase-field spheres using the original
    `phasefieldtexture`, a fade to black, then `telepop` when the load screen
    appears. The destination comes from the trigger's `msg` level number.
  - Local gate triggers (action 12, `ta_teleportStart`) run the same warp
    effect and move the ship to the linked action 13 (`ta_teleportEnd`)
    destination with the same `trigLink`, matching `Trigger.findTargetObject`
    (gates return to the base marker or the boss-area entrance).
  - Repair Bay and menus use the original Bay/Menu sounds: select/buy `beep`,
    equip/unequip `beep3`, bay start `base/startup` and `menu`; menu click
    `beep4`, hover `beep6`, enter `menuup`, exit `menudown`; failed bay actions
    use `beep3` with a text notice.
  - Music: the five original `sounds/darkorbit*.wmd` MIDI tracks are rendered to
    looping WAVs (`assets/audio/music/`). Map Trigger action 25 plays the
    music named by its `SoundHeader` (`/Sounds/Music/fighterboss`, `hiderboss`,
    `bigboss`, ...), and the ending sequence plays `darkorbit.wmd`, matching
    `cSoundManager.playMusic` and `TSCRIPTEDSEQUENCE`.

---

## 6. Original architecture mapping

| Original Java package | Port location |
| :--- | :--- |
| `darkorbit.dark` (`game`, `player`, `camControl`, `I_Weapon`, `WP_*`, `nme*`, `Trigger`) | `Core/GameManager.cs`, `Entities/*`, `Combat/Projectile.cs`, `World/TriggerZone.cs` |
| `darkorbit.terrain` (`TMAPDEF`, `TMAPPATCH`, `scape`) | `Terrain/MapLoader.cs`, `Terrain/TerrainBuilder.cs` |
| `darkorbit.rbay` (`cRBay`, `cBuySell`, ...) | `UI/RepairBayUI.cs`, shop methods in `GameManager` |
| `darkorbit.menu` | `UI/MenuUI.cs` |
| `darkorbit.pStats` (`config_t`, `cDarkItemStats`, ...) | `Data/ConfigScript.cs`, `Data/WdatParser.cs`, `Data/ItemDatabase.cs`, `Data/GameScripts.cs` |
| `darkorbit.util` (`DataStorage`, math helpers) | `Core/SaveSystem.cs`, Godot `Vector3` math |
| `TWTIO` WildTangent bridge | Godot `Node3D` / `Camera3D` / `AudioStreamPlayer` / `Input` / custom-drawn `Control` UI |

---

## 7. Known limitations and differences

- **No visual review of the UI was possible in the build environment** (no GPU
  or display). All drawing code executes cleanly in the headless smoke test, but
  layout and look should be checked on a real machine.
- Enemy, boss, player ship (hulls 601-604 with original engine and shield
  meshes), Repair Bay shell/landing pad and teleporter/spawn/doors/tower/base
  meshes are the decoded original `.wsgo`/`.wssc` geometry with original skins.
  Projectiles and some effects still use procedural meshes with original
  textures. The boss level `Tunnel.wssc`, `Tunnel2.wssc` and `Loose.wssc`
  corridor scenes are not exported yet.
- Static props, spires, doors, fake walls, power buttons, icons and pickups are
  drawn from the original `.wt` meshes at their map position, rotation and
  true scale (no collision on decor props).
- The hub map hides every terrain patch in the original data, so it is shown
  as a flat station floor with the decoded `Hub.wssc` station scene placed at
  its map object position.
- Triggers, switches, camera triggers, moving platforms and `ISleeper` props are
  gameplay/decorative objects without a rendered model. Local action 12 gate
  triggers run the warp effect and teleport to the linked action 13 marker;
  the gate visuals are the decoded original `ModTransporter.wssc` scene.
- Level gating is relaxed: every end-level teleport can be used at any time so
  the whole campaign is always traversable. Unlock triggers still need their
  original flags when the script defines them.
- Terrain contact slows the ship and pushes it back instead of killing it.
- Music is rendered from the original MIDI with a General User GS SoundFont
  at 16 kHz stereo; the in-game playback can be checked only on a machine with
  audio output (the build environment is headless).
- The in-flight HUD and the Repair Bay screen now use the original artwork and
  layout (bay pieces from `composite.wpg`, positions from the `rbay` classes).
  The menus (title, difficulty, pause, load, controls, victory, quit confirm)
  are still custom-drawn layouts with the original textures, labels and sounds.
- The Repair Bay equips items by selecting an owned item and clicking a slot on
  the ship diagram (the original drags it there); the Reclaim button is shown
  but selling is not implemented.   The bay panel art is the original sheet; the world
  view around the landing pad uses the decoded `ModBay.wssc` shell
  (panel_128, dam2, gdoor, pad, light_64, Catwalk, Railing) at its map
  position and rotation.
  Enemy and boss meshes are the original decoded `.wsgo` meshes; projectile
  models are still procedural with original textures (see above).

---

## 8. Disclaimer

Non-commercial fan preservation project. Dark Orbit (2001) and its original
assets belong to their respective rights holders; this repository only provides
the re-implementation code and a conversion pipeline for the game data.
