using System;
using System.Collections.Generic;
using Godot;
using DarkOrbitPort.Combat;
using DarkOrbitPort.Data;
using DarkOrbitPort.Entities;
using DarkOrbitPort.Terrain;
using DarkOrbitPort.UI;
using DarkOrbitPort.World;

namespace DarkOrbitPort.Core
{
    public enum GameState { Menu, Playing, Paused, RepairBay, Warp, Transition, Victory }

    /// <summary>
    /// Central game controller: loads data and maps, spawns entities, runs combat,
    /// triggers, pickups, repair bays, level transitions and save/load.
    /// </summary>
    public sealed partial class GameManager : Node3D
    {
        public GameScripts Scripts;
        public ItemDatabase Items;
        public Dictionary<int, ShipSlots> BaySlots;
        public Controls Controls;
        public AudioManager Audio;
        public Camera3D Camera;
        public WorldEnvironment WorldEnv;
        public DirectionalLight3D KeyLight;

        public Node3D WorldRoot, EntityRoot, FxRoot;
        public PlayerController Player;
        public MapData Map;
        public LevelDef Level;
        public int DifficultyIndex = 1;
        public int LevelIndex = 1;
        public GameState State = GameState.Menu;

        public float GameTime;
        public float Shake;
        public Vector3 MouseWorld;
        public Vector3 JoyAimPoint;
        public const float FixedAimDistance = 40f;
        private float _mineRumbleCd;
        private float _warpRumbleCd;
        public int RumbleCount { get; private set; }
        public Vector3 SpawnPoint;
        public float RespawnHeading = 0f;

        public readonly List<EnemyAI> Enemies = new List<EnemyAI>();
        public BossController Boss;
        public readonly List<Projectile> Projectiles = new List<Projectile>();
        public readonly List<Pickup> Pickups = new List<Pickup>();
        public readonly List<DroppedPickup> DroppedPickups = new List<DroppedPickup>();
        public readonly List<GroundResourceNode> Resources = new List<GroundResourceNode>();
        public readonly List<RepairBayPad> Bays = new List<RepairBayPad>();
        private readonly List<(Node3D Room, Node3D Host, string Desc, Vector3 Min, Vector3 Max)> _catwalkRooms =
            new List<(Node3D, Node3D, string, Vector3, Vector3)>();
        private readonly List<(Node3D Node, Transform3D Base)> _repairArms =
            new List<(Node3D, Transform3D)>();
        private readonly List<(Node3D Roof, Vector3 BayPos)> _bayRoofs =
            new List<(Node3D, Vector3)>();
        private readonly List<MapObject> _transporters = new List<MapObject>();
        private float _repairArmTime;
        private int _repairArmMode; // 0 idle, 1 enter, 2 exit
        private float _repairArmModeTime;
        private float _repairArmStartDeg;
        private float _repairArmCurrentDeg;
        private float _repairArmPause;
        private int _repairArmIdleAlt;
        private string _repairArmMotion = "idle1";
        public string RepairArmMotion => _repairArmMotion;
        public readonly List<TriggerZone> Triggers = new List<TriggerZone>();

        // progression
        public int Stash;
        public float HullResources;
        public int Flags;
        public int KillsFighter, KillsBonker, KillsHider, KillsTurret;
        public int Deaths, TotalKills;
        public double TimePlayed;
        public bool BossDefeated;

        // UI state
        public HudLayer Hud;
        public MenuUI MenuUi;
        public RepairBayUI BayUi;
        public string BriefingText = "";
        public float BriefingTimer;
        public float BriefingAge;
        public int BriefingQueued => _briefingQueue.Count;
        public float LastChatterTime;
        private static readonly string[] ExplosionSounds =
        {
            "sounds/effects/explosion1", "sounds/effects/explosion2", "sounds/effects/explosion3",
            "sounds/effects/explosion4", "sounds/effects/explosion5",
        };
        public readonly List<(string Text, float Time)> Notifications = new List<(string, float)>();
        private readonly Queue<(string Text, float Time)> _briefingQueue = new Queue<(string, float)>();
        public string BayNotice = "";
        public float BayNoticeTimer;
        public float LastBanked;
        public float LastRepairCost;
        public float CollectFlash;
        public float CargoFullNoticeCd;
        public float ResourceNoticeCd;
        public float DeathCountdown => -Player.DeathTimer;
        public bool UiBlockingInput => State != GameState.Playing;

        private float _dockCooldown;
        private RepairBayPad _currentBay;
        private RepairBayPad _dockingBay;
        private float _dockTimer;
        private Vector3 _dockFromPos;
        private float _dockFromHeading;
        private const float DockAnimTime = 0.8f;
        // Bidirectional teleporter link (original Trigger.pressed + findTargetObject):
        // action 13 return pad remembers the last action 12 field transporter used.
        private TriggerZone _lastFieldTp;
        private TriggerZone _returnPad;
        private bool _returnArmed;
        private TriggerZone _warpLocalZone;
        public TriggerZone LastFieldTeleporter => _lastFieldTp;
        public string LastActivatedTransporterId => _lastFieldTp?.Name ?? "";
        public TriggerZone ReturnPadZone => _returnPad;
        public bool ReturnArmed => _returnArmed;
        // camControl.java default camera offset (-27,70,-40) relative to the ship.
        private Vector3 _camBase = new Vector3(-27f, 70f, -40f);
        private Vector3 _camPos;
        private Vector3 _camLook;
        private bool _camLookInit;
        // camControl.java rfov = 2*atan(pi*SetFOV/180) for SetFOV(28.6479) = 53.13 deg horizontal.
        private const float CamHfov = 53.13f;
        // Raised BaseAlpha station deck (world Y) and world XZ footprint, set in SpawnMapObject.
        public float BaseAlphaDeckY = -9999f;
        private float _baseDeckMinX, _baseDeckMaxX, _baseDeckMinZ, _baseDeckMaxZ;
        private float _zoom = 1f;
        private bool _camSnap = true;
        private float _pendingLevelTimer;
        private int _pendingLevel;
        private int _transitionStage;
        private string _loadImage = "";
        private LoadScreenDef _loadScreen;
        private bool _saveAfterTransition;
        private bool _levelLoadPending;
        private float _bossGuardCd;
        private float _resourceSoundCd;
        private float _delayedTimer;
        private readonly List<(float Time, Vector3 Pos, float Size)> _delayedFx = new List<(float, Vector3, float)>();
        private bool _smoke;
        private int _smokeStep;
        public int GateCount;
        private float _smokeTimer;
        public string LoadImage => _loadImage;
        public LoadScreenDef LoadScreen => _loadScreen;
        public float TransitionTimer => _pendingLevelTimer;
        public bool TransitionWaiting => _transitionStage >= 1;

        // Teleporter warp sequence (TSCRIPTEDSEQUENCE tunnel: rings + phase field + fade).
        public float WarpFade { get; private set; }
        private int _warpTarget;
        private bool _warpLocal;
        private Vector3 _warpLocalDest;
        private float _warpTimer;
        private readonly List<MeshInstance3D> _warpSpheres = new List<MeshInstance3D>();
        private readonly List<StandardMaterial3D> _warpMats = new List<StandardMaterial3D>();
        private readonly float[] _warpScale = new float[3];
        private readonly float[] _warpOpacity = new float[3];
        private static readonly float[] WarpShrink = { 10f, 20f, 6f };
        private static readonly float[] WarpGrow = { 100f, 200f, 60f };
        private const float WarpDuration = 1.25f;

        private sealed class FxItem
        {
            public Node3D Node;
            public StandardMaterial3D Mat;
            public float Age, Life;
            public float BaseScale = 1f;
            public float Grow = 1f;
            public Color Color = Colors.White;
            public float Alpha = 1f;
            public bool Ring;
            public float RingRadius;
            public bool Explosion;
            public bool Flash;
            public bool Sheet;
            public int SheetFrames = 16;
            public float SheetCols = 4f, SheetRows = 4f;
            public float Delay;
            public OmniLight3D Light;
            public float LightBase;
            public bool Tumble;
            public bool Crystal;
            public Vector3 Vel;
            public Vector3 Spin;
            public float Gravity, Drag;
        }
        private readonly List<FxItem> _fx = new List<FxItem>();

        // ------------------------------------------------------------------ setup

        public void Initialize()
        {
            Scripts = GameScripts.Load();
            Items = ItemDatabase.Load(FileAccess.GetFileAsString("res://assets/data/items.dat"));
            BaySlots = BayConfig.Load(FileAccess.GetFileAsString("res://assets/data/bayconfig.dat"));
            Controls = Controls.Load(Scripts.Dark, SaveSystem.LoadRaw());
            AddChild(Controls);
            Controls.SettingsChanged += SaveInputSettings;
            Input.JoyConnectionChanged += OnJoyConnectionChanged;

            Audio = new AudioManager { Name = "Audio" };
            AddChild(Audio);
            var savedSettings = SaveSystem.LoadRaw();
            if (savedSettings != null)
            {
                Audio.MusicVolume = Mathf.Clamp(savedSettings.MusicVolume, 0f, 1f);
                Audio.SfxVolume = Mathf.Clamp(savedSettings.SfxVolume, 0.001f, 1f);
                Audio.ApplyVolumes();
            }

            Camera = new Camera3D { Name = "MainCamera", Fov = CamHfov, Near = 0.5f, Far = 5000f, Current = true };
            // camControl.java builds its projection from a horizontal rfov (53.13 deg), so
            // keep Godot's FOV horizontal on every aspect ratio.
            Camera.KeepAspect = Camera3D.KeepAspectEnum.Width;
            AddChild(Camera);
            _camPos = new Vector3(0f, 120f, -80f);
            ApplyCameraOrbit(_camPos, new Vector3(0f, 0f, 20f));

            var env = new Godot.Environment
            {
                BackgroundMode = Godot.Environment.BGMode.Color,
                BackgroundColor = Colors.Black,
                AmbientLightSource = Godot.Environment.AmbientSource.Color,
                AmbientLightColor = new Color(0.36f, 0.44f, 0.66f),
                AmbientLightEnergy = 0.40f,
                // Linear keeps the raw original texture and vertex colours of the terrain albedo.
                TonemapMode = Godot.Environment.ToneMapper.Linear,
            };
            WorldEnv = new WorldEnvironment { Name = "WorldEnv", Environment = env };
            AddChild(WorldEnv);

            // Key light for the 3D models (hulls, enemies, props, pickups): gives them depth and
            // PCF shadows. The terrain material stays unshaded like the original tile renderer.
            KeyLight = new DirectionalLight3D
            {
                Name = "KeyLight",
                LightColor = new Color(0.8f, 0.86f, 1f),
                LightEnergy = 0.142f,
                RotationDegrees = new Vector3(-52f, 38f, 0f),
                ShadowEnabled = true,
                DirectionalShadowMaxDistance = 220f,
                ShadowBias = 0.08f,
            };
            AddChild(KeyLight);

            WorldRoot = new Node3D { Name = "World" };
            AddChild(WorldRoot);
            EntityRoot = new Node3D { Name = "Entities" };
            AddChild(EntityRoot);
            FxRoot = new Node3D { Name = "Fx" };
            AddChild(FxRoot);

            Player = new PlayerController { Name = "Player" };
            EntityRoot.AddChild(Player);

            var uiLayer = new CanvasLayer { Name = "UI", Layer = 10 };
            AddChild(uiLayer);
            Hud = new HudLayer { Name = "HUD", Gm = this };
            MenuUi = new MenuUI { Name = "Menu", Gm = this };
            BayUi = new RepairBayUI { Name = "RepairBay", Gm = this };
            uiLayer.AddChild(Hud);
            uiLayer.AddChild(BayUi);
            uiLayer.AddChild(MenuUi);
            foreach (Control c in new Control[] { Hud, BayUi, MenuUi })
            {
                c.SetAnchorsAndOffsetsPreset(Control.LayoutPreset.FullRect);
                c.MouseFilter = Control.MouseFilterEnum.Ignore;
            }

            Input.MouseMode = Input.MouseModeEnum.Hidden;
            ResetNewGameDefaults();
            OpenTitle();
            if (System.Array.IndexOf(OS.GetCmdlineUserArgs(), "smoke") >= 0)
            {
                _smoke = true;
                _smokeStep = -1;
                _smokeTimer = 0.35f;
            }
        }

        private string DiagText()
        {
            var parts = new List<string>();
            foreach (var kv in _diagDescs) parts.Add(kv.Key + "=" + kv.Value);
            return string.Join(" ", parts);
        }

        private string CountDescs()
        {
            var d = new Dictionary<string, int>();
            foreach (var e in Enemies) d[e.Desc] = (d.TryGetValue(e.Desc, out int c) ? c : 0) + 1;
            var parts = new List<string>();
            foreach (var kv in d) parts.Add(kv.Key + "=" + kv.Value);
            return string.Join(" ", parts);
        }

        /// <summary>Developer smoke test (run with: godot --headless --path DarkOrbitPort -- smoke).</summary>
        private void UpdateSmoke(float dt)
        {
            _smokeTimer -= dt;
            if (_smokeTimer > 0f) return;
            switch (_smokeStep)
            {
                case -1:
                    GD.Print($"[Smoke] intro menu title state={State} screen={MenuUi.Screen} title='{MenuUI.TitleText}' subtitle=''");
                    MenuUi.Open(MenuScreen.Difficulty); _smokeTimer = 0.2f; _smokeStep = -2; break;
                case -2:
                    MenuUi.Open(MenuScreen.Load); _smokeTimer = 0.2f; _smokeStep = -3; break;
                case -3:
                    MenuUi.Open(MenuScreen.Controls); _smokeTimer = 0.2f; _smokeStep = -4; break;
                case -4:
                    StartNewGame(1, true); _smokeTimer = 0.5f; _smokeStep = 0; break;
                case 0:
                    GD.Print($"[Smoke] step0 state={State} level={LevelIndex} map={Map.MapName} enemies={Enemies.Count} pickups={Pickups.Count} resources={Resources.Count} triggers={Triggers.Count} bays={Bays.Count}");
                    GD.Print("[Smoke] skipped object descs: " + string.Join(", ", DiagText()));
                    GD.Print("[Smoke] enemy descs: " + string.Join(", ", CountDescs()));
                    {
                        var ex0 = new List<string>();
                        foreach (var t in Triggers)
                        {
                            if (t.Action == TriggerZone.ActEndLevel || t.Action == TriggerZone.ActScriptedSeq || t.Action == TriggerZone.ActGiveItem || t.Action == TriggerZone.ActUnlockItem)
                                ex0.Add($"{t.Name}[a{t.Action} r{t.Range:0} @{t.Pos.X:0},{t.Pos.Z:0} mt={t.MsgTime:0} mi={t.MiscInt}]");
                        }
                        GD.Print("[Smoke] level1 special triggers: " + string.Join(" | ", ex0));
                    }
                    GD.Print($"[Smoke] player pos={Player.Pos} heading={Player.Heading:0} hull={Player.Hull}/{Player.MaxHull} shield={Player.Shield}/{Player.MaxShield} mana={Player.Mana}/{Player.MaxMana} gunSlots={Player.GunSlots} maxVel={Player.MaxVel}");
                    {
                        bool hullFull = Player.MaxHull > 0f && Mathf.Abs(Player.Hull - Player.MaxHull) < 0.01f;
                        bool shieldFull = Player.Shield >= Player.MaxShield - 0.01f;
                        bool manaFull = Player.Mana >= Player.MaxMana - 0.01f;
                        bool newGameFull = hullFull && shieldFull && manaFull;
                        GD.Print($"[Smoke] new game start: hull={Player.Hull:0.0}/{Player.MaxHull:0.0} shield={Player.Shield:0.0}/{Player.MaxShield:0.0} mana={Player.Mana:0.0}/{Player.MaxMana:0.0} full={newGameFull} ok={newGameFull}");
                        if (!newGameFull) GD.PrintErr("[Smoke] new game hull start check failed");
                    }
                    SpawnEnemyDrop("EnergyPower1", Player.Pos + new Vector3(2f, 0f, 0f));
                    SpawnEnemyDrop("DroppedRes", Player.Pos + new Vector3(7f, 0f, 0f));
                    GD.Print($"[Smoke] enemy drops: pickups={DroppedPickups.Count} first={(DroppedPickups.Count > 0 ? DroppedPickups[0].Name : "none")} resources={Resources.Count} bayRadius={(Bays.Count > 0 ? Bays[0].Radius : 0f):0.00}");
                    {
                        float mana0 = Player.Mana;
                        var dropTest = new DroppedPickup(this, "HealthPower1", Player.Pos);
                        int frames = 0;
                        while (!dropTest.Collected && frames++ < 900) dropTest.Update(this, 1f / 60f);
                        GD.Print($"[Smoke] drop settle+collect: collected={dropTest.Collected} frames={frames} hull={Player.Hull:0}/{Player.MaxHull:0} mana={mana0:0}->{Player.Mana:0}");
                    }
                    _smokeTimer = 0.3f; _smokeStep++; break;
                case 1:
                {
                    EnemyAI target = null;
                    foreach (var e in Enemies) { if (e.Alive && !e.Hidden) { target = e; break; } }
                    if (target != null)
                    {
                        float hp0 = target.Hp;
                        int fx0 = _fx.Count;
                        target.Hit(target.MaxHp + target.MaxShield + 10f, this);
                        int killDebris = 0, killCrystals = 0, killBlasts = 0;
                        bool debrisDarkMetal = false, debrisFades = true;
                        for (int fi = fx0; fi < _fx.Count; fi++)
                        {
                            var fxItem = _fx[fi];
                            if (fxItem.Node == null || !IsInstanceValid(fxItem.Node)) continue;
                            if (fxItem.Sheet) killBlasts++;
                            else if (fxItem.Crystal) killCrystals++;
                            else if (fxItem.Tumble && fxItem.Life >= 1.5f)
                            {
                                killDebris++;
                                if (fxItem.Mat is StandardMaterial3D dm)
                                {
                                    if (dm.Metallic >= 0.5f && dm.AlbedoColor.R < 0.75f) debrisDarkMetal = true;
                                    if (dm.Transparency != BaseMaterial3D.TransparencyEnum.Alpha) debrisFades = false;
                                }
                                else debrisFades = false;
                            }
                        }
                        bool bodyHidden = !target.Visible && target.VisualHidden;
                        bool killOk = !target.Alive && bodyHidden && killDebris >= 4 && killCrystals >= 2 && killBlasts >= 2 && debrisDarkMetal && debrisFades;
                        GD.Print($"[Smoke] killed {target.Desc}: hp0={hp0:0} alive={target.Alive} bodyHidden={bodyHidden} debris={killDebris} debrisDarkMetal={debrisDarkMetal} debrisFades={debrisFades} crystals={killCrystals} blasts={killBlasts} kills={TotalKills} cargo={Player.Cargo:0.0} fighters={KillsFighter} bonkers={KillsBonker} hiders={KillsHider} turrets={KillsTurret} ok={killOk}");
                        if (!killOk) GD.PrintErr("[Smoke] enemy death hide/debris check failed");
                    }
                    Player.HitFor(Player.MaxHull + Player.MaxShield + 50f, this);
                    GD.Print($"[Smoke] player died={Player.IsDead} deaths={Deaths} countdown={DeathCountdown:0.00}");
                    _smokeTimer = 0.3f; _smokeStep++; break;
                }
                case 2:
                    Player.Respawn(this);
                    GD.Print($"[Smoke] respawn dead={Player.IsDead} pos={Player.Pos} hull={Player.Hull}/{Player.MaxHull}");
                    if (Bays.Count > 0)
                    {
                        Player.Cargo = 73f;
                        DockAtBay(Bays[0]);
                        GD.Print($"[Smoke] docked state={State} banked={LastBanked} stash={Stash} cargo={Player.Cargo}");
                    }
                    else GD.PrintErr("[Smoke] no bay in level 1!");
                    _smokeTimer = 0.5f; _smokeStep++; break;
                case 3:
                {
                    Stash += 5000;
                    bool b1 = BuyItem(402); GD.Print($"[Smoke] buy shield 402={b1} owned={IsOwned(402)} stash={Stash} shieldId={Player.ShieldId} maxShield={Player.MaxShield}");
                    bool b2 = BuyItem(103); GD.Print($"[Smoke] buy locked 103={b2} (expect False)");
                    Unlock(103);
                    bool b3 = BuyItem(103); GD.Print($"[Smoke] buy 103 after unlock={b3} owned={IsOwned(103)} primary=[{Player.Primary[0]},{Player.Primary[1]},{Player.Primary[2]},{Player.Primary[3]}] gunSlots={Player.GunSlots}");
                    bool e1 = EquipPrimary(1, 103); GD.Print($"[Smoke] equip 103 in slot2 with 1-gun hull={e1} (expect False)");
                    Unlock(602);
                    bool b4 = BuyItem(602); bool h1 = b4 && EquipHull(602); GD.Print($"[Smoke] buy+equip hull 602={b4}/{h1} hullId={Player.HullId} maxHull={Player.MaxHull} gunSlots={Player.GunSlots}");
                    bool e2 = EquipPrimary(1, 103); GD.Print($"[Smoke] equip 103 in slot2 now={e2} primary=[{Player.Primary[0]},{Player.Primary[1]}]");
                    bool b5 = BuyItem(201); GD.Print($"[Smoke] buy ammo 201={b5} ammo0={Player.Secondary[0].Ammo}");
                    bool b6 = BuyItem(801); GD.Print($"[Smoke] buy cargo 801={b6} cargoBonus={Player.CargoBonus} capacity={Player.CargoCapacity}");
                    LeaveRepairBay(); GD.Print($"[Smoke] leave bay state={State} pos={Player.Pos}");
                    _smokeTimer = 0.4f; _smokeStep++; break;
                }
                case 4:
                    Player.Mana = Player.MaxMana;
                    SpawnPlayerProjectile(Player.Pos + Player.Forward * 3f, Player.Forward, 52f, 20f, 0.9f, 1.2f, Items.Get(103), kind: ProjectileKind.Bolt);
                    SpawnPlayerProjectile(Player.Pos + Player.Forward * 3f, Player.Forward, 46f, 80f, 0.9f, 2f, Items.Get(202), kind: ProjectileKind.Missile, homing: true);
                    SpawnPlayerMortar(Player.Pos + Player.Forward * 3f, Player.Pos + Player.Forward * 30f, 120f, Items.Get(206));
                    SpawnPlayerMine(Player.Pos - Player.Forward * 4f, 150f, Items.Get(207));
                    FireRail(Player.Pos, Player.Forward, 200f, Items.Get(104));
                    PlayerAreaBlast(Player.Pos, 30f, 300f, Items.Get(107));
                    BeamTick(Player.Pos, Player.Forward, 60f, 8f, 30f, new Color(1f, 0.5f, 0.2f), true);
                    ExplosionFx(Player.Pos + Player.Forward * 10f, 6f, 0.6f);
                    SpawnBeam(Player.Pos, Player.Pos + Player.Forward * 20f, new Color(0.2f, 0.9f, 1f), 0.2f);
                    GD.Print($"[Smoke] spawned effects; projectiles={Projectiles.Count} fx={_fx.Count} state={State}");
                    _smokeTimer = 1.2f; _smokeStep++; break;
                case 5:
                {
                    bool s = SaveGame();
                    GD.Print($"[Smoke] save={s} exists={SaveSystem.Exists()} state={State} time={GameTime:0.0} projectiles={Projectiles.Count} fx={_fx.Count}");
                    bool roofChecked = false, modBayChecked = false, armsChecked = false;
                    for (int lvl = 2; lvl <= 5; lvl++)
                    {
                        LoadLevel(lvl);
                        State = GameState.Playing;
                        GD.Print($"[Smoke] level {lvl} '{Level.Name}' map={Level.MapName} enemies={Enemies.Count} pickups={Pickups.Count} resources={Resources.Count} triggers={Triggers.Count} bays={Bays.Count} boss={(Boss != null ? "yes" : "no")} fog={Level.FogStart:0}-{Level.FogEnd:0} arms={_repairArms.Count}");
                        {
                            int evOrig = 0;
                            foreach (var e in Enemies) if (e.UsesOriginalVisual) evOrig++;
                            bool evOk = evOrig == Enemies.Count;
                            GD.Print($"[Smoke] level {lvl} enemy visuals: original={evOrig}/{Enemies.Count} ok={evOk}");
                            if (!evOk) GD.PrintErr($"[Smoke] level {lvl} enemy visuals failed");
                        }
                        LogSectorAudit(lvl);
                        if (!modBayChecked)
                        {
                            var mbNode = WorldRoot.GetNodeOrNull<Node3D>("ModBay");
                            if (mbNode != null)
                            {
                                modBayChecked = true;
                                var sceneRoot = mbNode.GetNodeOrNull<Node3D>("Scene_modbay");
                                var padMi = sceneRoot?.GetNodeOrNull<MeshInstance3D>("Pad_RepairbayFloor");
                                string padTex = padMi?.MaterialOverride is StandardMaterial3D pm && pm.AlbedoTexture != null
                                    ? (pm.AlbedoTexture == Assets.Texture("models/RepairbayFloor") ? "RepairbayFloor" : "other") : "none";
                                int warmOmnis = 0;
                                foreach (Node ch in mbNode.GetChildren()) if (ch is OmniLight3D) warmOmnis++;
                                int addLights = 0;
                                bool railing = false;
                                if (sceneRoot != null)
                                {
                                    foreach (Node ch in sceneRoot.GetChildren())
                                    {
                                        if (ch is not MeshInstance3D mi) continue;
                                        string cn = mi.Name.ToString();
                                        if (cn.Contains("light_64") && mi.MaterialOverride is StandardMaterial3D lm && lm.BlendMode == BaseMaterial3D.BlendModeEnum.Add) addLights++;
                                        if (cn.Contains("grill_64")) railing = true;
                                    }
                                }
                                bool scenePad = Bays.Exists(b => b.UsesScenePad);
                                bool overlaySkipped = Bays.Exists(b => b.UsesScenePad && b.Node.GetNodeOrNull("LandingPad") == null);
                                GD.Print($"[Smoke] modbay bay: level={lvl} pad={padMi != null} padTex={padTex} additiveLights={addLights} warmOmnis={warmOmnis} arms={_repairArms.Count} railing={railing} scenePad={scenePad} overlaySkipped={overlaySkipped} roofCanopy={_bayRoofs.Count > 0}");
                                if (padMi == null || padTex != "RepairbayFloor" || addLights == 0 || warmOmnis == 0 || !railing || !scenePad || !overlaySkipped) GD.PrintErr("[Smoke] modbay bay check failed");
                            }
                        }
                        if (!armsChecked && _repairArms.Count > 0)
                        {
                            // RepairBayArm state machine: enter -> idle1/idle2 -> exit -> rest.
                            armsChecked = true;
                            var savedArmState = State;
                            State = GameState.RepairBay;
                            var armNode = _repairArms[0].Node;
                            Quaternion baseQ = _repairArms[0].Base.Basis.GetRotationQuaternion();
                            RepairArmsEnter();
                            string mEnter = RepairArmMotion;
                            bool sIdle1 = false, sIdle2 = false;
                            float maxSwing = 0f;
                            for (int a = 0; a < 520; a++)
                            {
                                UpdateRepairArms(1f / 60f);
                                if (RepairArmMotion == "idle1") sIdle1 = true;
                                if (RepairArmMotion == "idle2") sIdle2 = true;
                                if (armNode != null && IsInstanceValid(armNode))
                                    maxSwing = Mathf.Max(maxSwing, Mathf.RadToDeg(baseQ.AngleTo(armNode.Transform.Basis.GetRotationQuaternion())));
                            }
                            RepairArmsExit();
                            string mExit = RepairArmMotion;
                            for (int a = 0; a < 70; a++) UpdateRepairArms(1f / 60f);
                            string mRest = RepairArmMotion;
                            State = savedArmState;
                            bool armsOk2 = mEnter == "enter" && sIdle1 && sIdle2 && mExit == "exit" && mRest == "idle1" && maxSwing > 10f;
                            GD.Print($"[Smoke] modbay arms: count={_repairArms.Count} enter={mEnter} idle1={sIdle1} idle2={sIdle2} exit={mExit} rest={mRest} maxSwing={maxSwing:0.0} ok={armsOk2}");
                            if (!armsOk2) GD.PrintErr("[Smoke] modbay arm motion check failed");
                        }
                        if (!roofChecked && _bayRoofs.Count > 0 && Bays.Count > 0)
                        {
                            // Verify the ModBay roof canopy hides only while docked at its bay.
                            RepairBayPad nearPad = null;
                            float nearD = float.MaxValue;
                            foreach (var b in Bays)
                            {
                                float d = new Vector2(b.Pos.X - _bayRoofs[0].BayPos.X, b.Pos.Z - _bayRoofs[0].BayPos.Z).Length();
                                if (d < nearD) { nearD = d; nearPad = b; }
                            }
                            if (nearPad != null && nearD < 40f)
                            {
                                roofChecked = true;
                                var savedBay = _currentBay;
                                var savedState = State;
                                _currentBay = nearPad; State = GameState.RepairBay; UpdateCatwalkVisibility();
                                bool hidden = !_bayRoofs[0].Roof.Visible;
                                State = GameState.Playing; _currentBay = null; UpdateCatwalkVisibility();
                                bool shown = _bayRoofs[0].Roof.Visible;
                                _currentBay = savedBay; State = savedState; UpdateCatwalkVisibility();
                                GD.Print($"[Smoke] bay roof hide: level={LevelIndex} roofs={_bayRoofs.Count} padDist={nearD:0.0} hiddenWhenDocked={hidden} shownWhenLeft={shown}");
                                if (!hidden || !shown) GD.PrintErr("[Smoke] bay roof visibility check failed");
                            }
                        }
                        if (lvl == 5)
                        {
                            foreach (var t in Triggers)
                            {
                                if (t.Action != 13 || !(t.Name ?? "").Contains("TRreturn")) continue;
                                var g = NearestTransporter(t.Pos.X, t.Pos.Z, TransporterGate.PadZoneRadius, out float gd);
                                float arriveY = TransporterFlightYAt(t.Pos.X, t.Pos.Z);
                                float rimY = g != null ? TransporterGate.TopWorldY(g) : 0f;
                                GD.Print($"[Smoke] boss action13 arrival: trigger={t.Name} gate={g?.Desc} dist={gd:0.0} arriveY={arriveY:0.00} rim={rimY:0.00} above4={(arriveY >= rimY + 4f)}");
                            }
                        }
                        var ex = new List<string>();
                        foreach (var t in Triggers)
                        {
                            if (t.Action == TriggerZone.ActEndLevel || t.Action == TriggerZone.ActScriptedSeq || t.Action == TriggerZone.ActGiveItem || t.Action == TriggerZone.ActUnlockItem)
                                ex.Add($"{t.Name}[a{t.Action} r{t.Range:0} @{t.Pos.X:0},{t.Pos.Z:0} msg={t.Msg} mt={t.MsgTime:0} mi={t.MiscInt}]");
                        }
                        GD.Print("[Smoke]   special triggers: " + string.Join(" | ", ex));
                        int briefs = 0, missing = 0;
                        string para = "";
                        foreach (var t in Triggers)
                        {
                            if (t.Action != TriggerZone.ActBriefing) continue;
                            if (string.IsNullOrEmpty(t.Msg) || t.Msg == "hi") continue;
                            briefs++;
                            string resolved = Scripts.Msg(t.Msg);
                            if (string.IsNullOrEmpty(resolved)) missing++;
                            else if (para == "" && (resolved.Contains("\n\n") || resolved.Length > 80)) para = t.Msg + ":" + resolved.Length;
                        }
                        GD.Print($"[Smoke]   messages briefs={briefs} unresolved={missing} sample={para} worldSounds={Audio.WorldSoundCount} set={Level.SoundSet} story={(Scripts.Text("load/" + (lvl == 2 ? "1to2" : lvl == 3 ? "2to3" : lvl == 4 ? "2to4" : "2to5"), "").Length)}");
                    }
                    int tir = 0, tpi = 0;
                    foreach (var t in Triggers)
                    {
                        if (t.Action == TriggerZone.ActUnlockItem) tir++;
                        if (t.Action == TriggerZone.ActBriefing) tpi++;
                    }
                    GD.Print($"[Smoke] boss level unlockTriggers={tir} briefings={tpi} bossParts={(Boss != null ? Boss.Parts.Count : 0)}");
                    BriefingAge = 1f;
                    ShowBriefing("first message"); ShowBriefing("second message");
                    string b1 = BriefingText + "|q" + BriefingQueued;
                    AdvanceBriefing();
                    string b2 = BriefingText + "|q" + BriefingQueued;
                    AdvanceBriefing();
                    GD.Print($"[Smoke] briefing queue: {b1} -> {b2} -> timer={BriefingTimer} text='{BriefingText}'");
                    GD.Print($"[Smoke] quit dialog: q='{Scripts.QuitDialog(0).Q}' a0='{Scripts.QuitDialog(0).A0}' a1='{Scripts.QuitDialog(0).A1}'");
                    State = GameState.Playing;
                    _smokeTimer = 0.8f; _smokeStep++; break;
                }
                case 6:
                    if (Boss != null)
                    {
                        foreach (var part in Boss.Parts) { if (part.Alive) Boss.HitPart(part, 999999f, this); }
                        GD.Print($"[Smoke] boss defeated={Boss.Defeated} BossDefeated={BossDefeated} state={State} stash={Stash} kills={TotalKills} wsad={Boss.WsadMotion} catalog={Models.WsadMotionsFor("EBossMain").Length}");
                    }
                    else GD.PrintErr("[Smoke] boss missing in level 5");
                    _smokeTimer = 0.6f; _smokeStep++; break;
                case 7:
                {
                    bool l = LoadGame();
                    GD.Print($"[Smoke] load={l} state={State} level={LevelIndex} difficulty={DifficultyIndex} hullId={Player.HullId} shieldId={Player.ShieldId} primary=[{Player.Primary[0]},{Player.Primary[1]}] stash={Stash} owned={Player.Owned.Count} unlocked={Player.Unlocked.Count} cargo={Player.Cargo:0.0}");
                    _smokeTimer = 0.5f; _smokeStep++; break;
                }
                case 8:
                    OpenPause();
                    GD.Print($"[Smoke] pause state={State} screen={MenuUi.Screen}");
                    _smokeTimer = 0.25f; _smokeStep = 9; break;
                case 9:
                    ResumeFromPause();
                    TriggerVictory();
                    GD.Print($"[Smoke] victory state={State} screen={MenuUi.Screen} bossDefeated={BossDefeated} saveExists={SaveSystem.Exists()}");
                    _smokeTimer = 0.25f; _smokeStep = 10; break;
                case 10:
                    QuitToTitle();
                    GD.Print($"[Smoke] title again state={State} screen={MenuUi.Screen}");
                    _smokeTimer = 0.25f; _smokeStep = 11; break;
                case 11:
                    SmokeFlowChecks();
                    GD.Print($"[Smoke] DONE drawcalls hud={Hud.DrawCount} menu={MenuUi.DrawCount} bay={BayUi.DrawCount}");
                    _smokeStep++;
                    GetTree().Quit();
                    break;
            }
        }

        public ShipSlots ShipSlots(int hullId)
        {
            return BaySlots != null && BaySlots.TryGetValue(hullId, out var s) ? s : null;
        }

        public DifficultyDef Difficulty => Scripts.Difficulty(DifficultyIndex);

        // ------------------------------------------------------------------ main loop

        public override void _Process(double delta)
        {
            float dt = Mathf.Min((float)delta, 0.05f);
            Controls.Update();
            if (Player != null) { Audio.ListenerPos = Player.Pos; UpdateMouseWorld(); }
            if (_smoke) UpdateSmoke(dt);

            switch (State)
            {
                case GameState.Playing:
                    if (Controls.JustPressed(Controls.Pause))
                    {
                        OpenPause();
                        break;
                    }
                    if (Controls.JustPressed(Controls.FullScreen)) ToggleFullScreen();
                    UpdatePlaying(dt);
                    break;
                case GameState.Paused:
                    if (Controls.JustPressed(Controls.Pause) && MenuUi.IsRootPause) ResumeFromPause();
                    MenuUi.UpdateMenu(dt);
                    break;
                case GameState.Menu:
                    MenuUi.UpdateMenu(dt);
                    break;
                case GameState.RepairBay:
                    UpdateRepairBayFrame(dt);
                    break;
                case GameState.Warp:
                    UpdateWarp(dt);
                    break;
                case GameState.Transition:
                    UpdateTransition(dt);
                    break;
                case GameState.Victory:
                    MenuUi.UpdateMenu(dt);
                    break;
            }
            if (State != GameState.Playing) Audio.SetEngine(0f);
            if (Player != null) _mineRumbleCd -= dt;
            if (State != GameState.Menu) UpdateCamera(dt);
            UpdateFx(dt);
            if (Hud != null) Hud.QueueRedraw();
            if (MenuUi != null) MenuUi.QueueRedraw();
            if (BayUi != null) BayUi.QueueRedraw();
        }

        private void ToggleFullScreen()
        {
            var w = GetWindow();
            if (w == null) return;
            bool full = w.Mode == Window.ModeEnum.Fullscreen || w.Mode == Window.ModeEnum.ExclusiveFullscreen;
            w.Mode = full ? Window.ModeEnum.Windowed : Window.ModeEnum.Fullscreen;
        }

        private void UpdateMouseWorld()
        {
            if (Controls != null && Controls.IsJoypadActive && Player != null)
            {
                Vector3 forward = Player.Forward;
                Vector3 basePt = Player.Pos + forward * FixedAimDistance;
                MouseWorld = basePt;
                JoyAimPoint = SoftSnapAim(basePt, forward);
                return;
            }
            JoyAimPoint = Player != null ? Player.Pos + Player.Forward * FixedAimDistance : Vector3.Zero;
            Vector2 mp = GetViewport().GetMousePosition();
            Vector3 o = Camera.ProjectRayOrigin(mp);
            Vector3 d = Camera.ProjectRayNormal(mp);
            if (MathF.Abs(d.Y) > 0.0001f)
            {
                float t = (Player.Pos.Y - o.Y) / d.Y;
                if (t > 0f)
                {
                    Vector3 hit = o + d * t;
                    if (Map != null)
                    {
                        hit.X = Mathf.Clamp(hit.X, 0f, Map.WorldWidth);
                        hit.Z = Mathf.Clamp(hit.Z, 0f, Map.WorldHeight);
                    }
                    MouseWorld = new Vector3(hit.X, Player.Pos.Y, hit.Z);
                    return;
                }
            }
            MouseWorld = Player.Pos + Player.Forward * 12f;
        }

        /// <summary>
        /// Joypad soft target snap: nearest enemy in a narrow forward cone around the
        /// fixed-distance aim point. Falls back to the forward point when nothing is in the cone.
        /// </summary>
        private Vector3 SoftSnapAim(Vector3 basePt, Vector3 forward)
        {
            Vector3 best = basePt;
            float bestScore = float.MaxValue;
            float cosCone = MathF.Cos(Mathf.DegToRad(14f));
            if (Enemies != null)
            {
                foreach (var e in Enemies)
                {
                    if (!e.Targetable) continue;
                    Vector3 to = e.Pos - Player.Pos;
                    float d = MathF.Sqrt(to.X * to.X + to.Z * to.Z);
                    if (d < 6f || d > 110f) continue;
                    float dot = (to.X * forward.X + to.Z * forward.Z) / d;
                    if (dot < cosCone) continue;
                    Vector3 off = e.Pos - basePt;
                    float lat = MathF.Sqrt(off.X * off.X + off.Z * off.Z);
                    if (lat > 16f) continue;
                    float score = lat + MathF.Abs(d - FixedAimDistance) * 0.25f;
                    if (score < bestScore) { bestScore = score; best = new Vector3(e.Pos.X, Player.Pos.Y, e.Pos.Z); }
                }
            }
            if (Boss != null && !Boss.Defeated)
            {
                foreach (var part in Boss.Parts)
                {
                    if (!part.Alive) continue;
                    Vector3 wp = part.WorldPos;
                    Vector3 to = wp - Player.Pos;
                    float d = MathF.Sqrt(to.X * to.X + to.Z * to.Z);
                    if (d < 6f || d > 110f) continue;
                    float dot = (to.X * forward.X + to.Z * forward.Z) / d;
                    if (dot < cosCone) continue;
                    Vector3 off = wp - basePt;
                    float lat = MathF.Sqrt(off.X * off.X + off.Z * off.Z);
                    if (lat > 24f) continue;
                    float score = lat + MathF.Abs(d - FixedAimDistance) * 0.25f;
                    if (score < bestScore) { bestScore = score; best = new Vector3(wp.X, Player.Pos.Y, wp.Z); }
                }
            }
            return best;
        }

        private void SaveInputSettings()
        {
            if (Controls == null) return;
            SaveSystem.SaveControllerSettings((int)Controls.Profile, Controls.ProfileLocked,
                Controls.VibrationEnabled, Controls.ExportJoyBindings(), Audio.MusicVolume, Audio.SfxVolume,
                Controls.Sensitivity);
        }

        public void SetAudioVolumes(float music, float sfx)
        {
            if (Audio == null) return;
            Audio.MusicVolume = Mathf.Clamp(music, 0f, 1f);
            Audio.SfxVolume = Mathf.Clamp(sfx, 0f, 1f);
            Audio.ApplyVolumes();
            SaveInputSettings();
        }

        private void OnJoyConnectionChanged(long device, bool connected)
        {
            if (connected) return;
            if (State == GameState.Playing)
            {
                Notify("Controller disconnected. Game paused.");
                OpenPause();
            }
        }

        /// <summary>Safe haptic helper. Active only in Joypad mode with vibration enabled.</summary>
        public void TriggerRumble(float weakMagnitude, float strongMagnitude, float duration)
        {
            if (Controls == null || Controls.ActiveDevice != ActiveInputDevice.Joypad) return;
            if (!Controls.VibrationEnabled || Controls.DeviceIndex < 0) return;
            if (duration <= 0f) return;
            float w = Mathf.Clamp(weakMagnitude, 0f, 1f);
            float s = Mathf.Clamp(strongMagnitude, 0f, 1f);
            if (w <= 0f && s <= 0f) return;
            Input.StartJoyVibration(Controls.DeviceIndex, w, s, duration);
            RumbleCount++;
        }

        private void UpdatePlaying(float dt)
        {
            GameTime += dt;
            TimePlayed += dt;
            // Briefing pages and queued messages are advanced by HudLayer._Process
            // (Enter, left click and gamepad A with the original 0.3 s input gate).
            Shake = Mathf.MoveToward(Shake, 0f, 2.2f * dt);
            Audio.UpdateWorldAmbient(dt);
            if (Audio.WorldShake > 0.001f) Shake = Mathf.Max(Shake, Audio.WorldShake);
            _dockCooldown -= dt;
            _bossGuardCd -= dt;
            CargoFullNoticeCd -= dt;
            ResourceNoticeCd -= dt;
            CollectFlash = Mathf.Max(0f, CollectFlash - dt * 2f);
            BayNoticeTimer -= dt;
            if (BayNoticeTimer <= 0f) BayNotice = "";

            if (_dockingBay != null)
            {
                UpdateDocking(dt);
            }
            else
            {
                Player.UpdatePlayer(this, dt);
                if (!Player.IsDead)
                {
                    // Glide the ship's flight altitude onto/off the raised energy
                    // ring of a ModTransporter pad (never sink into the bowl).
                    float wantY = TransporterFlightYAt(Player.Pos.X, Player.Pos.Z);
                    float glideY = Mathf.MoveToward(Player.Pos.Y, wantY, 26f * dt);
                    Player.Pos = new Vector3(Player.Pos.X, glideY, Player.Pos.Z);
                }
            }
            UpdateRepairArms(dt);

            for (int i = 0; i < Enemies.Count; i++) Enemies[i].UpdateEnemy(this, dt);
            if (Boss != null && Boss.Visible) Boss.UpdateBoss(this, dt);

            UpdateProjectiles(dt);
            UpdatePickups(dt);
            UpdateDroppedPickups(dt);
            UpdateResources(dt);
            UpdateTriggers(dt);
            UpdateBays(dt);
            UpdateSlidingDoors(dt);
            UpdateMessages(dt);
            UpdateDelayedFx(dt);
            UpdateCatwalkVisibility();
        }

        private void RegisterCatwalkRooms(Node3D sceneRoot, Node3D host, string desc)
        {
            if (sceneRoot == null) return;
            // Compact footprint of the building's own parts (excluding the huge Catwalk
            // room shell).  A docked bay only shows a CatwalkRoom if it sits within this
            // footprint, so a giant room whose outer bounds happen to cover a distant bay
            // (ModSpawn2 covers the ice RepairBay 175 m away) stays hidden.
            bool coreAny = false;
            Vector3 coreMn = new Vector3(float.MaxValue, float.MaxValue, float.MaxValue);
            Vector3 coreMx = new Vector3(float.MinValue, float.MinValue, float.MinValue);
            foreach (Node sc in sceneRoot.GetChildren())
            {
                if (sc is not MeshInstance3D cmi || cmi.Mesh == null) continue;
                if (cmi.Name.ToString().Contains("Catwalk", StringComparison.OrdinalIgnoreCase)) continue;
                var ab = cmi.Mesh.GetAabb();
                Vector3 a = cmi.Position + ab.Position * cmi.Scale;
                Vector3 b = cmi.Position + (ab.Position + ab.Size) * cmi.Scale;
                coreMn = new Vector3(Mathf.Min(coreMn.X, Mathf.Min(a.X, b.X)), Mathf.Min(coreMn.Y, Mathf.Min(a.Y, b.Y)), Mathf.Min(coreMn.Z, Mathf.Min(a.Z, b.Z)));
                coreMx = new Vector3(Mathf.Max(coreMx.X, Mathf.Max(a.X, b.X)), Mathf.Max(coreMx.Y, Mathf.Max(a.Y, b.Y)), Mathf.Max(coreMx.Z, Mathf.Max(a.Z, b.Z)));
                coreAny = true;
            }
            foreach (var child in sceneRoot.GetChildren())
            {
                if (child is not Node3D room || room.Name != "CatwalkRoom") continue;
                Vector3 mn = room.HasMeta("boundsMin") ? (Vector3)room.GetMeta("boundsMin") : new Vector3(-200f, -50f, -200f);
                Vector3 mx = room.HasMeta("boundsMax") ? (Vector3)room.GetMeta("boundsMax") : new Vector3(200f, 150f, 200f);
                if (coreAny)
                {
                    room.SetMeta("coreMin", coreMn);
                    room.SetMeta("coreMax", coreMx);
                }
                _catwalkRooms.Add((room, host, desc ?? "", mn, mx));
            }
        }

        /// <summary>
        /// Shows the huge interior Catwalk room only where it is needed: while docked
        /// at a repair bay inside that building, or when the player reaches a locked
        /// gate/tower (ModDoor*/ModTower).  Everywhere else the room stays hidden so
        /// the terrain and building facade are visible without giant navy walls.
        /// </summary>
        private void UpdateCatwalkVisibility()
        {
            if (Player == null) return;
            Node3D dockedRoom = null;
            if (State == GameState.RepairBay && _currentBay != null && _catwalkRooms.Count > 0)
            {
                float best = float.MaxValue;
                var bayPos = new Vector3(_currentBay.Pos.X, _currentBay.Pos.Y, _currentBay.Pos.Z);
                foreach (var cr in _catwalkRooms)
                {
                    if (cr.Host == null || !GodotObject.IsInstanceValid(cr.Host)) continue;
                    Vector3 lp = cr.Host.ToLocal(bayPos);
                    if (lp.X < cr.Min.X - 12f || lp.X > cr.Max.X + 12f || lp.Z < cr.Min.Z - 12f || lp.Z > cr.Max.Z + 12f)
                        continue;
                    // Only the building that owns this bay: the bay must sit within the
                    // host's own compact part footprint (24 m margin).  The huge Catwalk
                    // room bounds also cover distant bays (ModSpawn2 covers the ice bay
                    // 175 m away); showing that riveted shell while docked walls off the
                    // open snow canyon.
                    Vector3 coreMn = cr.Room.HasMeta("coreMin") ? (Vector3)cr.Room.GetMeta("coreMin") : new Vector3(cr.Min.X, cr.Min.Y, cr.Min.Z);
                    Vector3 coreMx = cr.Room.HasMeta("coreMax") ? (Vector3)cr.Room.GetMeta("coreMax") : new Vector3(cr.Max.X, cr.Max.Y, cr.Max.Z);
                    const float ownedMargin = 24f;
                    if (lp.X < coreMn.X - ownedMargin || lp.X > coreMx.X + ownedMargin ||
                        lp.Z < coreMn.Z - ownedMargin || lp.Z > coreMx.Z + ownedMargin)
                        continue;
                    Vector3 hp = cr.Host.GlobalPosition;
                    float d = new Vector2(hp.X - _currentBay.Pos.X, hp.Z - _currentBay.Pos.Z).Length();
                    if (d < best) { best = d; dockedRoom = cr.Room; }
                }
            }
            Node3D gateRoom = null;
            if (State == GameState.Playing && !Player.IsDead && _catwalkRooms.Count > 0)
            {
                // Overlapping gate footprints exist on ice; show only the room of the
                // nearest eligible gate/tower so two giant rooms never render together.
                float best = float.MaxValue;
                var ppos = new Vector3(Player.Pos.X, Player.Pos.Y, Player.Pos.Z);
                foreach (var cr in _catwalkRooms)
                {
                    if (cr.Host == null || !GodotObject.IsInstanceValid(cr.Host)) continue;
                    string d = (cr.Desc ?? "").ToLowerInvariant();
                    bool gateLike = d.StartsWith("moddoor") || d.StartsWith("modtower");
                    if (!gateLike) continue;
                    Vector3 lp = cr.Host.ToLocal(ppos);
                    bool inside = lp.X >= cr.Min.X - 15f && lp.X <= cr.Max.X + 15f &&
                                  lp.Z >= cr.Min.Z - 15f && lp.Z <= cr.Max.Z + 15f;
                    Vector3 hp = cr.Host.GlobalPosition;
                    float dist = new Vector2(Player.Pos.X - hp.X, Player.Pos.Z - hp.Z).Length();
                    if ((inside || dist < 70f) && dist < best) { best = dist; gateRoom = cr.Room; }
                }
            }
            foreach (var cr in _catwalkRooms)
            {
                if (cr.Room == null || !GodotObject.IsInstanceValid(cr.Room) || cr.Host == null || !GodotObject.IsInstanceValid(cr.Host)) continue;
                bool show = State == GameState.RepairBay ? cr.Room == dockedRoom
                    : (State == GameState.Playing && !Player.IsDead && cr.Room == gateRoom);
                if (cr.Room.Visible != show) cr.Room.Visible = show;
            }
            // ModBay roof canopy: keep it while flying over the bay, hide it only while
            // docked at that bay (other bays keep their roof).
            bool dockedAny = State == GameState.RepairBay && _currentBay != null;
            foreach (var br in _bayRoofs)
            {
                if (br.Roof == null || !GodotObject.IsInstanceValid(br.Roof)) continue;
                bool hide = dockedAny &&
                    new Vector2(br.BayPos.X - _currentBay.Pos.X, br.BayPos.Z - _currentBay.Pos.Z).Length() < 40f;
                if (br.Roof.Visible == hide) br.Roof.Visible = !hide;
            }
        }

        private void UpdateCamera(float dt)
        {
            if (Player == null) return;
            if (State == GameState.Playing)
            {
                float zi = (Controls.IsDown(Controls.ZoomIn) ? 1f : 0f) - (Controls.IsDown(Controls.ZoomOut) ? 1f : 0f);
                _zoom = Mathf.Clamp(_zoom - zi * 1.1f * dt, 0.62f, 1.75f);
                if (Controls.JustPressed(Controls.Recenter)) _zoom = 1f;
            }
            bool dockedCam = State == GameState.RepairBay && _currentBay != null;
            Vector3 offset = dockedCam ? _currentBay.CamOffset : _camBase * _zoom;
            Vector3 target = Player.Pos + offset;
            // Original camControl.lookat(position, target.position, 15): the trailing
            // fOffset look-at converges on the ship itself (fVec = normalize(ship - cam)),
            // so the camera aims at the player ship with no forward lead-ahead.
            Vector3 wantLook = Player.Pos;
            if (_camSnap || State == GameState.Transition || !_camLookInit)
            {
                _camPos = target;
                _camLook = wantLook;
                _camLookInit = true;
                _camSnap = false;
            }
            else
            {
                float k = 1f - MathF.Exp(-10f * dt);
                _camPos = _camPos.Lerp(target, k);
                float lk = 1f - MathF.Exp(-5.5f * dt);
                _camLook = _camLook.Lerp(wantLook, lk);
            }
            Vector3 look = _camLook;
            Vector3 shake = Vector3.Zero;
            if (Shake > 0.001f)
            {
                float t = (float)Time.GetTicksMsec() / 1000f;
                shake = new Vector3(Mathf.Sin(t * 71f), Mathf.Sin(t * 53f + 1.3f), Mathf.Sin(t * 61f + 2.1f)) * Shake * 1.4f;
            }
            ApplyCameraOrbit(_camPos, look + shake);
            float fov = CamHfov + (_zoom - 1f) * -8f;
            Camera.Fov = Mathf.Clamp(fov, 45f, 62f);
        }

        /// <summary>
        /// Places the camera at <paramref name="pos"/> looking at <paramref name="look"/> with the
        /// original WildTangent/Direct3D left-handed camera basis from camControl.java:
        /// rVec = cross(up, fVec), i.e. screen right = up x forward (north +Z up the map appears
        /// up-left and east +X appears on the right, as in the 2001 footage).  Godot is
        /// right-handed, so its LookingAt basis has right = cross(f, up) — the horizontal mirror
        /// of the original view.  Negating the basis X axis restores the 2001 orientation while
        /// world / ice_mm.png coordinates stay 1:1; ray projection and unprojection use the same
        /// inverse transform, so mouse aiming and HUD markers stay aligned.
        /// </summary>
        private void ApplyCameraOrbit(Vector3 pos, Vector3 look)
        {
            Vector3 f = look - pos;
            if (f.LengthSquared() < 1e-6f) f = Vector3.Back;
            f = f.Normalized();
            Basis b = Basis.LookingAt(f, Vector3.Up);
            b.X = -b.X;
            Camera.GlobalTransform = new Transform3D(b, pos);
        }

        // ------------------------------------------------------------------ menu / state changes

        public void OpenTitle()
        {
            State = GameState.Menu;
            MenuUi.Open(MenuScreen.Title);
            BayUi.Close();
            NameEntryReset();
            // Stop the level ambience (background loop and world sounds) before title music bed.
            Audio.SetWorldAmbient("", null);
            Audio.SetAmbient("sounds/world/outside/wind1");
        }

        private void NameEntryReset()
        {
            _briefingQueue.Clear();
            BriefingText = "";
            BriefingTimer = 0f;
            BriefingAge = 0f;
        }

        public void OpenPause()
        {
            if (State != GameState.Playing) return;
            State = GameState.Paused;
            MenuUi.Open(MenuScreen.Pause);
            Audio.Play("sounds/bay/beep4", 0.5f);
        }

        public void ResumeFromPause()
        {
            if (State != GameState.Paused) return;
            State = GameState.Playing;
            MenuUi.Close();
            Audio.Play("sounds/bay/menuup", 0.5f, 0.03f);
        }

        public void QuitToTitle()
        {
            ClearLevel();
            StopWarpFx();
            MenuUi.Close();
            BayUi.Close();
            State = GameState.Menu;
            OpenTitle();
        }

        public void QuitGame()
        {
            GetTree().Quit();
        }

        public void ResetNewGameDefaults()
        {
            Stash = 0;
            HullResources = 0f;
            Flags = 0;
            KillsFighter = KillsBonker = KillsHider = KillsTurret = 0;
            Deaths = 0;
            TotalKills = 0;
            TimePlayed = 0;
            BossDefeated = false;
            LastBanked = 0f;
            LastRepairCost = 0f;
            _zoom = 1f;
            _delayedFx.Clear();
            Notifications.Clear();
            _briefingQueue.Clear();
            BriefingText = "";
            BriefingTimer = 0f;

            Player.HullId = 601;
            Player.EngineId = 501;
            Player.ShieldId = 401;
            Player.Primary[0] = 101; Player.Primary[1] = 0; Player.Primary[2] = 0; Player.Primary[3] = 0;
            for (int i = 0; i < 4; i++) Player.PrimaryEnabled[i] = true;
            Player.Secondary[0].ItemId = 201; Player.Secondary[0].Ammo = 10;
            Player.Secondary[1].ItemId = 0; Player.Secondary[1].Ammo = 0;
            Player.Secondary[2].ItemId = 0; Player.Secondary[2].Ammo = 0;
            Player.SecondaryIdx = 0;
            Player.Unlocked.Clear();
            foreach (int id in new[] { 101, 201, 202, 209, 210, 401, 402, 501, 502, 601, 801, 802 }) Player.Unlocked.Add(id);
            Player.Owned.Clear();
            foreach (int id in new[] { 101, 201, 401, 501, 601 }) Player.Owned.Add(id);
            Player.CargoBonus = 0;
            Player.Cargo = 0f;
            Player.RecomputeStats(this, true);
            // New games always start with full hull/shield/energy bars, matching
            // player.java's fresh ship (h_hp = h_maxHp); the HUD fills Hull/MaxHull.
            Player.Hull = Player.MaxHull;
            Player.Shield = Player.MaxShield;
            Player.Mana = Player.MaxMana;
        }

        public void StartNewGame(int difficulty, bool skipLoadScreen = false)
        {
            ResetNewGameDefaults();
            DifficultyIndex = Mathf.Clamp(difficulty, 0, 3);
            MenuUi.Close();
            if (skipLoadScreen)
            {
                LoadLevel(1);
                State = GameState.Playing;
                _zoom = 1f;
                _camSnap = true;
                SaveGame();
                return;
            }
            // Original newGame/loadGame(10): first load shows orbit.cfg loadscreen
            // "-1to1" (intro story) before the first level plays.
            Audio.StopAmbient();
            _loadScreen = Scripts.LoadScreen(-1, 1);
            _loadImage = _loadScreen != null ? _loadScreen.Key : "-1to1";
            _pendingLevel = 1;
            _pendingLevelTimer = 4.6f;
            _transitionStage = 0;
            _levelLoadPending = true;
            _saveAfterTransition = true;
            _zoom = 1f;
            _camSnap = true;
            State = GameState.Transition;
        }

        public void RestartLevel()
        {
            MenuUi.Close();
            BayUi.Close();
            LoadLevel(LevelIndex);
            State = GameState.Playing;
            _zoom = 1f;
            _camSnap = true;
        }

        // ------------------------------------------------------------------ level loading

        public void LoadLevel(int index)
        {
            LevelIndex = Mathf.Clamp(index, 1, 5);
            Level = Scripts.Level(LevelIndex);
            ClearLevel();
            Map = MapLoader.Load("res://assets/data/maps/" + Level.MapName + ".dat");
            Hud?.ResetMinimap();
            // Exact camControl.java offset vector (orbit.cfg level override or the
            // constructor default (-27,70,-40)) relative to the ship.
            _camBase = new Vector3(Level.Cam[0], Level.Cam[1], Level.Cam[2]);
            if (_camBase.Length() < 5f) _camBase = new Vector3(-27f, 70f, -40f);
            BaseAlphaDeckY = -9999f;

            WorldRoot.AddChild(TerrainBuilder.Build(Map));
            ApplyEnvironment();

            // spawn point (original map Player object: heading 0 faces +Z/up the map)
            SpawnPoint = new Vector3(Map.WorldWidth * 0.5f, Map.PlayHeight, Map.WorldHeight * 0.5f);
            RespawnHeading = 0f;
            if (Map.PlayerStart != null)
            {
                SpawnPoint = new Vector3(Map.PlayerStart.Position.X, Map.PlayHeight, Map.PlayerStart.Position.Z);
                RespawnHeading = Map.PlayerStart.Rotation.Y;
            }
            Player.RespawnPoint = SpawnPoint;
            Player.RespawnHeading = RespawnHeading;

            // global objects first (repair bay in maze/boss, global triggers)
            foreach (var o in Map.GlobalObjects) SpawnMapObject(o, true);
            foreach (var o in Map.Objects) SpawnMapObject(o, false);
            // Sector 1 (ice) has a RepairBay object but no ModBay map object: add the
            // single-pad ModBay assembly (landing pad, deck rim, railings, lights, arms)
            // at the exact RepairBay coordinates on the canyon floor.
            EnsureRepairBayShells();

            // send trigger destinations are resolved against the spawn point by name; the local
            // trigger list is complete after spawning.

            if (Level.MapName == "boss" && !BossDefeated)
            {
                Boss = new BossController();
                EntityRoot.AddChild(Boss);
                float hpMult = Level.HpScaler * Difficulty.HpScaler;
                float dmgMult = Level.DmgScaler * Difficulty.DmgScaler;
                Boss.Setup(this, new Vector3(1031f, Map.PlayHeight, 945f), hpMult, dmgMult);
            }
            else
            {
                Boss = null;
            }

            Player.ResetForLevel(this);
            _zoom = 1f;
            _camSnap = true;
            _dockCooldown = 1.2f;
            _dockingBay = null;
            _dockTimer = 0f;
            StopWarpFx();
            WarpFade = 0f;
            GameTime = 0f;
            Shake = 0f;
            _bossGuardCd = 0f;
            _delayedFx.Clear();

            // Original ambience: level sound set from orbit.cfg (BGLOOP, Delay, random sounds, shake).
            Audio.SetWorldAmbient(Level.SoundSet, Scripts.SoundsWorld());
            GD.Print($"[DarkOrbit] Loaded level {LevelIndex} '{Level.Name}' map={Level.MapName} enemies={Enemies.Count} pickups={Pickups.Count} resources={Resources.Count} triggers={Triggers.Count} bays={Bays.Count}");
        }

        private void ClearLevel()
        {
            Audio.StopMusic();
            foreach (var e in Enemies) if (IsInstanceValid(e)) e.QueueFree();
            if (Boss != null && IsInstanceValid(Boss)) Boss.QueueFree();
            Boss = null;
            foreach (var p in Projectiles) if (p.Visual != null && IsInstanceValid(p.Visual)) p.Visual.QueueFree();
            foreach (var f in _fx) if (f.Node != null && IsInstanceValid(f.Node)) f.Node.QueueFree();
            _fx.Clear();
            Projectiles.Clear();
            Enemies.Clear();
            Pickups.Clear();
            DroppedPickups.Clear();
            Resources.Clear();
            _dockingBay = null;
            _lastFieldTp = null;
            _returnPad = null;
            _returnArmed = false;
            _warpLocalZone = null;
            _repairArmMode = 0;
            _repairArmModeTime = 0f;
            _repairArmStartDeg = 0f;
            _repairArmCurrentDeg = 0f;
            _repairArmPause = 0f;
            _repairArmMotion = "idle1";
            Audio.StopMiningLoop();
            Bays.Clear();
            _catwalkRooms.Clear();
            _slidingDoors.Clear();
            _transporters.Clear();
            _worldColliderTris.Clear();
            Triggers.Clear();
            GateCount = 0;
            _diagDescs.Clear();
            _delayedFx.Clear();
            foreach (Node n in WorldRoot.GetChildren())
            {
                WorldRoot.RemoveChild(n);
                n.QueueFree();
            }
            foreach (Node n in FxRoot.GetChildren())
            {
                FxRoot.RemoveChild(n);
                n.QueueFree();
            }
            _repairArms.Clear();
            _bayRoofs.Clear();
            if (Player != null) Player.Velocity = Vector3.Zero;
        }

        private void ApplyEnvironment()
        {
            if (WorldEnv?.Environment == null || Map == null) return;
            var env = WorldEnv.Environment;
            // Original game.java / orbit.cfg: FogSD=90, FogED=150, black colour for
            // Awakenings (the commented orbit.cfg template values).  Boss keeps its
            // explicit orbit.cfg fog (start 110, end 200, RGB 90,90,230).  The black
            // distance fog hides far canyon ridges and un-aggroed enemies beyond the
            // ship's sensor/headlight pool while the background stays black.
            bool fog = Level.HasFog;
            env.BackgroundColor = fog ? Level.FogColor : Colors.Black;
            env.FogEnabled = true;
            env.FogMode = Godot.Environment.FogModeEnum.Depth;
            env.FogLightColor = fog ? Level.FogColor : Colors.Black;
            env.FogDepthBegin = fog ? Level.FogStart : 90f;
            env.FogDepthEnd = fog ? Level.FogEnd : 150f;
            env.FogDensity = 1f;
            env.FogLightEnergy = 1f;
            env.FogSunScatter = 0f;
            // Original 2001 mood, lifted another ~18% (ambient 0.13 -> 0.156 and
            // key fill 0.142 -> 0.168) so canyon snow slopes, craters and station
            // walkways read slightly easier while deep shadows stay dark.  Local
            // ship lights, weapon effects and station bay lamps still reveal nearby
            // terrain and structures.
            bool bossFog = LevelIndex == 5;
            env.AmbientLightColor = new Color(0.38f, 0.46f, 0.68f);
            env.AmbientLightEnergy = bossFog ? 0.278f : 0.156f;
            if (KeyLight != null)
            {
                KeyLight.LightColor = new Color(0.8f, 0.86f, 1f);
                KeyLight.LightEnergy = bossFog ? 0.278f : 0.168f;
                KeyLight.RotationDegrees = new Vector3(-52f, 38f, 0f);
            }
        }

        public static bool IsEnemyDesc(string desc, out EnemyKind kind, out int tier)
        {
            kind = EnemyKind.Fighter;
            tier = 1;
            if (string.IsNullOrEmpty(desc)) return false;
            if (desc == "ISleeper" || desc == "EBossTest1" || desc == "ISapper" || desc == "ICarrier") return false;

            if (desc.StartsWith("ITurret", StringComparison.Ordinal)) kind = EnemyKind.Turret;
            else if (desc.StartsWith("IFighter", StringComparison.Ordinal) || desc == "superfighter" || desc == "Fighterfusion") kind = EnemyKind.Fighter;
            else if (desc.StartsWith("IHider", StringComparison.Ordinal) || desc == "L3HiderBoss") kind = EnemyKind.Hider;
            else if (desc.StartsWith("IBonker", StringComparison.Ordinal) || desc == "MiniBonker" || desc == "L4BonkerBoss") kind = EnemyKind.Bonker;
            else return false;

            char last = desc[desc.Length - 1];
            if (last >= '2' && last <= '4') tier = last - '0';
            else tier = 1;
            if (desc == "IHiderb") tier = 2;
            if (desc == "superfighter") tier = 4;
            if (desc == "Fighterfusion") tier = 3;
            if (desc == "L4BonkerBoss" || desc == "L3HiderBoss") tier = 4;
            return true;
        }

        /// <summary>
        /// Builds the complete decoded ModBay.wssc shell (walls, catwalk, gdoor, DAM2,
        /// light_64 ring, textured RepairbayFloor pad, panel_128, Railing/grill_64,
        /// three RepairBayArm actors, local warm/cool lights and the hideable roof
        /// canopy) at the given world position and rotation.
        /// </summary>
        private Node3D SpawnModBayShell(Vector3 bayPos, Vector3 rotDeg, string desc)
        {
            var room = Assets.ModelScene("modbay");
            if (room == null) return null;
            var bayNode = new Node3D { Name = "ModBay", Position = bayPos, RotationDegrees = rotDeg };
            bayNode.AddChild(room);
            // The authored ModBay Default origin is (8,0,2); Railing and the three
            // RepairBayArm actors were exported around that pivot, so shift them
            // back by (+8,+2) to centre their ring on the landing pad.
            var bayRail = room.GetNodeOrNull<Node3D>("Railing_grill_64");
            if (bayRail != null) bayRail.Position += new Vector3(Assets.ModBayPartOffsetX, 0f, Assets.ModBayPartOffsetZ);
            // Original roof/canopy proper is hidden only while docked in this bay
            // so the docked camera keeps a clear view of the ship on the pad.
            var bayRoof = room.GetNodeOrNull<Node3D>("BayRoofCanopy");
            if (bayRoof != null) _bayRoofs.Add((bayRoof, bayPos));
            // Dedicated local bay lighting: warm-white work lamps over the shell and
            // a cool spot on the octagonal landing pad so the RepairbayFloor is crisp.
            var lampA = new OmniLight3D
            {
                Name = "BayLampCeiling", Position = new Vector3(0f, 26f, 0f),
                LightColor = new Color(1f, 0.88f, 0.68f), LightEnergy = 1.15f, OmniRange = 95f, OmniAttenuation = 0.7f,
            };
            bayNode.AddChild(lampA);
            var padLamp = new SpotLight3D
            {
                Name = "BayPadLight", Position = new Vector3(0f, 46f, -16f),
                LightColor = new Color(1f, 0.95f, 0.85f), LightEnergy = 1.35f,
                SpotRange = 110f, SpotAngle = 52f, SpotAngleAttenuation = 0.45f, SpotAttenuation = 0.8f,
            };
            bayNode.AddChild(padLamp);
            padLamp.LookAtFromPosition(new Vector3(0f, 46f, -16f), new Vector3(0f, 0f, 0f), Vector3.Up);
            // Warm side work lamps inside the hangar so the back wall, canopy and
            // arms read clearly in the dark 2001 mood.
            foreach (var lp in new[] { new Vector3(-30f, 14f, -30f), new Vector3(36f, 14f, -30f), new Vector3(0f, 18f, 34f) })
            {
                var sideLamp = new OmniLight3D
                {
                    Name = "BaySideLamp", Position = lp,
                    LightColor = new Color(0.95f, 0.9f, 0.8f), LightEnergy = 0.65f,
                    OmniRange = 58f, OmniAttenuation = 1.0f, ShadowEnabled = false,
                };
                bayNode.AddChild(sideLamp);
            }
            // Warm pool over the ModBay landing pad so the octagonal pad,
            // the three arms and the Railing/grill_64 read as one assembly.
            bayNode.AddChild(new OmniLight3D
            {
                Name = "BayPadPool", Position = new Vector3(0f, 9f, 0f),
                LightColor = new Color(1f, 0.84f, 0.62f), LightEnergy = 0.65f,
                OmniRange = 38f, OmniAttenuation = 1.15f, ShadowEnabled = false,
            });
            // Original RepairBayArm actors stored in the ModBay.wssc manifest
            // (authored 4x3 transforms: three arms around the bay at y=6.142).
            var armMesh = Assets.ObjMesh("buildings/repairbayarm");
            if (armMesh != null)
            {
                var armMat = Models.Mat(Assets.Texture("models/RepairBayArm_128"), Colors.White, 0.5f);
                int ai = 0;
                foreach (var actor in Assets.SceneActors("modbay"))
                {
                    if (!(actor.Wbgo ?? "").ToLowerInvariant().Contains("repairbayarm")) continue;
                    var armPos = new Vector3(actor.Position.X + Assets.ModBayPartOffsetX, actor.Position.Y,
                        actor.Position.Z + Assets.ModBayPartOffsetZ);
                    var arm = new MeshInstance3D
                    {
                        Name = "RepairBayArm" + ai, Mesh = armMesh, MaterialOverride = armMat,
                        Transform = new Transform3D(actor.Basis, armPos),
                    };
                    bayNode.AddChild(arm);
                    _repairArms.Add((arm, arm.Transform));
                    ai++;
                }
            }
            WorldRoot.AddChild(bayNode);
            RegisterCatwalkRooms(room, bayNode, desc ?? "ModBay");
            AddSceneColliders("modbay", bayPos, rotDeg);
            return bayNode;
        }

        /// <summary>
        /// Single-pad Repair Bay assembly for a map RepairBay that has no ModBay
        /// building (Sector 1 ice.wdat: Repair Bay at 279,18,148).  Uses the
        /// original landing pad.wsgo (RepairbayFloor plate) at 1:1 scale flush on a
        /// low dark-green Catwalk deck plate, the ModBay.wssc Railing/grill_64 guard
        /// rail, three RepairBayArm actors and corner light_64 fixtures with warm
        /// omnis.  The giant Default/Catwalk hall, DAM2 tower, gdoor superstructure,
        /// raised light_64 collar and grey panel_128 slab are omitted so the bay
        /// sits flush inside the restored BaseAlpha station interior.
        /// </summary>
        private Node3D SpawnSinglePadModBay(Vector3 bayPos, Vector3 rotDeg, string desc)
        {
            var room = Assets.ModBayPadScene();
            if (room == null) return null;
            var bayNode = new Node3D { Name = "ModBay", Position = bayPos, RotationDegrees = rotDeg };
            bayNode.AddChild(room);
            // Pad plane is local y=+0.10 (top of landingpad.wsgo).
            float padY = Assets.ModBayPadPlaneY;
            var padLamp = new SpotLight3D
            {
                Name = "BayPadLight", Position = new Vector3(0f, 34f, -10f),
                LightColor = new Color(1f, 0.95f, 0.85f), LightEnergy = 1.35f,
                SpotRange = 100f, SpotAngle = 52f, SpotAngleAttenuation = 0.45f, SpotAttenuation = 0.8f,
            };
            bayNode.AddChild(padLamp);
            padLamp.LookAtFromPosition(new Vector3(0f, 34f, -10f), new Vector3(0f, 0f, 0f), Vector3.Up);
            bayNode.AddChild(new OmniLight3D
            {
                Name = "BayPadPool", Position = new Vector3(0f, 7f, 0f),
                LightColor = new Color(1f, 0.84f, 0.62f), LightEnergy = 0.7f,
                OmniRange = 46f, OmniAttenuation = 1.1f, ShadowEnabled = false,
            });
            // Warm corner work lamps above the eight light_64 deck fixtures.
            foreach (var lp in new[] { new Vector3(-14.6f, padY + 4.1f, -14.6f), new Vector3(14.6f, padY + 4.1f, -14.6f), new Vector3(-14.6f, padY + 4.1f, 14.6f), new Vector3(14.6f, padY + 4.1f, 14.6f) })
            {
                bayNode.AddChild(new OmniLight3D
                {
                    Name = "BayCornerLamp", Position = lp,
                    LightColor = new Color(1f, 0.86f, 0.64f), LightEnergy = 0.5f,
                    OmniRange = 30f, OmniAttenuation = 1.0f, ShadowEnabled = false,
                });
            }
            // Original RepairBayArm actors stored in the ModBay.wssc manifest.
            // The actor ring (like Railing) is centred on the Default block origin
            // (-8,-2), so apply the ModBay part offset (8,2) to centre all three
            // arms on the pad; their bases sit on the pad/deck plane.
            var armMesh = Assets.ObjMesh("buildings/repairbayarm");
            if (armMesh != null)
            {
                var armMat = Models.Mat(Assets.Texture("models/RepairBayArm_128"), Colors.White, 0.5f);
                int ai = 0;
                foreach (var actor in Assets.SceneActors("modbay"))
                {
                    if (!(actor.Wbgo ?? "").ToLowerInvariant().Contains("repairbayarm")) continue;
                    var pos = new Vector3(actor.Position.X + Assets.ModBayPartOffsetX, padY, actor.Position.Z + Assets.ModBayPartOffsetZ);
                    var arm = new MeshInstance3D
                    {
                        Name = "RepairBayArm" + ai, Mesh = armMesh, MaterialOverride = armMat,
                        Transform = new Transform3D(actor.Basis, pos),
                    };
                    bayNode.AddChild(arm);
                    _repairArms.Add((arm, arm.Transform));
                    ai++;
                }
            }
            WorldRoot.AddChild(bayNode);
            return bayNode;
        }

        /// <summary>
        /// A map RepairBay without a nearby ModBay object (the Sector 1 ice BaseAlpha
        /// repair bay) gets the single-pad ModBay assembly centred at the exact
        /// RepairBay map coordinates, flush on the BaseAlpha station deck floor.
        /// </summary>
        private void EnsureRepairBayShells()
        {
            if (Bays.Count == 0 || Map == null) return;
            // The hub station already supplies its own interior architecture.
            if (Map.GlobalObjects.Exists(o => o != null && o.Desc == "Hub")) return;
            foreach (var bay in Bays)
            {
                if (bay == null || bay.UsesScenePad) continue;
                bool nearShell = false;
                foreach (Node n in WorldRoot.GetChildren())
                {
                    if (n is not Node3D n3 || n.Name.ToString() != "ModBay") continue;
                    float dx = n3.Position.X - bay.Pos.X, dz = n3.Position.Z - bay.Pos.Z;
                    if (dx * dx + dz * dz < 34f * 34f) { nearShell = true; break; }
                }
                if (nearShell)
                {
                    RemoveBayOverlay(bay);
                    bay.UsesScenePad = true;
                    continue;
                }
                // Ice RepairBay sits at map (279, 18, 148) on the BaseAlpha station
                // deck (the pad platform top, local +6, lifted above the snow terrain
                // by MapData.BaseAlphaLiftY; fallback 20.0 when no BaseAlpha node).
                // The compact ModBay assembly's Catwalk deck top is local y=+0.08 and
                // the RepairbayFloor pad plane is +0.10, so placing the bay origin at
                // floorY - 0.08 puts the ribbed deck top exactly flush with the station
                // deck and the pad 2 cm proud, with only a low 0.45 m rim skirt (no
                // tall octagonal cylinder drum, no 88 m panel_128 slab).
                float stationFloorY = bay.Pos.Y + 2.00f;
                foreach (Node n in WorldRoot.GetChildren())
                {
                    if (n is Node3D n3 && n.Name.ToString() == "BaseAlpha")
                    {
                        stationFloorY = n3.Position.Y + Assets.BaseAlphaFloorLocalY;
                        break;
                    }
                }
                float shellY = stationFloorY - Assets.ModBayDeckTopY;
                var bayPos = new Vector3(bay.Pos.X, shellY, bay.Pos.Z);
                var shell = SpawnSinglePadModBay(bayPos, bay.Src.Rotation, "ModBay");
                if (shell == null) continue;
                bay.PadPlaneY = shellY + Assets.ModBayPadPlaneY;
                RemoveBayOverlay(bay);
                bay.UsesScenePad = true;
            }
        }

        private static void RemoveBayOverlay(RepairBayPad bay)
        {
            if (bay?.Node == null) return;
            foreach (string nm in new[] { "LandingPad", "Pad" })
            {
                var overlay = bay.Node.GetNodeOrNull<Node3D>(nm);
                if (overlay == null) continue;
                bay.Node.RemoveChild(overlay);
                overlay.QueueFree();
            }
        }

        private void SpawnMapObject(MapObject o, bool isGlobal)
        {
            string desc = o.Desc;
            if (string.IsNullOrEmpty(desc)) return;
            if (desc == "Player" || desc == "PlayerStart") return;

            if (desc == "ModBay")
            {
                // Decoded original ModBay.wssc repair bay shell (floor, walls, railing, pad), placed
                // at the exact map object position / rotation like the original engine.
                var bayPos = new Vector3(o.Position.X, Map.StructureY(o, Terrain.MapData.BayFootprintRadius, -12f, 1f), o.Position.Z);
                SpawnModBayShell(bayPos, o.Rotation, desc);
                return;
            }
            if (desc == "RepairBay")
            {
                Bays.Add(new RepairBayPad(this, o, isGlobal));
                return;
            }
            if (desc == "Key1" || desc == "Key2" || desc == "Key3" || desc == "Hull2" || desc == "Hull3" || desc == "Hull4" ||
                desc == "Engine3" || desc == "Engine4" || desc == "Power1" || desc == "Power2" || desc == "Techno1" ||
                desc == "Canister" || desc == "FusionDrop" || desc == "explosives" || desc == "abandonedprocessor")
            {
                Pickups.Add(new Pickup(this, o));
                return;
            }
            if (desc == "gResource" || desc == "bigResource" || desc == "DroppedRes")
            {
                Resources.Add(new GroundResourceNode(this, o));
                return;
            }
            if (IsEnemyDesc(desc, out var kind, out int tier))
            {
                var def = Scripts.Obj(desc);
                if (def == null)
                {
                    GD.PrintErr("[Enemy] objects.cfg has no definition for map descriptor " + desc);
                    return;
                }
                float hpMult = Level.HpScaler * Difficulty.HpScaler;
                float dmgMult = Level.DmgScaler * Difficulty.DmgScaler;
                float resMult = Level.ResScaler * Difficulty.ResScaler;
                var e = new EnemyAI { Name = "Enemy_" + desc };
                EntityRoot.AddChild(e);
                e.Setup(this, o, def, kind, tier, hpMult, dmgMult, resMult);
                Enemies.Add(e);
                return;
            }
            if (desc.StartsWith("ModTransporter", StringComparison.Ordinal))
            {
                // Original teleporter building scene at its exact TMAPOBJECT position.
                float gateY = TransporterGate.PlacedY(o);
                WorldRoot.AddChild(new TransporterGate(this, o, gateY));
                _transporters.Add(o);
                GateCount++;
                return;
            }
            if (desc == "ModSpawn" || desc == "ModSpawn2")
            {
                // Original ModSpawn.wssc room with three original energy gate rings
                // (ModSpawn2.wssc is the larger entrance building on the ice level).
                var spawnScene = Assets.ModelScene(desc == "ModSpawn" ? "modspawn" : "modspawn2");
                // TMAPOBJECT ice.wdat places ModSpawn2 at (105.24, 16.1, 130.37) with
                // rotation 0; the Baseport action-13 trigger (105.3, 130.5) and the
                // Player map object (105.32, 163.44) are the two 2001 base pads.  The
                // .wssc model is authored with its pads along local -Z, so apply the
                // engine's 180-degree model-front turn: pad A lands on the Baseport
                // trigger (105.24, 131.69) and pad B on the Player start (104.58,
                // 164.24), matching the original base layout without overlap.
                Vector3 spawnRot = o.Rotation;
                if (desc == "ModSpawn2") spawnRot = new Vector3(o.Rotation.X, o.Rotation.Y + 180f, o.Rotation.Z);
                var spawnNode = new Node3D { Name = "ModSpawn_" + desc, Position = o.Position, RotationDegrees = spawnRot };
                WorldRoot.AddChild(spawnNode);
                if (spawnScene != null)
                {
                    spawnNode.AddChild(spawnScene);
                    RegisterCatwalkRooms(spawnScene, spawnNode, desc);
                }
                if (desc == "ModSpawn2")
                {
                    // The two-lobe tech_blue base landing pad had no railing.  Add the
                    // segmented grill_64 perimeter guardrails around the outer rim of
                    // both lobes; the openings between the lobes stay clear.
                    var railRoot = new Node3D { Name = "GuardRail" };
                    spawnNode.AddChild(railRoot);
                    TransporterGate.AddGuardRailRing(railRoot, "GuardRailLobeA", TransporterGate.Spawn2LobeAOffsetZ,
                        TransporterGate.GuardRailRadius, TransporterGate.GuardRailBaseY, 180f, TransporterGate.GuardRailGapDeg);
                    TransporterGate.AddGuardRailRing(railRoot, "GuardRailLobeB", TransporterGate.Spawn2LobeBOffsetZ,
                        TransporterGate.GuardRailRadius, TransporterGate.GuardRailBaseY, 0f, TransporterGate.GuardRailGapDeg);
                }
                AddSceneColliders(desc == "ModSpawn" ? "modspawn" : "modspawn2", o.Position, spawnRot);
                return;
            }
            if (desc.StartsWith("ModDoor", StringComparison.Ordinal) || desc == "ModTower" || desc == "BaseAlpha" || desc == "Hub")
            {
                // Decoded original building scenes: ModDoor*, ModTower, BaseAlpha, Hub.
                var bscene = Assets.ModelScene(desc.ToLowerInvariant());
                if (bscene != null)
                {
                    // BaseAlpha is lifted so its station deck sits cleanly above the
                    // maximum ice.wdat terrain elevation beneath its footprint; the
                    // rendered snow mesh cuts the same footprint out (TerrainBuilder).
                    Vector3 placePos = o.Position;
                    if (desc == "BaseAlpha")
                    {
                        placePos = new Vector3(o.Position.X, Map.BaseAlphaLiftY(o), o.Position.Z);
                        BaseAlphaDeckY = placePos.Y + Assets.BaseAlphaFloorLocalY;
                        if (Terrain.MapData.BaseAlphaFootprint(o, out float fx0, out float fx1, out float fz0, out float fz1))
                        {
                            _baseDeckMinX = fx0; _baseDeckMaxX = fx1; _baseDeckMinZ = fz0; _baseDeckMaxZ = fz1;
                        }
                    }
                    var bnode = new Node3D { Name = desc, Position = placePos, RotationDegrees = o.Rotation };
                    bnode.AddChild(bscene);
                    WorldRoot.AddChild(bnode);
                    RegisterCatwalkRooms(bscene, bnode, desc);
                    AddSceneColliders(desc.ToLowerInvariant(), placePos, o.Rotation);
                    // Local station work light keeps the BaseAlpha facade readable in the
                    // dark 2001 mood without washing out the whole sector.
                    if (desc == "BaseAlpha")
                    {
                        var facadeLight = new OmniLight3D
                        {
                            Name = "BaseAlphaWorkLight", Position = new Vector3(30f, 28f, 12f),
                            LightColor = new Color(0.86f, 0.92f, 1f), LightEnergy = 1.8f,
                            OmniRange = 110f, OmniAttenuation = 1.0f, ShadowEnabled = false,
                        };
                        bnode.AddChild(facadeLight);
                        // Small local wall lights restore the dark industrial base interior
                        // without washing out the whole sector.
                        var wallLights = new (Vector3 pos, Color col, float energy, float range)[]
                        {
                            (new Vector3(-34f, 8f, -30f), new Color(0.80f, 0.92f, 1f), 1.35f, 72f),
                            (new Vector3(108f, 8f, -30f), new Color(0.80f, 0.92f, 1f), 1.35f, 72f),
                            (new Vector3(-34f, 10f, 58f), new Color(0.80f, 0.92f, 1f), 1.25f, 70f),
                            (new Vector3(116f, 10f, 58f), new Color(0.80f, 0.92f, 1f), 1.25f, 70f),
                            (new Vector3(72f, 11f, -36f), new Color(0.18f, 0.95f, 0.84f), 2.0f, 46f),
                            (new Vector3(22f, 12f, 12f), new Color(0.20f, 0.95f, 0.86f), 1.5f, 38f),
                        };
                        int li = 0;
                        foreach (var wl in wallLights)
                        {
                            bnode.AddChild(new OmniLight3D
                            {
                                Name = "BaseAlphaWallLight" + (li++),
                                Position = wl.pos,
                                LightColor = wl.col,
                                LightEnergy = wl.energy,
                                OmniRange = wl.range,
                                OmniAttenuation = 1.1f,
                                ShadowEnabled = false,
                            });
                        }
                        // Subtle warm light pools over the yellow reactor glow strips on
                        // the east side (local x 110..112.5, y -11..-40, z 20.5..53.5),
                        // just above the teal cyanlight doorway terrace (local y -16..-14).
                        // Positions are local to the lifted BaseAlpha node.
                        var reactorLights = new (Vector3 pos, float energy, float range)[]
                        {
                            (new Vector3(109f, -8f, 25f), 2.1f, 48f),
                            (new Vector3(111f, -8f, 50f), 1.9f, 44f),
                        };
                        int ri = 0;
                        foreach (var rl in reactorLights)
                        {
                            bnode.AddChild(new OmniLight3D
                            {
                                Name = "BaseAlphaReactorLight" + (ri++),
                                Position = rl.pos,
                                LightColor = new Color(1f, 0.60f, 0.24f),
                                LightEnergy = rl.energy,
                                OmniRange = rl.range,
                                OmniAttenuation = 1.15f,
                                ShadowEnabled = false,
                            });
                        }
                        // Original BaseAlpha actors (radar dishes on the upper structure)
                        // placed from their authored 4x3 transforms in the manifest.
                        var dishMesh = Assets.ObjMesh("buildings/radardish");
                        if (dishMesh != null)
                        {
                            var dishMat = Models.Mat(Assets.Texture("models/radardish"), Colors.White, 0.72f);
                            int di = 0;
                            foreach (var actor in Assets.SceneActors("basealpha"))
                            {
                                if (!(actor.Wbgo ?? "").ToLowerInvariant().Contains("radardish")) continue;
                                var dish = new MeshInstance3D
                                {
                                    Name = "BaseAlphaRadar" + di, Mesh = dishMesh, MaterialOverride = dishMat,
                                    Transform = new Transform3D(actor.Basis, actor.Position),
                                };
                                bnode.AddChild(dish);
                                di++;
                            }
                        }
                    }
                    return;
                }
            }
            // Boss-sector corridor and loose tunnel architecture (.wssc scenes).
            string tunnelScene = desc switch
            {
                "Tunnel" => "tunnel",
                "Tunnel2" => "tunnel2",
                "Tunnelpieces" => "loose",
                _ => null,
            };
            if (tunnelScene != null)
            {
                var tscene = Assets.ModelScene(tunnelScene);
                if (tscene != null)
                {
                    var tnode = new Node3D { Name = desc, Position = o.Position, RotationDegrees = o.Rotation };
                    tnode.AddChild(tscene);
                    WorldRoot.AddChild(tnode);
                    AddSceneColliders(tunnelScene, o.Position, o.Rotation);
                    return;
                }
            }
            if (o.Has("action"))
            {
                if (desc == "ISleeper") return;
                Triggers.Add(new TriggerZone(o));
                return;
            }
            // Non-visual editor markers and helper objects must never become stray meshes.
            if (desc.StartsWith("icon_pb", StringComparison.Ordinal) || desc.StartsWith("pbcross", StringComparison.Ordinal) ||
                desc.StartsWith("pbdot", StringComparison.Ordinal) || desc.StartsWith("pbsemi", StringComparison.Ordinal) ||
                desc == "PLight" || desc == "DLight" || desc == "CollisionObject1") return;
            // Original static props saved as PWT models: spires, doors, fake walls, power
            // buttons, wrecks... Placed at the exact map position / rotation / true scale.
            if (SpawnStaticModelProp(o, desc)) return;
            // remaining objects are .wssc building scenes (need WT Studio geometry) and skipped
            if (_diagDescs != null) _diagDescs[desc] = (_diagDescs.TryGetValue(desc, out int dc) ? dc : 0) + 1;
        }

        private bool SpawnStaticModelProp(MapObject o, string desc)
        {
            if (string.IsNullOrEmpty(o.Mesh)) return false;
            string mesh = o.Mesh.Replace('\\', '/');
            if (!mesh.EndsWith(".wt", StringComparison.OrdinalIgnoreCase)) return false;
            string rel = Assets.StripExt(Assets.StripModelPrefix(mesh));
            // Light helpers and trigger markers use sphere.wt / lightarrow.wt placeholder meshes.
            if (rel.Equals("models/sphere", StringComparison.OrdinalIgnoreCase) ||
                rel.Equals("models/lightarrow", StringComparison.OrdinalIgnoreCase)) return false;
            var meshObj = Assets.ObjMesh(rel);
            if (meshObj == null) return false;
            bool fakeWall = rel.ToLowerInvariant().Contains("fakewall");
            Texture2D tex = null;
            if (o.Textures.Length > 0 && o.Textures[0] >= 0 && o.Textures[0] < Map.Textures.Count)
                tex = Assets.TextureFromDataPath(Map.Textures[o.Textures[0]]);
            var mat = Models.Mat(tex, Colors.White, 0.85f);
            mat.CullMode = BaseMaterial3D.CullModeEnum.Disabled;
            string lowerRel = rel.ToLowerInvariant();
            if (lowerRel.Contains("shadow") || lowerRel.Contains("decal"))
            {
                mat.Transparency = BaseMaterial3D.TransparencyEnum.AlphaScissor;
                mat.AlphaScissorThreshold = 0.5f;
                mat.RenderPriority = 1;
            }
            if (fakeWall)
            {
                // Editor boundary/trigger helper, not a structural wall: draw nothing and
                // add no collision, so it never blocks a corridor or the canyon path.
                return true;
            }
            var node = new Node3D { Name = "Prop_" + desc };
            WorldRoot.AddChild(node);
            node.Position = o.Position;
            node.RotationDegrees = o.Rotation;
            if (MathF.Abs(o.Scaling.X) + MathF.Abs(o.Scaling.Y) + MathF.Abs(o.Scaling.Z) > 0.01f &&
                (MathF.Abs(o.Scaling.X - 1f) + MathF.Abs(o.Scaling.Y - 1f) + MathF.Abs(o.Scaling.Z - 1f)) > 0.01f)
                node.Scale = o.Scaling;
            node.AddChild(new MeshInstance3D { Mesh = meshObj, MaterialOverride = mat, Name = rel });
            // Closed steel doors, walls and spires are solid like CollisionFunctions/SlidingDoor.
            bool slidingDoor = lowerRel.Contains("door") && !lowerRel.Contains("moddoor");
            if (slidingDoor || lowerRel.Contains("wall") || lowerRel.Contains("spire") || lowerRel.Contains("column"))
            {
                var scale = (MathF.Abs(o.Scaling.X) + MathF.Abs(o.Scaling.Y) + MathF.Abs(o.Scaling.Z) > 0.01f &&
                     (MathF.Abs(o.Scaling.X - 1f) + MathF.Abs(o.Scaling.Y - 1f) + MathF.Abs(o.Scaling.Z - 1f)) > 0.01f) ? o.Scaling : Vector3.One;
                var tris = AddObjColliders(meshObj, o.Position, o.Rotation, scale);
                if (slidingDoor)
                {
                    _slidingDoors.Add(new SlidingDoorEntry
                    {
                        Node = node, ClosedPos = o.Position, ClosedBasis = node.Basis,
                        SlideLocal = new Vector3(18f, 0f, 0f), ColliderTris = tris,
                    });
                }
            }
            return true;
        }

        private sealed class SlidingDoorEntry
        {
            public Node3D Node;
            public Vector3 ClosedPos;
            public Basis ClosedBasis;
            public Vector3 SlideLocal;
            public List<Vector3[]> ColliderTris;
            public bool Open;
            public float OpenT;
        }
        private readonly List<SlidingDoorEntry> _slidingDoors = new List<SlidingDoorEntry>();

        /// <summary>Static SlidingDoor props slide open near the ship and drop their collision cleanly.</summary>
        private void UpdateSlidingDoors(float dt)
        {
            if (_slidingDoors.Count == 0 || Player == null) return;
            foreach (var d in _slidingDoors)
            {
                if (d.Node == null || !GodotObject.IsInstanceValid(d.Node)) continue;
                float dist = new Vector2(Player.Pos.X - d.ClosedPos.X, Player.Pos.Z - d.ClosedPos.Z).Length();
                bool wantOpen = State == GameState.Playing && !Player.IsDead && dist < 52f;
                if (wantOpen && !d.Open)
                {
                    d.Open = true;
                    foreach (var t in d.ColliderTris) _worldColliderTris.Remove(t);
                    // orbit.cfg /Sounds/Effects/door1 = sounds/base/hydraulic2 (door opens).
                    Audio.PlayAt("sounds/base/hydraulic2", d.ClosedPos, Player.Pos, 0.55f, 0.02f);
                }
                else if (!wantOpen && d.Open && dist > 68f)
                {
                    d.Open = false;
                    foreach (var t in d.ColliderTris) if (!_worldColliderTris.Contains(t)) _worldColliderTris.Add(t);
                    // orbit.cfg /Sounds/Effects/shutdown = sounds/base/hydraulic (door closes).
                    Audio.PlayAt("sounds/base/hydraulic", d.ClosedPos, Player.Pos, 0.45f, 0.02f);
                }
                d.OpenT = Mathf.MoveToward(d.OpenT, d.Open ? 1f : 0f, dt * 2.2f);
                d.Node.Position = d.ClosedPos + d.ClosedBasis * (d.SlideLocal * d.OpenT);
            }
        }

        /// <summary>Adds triangle collision for a static .wt prop mesh at its map transform.</summary>
        public List<Vector3[]> AddObjColliders(ArrayMesh mesh, Vector3 pos, Vector3 rotDeg, Vector3 scale)
        {
            var added = new List<Vector3[]>();
            if (mesh == null || mesh.GetSurfaceCount() == 0) return added;
            var arrays = mesh.SurfaceGetArrays(0);
            if (arrays.Count <= (int)Godot.Mesh.ArrayType.Vertex) return added;
            var verts = arrays[(int)Godot.Mesh.ArrayType.Vertex].AsVector3Array();
            if (verts == null || verts.Length < 3) return added;
            var idx = arrays.Count > (int)Godot.Mesh.ArrayType.Index
                ? arrays[(int)Godot.Mesh.ArrayType.Index].AsInt32Array() : new int[0];
            var basis = Basis.FromEuler(new Vector3(Mathf.DegToRad(rotDeg.X), Mathf.DegToRad(rotDeg.Y), Mathf.DegToRad(rotDeg.Z)));
            Vector3 xf(Vector3 v) => pos + basis * (v * scale);
            if (idx != null && idx.Length >= 3)
            {
                for (int i = 0; i + 2 < idx.Length; i += 3)
                {
                    if ((uint)idx[i] >= (uint)verts.Length || (uint)idx[i + 1] >= (uint)verts.Length || (uint)idx[i + 2] >= (uint)verts.Length) continue;
                    var tri = new[] { xf(verts[idx[i]]), xf(verts[idx[i + 1]]), xf(verts[idx[i + 2]]) };
                    _worldColliderTris.Add(tri); added.Add(tri);
                }
            }
            else
            {
                for (int i = 0; i + 2 < verts.Length; i += 3)
                {
                    var tri = new[] { xf(verts[i]), xf(verts[i + 1]), xf(verts[i + 2]) };
                    _worldColliderTris.Add(tri); added.Add(tri);
                }
            }
            return added;
        }

        private Dictionary<string, int> _diagDescs = new Dictionary<string, int>();
        private readonly List<Vector3[]> _worldColliderTris = new List<Vector3[]>();
        public int ColliderCount => _worldColliderTris.Count;

        /// <summary>Adds the decoded clip-mesh triangles of a building scene at its map transform.</summary>
        public void AddSceneColliders(string sceneName, Vector3 pos, Vector3 rotDeg)
        {
            var tris = Assets.SceneColliderTriangles(sceneName);
            if (tris == null || tris.Count == 0) return;
            var basis = Basis.FromEuler(new Vector3(Mathf.DegToRad(rotDeg.X), Mathf.DegToRad(rotDeg.Y), Mathf.DegToRad(rotDeg.Z)));
            foreach (var t in tris)
            {
                _worldColliderTris.Add(new[]
                {
                    basis * t[0] + pos,
                    basis * t[1] + pos,
                    basis * t[2] + pos,
                });
            }
        }

        /// <summary>Only the pad itself is exempt from building collision, not the surrounding walls.</summary>
        public bool InBayClearZone(Vector3 p, float margin = 0f)
        {
            foreach (var bay in Bays)
            {
                float r = bay.Radius + margin;
                float dx = p.X - bay.Pos.X, dz = p.Z - bay.Pos.Z;
                if (dx * dx + dz * dz < r * r) return true;
            }
            return false;
        }

        /// <summary>Finds the nearest ModTransporter gate within maxDist (XZ).</summary>
        private MapObject NearestTransporter(float x, float z, float maxDist, out float dist)
        {
            MapObject best = null;
            float bestD = maxDist;
            for (int i = 0; i < _transporters.Count; i++)
            {
                var o = _transporters[i];
                float dx = x - o.Position.X, dz = z - o.Position.Z;
                float d = Mathf.Sqrt(dx * dx + dz * dz);
                if (d <= bestD) { bestD = d; best = o; }
            }
            dist = best != null ? bestD : float.MaxValue;
            return best;
        }

        /// <summary>Flight altitude at (x,z): above the ModTransporter energy ring rim
        /// plus hover clearance on a pad, otherwise the map's play height.</summary>
        public float TransporterFlightYAt(float x, float z)
        {
            float y = Map != null ? Map.PlayHeight : 0f;
            var gate = NearestTransporter(x, z, TransporterGate.PadZoneRadius, out _);
            if (gate != null) y = TransporterGate.HoverY(gate);
            // Raised BaseAlpha station deck: glide the ship above the station deck so it
            // flies over the complex (and the docked pad) at the 2001 ship-over-deck height.
            // The altitude climbs across a ramp ring around the footprint so the ship is
            // already at deck height when it reaches the deck edge.
            if (BaseAlphaDeckY > -9000f)
            {
                float cx = Mathf.Clamp(x, _baseDeckMinX, _baseDeckMaxX);
                float cz = Mathf.Clamp(z, _baseDeckMinZ, _baseDeckMaxZ);
                float ex = x - cx, ez = z - cz;
                float dist = Mathf.Sqrt(ex * ex + ez * ez);
                if (dist < Assets.BaseAlphaGlideRamp)
                {
                    float t = Mathf.Clamp(1f - dist / Assets.BaseAlphaGlideRamp, 0f, 1f);
                    t = t * t * (3f - 2f * t);
                    float playY = Map != null ? Map.PlayHeight : 0f;
                    y = Mathf.Max(y, Mathf.Lerp(playY, BaseAlphaDeckY + Assets.StationDeckHover, t));
                }
            }
            return y;
        }

        public bool InTransporterClearZone(Vector3 p, float margin = 0f)
        {
            return NearestTransporter(p.X, p.Z, TransporterGate.PadZoneRadius + margin, out _) != null;
        }

        private void RepairArmsEnter()
        {
            _repairArmStartDeg = _repairArmCurrentDeg;
            _repairArmMode = 1;
            _repairArmModeTime = 0f;
            _repairArmMotion = "enter";
        }

        private void RepairArmsExit()
        {
            _repairArmStartDeg = _repairArmCurrentDeg;
            _repairArmMode = 2;
            _repairArmModeTime = 0f;
            _repairArmMotion = "exit";
        }

        /// <summary>
        /// Original repairBay motion set (objects.cfg RepairBay Motions enter/exit/idle1/idle2):
        /// enter swings the three RepairBayArm actors in over 1.1 s, exit swings them back out,
        /// and while docked idle1/idle2 alternate with random pauses.
        /// </summary>
        private void UpdateRepairArms(float dt)
        {
            if (_repairArms.Count == 0) return;
            _repairArmTime += dt;
            _repairArmModeTime += dt;
            float swing;
            float lift = 0f;
            if (_repairArmMode == 1)
            {
                float t = Mathf.Clamp(_repairArmModeTime / 1.1f, 0f, 1f);
                float e = t * t * (3f - 2f * t);
                swing = Mathf.DegToRad(Mathf.Lerp(_repairArmStartDeg, 24f, e));
                lift = Mathf.Sin(t * Mathf.Pi) * 0.9f;
                if (t >= 1f)
                {
                    _repairArmMode = 0;
                    _repairArmModeTime = 0f;
                    _repairArmPause = 0.6f;
                    _repairArmIdleAlt = 0;
                    _repairArmMotion = "idle1";
                }
            }
            else if (_repairArmMode == 2)
            {
                float t = Mathf.Clamp(_repairArmModeTime / 0.9f, 0f, 1f);
                float e = t * t * (3f - 2f * t);
                swing = Mathf.DegToRad(Mathf.Lerp(_repairArmStartDeg, 0f, e));
                lift = Mathf.Sin(t * Mathf.Pi) * 0.6f;
                if (t >= 1f)
                {
                    _repairArmMode = 0;
                    _repairArmModeTime = 0f;
                    _repairArmTime = 0f;
                    _repairArmMotion = "idle1";
                }
            }
            else if (State == GameState.RepairBay)
            {
                if (_repairArmPause > 0f) _repairArmPause -= dt;
                else if (_repairArmModeTime > 2.2f)
                {
                    _repairArmIdleAlt ^= 1;
                    _repairArmMotion = _repairArmIdleAlt == 0 ? "idle1" : "idle2";
                    _repairArmModeTime = 0f;
                    _repairArmPause = 0.25f + GD.Randf() * 1.1f;
                }
                bool idle2 = _repairArmMotion == "idle2";
                swing = Mathf.DegToRad(24f + Mathf.Sin(_repairArmTime * (idle2 ? 2.3f : 1.2f)) * (idle2 ? 12f : 7f));
            }
            else
            {
                swing = Mathf.DegToRad(_repairArmStartDeg);
            }
            _repairArmCurrentDeg = Mathf.RadToDeg(swing);
            for (int i = 0; i < _repairArms.Count; i++)
            {
                var (node, baseXf) = _repairArms[i];
                if (node == null || !GodotObject.IsInstanceValid(node)) continue;
                float yaw = -swing * (1f + 0.12f * i) + Mathf.DegToRad(Mathf.Sin(_repairArmTime * 0.9f + i * 2.094f) * 2.5f) * (_repairArmMode == 0 && State == GameState.RepairBay ? 1f : 0f);
                var q = new Quaternion(Vector3.Up, yaw) * baseXf.Basis.GetRotationQuaternion();
                node.Transform = new Transform3D(new Basis(q), baseXf.Origin + new Vector3(0f, lift + (_repairArmMode == 0 && State == GameState.RepairBay ? Mathf.Sin(_repairArmTime * 1.4f + i * 1.3f) * 0.25f : 0f), 0f));
            }
        }

        /// <summary>Pushes a sphere out of all building clip meshes, sub-stepping along the path. Returns the corrected position.</summary>
        public Vector3 ResolveBuildingCollision(Vector3 from, Vector3 to, float radius, out bool hit)
        {
            hit = false;
            Vector3 p = to;
            if (_worldColliderTris.Count == 0) return p;
            // The landing pad interior and transporter pad discs are open; surrounding
            // walls and buildings still block.  Clear zones keep the ship gliding over
            // and off a transporter rim from any approach angle.
            if (InBayClearZone(from) || InBayClearZone(to) ||
                InTransporterClearZone(from) || InTransporterClearZone(to) ||
                InTeleportPadClearZone(from) || InTeleportPadClearZone(to)) return p;
            Vector3 delta = to - from;
            int steps = Mathf.Clamp(Mathf.CeilToInt(delta.Length() / 2.5f), 1, 12);
            p = from;
            for (int s = 1; s <= steps; s++)
            {
                Vector3 prev = p;
                Vector3 target = from.Lerp(to, (float)s / steps);
                p = ResolveCollisionPoint(prev, target, radius, ref hit);
            }
            return p;
        }

        private Vector3 ResolveCollisionPoint(Vector3 from, Vector3 to, float radius, ref bool hit)
        {
            Vector3 p = to;
            float r2 = radius * radius;
            for (int pass = 0; pass < 3; pass++)
            {
                bool any = false;
                foreach (var t in _worldColliderTris)
                {
                    Vector3 a = t[0], b = t[1], c = t[2];
                    // Quick bounding-box reject.
                    Vector3 mn = new Vector3(Mathf.Min(a.X, Mathf.Min(b.X, c.X)), Mathf.Min(a.Y, Mathf.Min(b.Y, c.Y)), Mathf.Min(a.Z, Mathf.Min(b.Z, c.Z)));
                    Vector3 mx = new Vector3(Mathf.Max(a.X, Mathf.Max(b.X, c.X)), Mathf.Max(a.Y, Mathf.Max(b.Y, c.Y)), Mathf.Max(a.Z, Mathf.Max(b.Z, c.Z)));
                    float dx = Mathf.Max(mn.X - p.X, Mathf.Max(0f, p.X - mx.X));
                    float dy = Mathf.Max(mn.Y - p.Y, Mathf.Max(0f, p.Y - mx.Y));
                    float dz = Mathf.Max(mn.Z - p.Z, Mathf.Max(0f, p.Z - mx.Z));
                    if (dx * dx + dy * dy + dz * dz >= r2) continue;
                    Vector3 cp = ClosestPointOnTriangle(p, a, b, c);
                    Vector3 diff = p - cp;
                    float d2 = diff.LengthSquared();
                    if (d2 >= r2) continue;
                    float d = Mathf.Sqrt(d2);
                    Vector3 n;
                    if (d > 1e-4f) n = diff / d;
                    else
                    {
                        n = (b - a).Cross(c - a).Normalized();
                        if (n.Dot(from - cp) < 0f) n = -n;
                    }
                    p += n * (radius - d + 0.01f);
                    hit = true;
                    any = true;
                }
                if (!any) break;
            }
            return p;
        }

        private static Vector3 ClosestPointOnTriangle(Vector3 p, Vector3 a, Vector3 b, Vector3 c)
        {
            Vector3 ab = b - a, ac = c - a, ap = p - a;
            float d1 = ab.Dot(ap), d2 = ac.Dot(ap);
            if (d1 <= 0f && d2 <= 0f) return a;
            Vector3 bp = p - b;
            float d3 = ab.Dot(bp), d4 = ac.Dot(bp);
            if (d3 >= 0f && d4 <= d3) return b;
            float vc = d1 * d4 - d3 * d2;
            if (vc <= 0f && d1 >= 0f && d3 <= 0f) return a + ab * (d1 / (d1 - d3));
            Vector3 cp = p - c;
            float d5 = ab.Dot(cp), d6 = ac.Dot(cp);
            if (d6 >= 0f && d5 <= d6) return c;
            float vb = d5 * d2 - d1 * d6;
            if (vb <= 0f && d2 >= 0f && d6 <= 0f) return a + ac * (d2 / (d2 - d6));
            float va = d3 * d6 - d5 * d4;
            if (va <= 0f && (d4 - d3) >= 0f && (d5 - d6) >= 0f)
                return b + (c - b) * ((d4 - d3) / ((d4 - d3) + (d5 - d6)));
            float denom = 1f / (va + vb + vc);
            return a + ab * (vb * denom) + ac * (vc * denom);
        }

        /// <summary>Keeps enemy craft outside every repair bay safety zone.</summary>
        public Vector3 KeepEnemiesOutOfBays(Vector3 p, float margin = 28f)
        {
            foreach (var bay in Bays)
            {
                float r = bay.Radius + margin;
                float dx = p.X - bay.Pos.X, dz = p.Z - bay.Pos.Z;
                float d2 = dx * dx + dz * dz;
                if (d2 >= r * r) continue;
                float d = Mathf.Sqrt(d2);
                if (d < 0.01f) { dx = 1f; dz = 0f; d = 1f; }
                p.X = bay.Pos.X + dx / d * r;
                p.Z = bay.Pos.Z + dz / d * r;
            }
            return p;
        }

        // ------------------------------------------------------------------ level transitions

        public void EndLevelTransition(string triggerName)
        {
            EndLevelTransition(triggerName, -1f);
        }

        public void EndLevelTransition(TriggerZone t)
        {
            int target = -1;
            if (t != null && int.TryParse((t.Msg ?? "").Trim(), out int m) && m >= 1 && m <= 5) target = m;
            EndLevelTransition(t?.Name ?? "", target);
        }

        private void EndLevelTransition(string triggerName, float msgTarget)
        {
            int target = msgTarget >= 1f && msgTarget <= 5f ? (int)msgTarget : -1;
            if (target < 0)
            {
                string n = (triggerName ?? "").ToLowerInvariant();
                if (n.Contains("hubteleport")) target = 2;
                else if (n.Contains("iceteleport")) target = 1;
                else if (n.Contains("teleport4")) target = 3;
                else if (n.Contains("teleport3")) target = 4;
                else if (n.Contains("electroteleport")) target = 5;
                else if (n.Contains("tendlevel")) target = 2;
            }
            if (target < 0)
            {
                Notify("The way is locked.");
                return;
            }
            StartTeleport(target);
        }

        /// <summary>Teleporter warp sequence before the load screen (TSCRIPTEDSEQUENCE tunnel).</summary>
        public void StartTeleport(int target)
        {
            if (target == LevelIndex && target != 1 && target != 2) return;
            if (State == GameState.Warp || State == GameState.Transition) return;
            _warpTarget = target;
            _warpLocal = false;
            _lastFieldTp = null;
            _returnPad = null;
            _returnArmed = false;
            _warpLocalZone = null;
            _warpTimer = 0f;
            WarpFade = 0f;
            State = GameState.Warp;
            Audio.SetEngine(0f);
            Audio.SetWorldAmbient("", null);
            Audio.Play(Scripts.Sound("/Sounds/Effects/teleport", "sounds/effects/teleport3"), 0.55f, 0.03f);
            Audio.Play(Scripts.Sound("/Sounds/Effects/telering", "sounds/effects/swosh"), 0.5f, 0.03f);
            Audio.StartFxLoop(Scripts.Sound("/Sounds/Effects/telehum", "sounds/effects/hum"), 0.35f);
            _warpRumbleCd = 0f;
            TriggerRumble(0.25f, 0.35f, 0.35f);
            SpawnWarpFx();
        }

        /// <summary>
        /// Base return pads (action 13 triggers on ModSpawn/ModSpawn2, away from a
        /// ModTransporter) are open landing pads: their surrounding ModSpawn clip
        /// walls are invisible room shells, so open a landing clear zone around them.
        /// This lets the ship fly off the pad and back onto it from any direction.
        /// </summary>
        public const float BasePadClearRadius = 30f;

        public float TeleportPadClearRadius(TriggerZone t)
        {
            float baseR = t.Range > 0.01f ? Mathf.Clamp(t.Range + 2f, 10f, 16f) : 12f;
            if (t.Action == TriggerZone.ActTeleportStart)
            {
                // Field transporters already have their own 22 m pad clear zone.
                return NearestTransporter(t.Pos.X, t.Pos.Z, TransporterGate.PadZoneRadius, out _) != null
                    ? TransporterGate.PadZoneRadius : baseR;
            }
            // Action 13 pads inside a ModTransporter gate keep the transporter zone;
            // the base spawn pad opens wide enough to clear the ModSpawn2 clip shell.
            return NearestTransporter(t.Pos.X, t.Pos.Z, TransporterGate.PadZoneRadius, out _) != null
                ? TransporterGate.PadZoneRadius : BasePadClearRadius;
        }

        /// <summary>True inside the open landing/return clear zone around a teleport pad.</summary>
        public bool InTeleportPadClearZone(Vector3 p, float margin = 0f)
        {
            if (Triggers == null) return false;
            for (int i = 0; i < Triggers.Count; i++)
            {
                var t = Triggers[i];
                if (t.Action != TriggerZone.ActTeleportStart && t.Action != TriggerZone.ActTeleportEnd) continue;
                float r = TeleportPadClearRadius(t) + margin;
                float dx = p.X - t.Pos.X, dz = p.Z - t.Pos.Z;
                if (dx * dx + dz * dz <= r * r) return true;
            }
            return false;
        }

        /// <summary>
        /// Arrival point for an action 13 teleport destination trigger.  Original
        /// Trigger.doAction (decoded from Trigger.class) teleports the ship directly to
        /// the destination trigger's position (telePos = target.position); it does not
        /// add TMAPOBJECT miscVec.  When the destination is a ModTransporter pad the
        /// arrival floats HoverClearance above its rim; base return pads land centred on
        /// the ModSpawn ring and are latched via Trigger.pressed until the ship leaves.
        /// </summary>
        public Vector3 LocalTeleportArrival(TriggerZone dest)
        {
            if (dest == null) return Player != null ? Player.Pos : Vector3.Zero;
            Vector3 src = dest.Pos;
            Vector3 center = new Vector3(src.X, LocalTeleportArrivalY(src.X, src.Z), src.Z);
            if (ArrivalClear(center)) return center;
            // Tiny in-pad fallback only: never leave the pad/trigger disc.
            float maxR = Mathf.Clamp(dest.Range > 0.01f ? dest.Range * 0.65f : 7f, 4f, 10f);
            for (float rad = 2f; rad <= maxR + 0.01f; rad += 1.5f)
            {
                for (int i = 0; i < 12; i++)
                {
                    float a = i * Mathf.Tau / 12f;
                    float cx = src.X + Mathf.Sin(a) * rad, cz = src.Z + Mathf.Cos(a) * rad;
                    Vector3 cand = new Vector3(cx, LocalTeleportArrivalY(cx, cz), cz);
                    if (ArrivalClear(cand)) return cand;
                }
            }
            return center;
        }

        private float LocalTeleportArrivalY(float x, float z)
        {
            float y = TransporterFlightYAt(x, z);
            if (Map != null)
            {
                float h = Map.MaxTerrainAround(x, z, 5f);
                if (h > -9000f && h >= y - 1.5f) y = h + 3.5f;
                y = Mathf.Max(y, Map.PlayHeight);
            }
            return y;
        }

        private bool ArrivalClear(Vector3 p)
        {
            if (Map == null) return true;
            if (InTransporterClearZone(p) || InTeleportPadClearZone(p)) return true;
            return !PointBlockedForShip(p, 4.6f);
        }

        /// <summary>True when a ship sphere at p overlaps terrain or a building clip triangle.</summary>
        public bool PointBlockedForShip(Vector3 p, float radius)
        {
            if (Map == null) return false;
            if (p.X < 6f || p.X > Map.WorldWidth - 6f || p.Z < 6f || p.Z > Map.WorldHeight - 6f) return true;
            if (Map.TerrainBlockedPoint(p.X, p.Z, p.Y, 1.0f)) return true;
            float r2 = radius * radius;
            foreach (var t in _worldColliderTris)
            {
                Vector3 a = t[0], b = t[1], c = t[2];
                Vector3 mn = new Vector3(Mathf.Min(a.X, Mathf.Min(b.X, c.X)), Mathf.Min(a.Y, Mathf.Min(b.Y, c.Y)), Mathf.Min(a.Z, Mathf.Min(b.Z, c.Z)));
                Vector3 mx = new Vector3(Mathf.Max(a.X, Mathf.Max(b.X, c.X)), Mathf.Max(a.Y, Mathf.Max(b.Y, c.Y)), Mathf.Max(a.Z, Mathf.Max(b.Z, c.Z)));
                float dx = Mathf.Max(mn.X - p.X, Mathf.Max(0f, p.X - mx.X));
                float dy = Mathf.Max(mn.Y - p.Y, Mathf.Max(0f, p.Y - mx.Y));
                float dz = Mathf.Max(mn.Z - p.Z, Mathf.Max(0f, p.Z - mx.Z));
                if (dx * dx + dy * dy + dz * dz >= r2) continue;
                Vector3 cp = ClosestPointOnTriangle(p, a, b, c);
                if ((p - cp).LengthSquared() < r2) return true;
            }
            return false;
        }

        /// <summary>
        /// Trigger action 12 (ta_teleportStart): original paired gate teleport within the
        /// current map. The destination is the action 13 (ta_teleportEnd) trigger with the
        /// same trigLink (see Trigger.findTargetObject). Runs the same tunnel/warp effect
        /// as a level teleport, then places the ship at the safe partner arrival point.
        /// </summary>
        public void StartLocalTeleport(TriggerZone dest)
        {
            if (dest == null || State == GameState.Warp || State == GameState.Transition) return;
            _warpLocal = true;
            _warpLocalDest = LocalTeleportArrival(dest);
            _warpLocalZone = dest;
            _warpTimer = 0f;
            WarpFade = 0f;
            State = GameState.Warp;
            Audio.SetEngine(0f);
            Audio.Play(Scripts.Sound("/Sounds/Effects/teleport", "sounds/effects/teleport3"), 0.55f, 0.03f);
            Audio.Play(Scripts.Sound("/Sounds/Effects/telering", "sounds/effects/swosh"), 0.5f, 0.03f);
            Audio.StartFxLoop(Scripts.Sound("/Sounds/Effects/telehum", "sounds/effects/hum"), 0.35f);
            _warpRumbleCd = 0f;
            TriggerRumble(0.25f, 0.35f, 0.35f);
            SpawnWarpFx();
        }

        private void SpawnWarpFx()
        {
            ClearWarpSpheres();
            var tex = Assets.Texture("art/ships/weapons/phasefieldtexture");
            for (int i = 0; i < 3; i++)
            {
                var mat = Models.Mat(tex, new Color(0.55f, 0.78f, 1f, 0f), 1f, true, true, true);
                mat.BlendMode = BaseMaterial3D.BlendModeEnum.Add;
                var mi = Models.Sphere(FxRoot, 1f, Player.Pos, mat);
                mi.Name = "WarpSphere" + i;
                _warpSpheres.Add(mi);
                _warpMats.Add(mat);
                _warpScale[i] = i == 0 ? 20f : i == 1 ? 24f : 18f;
                _warpOpacity[i] = 0f;
            }
        }

        private void ClearWarpSpheres()
        {
            foreach (var s in _warpSpheres) if (s != null && IsInstanceValid(s)) s.QueueFree();
            _warpSpheres.Clear();
            _warpMats.Clear();
        }

        private void StopWarpFx()
        {
            Audio.StopFxLoop();
            ClearWarpSpheres();
        }

        private void UpdateWarp(float dt)
        {
            _warpTimer += dt;
            GameTime += dt;
            TimePlayed += dt;
            Shake = Mathf.MoveToward(Shake, 0f, 2.2f * dt);
            Player.CurSpeed = Mathf.MoveToward(Player.CurSpeed, 0f, 40f * dt);
            Player.Heading += 60f * dt;
            Player.UpdateVisuals(this, dt);
            // Original doSpheres: three phase-field spheres shrink and brighten around the ship.
            for (int i = 0; i < _warpSpheres.Count && i < 3; i++)
            {
                _warpScale[i] -= WarpShrink[i] * dt;
                _warpOpacity[i] = Mathf.Min(1f, _warpOpacity[i] + WarpGrow[i] * dt / 255f);
                if (_warpScale[i] < 2f) { _warpScale[i] = 25f; _warpOpacity[i] = 0f; }
                if (_warpSpheres[i] != null && IsInstanceValid(_warpSpheres[i]))
                {
                    _warpSpheres[i].Position = Player.Pos;
                    _warpSpheres[i].Scale = Vector3.One * _warpScale[i];
                    _warpSpheres[i].RotateY(dt * (0.8f + i * 0.4f));
                }
                if (i < _warpMats.Count && _warpMats[i] != null)
                {
                    float a = _warpOpacity[i] * (0.35f - i * 0.06f);
                    _warpMats[i].AlbedoColor = new Color(0.55f, 0.78f, 1f, a);
                }
            }
            _warpRumbleCd -= dt;
            if (_warpRumbleCd <= 0f)
            {
                _warpRumbleCd = 0.45f;
                TriggerRumble(0.2f + 0.15f * WarpFade, 0.25f + 0.2f * WarpFade, 0.4f);
            }
            WarpFade = Mathf.Clamp(_warpTimer / (WarpDuration * 0.8f), 0f, 1f);
            if (_warpTimer >= WarpDuration)
            {
                Audio.StopFxLoop();
                Audio.Play(Scripts.Sound("/Sounds/Effects/telepop", "sounds/effects/telepop"), 0.6f, 0.03f);
                ClearWarpSpheres();
                WarpFade = 0f;
                if (_warpLocal)
                {
                    _warpLocal = false;
                    Player.Pos = _warpLocalDest;
                    Player.Velocity = Vector3.Zero;
                    Player.CurSpeed = 0f;
                    State = GameState.Playing;
                    var arrived = _warpLocalZone;
                    _warpLocalZone = null;
                    // Original Trigger.pressed: the pad we land on is latched until the ship leaves.
                    MarkTeleportTriggersPressedAt(Player.Pos);
                    if (arrived != null && arrived.Action == TriggerZone.ActTeleportEnd)
                    {
                        _returnPad = arrived;
                        _returnArmed = false;
                    }
                }
                else
                {
                    StartLevelTransition(_warpTarget);
                }
            }
        }

        public void StartLevelTransition(int target)
        {
            target = Mathf.Clamp(target, 1, 5);
            if (target == LevelIndex && target != 1 && target != 2)
            {
                // Never leave the game stuck in Warp if a teleporter points at this level.
                if (State == GameState.Warp)
                {
                    State = GameState.Playing;
                    WarpFade = 0f;
                }
                return;
            }
            int from = LevelIndex;
            // Original orbit.cfg loadscreen keys: 1to2, 2to1, 2to3, 2to4, 2to5, 3to2, 4to2.
            _loadScreen = Scripts.LoadScreen(from, target);
            _loadImage = _loadScreen != null ? _loadScreen.Key : from + "to" + target;
            _pendingLevel = target;
            _pendingLevelTimer = 4.6f;
            _transitionStage = 0;
            _levelLoadPending = true;
            _saveAfterTransition = false;
            State = GameState.Transition;
        }

        /// <summary>
        /// Cross-sector audit line: loads every map's object list and reports triggers,
        /// sliding doors, pickups, resources, bays, transporters, ModBay shells, boss
        /// parts, the building nearest each RepairBay pad, and all objects placed
        /// within 30 m of a ModTransporter or ModBay.
        /// </summary>
        private void LogSectorAudit(int lvl)
        {
            var allObjs = new List<MapObject>();
            if (Map != null)
            {
                allObjs.AddRange(Map.GlobalObjects);
                allObjs.AddRange(Map.Objects);
            }
            int nTp = 0, nMb = 0;
            var near = new List<string>();
            // Trigger action histogram and any action FireTrigger does not handle.
            var actHist = new SortedDictionary<int, int>();
            var unhandled = new List<string>();
            foreach (var t in Triggers)
            {
                actHist.TryGetValue(t.Action, out int ac);
                actHist[t.Action] = ac + 1;
                if (!TriggerZone.IsHandledAction(t.Action))
                {
                    string u = $"{t.Name}(a{t.Action})";
                    if (unhandled.Count < 12) unhandled.Add(u);
                }
            }
            var actStr = new List<string>();
            foreach (var kv in actHist) actStr.Add($"a{kv.Key}:{kv.Value}");
            var skipped = new List<string>();
            foreach (var kv in _diagDescs)
                if (kv.Value > 0 && skipped.Count < 10) skipped.Add($"{kv.Key}={kv.Value}");
            foreach (var t in allObjs)
            {
                string td = t.Desc ?? "";
                bool isTp = td.StartsWith("ModTransporter", StringComparison.Ordinal);
                bool isMb = td == "ModBay";
                if (!isTp && !isMb) continue;
                if (isTp) nTp++; else nMb++;
                string tag = isTp ? "tp" : "bay";
                foreach (var q in allObjs)
                {
                    if (ReferenceEquals(q, t) || string.IsNullOrEmpty(q.Desc)) continue;
                    float qdx = q.Position.X - t.Position.X, qdz = q.Position.Z - t.Position.Z;
                    if (qdx * qdx + qdz * qdz > 30f * 30f) continue;
                    string label = tag + ":" + q.Desc;
                    if (!near.Contains(label)) near.Add(label);
                }
            }
            var bayNotes = new List<string>();
            foreach (var rb in allObjs)
            {
                if (rb.Desc != "RepairBay") continue;
                string best = "none";
                float bestD2 = float.MaxValue;
                foreach (var b in allObjs)
                {
                    string d = b.Desc ?? "";
                    bool bld = d.StartsWith("ModDoor", StringComparison.Ordinal) || d == "ModTower" || d == "BaseAlpha" || d == "Hub" || d == "ModSpawn" || d == "ModSpawn2" || d == "ModBay";
                    if (!bld) continue;
                    float bdx = b.Position.X - rb.Position.X, bdz = b.Position.Z - rb.Position.Z;
                    float d2 = bdx * bdx + bdz * bdz;
                    if (d2 < bestD2) { bestD2 = d2; best = d; }
                }
                bayNotes.Add($"{rb.Position.X:0},{rb.Position.Z:0}->{best}@{Mathf.Sqrt(bestD2):0}");
            }
            var tpNotes = new List<string>();
            foreach (var t in Triggers)
            {
                if (t.Action != TriggerZone.ActTeleportEnd) continue;
                bool paired = t.TrigLink != 0 && Triggers.Exists(o => o != t && o.Action == TriggerZone.ActTeleportStart && o.TrigLink == t.TrigLink);
                if (!paired) continue;
                Vector3 arr = LocalTeleportArrival(t);
                bool clear = InTransporterClearZone(arr) || InTeleportPadClearZone(arr) || !PointBlockedForShip(arr, 4.0f);
                tpNotes.Add($"{t.Name}:exit({t.VecX:0},{t.VecZ:0})->({arr.X:0.0},{arr.Y:0.0},{arr.Z:0.0}):clear={clear}");
                if (!clear) GD.PrintErr("[Smoke] teleport arrival blocked: " + t.Name);
            }
            GD.Print($"[Smoke] sector audit: level={lvl} map={Level.MapName} mapFile={Level.MapFile} objs={allObjs.Count} triggers={Triggers.Count} trigActions=[{string.Join(" ", actStr)}] unhandled=[{string.Join(", ", unhandled)}] skipped=[{string.Join(", ", skipped)}] doors={_slidingDoors.Count} pickups={Pickups.Count} resources={Resources.Count} enemies={Enemies.Count} bays={Bays.Count} transporters={nTp} modBays={nMb} bayPads=[{string.Join(", ", bayNotes)}] tpArr=[{string.Join(", ", tpNotes)}] bossParts={(Boss != null ? Boss.Parts.Count : 0)} near=[{string.Join(", ", near)}]");
        }

        private void SmokeFlowChecks()
        {
            StartNewGame(1, true);
            LogSectorAudit(1);
            State = GameState.Playing;
            {
                // Slight global fill lift (+18% over the 208cc6a 0.13 / 0.142 values).
                float ambE = WorldEnv?.Environment != null ? WorldEnv.Environment.AmbientLightEnergy : 0f;
                float keyE = KeyLight != null ? KeyLight.LightEnergy : 0f;
                bool lightOk = ambE >= 0.150f && ambE <= 0.165f && keyE >= 0.160f && keyE <= 0.175f;
                GD.Print($"[Smoke] ambient lift: ambient={ambE:0.000} key={keyE:0.000} ok={lightOk}");
                if (!lightOk) GD.PrintErr("[Smoke] ambient light lift check failed");
                // Sector 1 repair bay uses the compact ModBay pad assembly flush on the
                // restored BaseAlpha station floor: open 1:1 landing pad.wsgo
                // (RepairbayFloor) on the dark-green ribbed Catwalk deck, Railing/grill_64,
                // corner light_64 fixtures + warm omnis and three RepairBayArm arms,
                // with BaseAlpha's interior station parts around it.  No grey panel_128
                // rim/collar, no 88 m slab, no Catwalk hall, no DAM2/gdoor drum.
                var shell = WorldRoot.GetNodeOrNull<Node3D>("ModBay");
                var shellRoom = shell?.GetNodeOrNull<Node3D>("Scene_modbay");
                var padMi = shellRoom?.GetNodeOrNull<MeshInstance3D>("Pad_RepairbayFloor");
                bool padTex = padMi?.MaterialOverride is StandardMaterial3D pm &&
                    pm.AlbedoTexture == Assets.Texture("models/RepairbayFloor") &&
                    pm.Transparency == BaseMaterial3D.TransparencyEnum.Disabled &&
                    pm.CullMode == BaseMaterial3D.CullModeEnum.Disabled && pm.EmissionEnergyMultiplier <= 0.2f;
                int partCount = 0, addLights = 0, bayOmnis = 0, deckParts = 0;
                bool hasWalls = false, hasDam2 = false, hasGdoor = false, hasPanel = false, hasRailing = false, hasLightRing = false, deckCatwalk = false;
                float deckSpanX = 0f, deckSpanZ = 0f, deckTopY = 999f, deckBottomY = 999f, lightTopY = -999f, lightMinR = 999f;
                if (shellRoom != null)
                {
                    foreach (Node ch in shellRoom.GetChildren())
                    {
                        if (ch is not MeshInstance3D bmi) continue;
                        partCount++;
                        string cn = bmi.Name.ToString();
                        if (cn == "Default_Catwalk") hasWalls = true;
                        if (cn.Contains("dam2")) hasDam2 = true;
                        if (cn.Contains("gdoor")) hasGdoor = true;
                        if (cn.Contains("panel_128")) hasPanel = true;
                        if (cn == "Deck_Catwalk")
                        {
                            deckParts++;
                            var da = bmi.Mesh.GetAabb();
                            deckSpanX = da.Size.X;
                            deckSpanZ = da.Size.Z;
                            deckTopY = bmi.Position.Y + da.End.Y;
                            deckBottomY = shell.Position.Y + bmi.Position.Y + da.Position.Y;
                            deckCatwalk = bmi.MaterialOverride is StandardMaterial3D dm &&
                                dm.AlbedoTexture != null && dm.AlbedoTexture == Assets.Texture("models/Catwalk") &&
                                dm.AlbedoColor.G > dm.AlbedoColor.R && dm.AlbedoColor.G > dm.AlbedoColor.B;
                        }
                        if (cn.Contains("grill_64")) hasRailing = true;
                        if (cn == "Default_light_64") hasLightRing = true;
                        if (cn.Contains("light_64") && bmi.MaterialOverride is StandardMaterial3D blm && blm.BlendMode == BaseMaterial3D.BlendModeEnum.Add)
                        {
                            addLights++;
                            var la = bmi.Mesh.GetAabb();
                            lightTopY = Mathf.Max(lightTopY, bmi.Position.Y + la.End.Y);
                            lightMinR = Mathf.Min(lightMinR, new Vector2(bmi.Position.X, bmi.Position.Z).Length());
                        }
                    }
                }
                if (shell != null)
                    foreach (Node ch in shell.GetChildren()) if (ch is OmniLight3D) bayOmnis++;
                bool roofCanopy = shellRoom?.GetNodeOrNull<Node3D>("BayRoofCanopy") != null;
                bool iceScenePad = Bays.Count > 0 && Bays[0].UsesScenePad;
                bool overlaySkipped = Bays.Count > 0 && Bays[0].Node.GetNodeOrNull("LandingPad") == null && Bays[0].Node.GetNodeOrNull("Pad") == null;
                // Compact single-pad assembly: the RepairbayFloor pad plane is local y=+0.10.
                float padPlaneY = shell != null ? shell.Position.Y + Assets.ModBayPadPlaneY : 0f;
                float dockY = Bays.Count > 0 ? Bays[0].DockShipY : 0f;
                float groundY = Bays.Count > 0 ? Map.MaxTerrainAround(Bays[0].Pos.X, Bays[0].Pos.Z, Terrain.MapData.BayFootprintRadius) : 0f;
                bool elevOk = shell != null && padPlaneY > groundY + 0.5f && padPlaneY <= dockY - 1f && padPlaneY >= dockY - 4.5f;
                // Flush with the restored BaseAlpha station deck: the Catwalk deck
                // top sits on the BaseAlpha floor (paintW/pad top, world y 20.00),
                // the RepairbayFloor pad is 2 cm proud of it, and the lowered rim
                // skirt is a thin 0.45 m edge (no tall octagonal cylinder drum).
                var bayBaseNode = WorldRoot.GetNodeOrNull<Node3D>("BaseAlpha");
                float stationFloorY = bayBaseNode != null ? bayBaseNode.Position.Y + Assets.BaseAlphaFloorLocalY : 0f;
                float skirtDepth = padPlaneY - deckBottomY;
                bool flushOk = bayBaseNode != null && shell != null && stationFloorY > 0f &&
                    Mathf.Abs(shell.Position.Y + Assets.ModBayDeckTopY - stationFloorY) <= 0.02f &&
                    Mathf.Abs(padPlaneY - stationFloorY) <= 0.06f &&
                    skirtDepth >= 0.1f && skirtDepth <= 1.0f;
                // The raised station deck must sit cleanly above the maximum ice.wdat
                // terrain elevation sampled beneath the BaseAlpha footprint.
                float bayBaseTerrainMax = bayBaseNode != null && Map != null
                    ? Map.MaxTerrainInRect(bayBaseNode.Position.X + Assets.BaseAlphaFootprintMinX, bayBaseNode.Position.X + Assets.BaseAlphaFootprintMaxX,
                        bayBaseNode.Position.Z + Assets.BaseAlphaFootprintMinZ, bayBaseNode.Position.Z + Assets.BaseAlphaFootprintMaxZ)
                    : -9999f;
                bool deckAboveTerrain = bayBaseNode != null && bayBaseTerrainMax > -9000f && stationFloorY > bayBaseTerrainMax + 0.4f;
                float bayY = Bays.Count > 0 ? Bays[0].Pos.Y : 0f;
                var spawn2Room = WorldRoot.GetNodeOrNull<Node3D>("ModSpawn_ModSpawn2/Scene_modspawn2/CatwalkRoom");
                bool roomHiddenDocked = true, roomHiddenPlaying = true;
                if (Bays.Count > 0)
                {
                    var bay = Bays[0];
                Player.Pos = new Vector3(bay.Pos.X + 3f, Map.PlayHeight, bay.Pos.Z);
                _dockCooldown = 0f;
                UpdateBays(1f / 60f);
                int f = 0;
                while (State == GameState.Playing && f++ < 120)
                {
                    UpdateDocking(1f / 60f);
                    UpdateBays(1f / 60f);
                }
                bool docked = State == GameState.RepairBay && _dockingBay == null;
                UpdateCatwalkVisibility();
                roomHiddenDocked = spawn2Room == null || !spawn2Room.Visible;
                string armDock = RepairArmMotion;
                bool sawIdle1 = false, sawIdle2 = false;
                for (int a = 0; a < 480 && State == GameState.RepairBay; a++)
                {
                    UpdateRepairArms(1f / 60f);
                    if (RepairArmMotion == "idle1") sawIdle1 = true;
                    if (RepairArmMotion == "idle2") sawIdle2 = true;
                }
                LeaveRepairBay();
                UpdateCatwalkVisibility();
                roomHiddenPlaying = spawn2Room == null || !spawn2Room.Visible;
                string armExit = RepairArmMotion;
                for (int a = 0; a < 70; a++) UpdateRepairArms(1f / 60f);
                string armAfter = RepairArmMotion;
                bool armsOk = _repairArms.Count == 3 && (armDock == "enter" && sawIdle1 && sawIdle2 && armExit == "exit" && armAfter == "idle1");
                bool left = State == GameState.Playing && _dockingBay == null;
                GD.Print($"[Smoke] auto-dock flow: docked={docked} state={State} left={left} pos={Player.Pos} arms={_repairArms.Count} enter={armDock} idle1={sawIdle1} idle2={sawIdle2} exit={armExit} rest={armAfter} ok={armsOk}");
                if (!armsOk) GD.PrintErr("[Smoke] repair arm motion check failed");
                _dockCooldown = 0f;
                // Alignment: Railing ring centred on the pad, 1:1 landing pad open on
                // the flush Catwalk deck, three arm pivots on the deck ring and only
                // low light_64 fixtures at the deck corners (no raised centre collar).
                float railCenterR = -1f, padFillR = 0f, padTopY = -999f, padScale = 0f;
                if (shellRoom != null)
                {
                    var railNode = shellRoom.GetNodeOrNull<Node3D>("Railing_grill_64");
                    if (railNode != null && Assets.TryMeshBounds("buildings/modbay_Railing_grill_64", out var rmn, out var rmx))
                    {
                        Vector3 rc = railNode.Position + (rmn + rmx) * 0.5f;
                        railCenterR = new Vector2(rc.X, rc.Z).Length();
                    }
                    var padNode = shellRoom.GetNodeOrNull<MeshInstance3D>("Pad_RepairbayFloor");
                    if (padNode != null && Assets.TryMeshBounds("buildings/landingpad", out var pmn, out var pmx))
                    {
                        float rawR = Mathf.Max(Mathf.Max(Mathf.Abs(pmn.X), Mathf.Abs(pmx.X)), Mathf.Max(Mathf.Abs(pmn.Z), Mathf.Abs(pmx.Z)));
                        padScale = padNode.Scale.X;
                        padFillR = rawR * Mathf.Max(padNode.Scale.X, padNode.Scale.Z);
                        padTopY = padNode.Position.Y + pmx.Y * padNode.Scale.Y;
                    }
                }
                float armRingMinR = 999f, armRingMaxR = 0f;
                foreach (var armPair in _repairArms)
                {
                    float ar = new Vector2(armPair.Base.Origin.X, armPair.Base.Origin.Z).Length();
                    armRingMinR = Mathf.Min(armRingMinR, ar);
                    armRingMaxR = Mathf.Max(armRingMaxR, ar);
                }
                // Original landingpad.wsgo at scale 1.0: bounds half-width 19.94 m,
                // open octagon (flat 18.82 m / corner 20.37 m); pad top 2 cm above the
                // Catwalk deck (0.10 vs 0.08) = flush, with the Railing standing at
                // radius 19.6-24 m around its perimeter.
                bool alignOk = railCenterR >= 0f && railCenterR < 1f && _repairArms.Count == 3 &&
                    armRingMinR > 19f && armRingMaxR < 21f && padFillR >= 19.8f && padFillR <= 20.1f &&
                    Mathf.Abs(padScale - 1f) < 0.01f && Mathf.Abs(padTopY - Assets.ModBayPadPlaneY) <= 0.03f &&
                    deckCatwalk && Mathf.Abs(deckTopY - (padTopY - 0.02f)) <= 0.03f;
                GD.Print($"[Smoke] single-pad bay alignment: railCenterR={railCenterR:0.00} armRingR={armRingMinR:0.00}-{armRingMaxR:0.00} padFlatR={padFillR:0.00} padScale={padScale:0.00} padTopY={padTopY:0.00} deckTopY={deckTopY:0.00} ok={alignOk}");
                if (!alignOk) GD.PrintErr("[Smoke] single-pad bay alignment check failed");
                bool compactDeckOk = deckParts == 1 && !hasPanel && deckCatwalk &&
                    deckSpanX >= 45f && deckSpanX <= 66f && deckSpanZ >= 45f && deckSpanZ <= 66f;
                bool cornerLightsOk = addLights == Assets.ModBayCornerLightCount && !hasLightRing &&
                    lightTopY <= padTopY + 0.5f && lightMinR >= 24f;
                bool singlePad = !hasWalls && !hasDam2 && !hasGdoor && !roofCanopy;
                bool shellOk = shell != null && partCount >= 10 && singlePad && compactDeckOk && cornerLightsOk &&
                    hasRailing && bayOmnis > 0 && padTex && iceScenePad &&
                    overlaySkipped && elevOk && alignOk && flushOk && deckAboveTerrain && _repairArms.Count == 3 && bayY > 0f &&
                    roomHiddenDocked && roomHiddenPlaying;
                GD.Print($"[Smoke] sector1 bay shell: shell={shell != null} singlePad={singlePad} parts={partCount} walls={hasWalls} dam2={hasDam2} gdoor={hasGdoor} panel={hasPanel} deckCatwalk={deckCatwalk} deckSpan={deckSpanX:0.0}x{deckSpanZ:0.0} compactDeck={compactDeckOk} railing={hasRailing} lightRing={hasLightRing} cornerLights={addLights} cornerMinR={lightMinR:0.0} lightTopY={lightTopY:0.00} omnis={bayOmnis} arms={_repairArms.Count} repairbayFloor={padTex} roof={roofCanopy} scenePad={iceScenePad} overlaySkipped={overlaySkipped} spawnRoomHiddenDocked={roomHiddenDocked} spawnRoomHiddenPlaying={roomHiddenPlaying} padPlaneY={padPlaneY:0.00} dockY={dockY:0.00} groundY={groundY:0.00} deckTopY={(shell != null ? shell.Position.Y + Assets.ModBayDeckTopY : 0f):0.00} baseFloorY={stationFloorY:0.00} baseTerrainMax={bayBaseTerrainMax:0.00} skirtDepth={skirtDepth:0.00} flush={flushOk} deckAboveTerrain={deckAboveTerrain} elevationOk={elevOk} alignOk={alignOk} ok={shellOk}");
                if (!shellOk) GD.PrintErr("[Smoke] sector1 compact ModBay bay check failed");
                }
            }
            // Enemy visual audit: every objects.cfg enemy descriptor must load its exact
            // original .wsad mesh (EFighter/EHider/EBonker/ETurret) and skin, and only
            // fighter variants may use the EFighter (Bloodwasp) mesh.
            {
                int visOk = 0, visTotal = 0;
                var visNotes = new List<string>();
                foreach (var v in EnemyAI.OriginalVisuals)
                {
                    visTotal++;
                    var od = Scripts.Obj(v.Def);
                    string cfgModel = od?.Model ?? "";
                    bool wsadOk = cfgModel.EndsWith("/" + v.Wsad, StringComparison.OrdinalIgnoreCase);
                    bool texOk = Assets.Texture(v.Skin) != null;
                    bool meshOk = Assets.HasModel(v.Mesh);
                    bool familyOk = v.Mesh != "enemies/efighter" || v.Def.StartsWith("IFighter", StringComparison.Ordinal) || v.Def == "superfighter" || v.Def == "Fighterfusion";
                    if (wsadOk && texOk && meshOk && familyOk) visOk++;
                    else if (visNotes.Count < 6) visNotes.Add($"{v.Def}:wsad={wsadOk},tex={texOk},mesh={meshOk},fam={familyOk}");
                }
                int spawned = Enemies.Count, origSpawned = 0;
                foreach (var e in Enemies) if (e.UsesOriginalVisual) origSpawned++;
                bool enemyVisOk = visOk == visTotal && origSpawned == spawned;
                GD.Print($"[Smoke] enemy visual audit: catalog={visOk}/{visTotal} sector1Spawned={origSpawned}/{spawned} bad=[{string.Join(" ", visNotes)}] ok={enemyVisOk}");
                if (!enemyVisOk) GD.PrintErr("[Smoke] enemy visual catalog check failed");
            }
            // Map/minimap 1:1 orientation audit:
            //  - TMAPDEF.formPatch/texturePatch: terrain cells run row=+Z, tile U=+X and
            //    tile V=0 (image top) = +Z.  Verify the live terrain mesh: each quad has
            //    east = +X with larger U and south (+Z) with smaller V.
            //  - hud.exposeMapArea: px = X/(MAPWIDTH*TILESIZE)*149 (right),
            //    py = (1 - Z/(MAPWIDTH*TILESIZE))*106 (+Z up), 149x106 original art.
            //  - Sector briefing: original 640x480 load art with the baked preview at
            //    (500,322,92,66).
            {
                bool mmOk = true;
                var mmNotes = new List<string>();
                MeshInstance3D FindTerrainMesh(Node root)
                {
                    foreach (Node c in root.GetChildren())
                    {
                        if (c is MeshInstance3D m && m.Name.ToString().StartsWith("Terrain_", StringComparison.Ordinal)) return m;
                        var r = FindTerrainMesh(c);
                        if (r != null) return r;
                    }
                    return null;
                }
                int quads = 0, quadsOk = 0;
                MeshInstance3D tm = FindTerrainMesh(WorldRoot);
                if (tm?.Mesh != null && tm.Mesh.GetSurfaceCount() > 0)
                {
                    var arr = tm.Mesh.SurfaceGetArrays(0);
                    var vv = arr[(int)Mesh.ArrayType.Vertex].AsVector3Array();
                    var uv = arr[(int)Mesh.ArrayType.TexUV].AsVector2Array();
                    int nq = Mathf.Min(vv.Length, uv.Length) / 4;
                    int stride = Mathf.Max(1, nq / 600);
                    for (int q = 0; q < nq; q += stride)
                    {
                        int i = q * 4;
                        bool eastOk = vv[i + 1].X > vv[i].X && uv[i + 1].X > uv[i].X;
                        bool southOk = vv[i + 2].Z > vv[i].Z && uv[i + 2].Y < uv[i].Y;
                        if (eastOk && southOk) quadsOk++;
                        quads++;
                    }
                }
                bool uvOrientOk = quads >= 100 && quadsOk == quads;
                float mapSize = Map.MapWidth * Map.TileSize;
                bool square = Map.MapWidth == Map.MapHeight &&
                    Mathf.Abs(Map.WorldWidth - mapSize) < 0.01f && Mathf.Abs(Map.WorldHeight - mapSize) < 0.01f;
                int lowPx = Mathf.RoundToInt(0.10f * 149f), lowPy = Mathf.RoundToInt((1f - 0.10f) * 106f);
                int highPx = Mathf.RoundToInt(0.90f * 149f), highPy = Mathf.RoundToInt((1f - 0.90f) * 106f);
                bool projOk = lowPx < highPx && lowPy > highPy; // +X right, +Z up
                if (!uvOrientOk || !square || !projOk) mmOk = false;
                mmNotes.Add($"terrainUVtopZ={quadsOk}/{quads},square={square},world2mm(Xright,Zup)={projOk}");
                // Landmark audit: the original ice_mm art icons must sit where the live
                // TMAPOBJECT world coordinates project through the same hud.exposeMapArea
                // formula (px = X/size*149, py = (1-Z/size)*106).  A transposed X<->Z
                // mapping would move the blue transporter fields and the ModTower ring
                // 40-110 px off their icons; the shipped 1:1 mapping lands on them.
                int lmHits = 0, lmTotal = 0, lmSwapHits = 0;
                var lmNotes = new List<string>();
                var mmArt = Assets.Texture("maps/ice_mm");
                if (mmArt != null && Map != null)
                {
                    Image im = mmArt.GetImage();
                    if (im != null)
                    {
                        if (im.IsCompressed()) im.Decompress();
                        if (im.GetFormat() != Image.Format.Rgba8) im.Convert(Image.Format.Rgba8);
                        int iw = im.GetWidth(), ih = im.GetHeight();
                        bool Near(int cx, int cy, int rad, Func<Color, bool> pred)
                        {
                            for (int yy = Mathf.Max(0, cy - rad); yy <= Mathf.Min(ih - 1, cy + rad); yy++)
                                for (int xx = Mathf.Max(0, cx - rad); xx <= Mathf.Min(iw - 1, cx + rad); xx++)
                                    if (pred(im.GetPixel(xx, yy))) return true;
                            return false;
                        }
                        bool Magenta(Color c) => c.R > 0.58f && c.B > 0.58f && c.G < 0.40f;
                        bool Blue(Color c) => c.B > 0.58f && c.R < 0.32f && c.G < 0.47f;
                        bool DarkGreen(Color c) => c.R < 0.28f && c.G > 0.155f && c.G < 0.435f && c.B < 0.28f && c.G > c.R + 0.03f;
                        void Landmark(string desc, Func<Color, bool> pred, int rad, bool expectSwapMiss)
                        {
                            MapObject mo = null;
                            foreach (var o in Map.GlobalObjects) if (mo == null && o != null && o.Desc == desc) mo = o;
                            foreach (var o in Map.Objects) if (mo == null && o != null && o.Desc == desc) mo = o;
                            if (mo == null) { lmNotes.Add(desc + ":missing"); return; }
                            lmTotal++;
                            int px = Mathf.Clamp(Mathf.RoundToInt(mo.Position.X / mapSize * 149f), 0, 148);
                            int py = Mathf.Clamp(Mathf.RoundToInt((1f - mo.Position.Z / mapSize) * 106f), 0, 105);
                            int tx = Mathf.Clamp(Mathf.RoundToInt(mo.Position.Z / mapSize * 149f), 0, 148);
                            int ty = Mathf.Clamp(Mathf.RoundToInt((1f - mo.Position.X / mapSize) * 106f), 0, 105);
                            bool hit = Near(px, py, rad, pred);
                            bool swapHit = expectSwapMiss && Near(tx, ty, 2, pred);
                            if (hit) lmHits++;
                            if (swapHit) lmSwapHits++;
                            lmNotes.Add($"{desc}({px},{py})={(hit ? "hit" : "MISS")}{(expectSwapMiss ? (swapHit ? ",swapHit" : ",swapMiss") : "")}");
                        }
                        Landmark("ModSpawn", Magenta, 2, false);
                        Landmark("ModTransporter3", Blue, 3, true);
                        Landmark("ModTransporter2", Blue, 4, true);
                        Landmark("ModTransporter4", Blue, 3, true);
                        Landmark("ModTower", DarkGreen, 3, true);
                    }
                }
                bool landmarkOk = lmTotal == 5 && lmHits == 5 && lmSwapHits == 0;
                if (!landmarkOk) mmOk = false;
                mmNotes.Add($"landmarks={lmHits}/{lmTotal} swapHits={lmSwapHits} [{string.Join(" ", lmNotes)}]");
                for (int i = 0; i < Scripts.Levels.Count; i++)
                {
                    var ld = Scripts.Levels[i];
                    string mn = ld.MapName;
                    string artName = i == 0 ? "1to1" : i == 1 ? "1to2" : i == 2 ? "2to3" : i == 3 ? "2to4" : "2to5";
                    var mmTex = Assets.Texture("maps/" + mn + "_mm");
                    var artTex = Assets.Texture("art/load/" + artName);
                    bool mmTexOk = mmTex != null && mmTex.GetWidth() == 149 && mmTex.GetHeight() == 106;
                    bool artOk = artTex != null && artTex.GetWidth() == 640 && artTex.GetHeight() == 480 && 500 + 92 <= 640 && 322 + 66 <= 480;
                    if (!mmTexOk || !artOk) mmOk = false;
                    mmNotes.Add($"{mn}:mm={(mmTexOk ? "149x106" : "bad")},art={(artOk ? artName + ":640x480@500,322,92,66" : "bad")}");
                }
                GD.Print($"[Smoke] map/minimap orientation audit: {string.Join(" ", mmNotes)} ok={mmOk}");
                if (!mmOk) GD.PrintErr("[Smoke] map/minimap orientation check failed");
            }
            // 3D viewport camera orientation audit (dark/camControl.java):
            //   SetFOV(28.6479) -> rfov = 2*atan(pi*FOV/180) = 53.13 deg horizontal;
            //   setCamDefaultOffsets(-27,70,-40,true); camera = target.position + camOffset;
            //   lookat(position, target.position, 15): look direction converges on the ship;
            //   rVec = cross(up, fVec): left-handed screen right (up x forward), the
            //   horizontal mirror of Godot's right-handed f x up.
            {
                UpdateCamera(0f);
                Vector3 expOff = new Vector3(-27f, 70f, -40f);
                var cb = Camera.GlobalTransform.Basis;
                Vector3 fwd = -cb.Z.Normalized();
                float expYaw = Mathf.Atan2(-expOff.X, -expOff.Z);
                float expPitch = Mathf.Atan2(-expOff.Y, new Vector2(expOff.X, expOff.Z).Length());
                float yawErr = Mathf.Abs(Mathf.RadToDeg(Mathf.Wrap(Mathf.Atan2(fwd.X, fwd.Z) - expYaw, -Mathf.Pi, Mathf.Pi)));
                float pitchErr = Mathf.Abs(Mathf.RadToDeg(Mathf.Asin(Mathf.Clamp(fwd.Y, -1f, 1f)) - expPitch));
                Vector3 lhRight = Vector3.Up.Cross(fwd).Normalized();
                float rightDot = cb.X.Normalized().Dot(lhRight);
                float offErr = (Camera.GlobalPosition - (Player.Pos + _camBase)).Length();
                float baseErr = (_camBase - expOff).Length();
                float lookErr = Mathf.RadToDeg(fwd.AngleTo((Player.Pos - Camera.GlobalPosition).Normalized()));
                Vector2 shipPx = Camera.UnprojectPosition(Player.Pos);
                Vector2 vp = GetViewport().GetVisibleRect().Size;
                float centerErr = shipPx.DistanceTo(vp * 0.5f);
                bool detNeg = cb.Determinant() < -0.99f;
                bool eastOnRight = lhRight.X > 0.1f; // SW camera looking NE: screen right = ESE (+X)
                bool camOk = baseErr < 0.01f && offErr < 0.05f && yawErr < 0.05f && pitchErr < 0.05f &&
                    lookErr < 0.05f && rightDot > 0.999f && detNeg && eastOnRight && centerErr < 2f &&
                    Mathf.Abs(Camera.Fov - CamHfov) < 0.05f;
                GD.Print($"[Smoke] camera orientation audit: camOffset={_camBase} camPos={Camera.GlobalPosition} ship={Player.Pos} yaw={Mathf.RadToDeg(Mathf.Atan2(fwd.X, fwd.Z)):0.00} pitch={Mathf.RadToDeg(Mathf.Asin(Mathf.Clamp(fwd.Y, -1f, 1f))):0.00} expYaw={Mathf.RadToDeg(expYaw):0.00} expPitch={Mathf.RadToDeg(expPitch):0.00} yawErr={yawErr:0.000} pitchErr={pitchErr:0.000} lookErr={lookErr:0.000} right=({cb.X.X:0.000},{cb.X.Y:0.000},{cb.X.Z:0.000}) lhRight=({lhRight.X:0.000},{lhRight.Y:0.000},{lhRight.Z:0.000}) rightDot={rightDot:0.000} det={cb.Determinant():0.00} fov={Camera.Fov:0.00} centerErr={centerErr:0.00} ok={camOk}");
                if (!camOk) GD.PrintErr("[Smoke] camera orientation check failed");
            }
            bool meshesOk = Assets.HasModel("enemies/efighter") && Assets.HasModel("enemies/ehider") &&
                Assets.HasModel("enemies/ebonker") && Assets.HasModel("enemies/eturret") &&
                Assets.HasModel("enemies/ebossmain") && Assets.HasModel("enemies/ebosseggsac") &&
                Assets.HasModel("enemies/nmeHider_open") &&
                Assets.HasModel("models/buildings/landingpad") && Assets.HasModel("ships/ship1") &&
                Assets.HasModel("ships/ship2") && Assets.HasModel("ships/ship3") &&
                Assets.HasModel("ships/ship4") &&                 Assets.HasScene("modbay") &&
                Assets.HasScene("modtransporter") && Assets.HasScene("modspawn");
            var probeBay = Assets.ModelScene("modbay");
            var probeGate = Assets.ModelScene("modtransporter");
            var probeSpawn = Assets.ModelScene("modspawn");
            var probeBase = Assets.ModelScene("basealpha");
            bool hiderOpenBoundsOk = Assets.TryMeshBounds("enemies/nmeHider_open", out var homn, out var homx) &&
                (homx.X - homn.X) >= 2.0f && (homx.Y - homn.Y) >= 3.2f && (homx.Z - homn.Z) >= 5.5f;
            bool scenesOk = probeBay != null && probeBay.GetChildCount() >= 7 &&
                probeGate != null && probeGate.GetChildCount() >= 5 &&
                probeSpawn != null && probeSpawn.GetChildCount() >= 8 &&
                probeBase != null && probeBase.GetChildCount() >= 6 && hiderOpenBoundsOk;
            bool bayRoofSplit = probeBay != null && probeBay.GetNodeOrNull<Node3D>("BayRoofCanopy") != null;
            bool bayWalls = probeBay?.GetNodeOrNull<MeshInstance3D>("Default_Catwalk") != null;
            var probePad = probeBay?.GetNodeOrNull<MeshInstance3D>("Pad_RepairbayFloor");
            bool padTexOk = probePad?.MaterialOverride is StandardMaterial3D psm && psm.AlbedoTexture != null && psm.AlbedoTexture == Assets.Texture("models/RepairbayFloor")
                && psm.EmissionEnergyMultiplier <= 0.2f && psm.Metallic <= 0.05f;
            float padEmission = probePad?.MaterialOverride is StandardMaterial3D psmE ? psmE.EmissionEnergyMultiplier : -1f;
            int bayAddLights = 0;
            bool bayRailing = false;
            float bayLightEmission = -1f;
            if (probeBay != null)
            {
                foreach (Node ch in probeBay.GetChildren())
                {
                    string cn = ch.Name.ToString();
                    if (ch is MeshInstance3D bmi)
                    {
                        if (cn.Contains("light_64") && bmi.MaterialOverride is StandardMaterial3D blm && blm.BlendMode == BaseMaterial3D.BlendModeEnum.Add)
                        {
                            bayAddLights++;
                            if (bayLightEmission < 0f) bayLightEmission = blm.EmissionEnergyMultiplier;
                        }
                        if (cn.Contains("grill_64")) bayRailing = true;
                    }
                }
            }
            bool lightToneOk = bayLightEmission > 0f && bayLightEmission <= 1.0f;
            // BaseAlpha interior station audit: all 13 interior parts of the 2001
            // BaseAlpha.wssc scene are back (Stonejade hull, crate walls, gdoor doorway
            // pillars, pad platforms, paintW, rubber, yellow reactor grates, plat*/
            // WallT + cyanlight energy doorways with emissive glow); only the outer
            // enclosure shell (BaseAlpha2, BaseAlphaRoof, outer Default WallT block)
            // stays hidden.  The scene is spawned in the ice world at its map position
            // with the bay deck flush on its station floor (paintW/pad top, world y 20).
            int basePartCount = 0, baseEmissiveCount = 0, baseCyanCount = 0;
            bool baseOuterHidden = true, baseHasStone = false, baseHasCrate = false, baseHasGdoor = false,
                baseHasPad = false, baseHasPaint = false, baseHasRubber = false, basePlatWall = false,
                baseYellowGlow = false, baseCyanGlow = false, baseCatwalk = false;
            if (probeBase != null)
            {
                foreach (Node ch in probeBase.GetChildren())
                {
                    if (ch is not MeshInstance3D bmi) continue;
                    basePartCount++;
                    string bn = bmi.Name.ToString();
                    var bm = bmi.MaterialOverride as StandardMaterial3D;
                    if (bn.Contains("Catwalk")) baseCatwalk = true;
                    if (bn.Contains("BaseAlpha2") || bn.Contains("BaseAlphaRoof") || bn == "Default_WallX") baseOuterHidden = false;
                    if (bn == "Default_Stonejade") baseHasStone = true;
                    if (bn == "Default_crate") baseHasCrate = true;
                    if (bn == "Default_gdoor") baseHasGdoor = true;
                    if (bn == "Default_pad") baseHasPad = true;
                    if (bn == "Default_paintW") baseHasPaint = true;
                    if (bn == "Default_rubber") baseHasRubber = true;
                    if (bn.StartsWith("plat", StringComparison.Ordinal) && bn.EndsWith("_WallX", StringComparison.Ordinal)) basePlatWall = true;
                    if (bn == "Default_yellow" && bm != null && bm.EmissionEnabled &&
                        bm.EmissionTexture == Assets.Texture("models/yellow") && bm.EmissionEnergyMultiplier >= 1.0f)
                    { baseYellowGlow = true; baseEmissiveCount++; }
                    if (bn.EndsWith("_cyanlight", StringComparison.Ordinal))
                    {
                        baseCyanCount++;
                        if (bm != null && bm.BlendMode == BaseMaterial3D.BlendModeEnum.Add && bm.EmissionEnabled &&
                            bm.EmissionTexture == Assets.Texture("models/cyanlight") && bm.EmissionEnergyMultiplier >= 1.0f)
                        { baseCyanGlow = true; baseEmissiveCount++; }
                    }
                }
            }
            MapObject baseMapObj = null;
            foreach (var bo in Map.GlobalObjects) if (baseMapObj == null && bo != null && bo.Desc == "BaseAlpha") baseMapObj = bo;
            foreach (var bo in Map.Objects) if (baseMapObj == null && bo != null && bo.Desc == "BaseAlpha") baseMapObj = bo;
            var baseWorldNode = WorldRoot.GetNodeOrNull<Node3D>("BaseAlpha");
            var baseWorldScene = baseWorldNode?.GetNodeOrNull<Node3D>("Scene_basealpha");
            float baseDeckY = baseWorldNode != null ? baseWorldNode.Position.Y + Assets.BaseAlphaFloorLocalY : 0f;
            float baseLift = baseMapObj != null && baseWorldNode != null ? baseWorldNode.Position.Y - baseMapObj.Position.Y : 0f;
            float baseTerrainMax = baseMapObj != null && Map != null
                ? Map.MaxTerrainInRect(baseMapObj.Position.X + Assets.BaseAlphaFootprintMinX, baseMapObj.Position.X + Assets.BaseAlphaFootprintMaxX,
                    baseMapObj.Position.Z + Assets.BaseAlphaFootprintMinZ, baseMapObj.Position.Z + Assets.BaseAlphaFootprintMaxZ)
                : -9999f;
            float reactorTerrainMax = baseMapObj != null && Map != null
                ? Map.MaxTerrainInRect(baseMapObj.Position.X + Assets.BaseAlphaReactorMinX, baseMapObj.Position.X + Assets.BaseAlphaReactorMaxX,
                    baseMapObj.Position.Z + Assets.BaseAlphaReactorMinZ, baseMapObj.Position.Z + Assets.BaseAlphaReactorMaxZ)
                : -9999f;
            float doorwayTerrainMax = baseMapObj != null && Map != null
                ? Map.MaxTerrainInRect(baseMapObj.Position.X + Assets.BaseAlphaDoorwayMinX, baseMapObj.Position.X + Assets.BaseAlphaDoorwayMaxX,
                    baseMapObj.Position.Z + Assets.BaseAlphaDoorwayMinZ, baseMapObj.Position.Z + Assets.BaseAlphaDoorwayMaxZ)
                : -9999f;
            float reactorWorldY = baseWorldNode != null ? baseWorldNode.Position.Y + Assets.BaseAlphaReactorTopLocalY : 0f;
            bool baseWorldOk = baseWorldNode != null && baseWorldScene != null && baseWorldScene.Visible &&
                baseMapObj != null && Mathf.Abs(baseWorldNode.Position.X - baseMapObj.Position.X) < 0.01f &&
                Mathf.Abs(baseWorldNode.Position.Z - baseMapObj.Position.Z) < 0.01f && baseLift > 0.01f &&
                baseWorldScene.GetNodeOrNull<MeshInstance3D>("Default_Stonejade") != null &&
                baseWorldScene.GetNodeOrNull<MeshInstance3D>("Default_gdoor") != null &&
                baseWorldScene.GetNodeOrNull<MeshInstance3D>("plat_cyanlight") != null &&
                baseWorldScene.GetNodeOrNull<MeshInstance3D>("Default_WallX") == null;
            var platCyanProbe = probeBase?.GetNodeOrNull<MeshInstance3D>("plat_cyanlight");
            float platCyanWorldY = platCyanProbe?.Mesh != null && baseWorldNode != null
                ? baseWorldNode.Position.Y + platCyanProbe.Position.Y + platCyanProbe.Mesh.GetAabb().GetCenter().Y : -999f;
            bool baseDoorwayOk = platCyanProbe != null && Mathf.Abs(platCyanProbe.Position.Y - Assets.BaseAlphaDoorwayLiftY) < 0.01f &&
                platCyanWorldY > doorwayTerrainMax + 0.4f && platCyanWorldY < baseDeckY;
            bool baseDeckClear = baseTerrainMax > -9000f && baseDeckY > baseTerrainMax + 0.4f;
            bool baseReactorClear = reactorTerrainMax > -9000f && reactorWorldY > reactorTerrainMax + 0.4f;
            // No rendered snow terrain quad may remain under the raised station footprint
            // (TerrainBuilder cuts the footprint out so nothing clips the deck or pits).
            bool baseSnowCut = false;
            {
                int near = 0, under = 0;
                var terrainRoot = WorldRoot.GetNodeOrNull<Node3D>("Terrain");
                if (terrainRoot != null && baseMapObj != null)
                {
                    float fx0 = baseMapObj.Position.X + Assets.BaseAlphaFootprintMinX, fx1 = baseMapObj.Position.X + Assets.BaseAlphaFootprintMaxX;
                    float fz0 = baseMapObj.Position.Z + Assets.BaseAlphaFootprintMinZ, fz1 = baseMapObj.Position.Z + Assets.BaseAlphaFootprintMaxZ;
                    foreach (Node tc in terrainRoot.GetChildren())
                    {
                        if (tc is not MeshInstance3D tmi || tmi.Mesh == null || tmi.Mesh.GetSurfaceCount() == 0) continue;
                        var tv = tmi.Mesh.SurfaceGetArrays(0)[(int)Mesh.ArrayType.Vertex].AsVector3Array();
                        int tq = tv.Length / 4;
                        int stride = Mathf.Max(1, tq / 4000);
                        for (int q = 0; q < tq; q += stride)
                        {
                            int i = q * 4;
                            float qx0 = Mathf.Min(Mathf.Min(tv[i].X, tv[i + 1].X), Mathf.Min(tv[i + 2].X, tv[i + 3].X));
                            float qx1 = Mathf.Max(Mathf.Max(tv[i].X, tv[i + 1].X), Mathf.Max(tv[i + 2].X, tv[i + 3].X));
                            float qz0 = Mathf.Min(Mathf.Min(tv[i].Z, tv[i + 1].Z), Mathf.Min(tv[i + 2].Z, tv[i + 3].Z));
                            float qz1 = Mathf.Max(Mathf.Max(tv[i].Z, tv[i + 1].Z), Mathf.Max(tv[i + 2].Z, tv[i + 3].Z));
                            if (qx1 > fx0 && qx0 < fx1 && qz1 > fz0 && qz0 < fz1) under++;
                            if (qx1 > fx0 - 30f && qx0 < fx1 + 30f && qz1 > fz0 - 30f && qz0 < fz1 + 30f) near++;
                        }
                    }
                }
                baseSnowCut = near > 20 && under == 0;
                GD.Print($"[Smoke] basealpha snow cutout: terrainQuadsNear={near} quadsUnderFootprint={under} ok={baseSnowCut}");
                if (!baseSnowCut) GD.PrintErr("[Smoke] BaseAlpha snow terrain cutout check failed");
            }
            bool baseShellOk = baseWorldOk && basePartCount == 13 && baseOuterHidden && !baseCatwalk &&
                baseHasStone && baseHasCrate && baseHasGdoor && baseHasPad && baseHasPaint && baseHasRubber &&
                basePlatWall && baseCyanCount == 3 && baseYellowGlow && baseCyanGlow && baseEmissiveCount == 4 &&
                baseDoorwayOk && baseDeckClear && baseReactorClear && baseSnowCut && hiderOpenBoundsOk;
            GD.Print($"[Smoke] basealpha interior: parts={basePartCount} shellHidden={baseOuterHidden} stone={baseHasStone} crate={baseHasCrate} gdoor={baseHasGdoor} pad={baseHasPad} paintW={baseHasPaint} rubber={baseHasRubber} platWallT={basePlatWall} yellow={baseYellowGlow} cyanlight={baseCyanCount}/{baseCyanGlow} emissive={baseEmissiveCount} lift={baseLift:0.00} baseY={(baseWorldNode != null ? baseWorldNode.Position.Y : 0f):0.00} deckY={baseDeckY:0.00} terrainMax={baseTerrainMax:0.00} reactorY={reactorWorldY:0.00} reactorTerrainMax={reactorTerrainMax:0.00} doorwayWorldY={platCyanWorldY:0.00} doorwayTerrainMax={doorwayTerrainMax:0.00} deckClear={baseDeckClear} reactorClear={baseReactorClear} snowCut={baseSnowCut} world={baseWorldOk} hiderOpenBounds={hiderOpenBoundsOk} ok={baseShellOk}");
            if (!baseShellOk) GD.PrintErr("[Smoke] basealpha interior station check failed");
            GD.Print($"[Smoke] architecture parts: basealpha={probeBase?.GetChildCount() ?? 0} modbay={probeBay?.GetChildCount() ?? 0} bayRoof={bayRoofSplit} modtransporter={probeGate?.GetChildCount() ?? 0} arms={_repairArms.Count} fog={Level.FogStart:0}-{Level.FogEnd:0}/{Level.FogColor} topSpeed={Player.TopSpeed:0} topStrafe={Player.TopStrafe:0}");
            GD.Print($"[Smoke] modbay scene: pad={probePad != null} padTex={padTexOk} padEmission={padEmission:0.00} walls={bayWalls} additiveLightParts={bayAddLights} lightEmission={bayLightEmission:0.00} lightToneOk={lightToneOk} railing={bayRailing} roofCanopy={bayRoofSplit} sceneMotions={Models.WsadMotionsFor("EHider").Length}");
            if (probePad == null || !padTexOk || !bayWalls || bayAddLights == 0 || !lightToneOk || !bayRailing || !bayRoofSplit) GD.PrintErr("[Smoke] modbay pad/light/railing scene check failed");
            probeBay?.Free(); probeGate?.Free(); probeSpawn?.Free(); probeBase?.Free();
            if (!scenesOk) GD.PrintErr("[Smoke] decoded scene parts missing");
            {
                MapObject gateProbe = null;
                void FindGate(MapObject o)
                {
                    if (o != null && (o.Desc ?? "").StartsWith("ModTransporter", StringComparison.Ordinal) && gateProbe == null) gateProbe = o;
                }
                foreach (var o in Map.GlobalObjects) FindGate(o);
                foreach (var o in Map.Objects) FindGate(o);
                if (gateProbe != null)
                {
                    float topY = TransporterGate.TopWorldY(gateProbe);
                    float hoverY = TransporterGate.HoverY(gateProbe);
                    GD.Print($"[Smoke] transporter altitude: gate={gateProbe.Desc} y={gateProbe.Position.Y:0.0} rim={topY:0.00} hover={hoverY:0.00} clearance={hoverY - topY:0.00} flightAtGate={TransporterFlightYAt(gateProbe.Position.X, gateProbe.Position.Z):0.00}");
                    var gateProbeNode = new TransporterGate(this, gateProbe, TransporterGate.PlacedY(gateProbe));
                    var guardRoot = gateProbeNode.GetNodeOrNull<Node3D>("GuardRail");
                    int railParts = guardRoot?.GetChildCount() ?? 0;
                    int grillParts = 0;
                    float railTopY = 0f;
                    float minRailR = float.MaxValue, minGapDeg = 180f;
                    bool railLit = false;
                    if (guardRoot != null)
                    {
                        foreach (Node rc in guardRoot.GetChildren())
                        {
                            if (rc is not MeshInstance3D rmi) continue;
                            if (rmi.MaterialOverride is StandardMaterial3D rsm && rsm.AlbedoTexture == Assets.Texture("models/grill_64"))
                            {
                                grillParts++;
                                if (rsm.EmissionEnabled && rsm.EmissionEnergyMultiplier >= 0.25f) railLit = true;
                            }
                            railTopY = Mathf.Max(railTopY, rmi.Position.Y);
                            float rrad = Mathf.Sqrt(rmi.Position.X * rmi.Position.X + rmi.Position.Z * rmi.Position.Z);
                            if (rrad < minRailR) minRailR = rrad;
                            float gapAng = Mathf.Abs(Mathf.Atan2(rmi.Position.X, -rmi.Position.Z)) * 180f / Mathf.Pi;
                            if (gapAng < minGapDeg) minGapDeg = gapAng;
                        }
                    }
                    // Base teleporter placement audit: every ModTransporter on ice must sit on
                    // an action 12 gate trigger at the exact map X,Z from TMAPOBJECT.
                    var gateChecks = new List<string>();
                    int gatesPaired = 0, gatesTotal = 0;
                    void CheckGatePair(MapObject o)
                    {
                        if (o == null || !(o.Desc ?? "").StartsWith("ModTransporter", StringComparison.Ordinal)) return;
                        gatesTotal++;
                        float best = float.MaxValue;
                        string tname = "none";
                        foreach (var tt in Triggers)
                        {
                            if (tt.Action != TriggerZone.ActTeleportStart) continue;
                            float d = new Vector2(tt.Pos.X - o.Position.X, tt.Pos.Z - o.Position.Z).Length();
                            if (d < best) { best = d; tname = tt.Name; }
                        }
                        if (best <= 2.5f) gatesPaired++;
                        gateChecks.Add($"{o.Desc}@({o.Position.X:0.0},{o.Position.Z:0.0})->{tname}:{best:0.00}");
                    }
                    foreach (var o in Map.GlobalObjects) CheckGatePair(o);
                    foreach (var o in Map.Objects) CheckGatePair(o);
                    bool gatePlaceOk = gatesTotal > 0 && gatesPaired == gatesTotal;
                    // Outer-rim guardrail: r=19.2 on the stone skirt, top at local y=1.76.
                    bool railOk = railParts >= 120 && grillParts >= 60 && railLit &&
                        railTopY >= TransporterGate.GuardRailBaseY + TransporterGate.GuardRailHeight - 0.05f &&
                        minRailR >= 18.5f && minGapDeg >= (TransporterGate.GuardRailGapDeg * 0.5f - 2f);
                    GD.Print($"[Smoke] transporter guardrail: parts={railParts} grill64={grillParts} lit={railLit} topY={railTopY:0.00} rimY={TransporterGate.RimLocalY:0.00} railR={minRailR:0.00} gapDeg={minGapDeg:0.0} baseGates={gatesPaired}/{gatesTotal} ok={railOk} [{string.Join(" ", gateChecks)}]");
                    if (!railOk) GD.PrintErr("[Smoke] transporter guardrail parts/material/rim placement check failed");
                    if (!gatePlaceOk) GD.PrintErr("[Smoke] ModTransporter placement check failed");
                    gateProbeNode.Free();
                }
            }
            {
                // ModSpawn2 (the MineCo base landing pad at 0:21-0:27) is the two-lobe
                // tech_blue stone rim.  It carries the same outer-rim grill_64 guardrail
                // on both lobes, with the openings between the lobes kept clear.
                var spawn2Node = WorldRoot.GetNodeOrNull<Node3D>("ModSpawn_ModSpawn2");
                var railRoot = spawn2Node?.GetNodeOrNull<Node3D>("GuardRail");
                int spParts = 0, spGrill = 0, rings = 0;
                bool spLit = false, ringsOk = railRoot != null, seenA = false, seenB = false, gapsOk = true;
                if (railRoot != null)
                {
                    foreach (Node rn in railRoot.GetChildren())
                    {
                        if (rn is not Node3D ring || !ring.HasMeta("radius")) { ringsOk = false; continue; }
                        rings++;
                        float rr = (float)ring.GetMeta("radius");
                        float cg = (float)ring.GetMeta("gapDeg");
                        float cc = (float)ring.GetMeta("gapCenterDeg");
                        float cz = (float)ring.GetMeta("centerZ");
                        float by = (float)ring.GetMeta("baseY");
                        if (Mathf.Abs(cz - TransporterGate.Spawn2LobeAOffsetZ) < 0.6f && Mathf.Abs(cc - 180f) < 0.1f) seenA = true;
                        if (Mathf.Abs(cz - TransporterGate.Spawn2LobeBOffsetZ) < 0.6f && Mathf.Abs(cc) < 0.1f) seenB = true;
                        int rp = 0, rg = 0;
                        float minGapDist = 180f, minR = float.MaxValue, maxY = 0f;
                        foreach (Node pn in ring.GetChildren())
                        {
                            if (pn is not MeshInstance3D mi) continue;
                            spParts++; rp++;
                            if (mi.MaterialOverride is StandardMaterial3D sm && sm.AlbedoTexture == Assets.Texture("models/grill_64"))
                            {
                                spGrill++; rg++;
                                if (sm.EmissionEnabled && sm.EmissionEnergyMultiplier >= 0.25f) spLit = true;
                            }
                            Vector3 p = mi.Position;
                            float dx = p.X, dz = p.Z - cz;
                            minR = Mathf.Min(minR, Mathf.Sqrt(dx * dx + dz * dz));
                            maxY = Mathf.Max(maxY, p.Y);
                            float ang = Mathf.RadToDeg(Mathf.Atan2(dx, dz));
                            minGapDist = Mathf.Min(minGapDist, Mathf.Abs(Mathf.Wrap(ang - cc, -180f, 180f)));
                        }
                        // No rail mesh inside the opening, an opening really exists at the
                        // expected bearing, and the ring sits on the outer stone rim.
                        bool ringGapOk = minGapDist >= cg * 0.5f - 2f && minGapDist <= cg * 0.5f + 8f;
                        bool ringGeomOk = minR >= 18.5f && maxY >= by + TransporterGate.GuardRailHeight - 0.05f;
                        if (rp < 120 || rg < 60 || rr < 18.5f || cg < TransporterGate.GuardRailGapDeg - 0.1f || !ringGapOk || !ringGeomOk)
                        {
                            ringsOk = false;
                            gapsOk &= ringGapOk;
                        }
                    }
                }
                bool spawnRailOk = spawn2Node != null && railRoot != null && rings == 2 && seenA && seenB &&
                    spParts >= 240 && spGrill >= 120 && spLit && ringsOk;
                GD.Print($"[Smoke] spawn pad guardrail: node={spawn2Node != null} rings={rings} lobeA={seenA} lobeB={seenB} parts={spParts} grill64={spGrill} lit={spLit} gapsOk={gapsOk} ringsOk={ringsOk} ok={spawnRailOk}");
                if (!spawnRailOk) GD.PrintErr("[Smoke] ModSpawn2 pad guardrail check failed");
            }
            bool colliderOk = ColliderCount > 0;
            bool baySafeOk = true;
            if (Bays.Count > 0)
            {
                Vector3 pushed = KeepEnemiesOutOfBays(Bays[0].Pos, 28f);
                float bdx = pushed.X - Bays[0].Pos.X, bdz = pushed.Z - Bays[0].Pos.Z;
                baySafeOk = Mathf.Sqrt(bdx * bdx + bdz * bdz) >= Bays[0].Radius + 28f - 0.05f;
            }
            bool colliderPushOk = false;
            if (_worldColliderTris.Count > 0)
            {
                var ct = _worldColliderTris[0];
                Vector3 cc = (ct[0] + ct[1] + ct[2]) / 3f;
                Vector3 cn = (ct[1] - ct[0]).Cross(ct[2] - ct[0]).Normalized();
                Vector3 from = cc + cn * 12f;
                Vector3 res = ResolveBuildingCollision(from, cc, 4.2f, out bool pushedHit);
                colliderPushOk = pushedHit && (res - cc).Length() >= 4.0f;
            }
            if (!colliderOk || !baySafeOk || !colliderPushOk) GD.PrintErr("[Smoke] collision check failed");
            GD.Print($"[Smoke] collision: colliderTris={ColliderCount} colliderOk={colliderOk} baySafeOk={baySafeOk} pushOk={colliderPushOk}");
            bool musicFiles = FileAccess.FileExists("res://assets/audio/music/darkorbit.wav") &&
                FileAccess.FileExists("res://assets/audio/music/darkorbitboss.wav") &&
                FileAccess.FileExists("res://assets/audio/music/darkorbitboss2.wav") &&
                FileAccess.FileExists("res://assets/audio/music/darkorbitboss3.wav") &&
                FileAccess.FileExists("res://assets/audio/music/darkorbitboss4.wav");
            string musicBefore = Audio.MusicKey;
            var mtr = Triggers.Find(t => t.Action == TriggerZone.ActPlayMusic && !t.Fired);
            if (mtr != null) FireTrigger(mtr);
            string musicAfter = Audio.MusicKey;
            float musicDb = Audio.MusicPlayerDb;
            float bgLoopDb = Audio.BgLoopPlayerDb;
            float music80 = Audio.EffectiveMusicLinear(0.8f);
            // Force one /Sounds/World random ambient cue so its linear gain is checked
            // through the same pool path that plays them in game (not just the constant).
            Audio.UpdateWorldAmbient(1000f);
            float cueLinear = Audio.LastWorldCueLinear;
            bool cueOk = cueLinear <= 0f || cueLinear >= 1.58f;
            bool audioMixOk = Audio.MusicGainDb >= 4f && Audio.MusicGainDb <= 6.5f && Audio.AmbientGainDb >= 4f &&
                Audio.EffectiveAmbientLinear(1f) >= 1.58f && music80 >= 1.5f && cueOk &&
                (musicAfter == "" || (musicDb >= 3.5f && musicDb <= 6.5f)) && (bgLoopDb < -70f || bgLoopDb >= 3.5f);
            GD.Print($"[Smoke] audio mix: musicBoostDb={Audio.MusicGainDb:0.0} ambientBoostDb={Audio.AmbientGainDb:0.0} musicPlayerDb={musicDb:0.00} ambientPlayerDb={Audio.AmbientPlayerDb:0.00} bgLoopDb={bgLoopDb:0.00} worldCueLinear={cueLinear:0.00} music80Linear={music80:0.00} sfxLinear={Audio.SfxVolume:0.00} ok={audioMixOk}");
            if (!audioMixOk) GD.PrintErr("[Smoke] background music/ambient boost check failed");
            var lt = Triggers.Find(t => t.Action == TriggerZone.ActTeleportStart && t.TrigLink != 0);
            TriggerZone ltDest = lt != null ? Triggers.Find(o => o != lt && o.Action == TriggerZone.ActTeleportEnd && o.TrigLink == lt.TrigLink) : null;
            bool localTp = false;
            float localDist = -1f;
            bool localClear = false;
            if (lt != null && ltDest != null)
            {
                Vector3 want = LocalTeleportArrival(ltDest);
                FireTrigger(lt);
                int lf = 0;
                while (State == GameState.Warp && lf++ < 200) UpdateWarp(1f / 60f);
                float dx = Player.Pos.X - want.X, dz = Player.Pos.Z - want.Z;
                localDist = Mathf.Sqrt(dx * dx + dz * dz);
                bool exact = State == GameState.Playing && localDist < 0.6f && MathF.Abs(Player.Pos.Y - want.Y) < 0.6f;
                bool padClear = InTeleportPadClearZone(Player.Pos);
                localClear = InTransporterClearZone(Player.Pos) || padClear || !PointBlockedForShip(Player.Pos, 4.0f);
                // Exit path: at least one heading 26-40 units off the pad must be open so
                // the ship can fly straight out instead of staying inside the rim bowl.
                bool canLeave = false;
                for (int k = 0; k < 8 && !canLeave; k++)
                {
                    float la = k * Mathf.Pi / 4f;
                    foreach (float rad in new[] { 26f, 36f })
                    {
                        Vector3 cand = new Vector3(Player.Pos.X + Mathf.Sin(la) * rad, Player.Pos.Y, Player.Pos.Z + Mathf.Cos(la) * rad);
                        if (InTeleportPadClearZone(cand) || InTransporterClearZone(cand) || !PointBlockedForShip(cand, 4.5f)) { canLeave = true; break; }
                    }
                }
                bool exitPathClear = true;
                Vector3 esc = Player.Pos;
                Vector3 escTarget = new Vector3(Player.Pos.X + 36f, Player.Pos.Y, Player.Pos.Z);
                for (int k = 1; k <= 18; k++)
                {
                    Vector3 np = ResolveBuildingCollision(esc, Player.Pos.Lerp(escTarget, k / 18f), 4.2f, out bool escHit);
                    if (escHit) exitPathClear = false;
                    esc = np;
                }
                localTp = exact && localClear && canLeave && exitPathClear;
                GD.Print($"[Smoke] local teleport arrival: trigger={ltDest.Name} miscVec=({ltDest.VecX:0},{ltDest.VecZ:0}) triggerPos=({ltDest.Pos.X:0.0},{ltDest.Pos.Z:0.0}) want=({want.X:0.0},{want.Y:0.0},{want.Z:0.0}) got=({Player.Pos.X:0.0},{Player.Pos.Y:0.0},{Player.Pos.Z:0.0}) clear={localClear} padClear={padClear} exact={exact} canLeave={canLeave} exitPathClear={exitPathClear} terrainBlocked={Map.TerrainBlocks(Player.Pos.X, Player.Pos.Z, Player.Pos.Y)}");
                if (!localTp) GD.PrintErr("[Smoke] local teleport arrival probe failed");
            }
            // Base ring placement audit: TMAPOBJECT ice.wdat places ModSpawn2 at
            // (105.24,16.1,130.37) rotation 0, Baseport at (105.3,130.5) and Player at
            // (105.32,163.44).  The ModSpawn2 180-degree model-front turn puts its two
            // pads on those two 2001 base positions without overlap.
            {
                MapObject spawn2 = null;
                foreach (var o in Map.GlobalObjects) if (o != null && o.Desc == "ModSpawn2") { spawn2 = o; break; }
                if (spawn2 == null) foreach (var o in Map.Objects) if (o != null && o.Desc == "ModSpawn2") { spawn2 = o; break; }
                TriggerZone baseTp = Triggers.Find(t => t.Action == TriggerZone.ActTeleportEnd && t.Name == "Baseport");
                if (spawn2 != null && baseTp != null)
                {
                    float trigDist = new Vector2(spawn2.Position.X - baseTp.Pos.X, spawn2.Position.Z - baseTp.Pos.Z).Length();
                    float startDist = Map.PlayerStart != null
                        ? new Vector2(spawn2.Position.X - Map.PlayerStart.Position.X, spawn2.Position.Z - Map.PlayerStart.Position.Z).Length() : -1f;
                    float startZ = Map.PlayerStart != null ? Map.PlayerStart.Position.Z : 0f;
                    bool basePadsOk = trigDist >= 0f && trigDist <= 2.5f && startDist >= 28f && startDist <= 38f;
                    GD.Print($"[Smoke] base return pad: spawn2=({spawn2.Position.X:0.00},{spawn2.Position.Z:0.00}) rotY={spawn2.Rotation.Y:0.0} trigger={baseTp.Name}@({baseTp.Pos.X:0.0},{baseTp.Pos.Z:0.0}) padToTrigger={trigDist:0.00} playerStartZ={startZ:0.0} padToStart={startDist:0.00} modelYaw=180 clearRadius={BasePadClearRadius} ok={basePadsOk}");
                    if (!basePadsOk) GD.PrintErr("[Smoke] base pad TMAPOBJECT placement check failed");
                }
            }
            // Bidirectional return teleporter probe: action 12 gate -> action 13 base pad;
            // fly out of the pad radius with collision and fly back onto the ring -> warps
            // back to the field gate; the field gate latches on arrival and fires again
            // after leaving and re-entering it.
            if (lt != null && ltDest != null)
            {
                foreach (var tt in Triggers) { tt.Pressed = false; tt.Fired = false; }
                _lastFieldTp = null; _returnPad = null; _returnArmed = false; _warpLocalZone = null;
                State = GameState.Playing;
                Player.Pos = new Vector3(lt.Pos.X, Map.PlayHeight, lt.Pos.Z);
                Player.Velocity = Vector3.Zero; Player.CurSpeed = 0f;
                UpdateTriggers(1f / 60f);
                int bs = 0;
                while (State == GameState.Warp && bs++ < 240) UpdateWarp(1f / 60f);
                Vector3 baseArr = LocalTeleportArrival(ltDest);
                bool arrivedBase = State == GameState.Playing && new Vector2(Player.Pos.X - baseArr.X, Player.Pos.Z - baseArr.Z).Length() < 1.5f;
                bool arrivedOnPad = arrivedBase && new Vector2(Player.Pos.X - ltDest.Pos.X, Player.Pos.Z - ltDest.Pos.Z).Length() < 0.6f;
                bool linked = ReferenceEquals(_lastFieldTp, lt) && ReferenceEquals(_returnPad, ltDest) && LastActivatedTransporterId == lt.Name;
                UpdateTriggers(1f / 60f);
                bool noInstant = State == GameState.Playing;
                // Fly straight off the pad (+X) 36 m with normal building collision and
                // watch the pad re-arm as soon as the ship leaves its trigger radius.
                bool flightClear = true;
                for (int k = 1; k <= 36 && State == GameState.Playing; k++)
                {
                    Vector3 target = baseArr + new Vector3(k, 0f, 0f);
                    Vector3 np = ResolveBuildingCollision(Player.Pos, target, 4.2f, out bool fh);
                    if (fh) flightClear = false;
                    Player.Pos = np;
                    UpdateTriggers(1f / 60f);
                }
                bool leftPad = new Vector2(Player.Pos.X - ltDest.Pos.X, Player.Pos.Z - ltDest.Pos.Z).Length() > ltDest.Range + 4f;
                bool armed = _returnArmed && !ltDest.Pressed && leftPad && State == GameState.Playing;
                // Fly back step-by-step onto the pad centre with collision; entering the
                // action 13 radius must warp back to the field gate.
                bool returnedToPad = false;
                for (int k = 35; k >= 0 && State == GameState.Playing; k--)
                {
                    Vector3 target = baseArr + new Vector3(k, 0f, 0f);
                    Vector3 np = ResolveBuildingCollision(Player.Pos, target, 4.2f, out bool fh);
                    if (fh) flightClear = false;
                    Player.Pos = np;
                    UpdateTriggers(1f / 60f);
                    if (State == GameState.Warp) { returnedToPad = true; break; }
                }
                bs = 0;
                while (State == GameState.Warp && bs++ < 240) UpdateWarp(1f / 60f);
                Vector3 fieldArr = LocalTeleportArrival(lt);
                bool backAtField = State == GameState.Playing && new Vector2(Player.Pos.X - fieldArr.X, Player.Pos.Z - fieldArr.Z).Length() < 1.5f && ReferenceEquals(_lastFieldTp, lt) && ReferenceEquals(_returnPad, ltDest);
                UpdateTriggers(1f / 60f);
                bool fieldLatched = State == GameState.Playing;
                Player.Pos = new Vector3(lt.Pos.X + 70f + lt.Range, Map.PlayHeight, lt.Pos.Z);
                UpdateTriggers(1f / 60f);
                bool gateRearmed = !lt.Pressed;
                Player.Pos = new Vector3(lt.Pos.X, Map.PlayHeight, lt.Pos.Z);
                UpdateTriggers(1f / 60f);
                bs = 0;
                while (State == GameState.Warp && bs++ < 240) UpdateWarp(1f / 60f);
                bool baseAgain = State == GameState.Playing && new Vector2(Player.Pos.X - baseArr.X, Player.Pos.Z - baseArr.Z).Length() < 1.5f;
                bool biOk = arrivedBase && arrivedOnPad && linked && noInstant && flightClear && armed && returnedToPad && backAtField && fieldLatched && gateRearmed && baseAgain;
                GD.Print($"[Smoke] bidirectional teleport: gate={lt.Name} base={ltDest.Name} arrivedBase={arrivedBase} onPad={arrivedOnPad} linked={linked} id={LastActivatedTransporterId} noInstant={noInstant} flightClear={flightClear} armed={armed} returnedToPad={returnedToPad} backAtField={backAtField} fieldLatched={fieldLatched} gateRearmed={gateRearmed} baseAgain={baseAgain} ok={biOk}");
                if (!biOk) GD.PrintErr("[Smoke] bidirectional teleport probe failed");
                foreach (var tt in Triggers) tt.Pressed = false;
                _lastFieldTp = null; _returnPad = null; _returnArmed = false; _warpLocalZone = null;
                State = GameState.Playing;
                while (BriefingTimer > 0f) AdvanceBriefing();
            }
            GD.Print($"[Smoke] original assets: meshes={meshesOk} gates={GateCount} musicFiles={musicFiles} musicTrigger={musicBefore}->{musicAfter} localTeleport={localTp} dist={localDist:0.0} clear={localClear}");
            // WSAD actor/motion catalog exported by tools/ws_anim.py from the setup zip.
            {
                string[] ef = Models.WsadMotionsFor("EFighter");
                string[] eh = Models.WsadMotionsFor("EHider");
                string[] eb = Models.WsadMotionsFor("EBonker");
                string[] et = Models.WsadMotionsFor("ETurret");
                bool wsadOk = Array.IndexOf(ef, "EFighter_IDLE") >= 0 && Array.IndexOf(ef, "EFighter_ATTACK") >= 0 &&
                    Array.IndexOf(eh, "EHider_OPEN") >= 0 && Array.IndexOf(eh, "EHider_CLOSED") >= 0 &&
                    Array.IndexOf(eh, "EHider_ATTACK") >= 0 && Array.IndexOf(eb, "EBonker_ATTACK_IDLE") >= 0 &&
                    Array.IndexOf(et, "ETurret_IDLE") >= 0;
                GD.Print($"[Smoke] wsad catalog: EFighter={string.Join("/", ef)} EHider={string.Join("/", eh)} EBonker={string.Join("/", eb)} ETurret={string.Join("/", et)} ok={wsadOk}");
                if (!wsadOk) GD.PrintErr("[Smoke] wsad motion catalog check failed");
            }
            {
                var oldP = Controls.Profile; bool oldL = Controls.ProfileLocked;
                Controls.SetProfile(ControllerProfile.Gamepad, true);
                string gp = Controls.JoyLabel(Controls.Fire) + "|" + Controls.JoyLabel(Controls.CycleGun) + "|" + Controls.JoyLabel(Controls.Pause);
                Controls.SetProfile(ControllerProfile.FlightJoystick, true);
                string fl = Controls.JoyLabel(Controls.Fire) + "|" + Controls.JoyLabel(Controls.CycleGun) + "|" + Controls.JoyLabel(Controls.Pause);
                if (oldL) Controls.SetProfile(oldP, true); else Controls.SetAutoProfile();
                int bindCount = Controls.ExportJoyBindings().Count;
                GD.Print($"[Smoke] controls: gamepad={gp} flight={fl} bindings={bindCount} vibration={Controls.VibrationEnabled}");
                // Settings-only save must not make the Load Game menu think a real save exists.
                bool hadSave = SaveSystem.Exists();
                SaveSystem.SaveControllerSettings((int)Controls.Profile, Controls.ProfileLocked, Controls.VibrationEnabled, Controls.ExportJoyBindings());
                GD.Print($"[Smoke] settings save: hadSave={hadSave} stillHasGameSave={SaveSystem.Exists()} rawLoad={SaveSystem.LoadRaw() != null}");
            }
            // Enemy death probe (EHider): HP<=0 immediately hides and frees the intact
            // body mesh (egg + open-legged rig), and spawns fx_explosion blasts, dark
            // metallic debris and Malidium crystals.  A further UpdateEnemy must not
            // re-show the dead body.
            {
                EnemyAI kh = null;
                foreach (var e in Enemies) { if (e != null && e.Alive && e.Kind == EnemyKind.Hider) { kh = e; break; } }
                if (kh != null)
                {
                    int fx0 = _fx.Count;
                    kh.Hp = 0f;
                    kh.Kill(this);
                    int hDebris = 0, hCrystals = 0, hBlasts = 0;
                    bool hDark = false, hFades = true;
                    for (int fi = fx0; fi < _fx.Count; fi++)
                    {
                        var fxItem = _fx[fi];
                        if (fxItem.Node == null || !IsInstanceValid(fxItem.Node)) continue;
                        if (fxItem.Sheet) hBlasts++;
                        else if (fxItem.Crystal) hCrystals++;
                        else if (fxItem.Tumble && fxItem.Life >= 1.5f)
                        {
                            hDebris++;
                            if (fxItem.Mat is StandardMaterial3D dm)
                            {
                                if (dm.Metallic >= 0.5f && dm.AlbedoColor.R < 0.75f) hDark = true;
                                if (dm.Transparency != BaseMaterial3D.TransparencyEnum.Alpha) hFades = false;
                            }
                            else hFades = false;
                        }
                    }
                    bool bodyHidden = !kh.Visible && kh.VisualHidden && !kh.HiderOpenModelVisible;
                    kh.UpdateEnemy(this, 1f / 60f);
                    bool stillHidden = !kh.Visible && kh.VisualHidden && !kh.HiderOpenModelVisible;
                    bool hOk = !kh.Alive && bodyHidden && stillHidden && hDebris >= 4 && hCrystals >= 2 && hBlasts >= 2 && hDark && hFades;
                    GD.Print($"[Smoke] killed Hider: alive={kh.Alive} bodyHidden={bodyHidden} stillHidden={stillHidden} openModelHidden={!kh.HiderOpenModelVisible} debris={hDebris} darkMetal={hDark} fades={hFades} crystals={hCrystals} blasts={hBlasts} ok={hOk}");
                    if (!hOk) GD.PrintErr("[Smoke] Hider death hide/debris check failed");
                }
            }
            // EHider shock probe: put the ship near one hider and step only that hider.
            // It must wake, unfold (open > 0), telegraph (windup), fire a visible
            // lightning arc and only then drain the ship's shield.
            {
                EnemyAI hider = null;
                foreach (var e in Enemies) { if (e != null && e.Alive && e.Kind == EnemyKind.Hider) { hider = e; break; } }
                if (hider != null)
                {
                    Vector3 oldPos = Player.Pos;
                    float oldHeading = Player.Heading;
                    float oldHull = Player.Hull, oldShield = Player.Shield;
                    bool oldDead = Player.IsDead;
                    Player.IsDead = false;
                    Player.Hull = 100000f;
                    Player.Shield = Mathf.Max(Player.Shield, 100000f);
                    Vector3 hf = hider.Forward;
                    Player.Pos = new Vector3(hider.Pos.X + hf.X * 11f, Player.Pos.Y, hider.Pos.Z + hf.Z * 11f);
                    bool sawOpen = false, sawWindup = false, sawShock = false, sawLightning = false, arcAtShip = false;
                    int firstDmgFrame = -1;
                    float startShield = Player.Shield, startHull = Player.Hull;
                    float openAtShock = -1f, windupMin = 1f, windupMax = -1f;
                    int firstShockFrame = -1;
                    bool sawClosing = false;
                    float closedW = hider.HiderVisualWidth;
                    float closedShell = hider.HiderShellAngle;
                    float openW = 0f;
                    float openShell = 0f;
                    bool openUniform = false;
                    bool closedLegsHidden = !hider.HiderOpenModelVisible;
                    bool sawOpenModel = false, openLit = false, legsDuringWindup = false, openDuringWaking = false;
                    float maxLegSpan = 0f, shockLegSpan = 0f;
                    int maxOpenMeshes = 0;
                    for (int f = 0; f < 480 && hider.Alive; f++)
                    {
                        hider.UpdateEnemy(this, 1f / 60f);
                        float hw = hider.HiderVisualWidth;
                        if (hw > openW) { openW = hw; openUniform = Mathf.Abs(hw - hider.HiderVisualHeight) < 0.01f; }
                        openShell = Mathf.Max(openShell, hider.HiderShellAngle);
                        if (hider.HiderState == "Waking" && hider.HiderOpenModelVisible) openDuringWaking = true;
                        if (hider.HiderOpenModelVisible)
                        {
                            sawOpenModel = true;
                            maxLegSpan = Mathf.Max(maxLegSpan, hider.HiderLegSpan);
                            maxOpenMeshes = Mathf.Max(maxOpenMeshes, hider.HiderOpenMeshCount);
                            if (hider.HiderLegCount >= 4 && hider.HiderOpenLit) openLit = true;
                            if (hider.HiderWindup) legsDuringWindup = true;
                            if (hider.HiderShocking && shockLegSpan <= 0f) shockLegSpan = hider.HiderLegSpan;
                        }
                        if (hider.HiderOpen > 0.6f) sawOpen = true;
                        if (hider.HiderWindup)
                        {
                            sawWindup = true;
                            windupMin = Mathf.Min(windupMin, hider.HiderOpen);
                            windupMax = Mathf.Max(windupMax, hider.HiderOpen);
                        }
                        if (hider.HiderShocking && openAtShock < 0f) { openAtShock = hider.HiderOpen; firstShockFrame = f; }
                        if (hider.HiderShocking) sawShock = true;
                        if (FxRoot != null)
                        {
                            foreach (Node n in FxRoot.GetChildren())
                            {
                                if (n.Name != "Lightning") continue;
                                sawLightning = true;
                                // Every arc segment must sit between the hider and the ship,
                                // never near the world origin (catches global/local transform bugs).
                                if (!arcAtShip)
                                {
                                    int segs = 0, nearLine = 0;
                                    foreach (Node c in n.GetChildren())
                                    {
                                        if (c is not Node3D seg) continue;
                                        segs++;
                                        Vector3 gp = seg.GlobalPosition;
                                        Vector3 rel = gp - Player.Pos;
                                        float dShip = Mathf.Sqrt(rel.X * rel.X + rel.Z * rel.Z);
                                        float dHider = gp.DistanceTo(hider.Pos);
                                        if (dShip < 45f && dHider < 45f && gp.X > 50f && gp.Z > 50f) nearLine++;
                                    }
                                    if (segs >= 12 && nearLine == segs) arcAtShip = true;
                                }
                            }
                        }
                        if (firstDmgFrame < 0 && (Player.Shield < startShield - 0.01f || Player.Hull < startHull - 0.01f)) firstDmgFrame = f;
                    }
                    float dmg = (startShield - Player.Shield) + (startHull - Player.Hull);
                    // Move the ship out of chase range: the hider must play its closing frames
                    // over the sink and return to the dormant closed shell (open -> 0).
                    float openBeforeDormant = hider.HiderOpen;
                    Player.Pos = new Vector3(hider.Pos.X + 240f, Player.Pos.Y, hider.Pos.Z);
                    int closeFrames = 0;
                    while (hider.HiderState != "Hidden" && closeFrames++ < 600 && hider.Alive)
                    {
                        hider.UpdateEnemy(this, 1f / 60f);
                        if (hider.HiderOpen < openBeforeDormant - 0.02f) sawClosing = true;
                    }
                    for (int e = 0; e < 40 && hider.Alive; e++)
                    {
                        hider.UpdateEnemy(this, 1f / 60f);
                        if (hider.HiderOpen < openBeforeDormant - 0.02f) sawClosing = true;
                    }
                    bool returnedDormant = hider.HiderState == "Hidden";
                    float closedOpen = hider.HiderOpen;
                    bool unfoldedBeforeShock = sawWindup && firstShockFrame > 0 && openAtShock >= 0.99f;
                    bool closedAgain = returnedDormant && closedOpen < 0.25f && sawClosing;
                    float closedWAgain = hider.HiderVisualWidth;
                    float closedShellAgain = hider.HiderShellAngle;
                    bool legsHiddenAgain = !hider.HiderOpenModelVisible;
                    bool legsOk = closedLegsHidden && sawOpenModel && legsHiddenAgain && openLit && legsDuringWindup && !openDuringWaking &&
                        hider.HiderLegCount >= 4 && maxOpenMeshes >= 8 && maxLegSpan >= 5.5f && shockLegSpan >= 5.5f;
                    bool stanceOk = closedW <= 0.72f && openW >= 0.96f && closedWAgain <= 0.72f && openUniform
                        && closedShell <= 2f && openShell >= 24f && closedShellAgain <= 2f && legsOk;
                    GD.Print($"[Smoke] hider shock: open={sawOpen} windup={sawWindup} shock={sawShock} lightning={sawLightning} arcAtShip={arcAtShip} dmg={dmg:0.0} firstDmgFrame={firstDmgFrame} shockFrame={firstShockFrame} shockOpen={openAtShock:0.00} windupOpen={windupMin:0.00}->{windupMax:0.00} unfoldedBeforeShock={unfoldedBeforeShock} stanceScale={closedW:0.00}->{openW:0.00}->{closedWAgain:0.00} uniform={openUniform} shellAngle={closedShell:0.0}->{openShell:0.0}->{closedShellAgain:0.0} legsClosed={closedLegsHidden} legsOpen={sawOpenModel} openDuringWaking={openDuringWaking} legsClosedAgain={legsHiddenAgain} legCount={hider.HiderLegCount} openMeshes={maxOpenMeshes} legSpan={maxLegSpan:0.00} shockLegSpan={shockLegSpan:0.00} legsWindup={legsDuringWindup} lit={openLit} stanceOk={stanceOk} dormant={returnedDormant} closeOpen={closedOpen:0.00} closedAgain={closedAgain} closeFrames={closeFrames} motion={hider.WsadMotion} state={hider.HiderState}");
                    if (!sawOpen || !sawWindup || !sawShock || !sawLightning || !arcAtShip || dmg <= 0f || firstDmgFrame < 0 || !unfoldedBeforeShock || !closedAgain || !stanceOk)
                        GD.PrintErr("[Smoke] hider shock probe failed");
                    Player.Pos = oldPos;
                    Player.Heading = oldHeading;
                    Player.Hull = oldHull;
                    Player.Shield = oldShield;
                    Player.IsDead = oldDead;
                }
            }
            // Terrain wall avoidance probe: place a test Bloodwasp on the open side of a
            // snow ridge and fly it straight at the ridge; it must never enter the
            // heightmap wall and must steer/slide around it.
            {
                var map = Map;
                bool found = false;
                Vector3 ridge = Vector3.Zero, start = Vector3.Zero;
                for (float x = 40f; x < map.WorldWidth - 40f && !found; x += 7f)
                {
                    for (float z = 40f; z < map.WorldHeight - 40f && !found; z += 7f)
                    {
                        if (Mathf.Abs(x - Player.Pos.X) < 110f && Mathf.Abs(z - Player.Pos.Z) < 110f) continue;
                        float h = map.GetHeight(x, z);
                        if (h < map.PlayHeight + 1.5f) continue;
                        for (int k = 0; k < 8 && !found; k++)
                        {
                            float a = k * Mathf.Pi / 4f;
                            float sx = x + Mathf.Sin(a) * 13f, sz = z + Mathf.Cos(a) * 13f;
                            if (sx < 30f || sx > map.WorldWidth - 30f || sz < 30f || sz > map.WorldHeight - 30f) continue;
                            if (map.TerrainBlockedPoint(sx, sz, map.PlayHeight, 2.5f)) continue;
                            if (map.TerrainBlockedPoint(x + Mathf.Sin(a) * 6f, z + Mathf.Cos(a) * 6f, map.PlayHeight, 2.5f)) continue;
                            ridge = new Vector3(x, map.PlayHeight, z);
                            start = new Vector3(sx, map.PlayHeight, sz);
                            found = true;
                        }
                    }
                }
                var tdef = Scripts.Obj("IFighter");
                if (found && tdef != null)
                {
                    var src = new MapObject { Position = start, Rotation = Vector3.Zero };
                    src.Data["itemDescriptor"] = "IFighter";
                    var probe = new EnemyAI { Name = "TerrainProbe" };
                    EntityRoot.AddChild(probe);
                    probe.Setup(this, src, tdef, EnemyKind.Fighter, 1, 1f, 1f, 1f);
                    probe.Pos = start;
                    probe.Heading = EnemyAI.HeadingTo(start, ridge);
                    probe.Awake = true;
                    probe.PatrolDisabled = true;
                    probe.CurSpeed = probe.MaxVel;
                    float h0 = probe.Heading;
                    bool everInside = false;
                    float maxTurn = 0f;
                    int avoided = 0;
                    for (int f = 0; f < 240 && probe.Alive; f++)
                    {
                        probe.UpdateEnemy(this, 1f / 60f);
                        if (map.TerrainBlockedPoint(probe.Pos.X, probe.Pos.Z, probe.Pos.Y, 0.5f)) everInside = true;
                        avoided = probe.TerrainAvoidCount;
                        float turn = Mathf.Abs(EnemyAI.DeltaAngle(h0, probe.Heading));
                        if (turn > maxTurn) maxTurn = turn;
                    }
                    bool blockedEnd = map.TerrainBlockedPoint(probe.Pos.X, probe.Pos.Z, probe.Pos.Y, 0.5f);
                    GD.Print($"[Smoke] terrain avoid: ridge=({ridge.X:0},{ridge.Z:0}) h={map.GetHeight(ridge.X, ridge.Z):0.0} play={map.PlayHeight:0.0} start=({start.X:0},{start.Z:0}) end=({probe.Pos.X:0},{probe.Pos.Z:0}) avoidCount={avoided} turned={maxTurn:0.0} insideEver={everInside} blockedEnd={blockedEnd}");
                    if (avoided <= 0 || blockedEnd || everInside) GD.PrintErr("[Smoke] terrain avoidance probe failed");
                    probe.QueueFree();
                }
                else GD.Print($"[Smoke] terrain avoid: probe skipped found={found} def={tdef != null}");
            }
            // nmeTurret projectile / SFX probe against the 2001 items.dat values.
            {
                string[] tdefs = { "ITurret", "ITurret2", "ITurret3", "ITurret4" };
                var wid = new List<int>();
                bool defsOk = true;
                foreach (var dn in tdefs)
                {
                    var od = Scripts.Obj(dn);
                    int wi = od != null ? od.VI("primaryWeapon", 0) : 0;
                    wid.Add(wi);
                    var wd = Items.Get(wi);
                    if (wd == null || string.IsNullOrEmpty(wd.Sound1)) defsOk = false;
                }
                EnemyAI turret = null;
                Vector3 tp = Vector3.Zero;
                foreach (var e in Enemies)
                {
                    if (e == null || !e.Alive || e.Kind != EnemyKind.Turret || e.Weapon == null) continue;
                    for (int k = 0; k < 8 && turret == null; k++)
                    {
                        float a = k * Mathf.Pi / 4f;
                        for (float dist = 20f; dist <= 34f && turret == null; dist += 7f)
                        {
                            Vector3 cand = new Vector3(e.Pos.X + Mathf.Sin(a) * dist, e.Pos.Y, e.Pos.Z + Mathf.Cos(a) * dist);
                            if (PointBlockedForShip(cand, 3f)) continue;
                            bool lineClear = true;
                            for (int s = 1; s <= 3; s++)
                            {
                                float lx = Mathf.Lerp(e.Pos.X, cand.X, s / 4f), lz = Mathf.Lerp(e.Pos.Z, cand.Z, s / 4f);
                                if (Map.TerrainBlocks(lx, lz, e.Pos.Y + 2f) || PointBlockedForShip(new Vector3(lx, e.Pos.Y, lz), 1.2f)) { lineClear = false; break; }
                            }
                            if (!lineClear) continue;
                            turret = e; tp = cand; break;
                        }
                    }
                    if (turret != null) break;
                }
                if (turret != null)
                {
                    Vector3 oldPos = Player.Pos; float oldHull = Player.Hull, oldShield = Player.Shield; bool oldDead = Player.IsDead;
                    Player.IsDead = false; Player.Hull = 100000f; Player.Shield = Mathf.Max(Player.Shield, 100000f);
                    Player.Pos = tp;
                    turret.Heading = EnemyAI.HeadingTo(turret.Pos, tp);
                    int p0 = Projectiles.Count;
                    bool fired = false, visOk = false;
                    float shotSpeed = 0f, shotLife = 0f, shotDmg = 0f;
                    Color shotCol = Colors.White;
                    string shotMotion = "";
                    for (int f = 0; f < 240 && turret.Alive && !fired; f++)
                    {
                        turret.UpdateEnemy(this, 1f / 60f);
                        for (int pi = p0; pi < Projectiles.Count; pi++)
                        {
                            Projectile sp = Projectiles[pi];
                            if (sp == null || sp.FromPlayer || sp.Weapon != turret.Weapon) continue;
                            fired = true;
                            shotSpeed = sp.Speed; shotLife = sp.Life; shotDmg = sp.Damage;
                            shotCol = ItemColor(sp.Weapon, Colors.White);
                            var vq = sp.Visual?.GetNodeOrNull<MeshInstance3D>("MassDriverShot");
                            visOk = vq != null && vq.Mesh is QuadMesh qm && Mathf.IsEqualApprox(qm.Size.X, 3.5f) && Mathf.IsEqualApprox(qm.Size.Y, 3.5f);
                            shotMotion = turret.WsadMotion;
                            break;
                        }
                    }
                    bool soundOk = turret.Weapon != null && !string.IsNullOrEmpty(turret.Weapon.Sound1) && Assets.Sound(turret.Weapon.Sound1) != null;
                    // All four turret weapons (715/725/735 as well as 705) use the same
                    // WP_Projectile quad with their own items.dat RGB tint.
                    bool altsOk = fired;
                    var altStr = new List<string>();
                    if (fired)
                    {
                        foreach (int aid in new[] { 715, 725, 735 })
                        {
                            var aw = Items.Get(aid);
                            if (aw == null) { altsOk = false; altStr.Add($"{aid}:noitem"); continue; }
                            int before = Projectiles.Count;
                            SpawnEnemyProjectile(turret.Pos + turret.Forward * 3f, turret.Forward, 60f, 10f, aw, 1f, 3f);
                            Projectile ap = Projectiles.Count > before ? Projectiles[Projectiles.Count - 1] : null;
                            Color ac = ItemColor(aw, Colors.White);
                            Color wantCol = new Color(aw.R / 255f, aw.G / 255f, aw.B / 255f);
                            var aq = ap?.Visual?.GetNodeOrNull<MeshInstance3D>("MassDriverShot");
                            bool aok = ap != null && ap.Weapon == aw && aq != null && aq.Mesh is QuadMesh aqm && Mathf.IsEqualApprox(aqm.Size.X, 3.5f) &&
                                Mathf.Abs(ac.R - wantCol.R) < 0.01f && Mathf.Abs(ac.G - wantCol.G) < 0.01f && Mathf.Abs(ac.B - wantCol.B) < 0.01f;
                            altsOk &= aok;
                            altStr.Add($"{aid}:{aok}({(int)(ac.R * 255f)},{(int)(ac.G * 255f)},{(int)(ac.B * 255f)})");
                            for (int pi = Projectiles.Count - 1; pi >= before; pi--)
                            {
                                var pj = Projectiles[pi];
                                KillProjectile(pj);
                                if (pj.Visual != null && IsInstanceValid(pj.Visual)) pj.Visual.QueueFree();
                                Projectiles.RemoveAt(pi);
                            }
                        }
                    }
                    bool mathOk = turret.Weapon != null && fired && turret.Weapon.MaxVel > 0f && turret.Weapon.Range > 0f &&
                        Mathf.IsEqualApprox(shotSpeed, turret.Weapon.MaxVel) && Mathf.Abs(shotLife - turret.Weapon.Range) < 0.01f &&
                        Mathf.Abs(shotDmg - turret.Weapon.Damage * turret.DmgMult) < 0.01f && visOk && soundOk && altsOk;
                    GD.Print($"[Smoke] turret: defs=[{string.Join(",", wid)}] desc={turret.Desc} weapon={turret.Weapon?.Id} speed={shotSpeed:0.0} life={shotLife:0.00} dmg={shotDmg:0.0} fired={fired} vis=MassDriverShot:{visOk} color=({shotCol.R * 255f:0},{shotCol.G * 255f:0},{shotCol.B * 255f:0}) sound={turret.Weapon?.Sound1} soundOk={soundOk} motion={shotMotion} defsOk={defsOk} altsOk={altsOk} alts=[{string.Join(" ", altStr)}] ok={mathOk && defsOk}");
                    if (!mathOk || !defsOk) GD.PrintErr("[Smoke] turret weapon check failed");
                    for (int pi = Projectiles.Count - 1; pi >= p0; pi--)
                    {
                        KillProjectile(Projectiles[pi]);
                        if (Projectiles[pi].Visual != null && IsInstanceValid(Projectiles[pi].Visual)) Projectiles[pi].Visual.QueueFree();
                    }
                    Player.Pos = oldPos; Player.Hull = oldHull; Player.Shield = oldShield; Player.IsDead = oldDead;
                }
                else GD.Print($"[Smoke] turret: defs=[{string.Join(",", wid)}] defsOk={defsOk} (no free turret in this level)");
            }
            // Enemy hunting probe: place the ship inside one Bloodwasp's sensor radius
            // (55 < detection 60) with a nearby idle squadmate outside its own sensor
            // radius but inside the squad alert radius and inside its own chase range,
            // then step the AI for 45 frames.  The hunter must close distance and the
            // idle squadmate must wake from the group aggro alert.
            {
                EnemyAI probe = null, mate = null;
                float bestScore = -1e9f;
                foreach (var e in Enemies)
                {
                    if (e == null || !e.Alive || e.Kind != EnemyKind.Fighter) continue;
                    Vector3 pf = e.Forward;
                    Vector3 pp0 = e.Pos + pf * 55f;
                    foreach (var m in Enemies)
                    {
                        if (m == null || ReferenceEquals(m, e) || !m.Alive || m.Kind != EnemyKind.Fighter) continue;
                        float ax = m.Pos.X - e.Pos.X, az = m.Pos.Z - e.Pos.Z;
                        float a2 = ax * ax + az * az;
                        if (a2 > EnemyAI.SquadAlertRadius * EnemyAI.SquadAlertRadius || a2 < 1f) continue;
                        float bx = m.Pos.X - pp0.X, bz = m.Pos.Z - pp0.Z;
                        float bd = Mathf.Sqrt(bx * bx + bz * bz);
                        if (bd <= m.Detection + 4f) continue; // mate must not see the ship itself
                        bool inChase = bd <= m.Chase - 2f;
                        float score = (inChase ? 1000f : 0f) + bd;
                        if (score > bestScore) { bestScore = score; probe = e; mate = m; }
                    }
                }
                if (probe != null)
                {
                    Vector3 oldPos = Player.Pos;
                    float oldHeading = Player.Heading;
                    float oldHull = Player.Hull;
                    bool oldDead = Player.IsDead;
                    Player.IsDead = false;
                    Player.Hull = 100000f;
                    Vector3 fwd = probe.Forward;
                    Player.Pos = new Vector3(probe.Pos.X + fwd.X * 55f, Player.Pos.Y, probe.Pos.Z + fwd.Z * 55f);
                    float d0 = 55f;
                    for (int f = 0; f < 45; f++)
                    {
                        for (int i = 0; i < Enemies.Count; i++)
                            if (Enemies[i] != null && Enemies[i].Alive) Enemies[i].UpdateEnemy(this, 1f / 60f);
                    }
                    float dx = Player.Pos.X - probe.Pos.X, dz = Player.Pos.Z - probe.Pos.Z;
                    float d1 = Mathf.Sqrt(dx * dx + dz * dz);
                    float closed = d0 - d1;
                    bool squad = mate != null && mate.Awake;
                    GD.Print($"[Smoke] enemy hunt: awake={probe.Awake} detect={probe.Detection:0} chase={probe.Chase:0} maxVel={probe.MaxVel:0} turn={probe.TurnVel:0} dist0={d0:0.0} dist1={d1:0.0} closed={closed:0.0} start={probe.Home} squadMate={squad} squadRadius={EnemyAI.SquadAlertRadius:0} strafes={probe.StrafeEvents} wsad={probe.WsadActor}/{probe.WsadMotion}");
                    if (!probe.Awake || closed < 1f || !squad) GD.PrintErr("[Smoke] enemy hunt probe failed");
                    Player.Pos = oldPos;
                    Player.Heading = oldHeading;
                    Player.Hull = oldHull;
                    Player.IsDead = oldDead;
                }
            }
            // Briefing prompt text + Enter/click/gamepad advance through queued messages.
            {
                while (BriefingTimer > 0f) AdvanceBriefing();
                string p0 = HudLayer.BriefingPrompt(0), p2 = HudLayer.BriefingPrompt(2);
                bool promptOk = p0 == "Press ENTER to continue" && p2 == "Press ENTER to continue";
                ShowBriefing("probe one");
                ShowBriefing("probe two");
                // HUD lays out only the single queue-head message while the second waits.
                Hud.RefreshBriefingLayout();
                bool singleHead = Hud.ActiveBriefingText == "probe one" && Hud.ActiveBriefingLines > 0 && BriefingText == "probe one" && BriefingQueued == 1;
                float hk = Mathf.Max(0.1f, Hud.Size.Y / 480f);
                BriefingAge = 0.1f;
                bool earlyConsumed = Hud.TryAdvanceBriefing(hk, true);
                bool earlyNoAdv = BriefingText == "probe one" && BriefingQueued == 1;
                BriefingAge = 1f;
                bool idleIgnore = !Hud.TryAdvanceBriefing(hk, false);
                bool adv1 = Hud.TryAdvanceBriefing(hk, true);
                string t1 = BriefingText; int q1 = BriefingQueued;
                Hud.RefreshBriefingLayout();
                bool headAdvanced = Hud.ActiveBriefingText == "probe two" && Hud.ActiveBriefingLines > 0 && q1 == 0;
                BriefingAge = 1f;
                bool adv2 = Hud.TryAdvanceBriefing(hk, true);
                Hud.RefreshBriefingLayout();
                bool cleared = BriefingTimer <= 0f && string.IsNullOrEmpty(BriefingText) && BriefingQueued == 0 && Hud.ActiveBriefingText == "";
                bool briefOk = promptOk && singleHead && earlyConsumed && earlyNoAdv && idleIgnore && adv1 && t1 == "probe two" && q1 == 0 && headAdvanced && adv2 && cleared;
                GD.Print($"[Smoke] briefing prompt: p0='{p0}' p2='{p2}' singleHead={singleHead} earlyGate={earlyConsumed && earlyNoAdv} adv1={adv1} next='{t1}' q1={q1} hudHead='{Hud.ActiveBriefingText}' headLines={Hud.ActiveBriefingLines} adv2={adv2} cleared={cleared} ok={briefOk}");
                if (!briefOk) GD.PrintErr("[Smoke] briefing prompt/advance probe failed");
            }
            // Enemy health bar data: original green -> yellow -> red colour curve and Hp/MaxHp scale.
            {
                EnemyAI target = null;
                foreach (var e in Enemies) { if (e != null && e.Alive && e.Kind == EnemyKind.Fighter) { target = e; break; } }
                Color cg = EnemyAI.HpColor(1f), cy = EnemyAI.HpColor(0.5f), cr = EnemyAI.HpColor(0.1f);
                bool colOk = cg.G > 0.99f && cg.R < 0.01f && cg.B < 0.01f && Mathf.Abs(cy.R - 1f) < 0.01f && Mathf.Abs(cy.G - 1f) < 0.01f && cy.B < 0.01f && cr.R > 0.99f && cr.G < 0.25f;
                bool fracOk = false, showOk = false, hidden3d = true, fullHidden = false, halfShow = false;
                float fracHalf = -1f;
                if (target != null)
                {
                    float oldHp = target.Hp; bool oldAwake = target.Awake; bool oldAlive = target.Alive;
                    target.Hp = target.MaxHp * 0.5f;
                    fracHalf = target.HealthFrac;
                    fracOk = Mathf.Abs(fracHalf - 0.5f) < 0.01f;
                    halfShow = target.ShowHealthBar;
                    target.Hp = target.MaxHp; target.Awake = false;
                    fullHidden = !target.ShowHealthBar;
                    target.Hp = oldHp; target.Awake = oldAwake; target.Alive = oldAlive;
                    showOk = halfShow && fullHidden;
                }
                bool hpOk = colOk && fracOk && showOk && hidden3d;
                GD.Print($"[Smoke] health bar: green=({cg.R:0.00},{cg.G:0.00},{cg.B:0.00}) mid=({cy.R:0.00},{cy.G:0.00},{cy.B:0.00}) low=({cr.R:0.00},{cr.G:0.00},{cr.B:0.00}) frac50={fracHalf:0.00} damagedShow={halfShow} fullShow={!fullHidden} flat3dHidden={hidden3d} ok={hpOk}");
                if (!hpOk) GD.PrintErr("[Smoke] health bar data probe failed");
            }
            // Idle Bloodwasp patrol probe: an unawake fighter must cruise around Home and bank.
            {
                var pdef = Scripts.Obj("IFighter");
                if (pdef != null)
                {
                    Vector3 start = Player.Pos;
                    Vector3 oldPos = Player.Pos;
                    var src = new MapObject { Position = start, Rotation = Vector3.Zero };
                    src.Data["itemDescriptor"] = "IFighter";
                    var probe = new EnemyAI { Name = "PatrolProbe" };
                    EntityRoot.AddChild(probe);
                    probe.Setup(this, src, pdef, EnemyKind.Fighter, 1, 1f, 1f, 1f);
                    probe.Home = start; probe.Pos = start; probe.Awake = false;
                    Player.Pos = new Vector3(Mathf.Clamp(start.X + probe.Detection + 120f, 20f, Map.WorldWidth - 20f), Player.Pos.Y, start.Z);
                    Vector3 p0 = probe.Pos; float maxMove = 0f, maxTurn = 0f;
                    for (int f = 0; f < 150 && probe.Alive; f++)
                    {
                        probe.UpdateEnemy(this, 1f / 60f);
                        maxMove = Mathf.Max(maxMove, probe.Pos.DistanceTo(p0));
                        maxTurn = Mathf.Max(maxTurn, Mathf.Abs(EnemyAI.DeltaAngle(0f, probe.Heading)));
                    }
                    bool patrolOk = maxMove > 8f && probe.CurSpeed > 4f && !probe.Awake;
                    GD.Print($"[Smoke] fighter patrol: moved={maxMove:0.0} speed={probe.CurSpeed:0.0} headingTurn={maxTurn:0.0} awake={probe.Awake} motion={probe.WsadMotion} ok={patrolOk}");
                    if (!patrolOk) GD.PrintErr("[Smoke] fighter patrol probe failed");
                    Player.Pos = oldPos;
                    probe.QueueFree();
                }
            }
            // Multi-stage explosion FX probe: 4x4 fireball sprite sheets, ignition flash,
            // delayed outer blast, embers, warm light, debris and Malidium crystals.
            {
                bool texturesOk = Assets.Texture("art/effects/exp1_fire") != null && Assets.Texture("art/effects/exp2_fire") != null &&
                    Assets.Texture("art/effects/exp3_fire") != null && Assets.Texture("art/effects/flash") != null;
                int fxBase = _fx.Count;
                DebrisFx(Player.Pos + new Vector3(4f, 10f, 20f), 7f, 6);
                MalidiumBurstFx(Player.Pos + new Vector3(4f, 11f, 20f), 3);
                int fxMid = _fx.Count;
                ExplosionFx(Player.Pos + new Vector3(0f, 12f, 20f), 7f, 0.8f);
                int sheets = 0, delayed = 0, embers = 0, flashes = 0, lights = 0, debris = 0, crystals = 0, sheetUv = 0;
                StandardMaterial3D sheetMat = null; OmniLight3D lightRef = null; float light0 = 0f; Vector3 uv0 = Vector3.Zero;
                for (int i = fxBase; i < _fx.Count; i++)
                {
                    if (i < fxMid && _fx[i].Crystal) crystals++;
                    if (i < fxMid && _fx[i].Tumble) debris++;
                    if (i >= fxMid && _fx[i].Sheet)
                    {
                        sheets++;
                        if (_fx[i].Mat != null && Mathf.Abs(_fx[i].Mat.Uv1Scale.X - 0.25f) < 0.001f) sheetUv++;
                        if (_fx[i].Delay > 0f) delayed++;
                        if (sheetMat == null && _fx[i].Light == null) sheetMat = _fx[i].Mat;
                        if (_fx[i].Light != null) { lightRef = _fx[i].Light; light0 = _fx[i].LightBase; }
                    }
                    if (i >= fxMid && _fx[i].Tumble) embers++;
                    if (i >= fxMid && _fx[i].Flash) flashes++;
                    if (_fx[i].Light != null) { lights++; if (lightRef == null) { lightRef = _fx[i].Light; light0 = _fx[i].LightBase; } }
                }
                if (sheetMat != null) uv0 = sheetMat.Uv1Offset;
                for (int s = 0; s < 15; s++) UpdateFx(1f / 60f);
                bool uvAdvanced = sheetMat != null && sheetMat.Uv1Offset != uv0;
                bool lightFaded = lightRef != null && IsInstanceValid(lightRef) && lightRef.LightEnergy < light0;
                UpdateFx(3f);
                bool fxOk = texturesOk && sheets >= 5 && sheetUv == sheets && delayed >= 1 && flashes == 1 && embers == 6 && lights == 1 && debris > 0 && crystals > 0 && uvAdvanced && lightFaded;
                GD.Print($"[Smoke] explosion fx: textures={texturesOk} sheets={sheets} uvSheets={sheetUv} delayed={delayed} flash={flashes} embers={embers} lights={lights} debris={debris} crystals={crystals} uvAdvanced={uvAdvanced} lightFaded={lightFaded} ok={fxOk}");
                if (!fxOk) GD.PrintErr("[Smoke] explosion fx probe failed");
            }
            // Thruster ribbon contrail probe: curved flight path produces a tapered, fading ribbon.
            {
                Vector3 sp = Player.Pos; float sh = Player.Heading, sc = Player.CurSpeed;
                Vector3 sv = Player.Velocity; bool sdead = Player.IsDead; GameState sstate = State;
                State = GameState.Playing; Player.IsDead = false;
                Player.Pos = new Vector3(Map.WorldWidth * 0.5f, Map.PlayHeight + 40f, Map.WorldHeight * 0.5f);
                Player.Velocity = Vector3.Zero; Player.CurSpeed = Player.TopSpeed * 0.8f; Player.Heading = 0f;
                Player.ResetContrail();
                Vector3 pp = Player.Pos; float hh = 0f;
                for (int f = 0; f < 60; f++)
                {
                    hh += 2.4f; Player.Heading = hh;
                    float hr = Mathf.DegToRad(hh);
                    pp += new Vector3(Mathf.Sin(hr), 0f, Mathf.Cos(hr)) * (Player.TopSpeed * 0.8f / 60f);
                    Player.Pos = pp; Player.CurSpeed = Player.TopSpeed * 0.8f;
                    Player.UpdateVisuals(this, 1f / 60f);
                }
                int segs = Player.ContrailSegments;
                bool ribbonOk = Player.ContrailVisible && segs >= 4 && Player.ContrailVertexCount == (segs - 1) * 12 &&
                    Player.ContrailHeadWidth > Player.ContrailTailWidth * 3f && Player.ContrailTailWidth <= 0.06f &&
                    Player.ContrailCurvedDeg > 15f;
                GD.Print($"[Smoke] contrail ribbon: visible={Player.ContrailVisible} segments={segs} verts={Player.ContrailVertexCount} headW={Player.ContrailHeadWidth:0.00} tailW={Player.ContrailTailWidth:0.00} curveDeg={Player.ContrailCurvedDeg:0.0} ok={ribbonOk}");
                if (!ribbonOk) GD.PrintErr("[Smoke] contrail ribbon probe failed");
                Player.ResetContrail();
                Player.Pos = sp; Player.Heading = sh; Player.CurSpeed = sc; Player.Velocity = sv; Player.IsDead = sdead; State = sstate;
                Player.UpdateVisuals(this, 0f);
            }
            // Audio map audit: every orbit.cfg sound key, enemy/boss cue and beam loop resolves to a .wav.
            {
                var needed = new List<string>();
                foreach (string k in new[] { "/Sounds/Player/engine", "/Sounds/Player/powerup", "/Sounds/Player/shieldHit1", "/Sounds/Player/shieldHit2", "/Sounds/Player/hullHit1", "/Sounds/Player/hullHit2", "/Sounds/Player/hullHit3", "/Sounds/Player/hullHit4", "/Sounds/Player/ammoWarning", "/Sounds/Player/missileLock", "/Sounds/Effects/explosion1", "/Sounds/Effects/explosion2", "/Sounds/Effects/explosion3", "/Sounds/Effects/explosion4", "/Sounds/Effects/explosion5", "/Sounds/Effects/miningLaser", "/Sounds/Effects/teleport", "/Sounds/Effects/door1", "/Sounds/Effects/shutdown", "/Sounds/Effects/telering", "/Sounds/Effects/telehum", "/Sounds/Effects/telepop", "/Sounds/Effects/stonewall", "/Sounds/Bay/select", "/Sounds/Bay/buy", "/Sounds/Bay/menu", "/Sounds/Bay/sell", "/Sounds/Bay/equip", "/Sounds/Bay/unequip", "/Sounds/Bay/startup", "/Sounds/Menu/select", "/Sounds/Menu/highlight", "/Sounds/Menu/enter", "/Sounds/Menu/exit" })
                    needed.Add(Scripts.Sound(k, ""));
                foreach (var id in new[] { 102, 201 })
                {
                    var it = Items.Get(id);
                    if (it != null) { needed.Add(it.Sound1); needed.Add(it.Sound2); }
                }
                foreach (string dn in new[] { "IFighter", "IHider", "IBonker", "ITurret", "MiniBonker", "L3HiderBoss", "L4BonkerBoss" })
                {
                    var od = Scripts.Obj(dn);
                    if (od == null) continue;
                    foreach (string sk in new[] { "activate", "attack", "pain", "die", "chatter" }) needed.Add(od.Sound(sk));
                }
                foreach (string bp in new[] { "sounds/nme/boss/active", "sounds/nme/boss/chatter", "sounds/nme/boss/sharpen", "sounds/nme/boss/gethit", "sounds/nme/boss/gethit2", "sounds/nme/boss/death", "sounds/effects/crystalbeam", "sounds/world/abandoned/fillup" }) needed.Add(bp + ".wwv");
                bool HasWav(string rel)
                {
                    if (string.IsNullOrEmpty(rel)) return false;
                    string w = Assets.StripExt(rel).Replace('\\', '/').TrimStart('/').ToLowerInvariant();
                    return FileAccess.FileExists("res://assets/audio/" + w + ".wav");
                }
                int checkedN = 0, missingN = 0;
                var miss = new List<string>();
                foreach (string rel in needed)
                {
                    if (string.IsNullOrEmpty(rel)) continue;
                    checkedN++;
                    if (!HasWav(rel)) { missingN++; if (miss.Count < 8) miss.Add(Assets.StripExt(rel)); }
                }
                // Beam loop and mining hum channels start/stop.
                Audio.StartBeamLoop(Assets.StripExt(Items.Get(102)?.Sound1 ?? "sounds/weapons/beam"), 0.4f);
                bool loopOn = Audio.BeamLoopPlaying;
                Audio.StopBeamLoop();
                bool loopOff = !Audio.BeamLoopPlaying;
                Audio.StartMiningLoop("sounds/effects/crystalbeam", 0.32f);
                bool mineOn = Audio.MiningLoopPlaying;
                Audio.StopMiningLoop();
                bool mineOff = !Audio.MiningLoopPlaying;
                Audio.SetEngine(1f);
                Audio._Process(0.5);
                bool audioOk = missingN == 0 && loopOn && loopOff && mineOn && mineOff;
                GD.Print($"[Smoke] audio map: sounds={checkedN} missing={missingN} [{string.Join(",", miss)}] beamLoopPlaying={loopOn}->{!loopOff} miningLoopPlaying={mineOn}->{!mineOff} enginePitch={Audio.EnginePitch:0.00} ok={audioOk}");
                if (!audioOk) GD.PrintErr("[Smoke] audio map probe failed");
                Audio.SetEngine(0f);
            }
            var lsIntro = Scripts.LoadScreen(-1, 1);
            var ls12 = Scripts.LoadScreen(1, 2);
            GD.Print($"[Smoke] loadscreens: intro={lsIntro.Key} pic={lsIntro.Pic} texts={lsIntro.Texts.Count} dot={lsIntro.HasDot} first={(lsIntro.Texts.Count > 0 ? lsIntro.Texts[0].Text.Length : 0)} | 1to2={ls12.Key} pic={ls12.Pic} texts={ls12.Texts.Count} dot={ls12.HasDot} dot2=({ls12.X2:0},{ls12.Y2:0})");
            StartTeleport(2);
            int wf = 0;
            while (State == GameState.Warp && wf++ < 200) UpdateWarp(1f / 60f);
            GD.Print($"[Smoke] warp flow: state={State} frames={wf} loadImage={LoadImage} fade={WarpFade:0.0}");
            int tf = 0;
            while (State == GameState.Transition && tf++ < 500) UpdateTransition(1f / 60f, true);
            GD.Print($"[Smoke] warp end: state={State} level={LevelIndex} map={Map.MapName} frames={tf}");
            // New-game intro load screen (-1to1): loads level 1, then waits on the prompt.
            StartNewGame(1);
            int inf = 0;
            while (!TransitionWaiting && State == GameState.Transition && inf++ < 500) UpdateTransition(1f / 60f);
            bool introWaiting = State == GameState.Transition && TransitionWaiting && LoadScreen != null && LoadScreen.Key == "-1to1" && Map != null && Level != null && Level.MapName == "ice";
            bool introText = LoadScreen != null && LoadScreen.Texts.Count == 2 && LoadScreen.Texts[0].Text.Length > 600;
            UpdateTransition(1f / 60f, true);
            GD.Print($"[Smoke] intro loadscreen: waiting={introWaiting} texts={introText} frames={inf} endState={State} level={LevelIndex} map={(Map != null ? Map.MapName : "null")} levelMap={(Level != null ? Level.MapName : "null")}");
        }

        private void UpdateTransition(float dt, bool autoAdvance = false)
        {
            bool advance = autoAdvance || Controls.JustPressed(Controls.AdvanceText) || Controls.UiLeftClicked;
            if (_transitionStage == 0)
            {
                // Advance during loading: speed up the bar, then keep the story screen
                // until the player presses the continue key (TSCRIPTEDSEQUENCE prompt).
                if (advance && _pendingLevelTimer > 0.1f) _pendingLevelTimer = 0.05f;
                _pendingLevelTimer -= dt;
                if (_pendingLevelTimer <= 2.0f && _levelLoadPending)
                {
                    int from = LevelIndex;
                    LoadLevel(_pendingLevel);
                    _levelLoadPending = false;
                    GD.Print($"[DarkOrbit] Transition {from} -> {LevelIndex}");
                }
                if (_pendingLevelTimer <= 0f)
                {
                    _pendingLevelTimer = 0f;
                    _transitionStage = 1;
                }
            }
            else if (advance)
            {
                State = GameState.Playing;
                _camSnap = true;
                if (_saveAfterTransition) { _saveAfterTransition = false; SaveGame(); }
            }
        }

        /// <summary>Maps an orbit.cfg music sound path (sounds/darkorbitboss.wmd) to its rendered track key.</summary>
        public static string MusicKeyForPath(string path)
        {
            if (string.IsNullOrEmpty(path)) return "";
            string p = path.Replace('\\', '/');
            int slash = p.LastIndexOf('/');
            if (slash >= 0) p = p.Substring(slash + 1);
            int dot = p.LastIndexOf('.');
            if (dot > 0) p = p.Substring(0, dot);
            p = p.ToLowerInvariant();
            if (p == "darkorbit" || p == "darkorbitboss" || p == "darkorbitboss2" ||
                p == "darkorbitboss3" || p == "darkorbitboss4") return p;
            return "";
        }

        public void TriggerVictory()
        {
            if (State == GameState.Victory) return;
            BossDefeated = true;
            State = GameState.Victory;
            Audio.Play("sounds/effects/powerboost", 0.7f, 0.05f);
            // Original ending sequence (TSCRIPTEDSEQUENCE): plays sounds/darkorbit.wmd.
            Audio.PlayMusic("darkorbit");
            MenuUi.Open(MenuScreen.Victory);
            SaveGameInternal(true);
        }

        // ------------------------------------------------------------------ combat helpers

        /// <summary>Plays a sound at a world position, attenuated by distance to the player.</summary>
        public void PlayAt(string rel, Vector3 pos, float volume = 1f, float pitchJitter = 0f)
        {
            if (Player == null) { Audio.Play(rel, volume, pitchJitter); return; }
            Audio.PlayAt(rel, pos, Player.Pos, volume, pitchJitter);
        }

        public void Notify(string text)
        {
            if (string.IsNullOrEmpty(text)) return;
            Notifications.Add((text, GameTime));
            while (Notifications.Count > 4) Notifications.RemoveAt(0);
        }

        /// <summary>
        /// Original hud.out(): the message pane stays open until the player presses the
        /// advance-text key; later messages wait in a queue and the pane shows "Queued: N".
        /// The seconds argument is kept for call-site compatibility and is not used.
        /// </summary>
        public void ShowBriefing(string text, float seconds = 0f)
        {
            if (string.IsNullOrEmpty(text)) return;
            // Strictly one message is active at a time.  Any message that arrives
            // while the box is open (or when the head text is still set) waits in
            // the queue and appears only after ENTER / click / gamepad A advances it.
            if (BriefingTimer > 0f || !string.IsNullOrEmpty(BriefingText))
            {
                _briefingQueue.Enqueue((text, 0f));
                Audio.Play("sounds/bay/beep", 0.35f);
            }
            else
            {
                SetBriefing(text);
            }
        }

        private void SetBriefing(string text)
        {
            BriefingText = text;
            BriefingTimer = 1f;
            BriefingAge = 0f;
            Audio.Play("sounds/bay/beep", 0.45f);
        }

        /// <summary>Called by the HUD when the player advances past the last page of the current message.</summary>
        public void AdvanceBriefing()
        {
            if (_briefingQueue.Count > 0)
            {
                var nxt = _briefingQueue.Dequeue();
                SetBriefing(nxt.Text);
            }
            else
            {
                BriefingText = "";
                BriefingTimer = 0f;
                BriefingAge = 0f;
            }
        }

        private void UpdateMessages(float dt)
        {
            if (BriefingTimer > 0f) BriefingAge += dt;
            while (Notifications.Count > 0 && GameTime - Notifications[0].Time > 5f) Notifications.RemoveAt(0);
        }

        public void Unlock(int itemId)
        {
            var item = Items.Get(itemId);
            if (item == null) return;
            if (Player.Unlocked.Add(itemId))
            {
                Notify("Unlocked in the Repair Bay: " + item.Name);
                Audio.Play("sounds/bay/beep2", 0.6f, 0.04f);
            }
        }

        public Vector3? TargetPos(object target)
        {
            if (target is EnemyAI e && e.Targetable) return new Vector3(e.Pos.X, e.Pos.Y, e.Pos.Z);
            if (target is BossController.Part p && p.Alive && Boss != null && !Boss.Defeated) return p.WorldPos;
            return null;
        }

        private object FindHomingTarget(Vector3 origin, Vector3 dir)
        {
            float best = float.MaxValue;
            object res = null;
            float dirAng = Mathf.RadToDeg(MathF.Atan2(dir.X, dir.Z));
            foreach (var e in Enemies)
            {
                if (!e.Targetable) continue;
                float dx = e.Pos.X - origin.X, dz = e.Pos.Z - origin.Z;
                float dist = MathF.Sqrt(dx * dx + dz * dz);
                if (dist < 4f || dist > 160f) continue;
                float ang = MathF.Abs(EnemyAI.DeltaAngle(dirAng, EnemyAI.HeadingTo(origin, e.Pos)));
                if (ang > 65f) continue;
                float score = ang + dist * 0.25f;
                if (score < best) { best = score; res = e; }
            }
            if (Boss != null && !Boss.Defeated)
            {
                foreach (var p in Boss.Parts)
                {
                    if (!p.Alive) continue;
                    Vector3 wp = p.WorldPos;
                    float dx = wp.X - origin.X, dz = wp.Z - origin.Z;
                    float dist = MathF.Sqrt(dx * dx + dz * dz);
                    if (dist < 10f || dist > 180f) continue;
                    float ang = MathF.Abs(EnemyAI.DeltaAngle(dirAng, EnemyAI.HeadingTo(origin, wp)));
                    if (ang > 75f) continue;
                    float score = ang + dist * 0.25f - 25f;
                    if (score < best) { best = score; res = p; }
                }
            }
            return res;
        }

        public Projectile SpawnPlayerProjectile(Vector3 from, Vector3 dir, float speed, float damage, float radius, float life, ItemDef weapon,
            float splashRadius = 0f, float splashDamage = 0f, ProjectileKind kind = ProjectileKind.Bolt, bool homing = false, float turnRate = 120f, float spinSpeed = 0f)
        {
            dir.Y = 0f;
            if (dir.LengthSquared() < 0.0001f) dir = Player.Forward;
            dir = dir.Normalized();
            var p = new Projectile
            {
                Kind = kind, FromPlayer = true, Pos = from, Dir = dir, Speed = speed, Damage = damage, Radius = radius, Life = life,
                Weapon = weapon, SplashRadius = splashRadius, SplashDamage = splashDamage, Homing = homing, TurnRate = turnRate, SpinSpeed = spinSpeed,
            };
            if (kind == ProjectileKind.Nuke || splashRadius > 0f) p.Armed = true;
            if (homing) p.Target = FindHomingTarget(from, dir);
            BuildProjectileVisual(p, true);
            Projectiles.Add(p);
            return p;
        }

        public void SpawnEnemyProjectile(Vector3 from, Vector3 dir, float speed, float damage, ItemDef weapon, float radius, float life)
        {
            dir.Y = 0f;
            if (dir.LengthSquared() < 0.0001f) return;
            dir = dir.Normalized();
            var p = new Projectile
            {
                Kind = ProjectileKind.EnemyBolt, FromPlayer = false, Pos = from, Dir = dir, Speed = speed, Damage = damage, Radius = radius, Life = life, Weapon = weapon,
            };
            BuildProjectileVisual(p, false);
            Projectiles.Add(p);
        }

        public void SpawnPlayerMortar(Vector3 from, Vector3 aim, float damage, ItemDef weapon)
        {
            aim.Y = Player.Pos.Y;
            Vector3 d = aim - from;
            d.Y = 0f;
            float dist = d.Length();
            var p = new Projectile
            {
                Kind = ProjectileKind.Mortar, FromPlayer = true, Pos = from, Start = from, Aim = aim, Damage = damage, Weapon = weapon,
                Flight = Mathf.Clamp(dist / 55f, 0.35f, 1.5f), Life = 99f, ArcHeight = Mathf.Clamp(dist * 0.32f, 5f, 26f), Radius = 0.9f, Dir = Vector3.Back,
            };
            BuildProjectileVisual(p, true);
            Projectiles.Add(p);
        }

        public void SpawnPlayerMine(Vector3 pos, float damage, ItemDef weapon)
        {
            pos.Y = Player.Pos.Y;
            var p = new Projectile
            {
                Kind = ProjectileKind.Mine, FromPlayer = true, Pos = pos, Start = pos, Damage = damage, Weapon = weapon, Speed = 0f, Life = 28f,
                Radius = 1.4f, Armed = false, ArmTime = 0.7f, Dir = Vector3.Back,
            };
            BuildProjectileVisual(p, true);
            Projectiles.Add(p);
        }

        public void KillProjectile(Projectile p)
        {
            if (p == null) return;
            p.Dead = true;
            if (p.Visual != null && IsInstanceValid(p.Visual)) p.Visual.Visible = false;
        }

        private static Color ItemColor(ItemDef item, Color fallback)
        {
            if (item == null) return fallback;
            if (item.R <= 0 && item.G <= 0 && item.B <= 0) return fallback;
            return new Color(item.R / 255f, item.G / 255f, item.B / 255f);
        }

        private void BuildProjectileVisual(Projectile p, bool player)
        {
            Color col = ItemColor(p.Weapon, player ? new Color(1f, 0.9f, 0.5f) : new Color(1f, 0.4f, 0.25f));
            Texture2D shot = p.Weapon != null ? Assets.ShotTexture(p.Weapon) : null;
            var root = new Node3D { Name = "Proj" };
            FxRoot.AddChild(root);
            p.Visual = root;
            root.Position = p.Pos;

            if (p.Kind == ProjectileKind.Mine)
            {
                var mBody = Models.Mat(null, new Color(0.35f, 0.35f, 0.4f), 0.4f);
                Models.Sphere(root, 1.4f, Vector3.Zero, mBody);
                for (int i = 0; i < 6; i++)
                {
                    float a = i * 60f * Mathf.Pi / 180f;
                    Models.Cone(root, 0.35f, 1.2f, new Vector3(Mathf.Cos(a) * 1.4f, 0, Mathf.Sin(a) * 1.4f), mBody, new Vector3(0, 0, 0));
                }
                Models.Sphere(root, 0.75f, new Vector3(0f, 1.15f, 0f), Models.Flat(new Color(1f, 0.2f, 0.15f)));
                return;
            }
            if (p.Kind == ProjectileKind.Mortar)
            {
                Models.Sphere(root, 0.9f, Vector3.Zero, Models.Flat(new Color(0.3f, 0.3f, 0.35f)));
                Models.Sphere(root, 0.45f, new Vector3(0, 0.7f, 0), Models.Flat(new Color(1f, 0.5f, 0.15f)));
                return;
            }
            if (p.Kind == ProjectileKind.Missile)
            {
                var body = Models.Mat(null, player ? new Color(0.85f, 0.88f, 0.95f) : new Color(0.8f, 0.4f, 0.3f), 0.35f);
                Models.Cyl(root, 0.28f, 0.34f, 2.4f, Vector3.Zero, body, new Vector3(90f, 0f, 0f));
                Models.Cone(root, 0.3f, 0.9f, new Vector3(0f, 0f, 1.6f), Models.Flat(col), new Vector3(90f, 0f, 0f));
                Models.Sphere(root, 0.38f, new Vector3(0f, 0f, -1.25f), Models.Flat(new Color(1f, 0.65f, 0.25f)));
                return;
            }

            // Original WP_Projectile draws one 1.5 x 1.5 camera-facing quad with
            // the pulse bitmap.  The 2001 Pulse Laser (item 101 / shot1) is a
            // chunky cyan-blue energy ball with a bright white centre, not a thin
            // needle: stack camera-facing additive quads at the authored 1.5
            // scale (outer blue glow, cyan body, white-hot centre).
            bool pulse101 = p.FromPlayer && p.Kind == ProjectileKind.Bolt && p.Weapon != null && p.Weapon.Id == 101;
            if (pulse101)
            {
                Texture2D pulseMask = Assets.Texture("art/ships/weapons/pulse_laser_alpha");
                if (pulseMask == null) pulseMask = Assets.Texture("art/ships/weapons/pulse_laser");
                void PulseQuad(string name, float size, Color tint)
                {
                    var m = Models.Mat(pulseMask, tint, 1f, true, true, false, true, false);
                    m.BlendMode = BaseMaterial3D.BlendModeEnum.Add;
                    m.BillboardMode = BaseMaterial3D.BillboardModeEnum.Enabled;
                    m.BillboardKeepScale = true;
                    m.CullMode = BaseMaterial3D.CullModeEnum.Disabled;
                    var q = Models.Part(root, new QuadMesh { Size = new Vector2(size, size) }, Vector3.Zero, m);
                    q.Name = name;
                }
                PulseQuad("PulseGlow", 1.78f, new Color(0.12f, 0.52f, 1.0f, 0.82f));
                PulseQuad("PulseBody", 1.5f, new Color(0.35f, 0.85f, 1.0f, 0.98f));
                PulseQuad("PulseCore", 0.74f, new Color(0.86f, 0.98f, 1.0f, 1.0f));
                PulseQuad("PulseHot", 0.32f, new Color(1.0f, 1.0f, 1.0f, 1.0f));
                return;
            }

            // nmeTurret (items.dat 705/715/725/735) uses WP_Projectile: one 3.5 x 3.5
            // camera-facing quad with the original massdriverbullet bitmap tinted with
            // the weapon's RGB (705: 255,255,64; 715: 64,255,64; 725: 255,128,64;
            // 735: 128,64,255), speed 60, damage 10, TTL 3.0 s.
            bool turretShot = !player && p.Kind == ProjectileKind.EnemyBolt && p.Weapon != null &&
                (p.Weapon.Id == 705 || p.Weapon.Id == 715 || p.Weapon.Id == 725 || p.Weapon.Id == 735);
            if (turretShot)
            {
                Texture2D mdTex = shot ?? Assets.Texture("art/ships/weapons/massdriverbullet");
                var mdMat = Models.Mat(mdTex, new Color(col.R, col.G, col.B, 1f), 1f, true, true, false, false, false);
                mdMat.BlendMode = BaseMaterial3D.BlendModeEnum.Add;
                mdMat.BillboardMode = BaseMaterial3D.BillboardModeEnum.Enabled;
                mdMat.BillboardKeepScale = true;
                mdMat.CullMode = BaseMaterial3D.CullModeEnum.Disabled;
                var mdQuad = Models.Part(root, new QuadMesh { Size = new Vector2(3.5f, 3.5f) }, Vector3.Zero, mdMat);
                mdQuad.Name = "MassDriverShot";
                return;
            }

            // Enemy bolts: crisp red/orange plasma (2001 WP_Projectile).  Every enemy
            // shot uses additive layered camera-facing quads: warm red-orange glow,
            // saturated orange body, pale hot core and white centre.  Item 701
            // (Alien fighter) keeps its original pale plasma tinted red-orange.
            if (!player && p.Kind == ProjectileKind.EnemyBolt)
            {
                Texture2D mask = Assets.Texture("art/ships/weapons/pulse_laser_alpha");
                if (mask == null) mask = shot;
                Color baseCol = p.Weapon != null && p.Weapon.Id == 701
                    ? new Color(1f, 0.36f, 0.16f)
                    : new Color(Mathf.Lerp(col.R, 1f, 0.45f), Mathf.Lerp(col.G, 0.38f, 0.45f), Mathf.Lerp(col.B, 0.16f, 0.45f));
                float bs = Mathf.Max(1.7f, p.Radius * 3.2f);
                void EnemyQuad(string name, float size, Color tint)
                {
                    var m = Models.Mat(mask, tint, 1f, true, true, false, true, false);
                    m.BlendMode = BaseMaterial3D.BlendModeEnum.Add;
                    m.BillboardMode = BaseMaterial3D.BillboardModeEnum.Enabled;
                    m.BillboardKeepScale = true;
                    m.CullMode = BaseMaterial3D.CullModeEnum.Disabled;
                    var q = Models.Part(root, new QuadMesh { Size = new Vector2(size, size) }, Vector3.Zero, m);
                    q.Name = name;
                }
                EnemyQuad("BoltGlow", bs * 1.9f, new Color(baseCol.R, baseCol.G * 0.55f, baseCol.B * 0.45f, 0.55f));
                EnemyQuad("BoltBody", bs * 1.45f, new Color(baseCol.R, baseCol.G, baseCol.B, 0.95f));
                EnemyQuad("BoltCore", bs * 0.8f, new Color(1f, 0.78f, 0.52f, 0.98f));
                EnemyQuad("BoltHot", bs * 0.36f, new Color(1f, 0.96f, 0.86f, 1f));
                return;
            }

            // Enemy and other weapon shots keep their own colour texture as a
            // compact glowing streak (crossed quads along local +Z).
            Color shotCol = col;
            Texture2D boltTex = shot;
            float size = Mathf.Max(1.5f, p.Radius * 3.0f);
            if (boltTex != null)
            {
                float qw = Mathf.Max(0.55f, size * 0.42f);
                float ql = Mathf.Max(1.7f, size * 1.9f);
                var mat = Models.Mat(boltTex, new Color(shotCol.R, shotCol.G, shotCol.B, 0.94f), 1f, true, true, true, false, false);
                mat.BlendMode = BaseMaterial3D.BlendModeEnum.Add;
                mat.CullMode = BaseMaterial3D.CullModeEnum.Disabled;
                var quadH = Models.Part(root, new QuadMesh { Size = new Vector2(qw, ql) }, Vector3.Zero, mat, new Vector3(90f, 0f, 0f));
                quadH.Name = "Shot";
                var quadV = Models.Part(root, new QuadMesh { Size = new Vector2(ql, qw) }, Vector3.Zero, mat, new Vector3(0f, 90f, 0f));
                quadV.Name = "ShotVertical";
            }
            Color coreCol = new Color(Mathf.Min(1f, col.R * 0.6f + 0.4f), Mathf.Min(1f, col.G * 0.6f + 0.4f), Mathf.Min(1f, col.B * 0.6f + 0.4f));
            var coreMat = Models.Flat(coreCol, true, true);
            coreMat.BlendMode = BaseMaterial3D.BlendModeEnum.Add;
            var core = Models.Sphere(root, 0.5f, Vector3.Zero, coreMat);
            core.Scale = new Vector3(p.Radius * 0.95f, p.Radius * 0.95f, p.Radius * 2.4f);
            core.Name = "Core";
            var haloMat = Models.Mat(null, new Color(shotCol.R, shotCol.G, shotCol.B, 0.20f), 1f, true, true, false, false, false);
            haloMat.ShadingMode = BaseMaterial3D.ShadingModeEnum.Unshaded;
            haloMat.BlendMode = BaseMaterial3D.BlendModeEnum.Add;
            var halo = Models.Sphere(root, 0.5f, Vector3.Zero, haloMat);
            halo.Scale = new Vector3(p.Radius * 1.35f, p.Radius * 1.35f, p.Radius * 3.0f);
            halo.Name = "Halo";
        }

        private void UpdateProjectiles(float dt)
        {
            for (int i = Projectiles.Count - 1; i >= 0; i--)
            {
                var p = Projectiles[i];
                if (p.Dead)
                {
                    if (p.Visual != null && IsInstanceValid(p.Visual)) p.Visual.QueueFree();
                    Projectiles.RemoveAt(i);
                    continue;
                }
                p.Age += dt;
                if (p.Life < 900f && p.Age >= p.Life)
                {
                    if (p.Kind == ProjectileKind.Mortar) ExplodeProjectile(p, p.Aim, true);
                    else if (p.Kind == ProjectileKind.Nuke) ExplodeProjectile(p, p.Pos, false);
                    else KillProjectile(p);
                    continue;
                }

                switch (p.Kind)
                {
                    case ProjectileKind.Mortar:
                    {
                        if (p.Age >= p.Flight)
                        {
                            ExplodeProjectile(p, p.Aim, true);
                            break;
                        }
                        float t = Mathf.Clamp(p.Age / p.Flight, 0f, 1f);
                        Vector3 pos = p.Start.Lerp(p.Aim, t);
                        pos.Y += p.ArcHeight * 4f * t * (1f - t) + (p.Start.Y - p.Aim.Y) * 0f;
                        p.Pos = new Vector3(pos.X, Mathf.Max(Player.Pos.Y, pos.Y), pos.Z);
                        break;
                    }
                    case ProjectileKind.Mine:
                        if (!p.Armed && p.Age >= p.ArmTime) p.Armed = true;
                        if (p.Armed) CheckMineTrigger(p);
                        break;
                    default:
                        if (p.Homing)
                        {
                            var tp = TargetPos(p.Target);
                            if (tp.HasValue)
                            {
                                Vector3 want = tp.Value - p.Pos;
                                want.Y = 0f;
                                if (want.LengthSquared() > 0.5f)
                                {
                                    float curAng = Mathf.RadToDeg(MathF.Atan2(p.Dir.X, p.Dir.Z));
                                    float wantAng = EnemyAI.HeadingTo(p.Pos, tp.Value);
                                    float na = curAng + Mathf.Clamp(EnemyAI.DeltaAngle(curAng, wantAng), -p.TurnRate * dt, p.TurnRate * dt);
                                    float r = Mathf.DegToRad(na);
                                    p.Dir = new Vector3(Mathf.Sin(r), 0f, Mathf.Cos(r));
                                }
                            }
                            else
                            {
                                p.Target = FindHomingTarget(p.Pos, p.Dir);
                            }
                        }
                        if (p.Speed > 0f)
                        {
                            p.Pos += p.Dir * p.Speed * dt;
                            if (p.FromPlayer) PlayerProjectileHit(p);
                            else EnemyProjectileHit(p);
                        }
                        break;
                }

                if (p.Visual != null && IsInstanceValid(p.Visual))
                {
                    if (p.Dead)
                    {
                        p.Visual.QueueFree();
                        Projectiles.RemoveAt(i);
                        continue;
                    }
                    p.Visual.Position = p.Pos;
                    if (p.Kind == ProjectileKind.Mortar)
                    {
                        // tumble
                        p.Visual.RotateX(dt * 6f);
                    }
                    else if (p.Kind != ProjectileKind.Mine)
                    {
                        float ang = Mathf.RadToDeg(MathF.Atan2(p.Dir.X, p.Dir.Z));
                        p.Visual.Rotation = new Vector3(0f, Mathf.DegToRad(ang), 0f);
                        if (p.SpinSpeed != 0f) p.Visual.RotateObjectLocal(Vector3.Up, p.SpinSpeed * dt * Mathf.DegToRad(1f));
                    }
                    else
                    {
                        p.Visual.RotateY(dt * 2f);
                        float pulse = 0.6f + 0.4f * Mathf.Sin(p.Age * 9f);
                        p.Visual.Scale = p.Armed ? new Vector3(pulse, pulse, pulse) : Vector3.One;
                    }
                }
                if (p.Dead)
                {
                    if (p.Visual != null && IsInstanceValid(p.Visual)) p.Visual.QueueFree();
                    Projectiles.RemoveAt(i);
                }
            }
            // remove dead entries that were skipped above
            Projectiles.RemoveAll(x => x.Dead);
        }

        private void CheckMineTrigger(Projectile p)
        {
            foreach (var e in Enemies)
            {
                if (!e.Targetable) continue;
                float dx = e.Pos.X - p.Pos.X, dz = e.Pos.Z - p.Pos.Z;
                float r = 8f + e.Radius;
                if (dx * dx + dz * dz <= r * r)
                {
                    ExplodeProjectile(p, p.Pos, false);
                    return;
                }
            }
            if (Boss != null && !Boss.Defeated)
            {
                var part = Boss.HitTest(p.Pos, 6f);
                if (part != null)
                {
                    ExplodeProjectile(p, p.Pos, false);
                }
            }
        }

        private void PlayerProjectileHit(Projectile p)
        {
            if (Map.TerrainBlocks(p.Pos.X, p.Pos.Z, Map.PlayHeight))
            {
                if (p.Kind == ProjectileKind.Nuke || p.SplashRadius > 0f) ExplodeProjectile(p, p.Pos, false);
                else
                {
                    SparkFx(p.Pos, ItemColor(p.Weapon, new Color(1f, 0.9f, 0.55f)), 1.15f);
                    ExplosionFx(p.Pos, 1.6f, 0.25f);
                    KillProjectile(p);
                }
                return;
            }
            if (p.Pos.X < 0f || p.Pos.X > Map.WorldWidth || p.Pos.Z < 0f || p.Pos.Z > Map.WorldHeight)
            {
                KillProjectile(p);
                return;
            }

            bool splash = p.Kind == ProjectileKind.Nuke || p.SplashRadius > 0f;
            foreach (var e in Enemies)
            {
                if (!e.Targetable) continue;
                if (p.Piercing && p.HitEnemies.Contains(e)) continue;
                float dx = p.Pos.X - e.Pos.X, dz = p.Pos.Z - e.Pos.Z;
                float r = p.Radius + e.Radius;
                if (dx * dx + dz * dz > r * r) continue;
                p.HitEnemies.Add(e);
                e.Hit(p.Damage, this);
                if (splash)
                {
                    ExplodeProjectile(p, p.Pos, false);
                    return;
                }
                SparkFx(p.Pos, ItemColor(p.Weapon, new Color(1f, 0.9f, 0.55f)), 1.35f);
                ExplosionFx(p.Pos, 2f, 0.25f);
                if (!p.Piercing)
                {
                    KillProjectile(p);
                    return;
                }
            }

            if (Boss != null && !Boss.Defeated)
            {
                var part = Boss.HitTest(p.Pos, p.Radius);
                if (part != null && !(p.Piercing && p.HitParts.Contains(part)))
                {
                    p.HitParts.Add(part);
                    Boss.HitPart(part, p.Damage, this);
                    SparkFx(p.Pos, ItemColor(p.Weapon, new Color(1f, 0.9f, 0.55f)), 1.5f);
                    ExplosionFx(p.Pos, 2.4f, 0.3f);
                    if (splash)
                    {
                        ExplodeProjectile(p, p.Pos, false);
                        return;
                    }
                    if (!p.Piercing)
                    {
                        KillProjectile(p);
                        return;
                    }
                }
            }
        }

        private void EnemyProjectileHit(Projectile p)
        {
            if (p.Pos.X < 0f || p.Pos.X > Map.WorldWidth || p.Pos.Z < 0f || p.Pos.Z > Map.WorldHeight || Map.TerrainBlocks(p.Pos.X, p.Pos.Z, Map.PlayHeight))
            {
                SparkFx(p.Pos, new Color(1f, 0.55f, 0.35f), 1.1f);
                ExplosionFx(p.Pos, 1.4f, 0.22f);
                KillProjectile(p);
                return;
            }
            if (Player.IsDead) return;
            float dx = p.Pos.X - Player.Pos.X, dz = p.Pos.Z - Player.Pos.Z;
            float r = p.Radius + 2.3f;
            if (dx * dx + dz * dz <= r * r)
            {
                SparkFx(p.Pos, new Color(1f, 0.7f, 0.45f), 1.4f);
                SpawnRing(Player.Pos, 5.5f, new Color(0.55f, 0.8f, 1f), 0.22f);
                Player.HitFor(p.Damage, this);
                ExplosionFx(p.Pos, 2.2f, 0.28f);
                KillProjectile(p);
            }
        }

        public void ExplodeProjectile(Projectile p, Vector3 pos, bool mortar)
        {
            if (p.Dead) return;
            float radius = Mathf.Max(p.SplashRadius, mortar ? 17f : 8f);
            float centerDmg = mortar ? p.Damage : p.Damage;
            float edgeDmg = p.SplashDamage > 0f && !mortar ? p.SplashDamage : p.Damage * 0.5f;
            SplashAt(pos, radius, centerDmg, edgeDmg);
            ExplosionFx(pos, Mathf.Max(6f, radius * 0.85f), 0.75f);
            Audio.PlayAny(ExplosionSounds, 0.6f, 0.05f);
            Shake = Mathf.Max(Shake, mortar ? 0.4f : 0.8f);
            KillProjectile(p);
        }

        public void SplashAt(Vector3 pos, float radius, float centerDmg, float edgeDmg)
        {
            foreach (var e in Enemies)
            {
                if (!e.Targetable) continue;
                float dx = e.Pos.X - pos.X, dz = e.Pos.Z - pos.Z;
                float d = MathF.Sqrt(dx * dx + dz * dz);
                if (d > radius + e.Radius * 0.5f) continue;
                float dmg = d <= radius * 0.5f ? centerDmg : Mathf.Lerp(centerDmg, edgeDmg, Mathf.Clamp((d - radius * 0.5f) / Mathf.Max(0.1f, radius * 0.5f), 0f, 1f));
                e.Hit(dmg, this);
            }
            if (Boss != null && !Boss.Defeated)
            {
                foreach (var part in Boss.Parts)
                {
                    if (!part.Alive) continue;
                    Vector3 wp = part.WorldPos;
                    float dx = wp.X - pos.X, dz = wp.Z - pos.Z;
                    float d = MathF.Sqrt(dx * dx + dz * dz);
                    if (d > radius + part.Radius) continue;
                    float dmg = Mathf.Clamp((d - part.Radius) / radius, 0f, 1f) <= 0.5f ? centerDmg : Mathf.Lerp(centerDmg, edgeDmg, Mathf.Clamp(((d - part.Radius) - radius * 0.5f) / Mathf.Max(0.1f, radius * 0.5f), 0f, 1f));
                    Boss.HitPart(part, dmg, this);
                }
            }
        }

        private float LimitByTerrain(Vector3 from, Vector3 dir, float range)
        {
            for (float d = 2f; d <= range; d += 2f)
            {
                float x = from.X + dir.X * d, z = from.Z + dir.Z * d;
                if (x < 0f || x > Map.WorldWidth || z < 0f || z > Map.WorldHeight || Map.TerrainBlocks(x, z, Map.PlayHeight)) return Mathf.Max(0f, d - 1f);
            }
            return range;
        }

        public void FireRail(Vector3 from, Vector3 dir, float damage, ItemDef item)
        {
            float range = LimitByTerrain(from, dir, 135f);
            Vector3 end = from + dir * range;
            bool hitAny = false;
            foreach (var e in Enemies)
            {
                if (!e.Targetable) continue;
                Vector3 to = e.Pos - from;
                float t = to.X * dir.X + to.Z * dir.Z;
                if (t < 0f || t > range) continue;
                Vector3 closest = from + dir * t;
                float dx = e.Pos.X - closest.X, dz = e.Pos.Z - closest.Z;
                float r = e.Radius + 1.8f;
                if (dx * dx + dz * dz <= r * r)
                {
                    e.Hit(damage, this);
                    ExplosionFx(e.Pos, 3f, 0.35f);
                    hitAny = true;
                }
            }
            if (Boss != null && !Boss.Defeated)
            {
                for (float t = 2f; t <= range; t += 3f)
                {
                    var part = Boss.HitTest(from + dir * t, 2f);
                    if (part != null)
                    {
                        Boss.HitPart(part, damage, this);
                        ExplosionFx(from + dir * t, 4f, 0.4f);
                        hitAny = true;
                        break;
                    }
                }
            }
            SpawnBeam(from, end, new Color(0.65f, 0.9f, 1f), 0.28f, 0.55f);
            SpawnBeam(from, end, new Color(1f, 1f, 1f), 0.22f, 0.22f);
            Shake = Mathf.Max(Shake, hitAny ? 0.5f : 0.25f);
        }

        public bool BeamTick(Vector3 from, Vector3 dir, float range, float coneDeg, float damage, Color color, bool pierce)
        {
            float maxRange = LimitByTerrain(from, dir, range);
            bool hitAny = false;
            Vector3 end = from + dir * maxRange;

            if (pierce)
            {
                float nearest = maxRange;
                foreach (var e in Enemies)
                {
                    if (!e.Targetable) continue;
                    Vector3 to = e.Pos - from;
                    float t = to.X * dir.X + to.Z * dir.Z;
                    if (t < 0f || t > maxRange) continue;
                    Vector3 closest = from + dir * t;
                    float dx = e.Pos.X - closest.X, dz = e.Pos.Z - closest.Z;
                    float r = e.Radius + 1.5f;
                    if (dx * dx + dz * dz <= r * r)
                    {
                        e.Hit(damage, this);
                        hitAny = true;
                        nearest = Mathf.Min(nearest, t);
                    }
                }
                if (Boss != null && !Boss.Defeated)
                {
                    for (float t = 2f; t <= maxRange; t += 3f)
                    {
                        var part = Boss.HitTest(from + dir * t, 1.5f);
                        if (part != null)
                        {
                            Boss.HitPart(part, damage, this);
                            hitAny = true;
                            nearest = Mathf.Min(nearest, t);
                            break;
                        }
                    }
                }
                end = from + dir * Mathf.Max(4f, nearest);
            }
            else
            {
                float cosCone = MathF.Cos(Mathf.DegToRad(coneDeg));
                float bestT = float.MaxValue;
                object best = null;
                Vector3 bestPos = Vector3.Zero;
                foreach (var e in Enemies)
                {
                    if (!e.Targetable) continue;
                    Vector3 to = e.Pos - from;
                    float dist = MathF.Sqrt(to.X * to.X + to.Z * to.Z);
                    if (dist < 1f || dist > maxRange) continue;
                    float dot = (to.X * dir.X + to.Z * dir.Z) / dist;
                    if (dot < cosCone && dist > e.Radius + 4f) continue;
                    float t = to.X * dir.X + to.Z * dir.Z;
                    if (t < bestT) { bestT = t; best = e; bestPos = e.Pos; }
                }
                if (Boss != null && !Boss.Defeated)
                {
                    foreach (var part in Boss.Parts)
                    {
                        if (!part.Alive) continue;
                        Vector3 wp = part.WorldPos;
                        Vector3 to = wp - from;
                        float dist = MathF.Sqrt(to.X * to.X + to.Z * to.Z);
                        if (dist < 1f || dist > maxRange) continue;
                        float dot = (to.X * dir.X + to.Z * dir.Z) / dist;
                        if (dot < cosCone && dist > part.Radius + 6f) continue;
                        float t = to.X * dir.X + to.Z * dir.Z;
                        if (t < bestT) { bestT = t; best = part; bestPos = wp; }
                    }
                }
                if (best != null)
                {
                    end = bestPos;
                    hitAny = true;
                    if (best is EnemyAI en) en.Hit(damage, this);
                    else if (best is BossController.Part bp) Boss.HitPart(bp, damage, this);
                    if (GD.Randf() < 0.3f) ExplosionFx(bestPos, 1.4f, 0.18f);
                }
            }
            SpawnBeam(from, end, color, 0.075f, 0.4f);
            return hitAny;
        }

        public void PlayerAreaBlast(Vector3 pos, float radius, float damage, ItemDef item)
        {
            SplashAt(pos, radius, damage, damage * 0.6f);
            SpawnRing(pos, radius, new Color(1f, 0.45f, 1f), 0.5f);
            ExplosionFx(pos, radius * 0.55f, 0.55f);
        }

        // ------------------------------------------------------------------ pickups / resources / triggers / bays

        private void UpdatePickups(float dt)
        {
            foreach (var p in Pickups)
            {
                if (p.Collected) continue;
                p.Update(this, dt);
                if (Player.IsDead) continue;
                float dx = Player.Pos.X - p.Pos.X, dz = Player.Pos.Z - p.Pos.Z;
                if (dx * dx + dz * dz < 7.5f * 7.5f)
                {
                    CollectPickup(p);
                }
            }
        }

        private void CollectPickup(Pickup p)
        {
            p.Collected = true;
            if (p.Node != null) p.Node.Visible = false;
            ExplosionFx(p.Pos, 3.4f, 0.45f);
            CollectFlash = 1f;
            Audio.Play("sounds/effects/powerboost", 0.55f, 0.03f);
            switch (p.Desc)
            {
                case "Key1": Flags |= 1; Notify("Key card Alpha collected."); break;
                case "Key2": Flags |= 2; Notify("Key card Beta collected."); break;
                case "Key3": Flags |= 4; Notify("Key card Gamma collected."); break;
                case "Hull2": Unlock(602); break;
                case "Hull3": Unlock(603); break;
                case "Hull4": Unlock(604); break;
                case "Engine3": Unlock(503); break;
                case "Engine4": Unlock(504); break;
                case "FusionDrop": Unlock(102); break;
                case "Power1": Player.Mana = Mathf.Min(Player.MaxMana, Player.Mana + 200f); Notify("Power cell absorbed (+200 energy)."); break;
                case "Power2": Player.Mana = Mathf.Min(Player.MaxMana, Player.Mana + 250f); Notify("Power cell absorbed (+250 energy)."); break;
                case "Techno1": Stash += 150; Notify("Alien techno artifact collected (+150 Malidium)."); break;
                case "Canister": Stash += 250; Notify("Malidium canister collected (+250 Malidium)."); break;
                case "explosives": Stash += 150; Notify("Explosives cache collected (+150 Malidium)."); break;
                case "abandonedprocessor": Stash += 500; Notify("Abandoned processor recovered (+500 Malidium)."); break;
                default: Notify("Pickup collected: " + p.Desc); break;
            }
            ExplosionFx2(p.Pos);
        }

        private void ExplosionFx2(Vector3 pos)
        {
            SpawnRing(pos, 9f, new Color(1f, 0.9f, 0.4f), 0.4f);
        }

        private void UpdateResources(float dt)
        {
            _resourceSoundCd -= dt;
            bool miningNow = false;
            foreach (var r in Resources)
            {
                if (r.Amount <= 0f) continue;
                r.Update(this, dt);
                if (Player.IsDead) continue;
                float dx = Player.Pos.X - r.Pos.X, dz = Player.Pos.Z - r.Pos.Z;
                float rr = r.Radius + 6f;
                if (dx * dx + dz * dz > rr * rr) continue;
                float take = Mathf.Min(r.Amount, 26f * dt);
                float room = Player.CargoCapacity - Player.Cargo;
                if (room <= 0.01f)
                {
                    if (CargoFullNoticeCd <= 0f)
                    {
                        CargoFullNoticeCd = 4f;
                        Notify("Cargo hold full. Dock at a Repair Bay to bank your Malidium.");
                    }
                    continue;
                }
                float before = r.Amount;
                take = Mathf.Min(take, room);
                r.Amount -= take;
                Player.Cargo += take;
                miningNow = true;
                // Malidium chunk depleted: original fillup/powercell pickup chime.
                if (before > 0f && r.Amount <= 0f) Audio.Play("sounds/world/abandoned/fillup", 0.6f, 0.03f);
                if (_resourceSoundCd <= 0f)
                {
                    _resourceSoundCd = 0.85f;
                    TriggerRumble(0.22f, 0.12f, 0.12f);
                }
                if (_mineRumbleCd <= 0f)
                {
                    _mineRumbleCd = 0.28f;
                    TriggerRumble(0.16f, 0.08f, 0.1f);
                }
            }
            // Continuous miningLaser beam hum while a ground resource is being extracted.
            if (miningNow) Audio.StartMiningLoop("sounds/effects/crystalbeam", 0.32f);
            else Audio.StopMiningLoop();
        }

        /// <summary>Latches teleporter pad triggers under the arrival point so they do not
        /// fire again until the ship has left their radius (original Trigger.pressed).</summary>
        private void MarkTeleportTriggersPressedAt(Vector3 pos)
        {
            foreach (var t in Triggers)
            {
                if (t.Action != TriggerZone.ActTeleportStart && t.Action != TriggerZone.ActTeleportEnd) continue;
                float dx = pos.X - t.Pos.X, dz = pos.Z - t.Pos.Z;
                float r = (t.Range > 0.01f ? t.Range : 6f) + 1f;
                if (dx * dx + dz * dz <= r * r) t.Pressed = true;
            }
        }

        private void UpdateTriggers(float dt)
        {
            foreach (var t in Triggers)
            {
                if (!t.Enabled || Player.IsDead) continue;
                float dx = Player.Pos.X - t.Pos.X, dz = Player.Pos.Z - t.Pos.Z;
                // Original Trigger: use the map activationRange when set; kill-floor for the
                // final launch trigger (ActScriptedSeq) keeps it easy to enter.
                float r = t.Range > 0.01f ? t.Range : 6f;
                if (t.Action == TriggerZone.ActScriptedSeq) r = Mathf.Max(r, 11f);
                bool inside = dx * dx + dz * dz <= r * r;
                bool tele = t.Action == TriggerZone.ActTeleportStart || t.Action == TriggerZone.ActTeleportEnd;
                if (tele)
                {
                    // Original Trigger.update: pressed clears as soon as the ship leaves the
                    // radius, so the same pad re-fires on the next entry (bidirectional warps).
                    if (!inside)
                    {
                        t.Pressed = false;
                        if (ReferenceEquals(t, _returnPad)) _returnArmed = true;
                        continue;
                    }
                    if (t.Pressed) continue;
                    t.Pressed = true;
                    // An action 13 pad only warps back once linked to a used action 12 pad.
                    if (t.Action == TriggerZone.ActTeleportEnd &&
                        (_lastFieldTp == null || !ReferenceEquals(t, _returnPad))) continue;
                    FireTrigger(t);
                    continue;
                }
                if (t.Fired) continue;
                if (!inside) continue;
                FireTrigger(t);
            }
        }

        private void FireTrigger(TriggerZone t)
        {
            bool ignoreFlags = t.Action == TriggerZone.ActEndLevel || t.Action == TriggerZone.ActScriptedSeq;
            if (!ignoreFlags)
            {
                if (t.ReqFlags != 0 && (Flags & t.ReqFlags) != t.ReqFlags) return;
                if ((Flags & t.ExclFlags) != 0) return;
            }
            if (t.Action == TriggerZone.ActScriptedSeq)
            {
                if (Boss != null && !Boss.Defeated)
                {
                    if (_bossGuardCd <= 0f)
                    {
                        _bossGuardCd = 4f;
                        Notify("The IceBug still guards the launch pads. Destroy it first!");
                    }
                    return;
                }
                if (t.UseOnce) t.Fired = true;
                TriggerVictory();
                return;
            }
            if (t.UseOnce) t.Fired = true;
            Flags |= t.GiveFlags;
            switch (t.Action)
            {
                case TriggerZone.ActEndLevel:
                    EndLevelTransition(t);
                    break;
                case TriggerZone.ActBriefing:
                {
                    string text = Scripts.Msg(t.Msg);
                    if (string.IsNullOrEmpty(text)) text = t.Msg;
                    ShowBriefing(text);
                    break;
                }
                case TriggerZone.ActBindSpawn:
                {
                    Vector3 rp = t.Pos;
                    if (MathF.Abs(t.VecX) > 0.01f || MathF.Abs(t.VecZ) > 0.01f) rp = new Vector3(t.VecX, Map.PlayHeight, t.VecZ);
                    SpawnPoint = new Vector3(rp.X, Map.PlayHeight, rp.Z);
                    RespawnHeading = Player.Heading;
                    Player.RespawnPoint = SpawnPoint;
                    Player.RespawnHeading = RespawnHeading;
                    Notify("Spawn point updated.");
                    break;
                }
                case TriggerZone.ActUnlockItem:
                {
                    int itemId = (int)MathF.Round(t.MsgTime);
                    Unlock(itemId);
                    break;
                }
                case TriggerZone.ActGiveItem:
                    GiveItem(t.MiscInt);
                    break;
                case TriggerZone.ActGiveFlags:
                    break;
                case TriggerZone.ActPlaySound:
                    if (!string.IsNullOrEmpty(t.Msg)) Audio.Play(Assets.StripExt(t.Msg), 0.6f, 0.04f);
                    break;
                case TriggerZone.ActPlayMusic:
                {
                    // Original Trigger action 25: SoundHeader names /Sounds/Music/<key>.
                    string musicPath = Scripts.Sound(t.SoundHeader, t.SoundHeader);
                    string key = MusicKeyForPath(musicPath);
                    if (!string.IsNullOrEmpty(key)) Audio.PlayMusic(key);
                    break;
                }
                case TriggerZone.ActTeleportStart:
                {
                    // Original paired gate teleport: action 12 -> matching action 13
                    // destination trigger with the same trigLink. Remember the field pad
                    // so the action 13 pad can warp back to it after re-arming.
                    TriggerZone dest = null;
                    foreach (var other in Triggers)
                    {
                        if (other != t && other.Action == TriggerZone.ActTeleportEnd &&
                            t.TrigLink != 0 && other.TrigLink == t.TrigLink)
                        {
                            dest = other;
                            break;
                        }
                    }
                    if (dest != null)
                    {
                        _lastFieldTp = t;
                        _returnArmed = false;
                        StartLocalTeleport(dest);
                    }
                    break;
                }
                case TriggerZone.ActTeleportEnd:
                    // Return teleporter: an action 13 pad linked to the last action 12
                    // field transporter warps back once the ship has left and re-entered it.
                    if (_lastFieldTp != null && ReferenceEquals(t, _returnPad) && _returnArmed)
                    {
                        _returnArmed = false;
                        StartLocalTeleport(_lastFieldTp);
                    }
                    break;
                case TriggerZone.ActUberTrigger:
                    foreach (var other in Triggers)
                    {
                        if (other != t && other.Src != null && other.Src.Id == t.UberLink) other.Enabled = true;
                    }
                    break;
                // door/camera/audio triggers are skipped in this port
            }
        }

        public void GiveItem(int itemId)
        {
            var item = Items.Get(itemId);
            if (item == null) return;
            Unlock(itemId);
            if (item.IsPrimary)
            {
                for (int i = 0; i < 4; i++)
                {
                    if (Player.Primary[i] == 0 && PlayerController.IsAllowedSlot(i, Player.GunSlots))
                    {
                        Player.Primary[i] = itemId;
                        Player.PrimaryEnabled[i] = true;
                        Player.Owned.Add(itemId);
                        Player.RebuildMounts(this);
                        Notify("Received: " + item.Name + " (installed in slot " + (i + 1) + ").");
                        return;
                    }
                }
            }
            if (item.IsSecondary)
            {
                for (int i = 0; i < 3; i++)
                {
                    if (Player.Secondary[i].ItemId == itemId)
                    {
                        Player.Secondary[i].Ammo += 10;
                        Player.Owned.Add(itemId);
                        Notify("Received: " + item.Name + " (+10 rounds).");
                        return;
                    }
                }
                for (int i = 0; i < 3; i++)
                {
                    if (Player.Secondary[i].ItemId == 0)
                    {
                        Player.Secondary[i].ItemId = itemId;
                        Player.Secondary[i].Ammo = 10;
                        Player.SecondaryIdx = i;
                        Player.Owned.Add(itemId);
                        Notify("Received: " + item.Name + " (10 rounds).");
                        return;
                    }
                }
            }
            Player.Owned.Add(itemId);
            Notify("Received: " + item.Name + ".");
        }

        private void UpdateBays(float dt)
        {
            if (State != GameState.Playing || _dockingBay != null || _dockCooldown > 0f || Player.IsDead) return;
            foreach (var bay in Bays)
            {
                float dx = Player.Pos.X - bay.Pos.X, dz = Player.Pos.Z - bay.Pos.Z;
                if (dx * dx + dz * dz <= bay.Radius * bay.Radius)
                {
                    // Original repairBay: automatic suck-in, no key press or pad label.
                    _dockingBay = bay;
                    _dockTimer = 0f;
                    _dockFromPos = Player.Pos;
                    _dockFromHeading = Player.Heading;
                    Player.CurSpeed = 0f;
                    Player.Velocity = Vector3.Zero;
                    Audio.SetEngine(0f);
                    break;
                }
            }
        }

        private void UpdateDocking(float dt)
        {
            if (_dockingBay == null) return;
            _dockTimer += dt;
            float t = Mathf.Clamp(_dockTimer / DockAnimTime, 0f, 1f);
            float e = t * t * (3f - 2f * t);
            Vector3 target = new Vector3(_dockingBay.Pos.X, _dockingBay.DockShipY, _dockingBay.Pos.Z);
            Vector3 p = _dockFromPos.Lerp(target, e);
            Player.Pos = p;
            float dh = EnemyAI.DeltaAngle(_dockFromHeading, _dockingBay.BayRotation);
            Player.Heading = EnemyAI.Wrap360(_dockFromHeading + dh * e);
            Player.CurSpeed = 0f;
            Player.Velocity = Vector3.Zero;
            Player.UpdateVisuals(this, dt);
            if (t >= 1f)
            {
                var bay = _dockingBay;
                _dockingBay = null;
                DockAtBay(bay);
            }
        }

        private void DockAtBay(RepairBayPad bay)
        {
            Audio.StopMiningLoop();
            _currentBay = bay;
            _dockingBay = null;
            _dockTimer = 0f;
            _dockCooldown = 1f;
            State = GameState.RepairBay;
            Player.CurSpeed = 0f;
            Player.Velocity = Vector3.Zero;
            Player.Bank = 0f;
            LastBanked = Mathf.Floor(Player.Cargo);
            Stash += (int)LastBanked;
            Player.Cargo = 0f;

            float missingHull = Mathf.Max(0f, Player.MaxHull - Player.Hull);
            float missingShield = Mathf.Max(0f, Player.MaxShield - Player.Shield);
            LastRepairCost = 0f; // repairs are free at the bay, like the original station dock
            Player.RecomputeStats(this, true);
            // Original repairBay.suckin: ship position = bay map position + shipBayPosOffset
            // (ice bay at y18 -> docked ship at y23, its pad surface).
            Player.Pos = new Vector3(
                bay.Pos.X + bay.ShipPosOffset.X,
                bay.DockShipY,
                bay.Pos.Z + bay.ShipPosOffset.Z);
            Player.Heading = bay.BayRotation;
            Player.SyncDesiredHeading();
            UpdateCatwalkVisibility();
            _camSnap = true;
            BayNotice = "";
            BayNoticeTimer = 0f;
            BayUi.Open();
            RepairArmsEnter();
            Audio.Play("sounds/base/startup", 0.6f, 0.03f);
            Audio.Play("sounds/bay/menu", 0.5f);
            GD.Print($"[DarkOrbit] Docked. banked={LastBanked} stash={Stash} hull={Player.Hull}/{Player.MaxHull} shield={Player.Shield}/{Player.MaxShield}");
        }

        private void UpdateRepairBayFrame(float dt)
        {
            GameTime += dt;
            TimePlayed += dt;
            BayNoticeTimer -= dt;
            if (BayNoticeTimer <= 0f) BayNotice = "";
            UpdateRepairArms(dt);
            Player.UpdateVisuals(this, 0f);
            BayUi.UpdateBay(dt);
            UpdateCatwalkVisibility();
        }

        public void BaySay(string text, float seconds = 3f)
        {
            BayNotice = text;
            BayNoticeTimer = seconds;
        }

        public void LeaveRepairBay()
        {
            if (State != GameState.RepairBay) return;
            var bay = _currentBay;
            _dockingBay = null;
            _dockTimer = 0f;
            State = GameState.Playing;
            BayUi.Close();
            NameEntryReset();
            if (bay != null)
            {
                // Original repairBay shipLeavingOffset from the bay position at playHeight.
                float ox = Mathf.Clamp(bay.Pos.X + bay.LeaveOffsetXZ.X, 8f, Map.WorldWidth - 8f);
                float oz = Mathf.Clamp(bay.Pos.Z + bay.LeaveOffsetXZ.Y, 8f, Map.WorldHeight - 8f);
                // Raised station decks (BaseAlpha) leave the ship at deck flight
                // altitude through the same glide used over the deck.
                float leaveY = Mathf.Max(Map.PlayHeight, TransporterFlightYAt(ox, oz));
                Player.Pos = new Vector3(ox, leaveY, oz);
                Player.Heading = bay.BayRotation;
                Player.SyncDesiredHeading();
                Player.CurSpeed = 0f;
                Player.Velocity = Vector3.Zero;
            }
            _dockCooldown = 2.5f;
            _camSnap = true;
            RepairArmsExit();
            UpdateCatwalkVisibility();
            Audio.Play("sounds/base/hydraulic", 0.6f, 0.03f);
            SaveGame();
        }

        // ------------------------------------------------------------------ shop

        public int PriceOf(ItemDef item)
        {
            return item == null ? 0 : Mathf.RoundToInt(item.Cost);
        }

        public bool IsOwned(int itemId) => Player.Owned.Contains(itemId);

        public bool CanBuy(int itemId)
        {
            var item = Items.Get(itemId);
            if (item == null) return false;
            if (!Player.Unlocked.Contains(itemId)) return false;
            if (item.IsSecondary)
            {
                return IsOwned(itemId) ? Stash >= PriceOf(item) : Stash >= PriceOf(item);
            }
            if (IsOwned(itemId)) return false;
            return Stash >= PriceOf(item);
        }

        public bool BuyItem(int itemId)
        {
            var item = Items.Get(itemId);
            if (item == null || !Player.Unlocked.Contains(itemId)) return false;
            int price = PriceOf(item);
            if (item.IsSecondary)
            {
                if (Stash < price) { Audio.Play("sounds/bay/beep3", 0.5f); BaySay(Scripts.Text("bay/buysell/insufficient", "You do not have enough minerals to form this object")); return false; }
                Stash -= price;
                if (IsOwned(itemId))
                {
                    for (int i = 0; i < 3; i++)
                    {
                        if (Player.Secondary[i].ItemId == itemId)
                        {
                            Player.Secondary[i].Ammo += 10;
                            Player.SecondaryIdx = i;
                            Audio.Play("sounds/bay/beep", 0.55f);
                            BaySay("Loaded 10 rounds of " + item.Name + ".");
                            return true;
                        }
                    }
                }
                Player.Owned.Add(itemId);
                int slot = -1;
                for (int i = 0; i < 3; i++) if (Player.Secondary[i].ItemId == 0) { slot = i; break; }
                if (slot < 0) slot = Player.SecondaryIdx;
                Player.Secondary[slot].ItemId = itemId;
                Player.Secondary[slot].Ammo = 10;
                Player.SecondaryIdx = slot;
                Audio.Play("sounds/bay/beep", 0.55f);
                BaySay("Bought " + item.Name + " (10 rounds).");
                return true;
            }
            if (IsOwned(itemId)) return false;
            if (Stash < price) { Audio.Play("sounds/bay/beep3", 0.5f); BaySay(Scripts.Text("bay/buysell/insufficient", "You do not have enough minerals to form this object")); return false; }
            Stash -= price;
            Player.Owned.Add(itemId);
            if (item.IsCargo)
            {
                Player.CargoBonus += Mathf.RoundToInt(item.Res > 0f ? item.Res : 50f);
            }
            else if (item.IsPrimary)
            {
                for (int i = 0; i < 4; i++)
                {
                    if (Player.Primary[i] == 0 && PlayerController.IsAllowedSlot(i, Player.GunSlots))
                    {
                        Player.Primary[i] = itemId;
                        Player.PrimaryEnabled[i] = true;
                        break;
                    }
                }
                Player.RebuildMounts(this);
            }
            else if (item.IsShield)
            {
                Player.ShieldId = itemId;
                Player.RecomputeStats(this, false);
            }
            else if (item.IsEngine)
            {
                Player.EngineId = itemId;
                Player.RecomputeStats(this, false);
            }
            else if (item.IsHull)
            {
                Player.HullId = itemId;
                Player.RecomputeStats(this, false);
                Player.RebuildVisuals(this);
            }
            Audio.Play("sounds/bay/beep", 0.55f);
            BaySay("Bought " + item.Name + ".");
            return true;
        }

        public bool EquipPrimary(int slot, int itemId)
        {
            if (slot < 0 || slot > 3) return false;
            var item = Items.Get(itemId);
            if (item == null || !item.IsPrimary || !IsOwned(itemId)) return false;
            if (!PlayerController.IsAllowedSlot(slot, Player.GunSlots)) { Audio.Play("sounds/bay/beep3", 0.5f); BaySay("This hull has no mount for slot " + (slot + 1) + "."); return false; }
            Player.Primary[slot] = itemId;
            Player.PrimaryEnabled[slot] = true;
            Player.RebuildMounts(this);
            Audio.Play("sounds/bay/beep3", 0.5f);
            BaySay(item.Name + " installed in slot " + (slot + 1) + ".");
            return true;
        }

        public bool UnequipPrimary(int slot)
        {
            if (slot < 0 || slot > 3) return false;
            if (slot == 0) { Audio.Play("sounds/bay/beep3", 0.5f); BaySay("Slot 1 cannot be empty."); return false; }
            Player.Primary[slot] = 0;
            Player.RebuildMounts(this);
            Audio.Play("sounds/bay/beep", 0.5f);
            return true;
        }

        public bool EquipSecondary(int idx, int itemId)
        {
            if (idx < 0 || idx > 2) return false;
            var item = Items.Get(itemId);
            if (item == null || !item.IsSecondary || !IsOwned(itemId)) return false;
            if (Player.Secondary[idx].ItemId == itemId)
            {
                Player.SecondaryIdx = idx;
                Audio.Play("sounds/bay/beep3", 0.5f);
                BaySay(item.Name + " is already in secondary slot " + (idx + 1) + ".");
                return true;
            }
            for (int i = 0; i < 3; i++)
            {
                if (i != idx && Player.Secondary[i].ItemId == itemId)
                {
                    // swap the loaded launcher into the requested slot
                    var tmp = Player.Secondary[idx];
                    Player.Secondary[idx] = Player.Secondary[i];
                    Player.Secondary[i] = tmp;
                    Player.SecondaryIdx = idx;
                    Audio.Play("sounds/bay/beep3", 0.5f);
                    BaySay(item.Name + " moved to secondary slot " + (idx + 1) + ".");
                    return true;
                }
            }
            Player.Secondary[idx] = new SecondarySlotData { ItemId = itemId, Ammo = 0 };
            Player.SecondaryIdx = idx;
            Audio.Play("sounds/bay/beep3", 0.5f);
            BaySay(item.Name + " loaded in secondary slot " + (idx + 1) + ".");
            return true;
        }

        public bool EquipShield(int itemId)
        {
            var item = Items.Get(itemId);
            if (item == null || !item.IsShield || !IsOwned(itemId)) return false;
            if (itemId == 400) { Audio.Play("sounds/bay/beep3", 0.5f); BaySay("The empty shield mount cannot be installed."); return false; }
            Player.ShieldId = itemId;
            Player.RecomputeStats(this, false);
            Audio.Play("sounds/bay/beep3", 0.5f);
            BaySay(item.Name + " installed.");
            return true;
        }

        public bool EquipEngine(int itemId)
        {
            var item = Items.Get(itemId);
            if (item == null || !item.IsEngine || !IsOwned(itemId)) return false;
            Player.EngineId = itemId;
            Player.RecomputeStats(this, false);
            Audio.Play("sounds/bay/beep3", 0.5f);
            BaySay(item.Name + " installed.");
            return true;
        }

        public bool EquipHull(int itemId)
        {
            var item = Items.Get(itemId);
            if (item == null || !item.IsHull || !IsOwned(itemId)) return false;
            Player.HullId = itemId;
            Player.RecomputeStats(this, false);
            Player.RebuildVisuals(this);
            Audio.Play("sounds/bay/beep3", 0.5f);
            BaySay(item.Name + " installed.");
            return true;
        }

        /// <summary>True when an owned item is currently installed on the player ship.</summary>
        public bool IsEquipped(int itemId)
        {
            var item = Items.Get(itemId);
            var p = Player;
            if (item == null || p == null) return false;
            if (item.IsPrimary) return p.Primary[0] == itemId || p.Primary[1] == itemId || p.Primary[2] == itemId || p.Primary[3] == itemId;
            if (item.IsSecondary) return p.Secondary[0].ItemId == itemId || p.Secondary[1].ItemId == itemId || p.Secondary[2].ItemId == itemId;
            if (item.IsHull) return p.HullId == itemId;
            if (item.IsEngine) return p.EngineId == itemId;
            if (item.IsShield) return p.ShieldId == itemId;
            return false;
        }

        /// <summary>Reclaim: sells one unequipped owned item back for half its build cost.</summary>
        public bool SellItem(int itemId)
        {
            var item = Items.Get(itemId);
            if (item == null || !IsOwned(itemId)) { Audio.Play("sounds/bay/beep3", 0.5f); BaySay("Only owned items can be reclaimed."); return false; }
            if (IsEquipped(itemId)) { Audio.Play("sounds/bay/beep3", 0.5f); BaySay("Unequip " + item.Name + " before you reclaim it."); return false; }
            if (item.IsCargo)
            {
                Player.CargoBonus = Mathf.Max(0, Player.CargoBonus - Mathf.RoundToInt(item.Res > 0f ? item.Res : 50f));
            }
            Player.Owned.Remove(itemId);
            int refund = Mathf.Max(1, Mathf.FloorToInt(PriceOf(item) * 0.5f));
            Stash += refund;
            Audio.Play("sounds/bay/beep", 0.55f);
            BaySay("Reclaimed " + item.Name + " for " + refund + " Malidium.");
            return true;
        }

        // ------------------------------------------------------------------ fx

        public void ExplosionFx(Vector3 pos, float size, float life = 0.7f)
        {
            // Original fx_explosion: 16-frame 4x4 sprite sheets (exp1/exp2/exp3 image x alpha
            // merged as *_fire.png) for the orange-yellow multi-stage fireball, with an
            // ignition flash, a delayed outer fireball roll, flying embers and the original
            // warm point light 255,225,0 that fades with the blast.
            string atlasName = size >= 9f ? "art/effects/exp3_fire" : size >= 4.5f ? "art/effects/exp2_fire" : "art/effects/exp1_fire";
            Texture2D atlas = Assets.Texture(atlasName) ?? Assets.Texture("art/effects/exp1_fire");
            Vector3 origin = pos + new Vector3(0f, 1.2f, 0f);
            if (Player != null && size >= 4f)
            {
                float dist = MathF.Sqrt((pos.X - Player.Pos.X) * (pos.X - Player.Pos.X) + (pos.Z - Player.Pos.Z) * (pos.Z - Player.Pos.Z));
                float att = Mathf.Clamp(1f - dist / 140f, 0f, 1f);
                if (att > 0.02f)
                    TriggerRumble(0.18f * att, Mathf.Clamp(size / 14f, 0f, 1f) * 0.75f * att, 0.18f + 0.12f * att);
            }
            float baseScale = size * 2.2f;
            bool big = size >= 4.5f;
            int activeLights = 0;
            foreach (var fi in _fx) if (fi.Light != null) activeLights++;
            bool withLight = big && activeLights < 6;
            if (atlas != null)
            {
                var mat = SpriteSheetMat(atlas, Colors.White);
                var core = new MeshInstance3D
                {
                    Name = "ExplosionCore",
                    Mesh = new QuadMesh { Size = new Vector2(1f, 1f) },
                    MaterialOverride = mat,
                    Position = origin,
                    Scale = Vector3.One * (baseScale * 0.4f),
                    CastShadow = GeometryInstance3D.ShadowCastingSetting.Off,
                };
                FxRoot.AddChild(core);
                OmniLight3D light = null;
                if (withLight)
                {
                    light = new OmniLight3D
                    {
                        Name = "ExplosionLight",
                        LightColor = new Color(1f, 0.88f, 0f),
                        LightEnergy = 3.2f + size * 0.28f,
                        OmniRange = size * 9f + 10f,
                        OmniAttenuation = 1.2f,
                        ShadowEnabled = false,
                    };
                    core.AddChild(light);
                }
                _fx.Add(new FxItem
                {
                    Node = core, Mat = mat, Age = 0f, Life = Mathf.Max(0.12f, life), BaseScale = baseScale, Grow = 0.65f,
                    Color = Colors.White, Alpha = 1f, Explosion = true, Sheet = true, SheetFrames = 16,
                    Light = light, LightBase = light != null ? light.LightEnergy : 0f,
                });
                if (big)
                {
                    // Secondary delayed outer fireball: rolls and expands slower for depth.
                    var mat2 = SpriteSheetMat(atlas, new Color(1f, 0.72f, 0.36f, 1f));
                    var outer = new MeshInstance3D
                    {
                        Name = "ExplosionOuter",
                        Mesh = new QuadMesh { Size = new Vector2(1f, 1f) },
                        MaterialOverride = mat2,
                        Position = origin + new Vector3(0f, 0.2f, 0f),
                        Scale = Vector3.One * 0.01f,
                        CastShadow = GeometryInstance3D.ShadowCastingSetting.Off,
                        Visible = false,
                    };
                    FxRoot.AddChild(outer);
                    _fx.Add(new FxItem
                    {
                        Node = outer, Mat = mat2, Age = 0f, Life = Mathf.Max(0.18f, life * 1.18f), Delay = 0.06f,
                        BaseScale = baseScale * 1.16f, Grow = 0.9f, Color = new Color(1f, 0.72f, 0.36f), Alpha = 0.92f,
                        Explosion = true, Sheet = true, SheetFrames = 16,
                    });
                    // Glowing embers thrown out of the fireball.
                    var sparkTex = Assets.Texture("art/effects/spark_image");
                    for (int i = 0; i < 6; i++)
                    {
                        var emat = Models.Mat(sparkTex, new Color(1f, 0.72f, 0.25f, 0.9f), 1f, true, true, false, true, false);
                        emat.BlendMode = BaseMaterial3D.BlendModeEnum.Add;
                        float es = Mathf.Clamp(size * 0.16f, 0.55f, 2.4f);
                        var sp = new MeshInstance3D
                        {
                            Name = "ExplosionEmber",
                            Mesh = new QuadMesh { Size = new Vector2(0.9f * es, 0.9f * es) },
                            MaterialOverride = emat,
                            Position = origin,
                            CastShadow = GeometryInstance3D.ShadowCastingSetting.Off,
                        };
                        FxRoot.AddChild(sp);
                        float ang = GD.Randf() * Mathf.Tau;
                        float spd = (6f + GD.Randf() * 10f) * Mathf.Clamp(size / 6f, 0.6f, 2.2f);
                        _fx.Add(new FxItem
                        {
                            Node = sp, Mat = emat, Age = 0f, Life = 0.35f + GD.Randf() * 0.35f,
                            Color = new Color(1f, 0.7f, 0.25f), Alpha = 0.9f, Tumble = true,
                            Vel = new Vector3(Mathf.Cos(ang) * spd, 2f + GD.Randf() * 7f, Mathf.Sin(ang) * spd),
                            Spin = new Vector3(GD.Randf() * 360f, GD.Randf() * 360f, 0f), Gravity = 10f, Drag = 1.6f,
                        });
                    }
                    // Multi-puff orange-yellow fireball lobes: staggered smaller
                    // sprite-sheet rolls around the core give the blast a fuller
                    // multi-stage silhouette, matching fx_explosion's clustered puffs.
                    Color[] puffCols =
                    {
                        new Color(1f, 0.86f, 0.38f, 1f), new Color(1f, 0.60f, 0.18f, 1f),
                        new Color(1f, 0.76f, 0.26f, 1f),
                    };
                    for (int i = 0; i < puffCols.Length; i++)
                    {
                        Color pc = puffCols[i];
                        var pmat = SpriteSheetMat(atlas, pc);
                        float ang = i * Mathf.Tau / puffCols.Length + GD.Randf() * 0.6f;
                        float rad = size * (0.35f + 0.12f * i);
                        Vector3 poff = new Vector3(Mathf.Cos(ang) * rad, (GD.Randf() - 0.35f) * size * 0.25f, Mathf.Sin(ang) * rad);
                        var puff = new MeshInstance3D
                        {
                            Name = "ExplosionPuff" + i,
                            Mesh = new QuadMesh { Size = new Vector2(1f, 1f) },
                            MaterialOverride = pmat,
                            Position = origin + poff,
                            Scale = Vector3.One * 0.01f,
                            CastShadow = GeometryInstance3D.ShadowCastingSetting.Off,
                            Visible = false,
                        };
                        FxRoot.AddChild(puff);
                        _fx.Add(new FxItem
                        {
                            Node = puff, Mat = pmat, Age = 0f, Life = Mathf.Max(0.16f, life * (0.82f + 0.06f * i)),
                            Delay = 0.025f + 0.03f * i, BaseScale = baseScale * (0.72f - 0.08f * i),
                            Grow = 0.95f, Color = pc, Alpha = 0.95f, Explosion = true, Sheet = true, SheetFrames = 16,
                        });
                    }
                }
            }
            // Ignition flash frame (original flash texture) at the centre of the blast.
            var flashTex = Assets.Texture("art/effects/flash");
            if (big && flashTex != null)
            {
                var fmat = Models.Mat(flashTex, new Color(1f, 0.97f, 0.86f, 1f), 1f, true, true, true, true, false);
                fmat.BlendMode = BaseMaterial3D.BlendModeEnum.Add;
                fmat.BillboardKeepScale = true;
                var flash = new MeshInstance3D
                {
                    Name = "ExplosionFlash",
                    Mesh = new QuadMesh { Size = new Vector2(1f, 1f) },
                    MaterialOverride = fmat,
                    Position = origin,
                    Scale = Vector3.One * (baseScale * 0.55f),
                    CastShadow = GeometryInstance3D.ShadowCastingSetting.Off,
                };
                FxRoot.AddChild(flash);
                _fx.Add(new FxItem
                {
                    Node = flash, Mat = fmat, Age = 0f, Life = Mathf.Max(0.09f, life * 0.3f), BaseScale = baseScale * 1.4f,
                    Grow = 0.4f, Color = new Color(1f, 0.97f, 0.86f), Alpha = 1f, Explosion = true, Flash = true,
                });
            }
        }

        /// <summary>Billboard material that samples one 4x4 frame of an explosion sprite sheet.</summary>
        private static StandardMaterial3D SpriteSheetMat(Texture2D atlas, Color tint)
        {
            var m = Models.Mat(atlas, tint, 1f, true, true, true, true, false);
            m.BlendMode = BaseMaterial3D.BlendModeEnum.Add;
            m.BillboardKeepScale = true;
            m.Uv1Scale = new Vector3(0.25f, 0.25f, 1f);
            m.TextureFilter = BaseMaterial3D.TextureFilterEnum.LinearWithMipmaps;
            return m;
        }

        /// <summary>Short bright spark flash on weapon impacts (original fx_Spark).</summary>
        public void SparkFx(Vector3 pos, Color? tint = null, float size = 1f)
        {
            Color col = tint ?? new Color(1f, 0.88f, 0.55f);
            var mat = Models.Flat(new Color(col.R, col.G, col.B, 0.95f), true, true);
            mat.BlendMode = BaseMaterial3D.BlendModeEnum.Add;
            var node = new Node3D { Name = "Spark", Position = pos + new Vector3(0f, 1.0f, 0f) };
            FxRoot.AddChild(node);
            for (int i = 0; i < 5; i++)
            {
                float a = i * 72f * Mathf.Pi / 180f;
                Vector3 off = new Vector3(Mathf.Cos(a), 0.15f + (i % 2) * 0.2f, Mathf.Sin(a)) * (1.1f * size);
                var sp = Models.Sphere(node, 0.24f * size, off, mat);
                sp.Scale = new Vector3(1.2f, 0.5f, 1.8f);
            }
            _fx.Add(new FxItem { Node = node, Mat = mat, Age = 0f, Life = 0.16f, BaseScale = 1f, Grow = 1.8f, Color = col, Alpha = 0.95f, Explosion = true });
        }

        /// <summary>
        /// fx_lightning: jagged crackling electric arc from a to b.  Several additive
        /// zig-zag strands (wide blue outer arcs plus a white-hot core) that refresh
        /// quickly, so an EHider shock reads as visible lightning.
        /// </summary>
        public void SpawnLightning(Vector3 a, Vector3 b, Color color, float life = 0.09f, float thickness = 0.34f, float jag = 1.6f)
        {
            Vector3 d = b - a;
            float len = d.Length();
            if (len < 0.2f) return;
            Vector3 fwd = d / len;
            Vector3 up = Mathf.Abs(fwd.Y) > 0.95f ? Vector3.Right : Vector3.Up;
            Vector3 side = fwd.Cross(up).Normalized();
            Vector3 side2 = fwd.Cross(side).Normalized();
            var root = new Node3D { Name = "Lightning", Position = a };
            FxRoot.AddChild(root);
            // One shared additive material for every strand and flash so the whole
            // arc fades and frees together.
            var mat = Models.Mat(null, new Color(color.R, color.G, color.B, 0.95f), 1f, true, true, true, false, false);
            mat.BlendMode = BaseMaterial3D.BlendModeEnum.Add;
            const int segs = 8;
            Vector3 prevMain = Vector3.Zero, prevA = Vector3.Zero, prevB = Vector3.Zero, prevCore = Vector3.Zero;
            for (int i = 1; i <= segs; i++)
            {
                float t = i / (float)segs;
                Vector3 mid = fwd * (len * t);
                if (i < segs)
                {
                    float fade = Mathf.Sin(t * Mathf.Pi);
                    mid += side * ((GD.Randf() - 0.5f) * 2f * jag * fade) + side2 * ((GD.Randf() - 0.5f) * 2f * jag * fade);
                }
                AddArcSeg(root, prevMain, mid, thickness, mat);
                AddArcSeg(root, prevCore, mid, thickness * 0.36f, mat);
                Vector3 amp = side * (jag * 1.8f * Mathf.Sin(t * Mathf.Pi)) + side2 * ((GD.Randf() - 0.5f) * jag);
                Vector3 a2 = mid + amp * (i < segs ? 1f : 0f);
                Vector3 b2 = mid - amp * (i < segs ? 1f : 0f);
                AddArcSeg(root, prevA, a2, thickness * 0.5f, mat);
                AddArcSeg(root, prevB, b2, thickness * 0.5f, mat);
                prevMain = mid; prevA = a2; prevB = b2; prevCore = mid;
            }
            // Bright impact flashes at the mouth and on the ship shield.
            Models.Sphere(root, thickness * 1.7f, Vector3.Zero, mat);
            Models.Sphere(root, thickness * 2.2f, b - a, mat);
            _fx.Add(new FxItem { Node = root, Mat = mat, Age = 0f, Life = Mathf.Max(0.03f, life), Color = color, Alpha = 0.95f });
        }

        /// <summary>
        /// Adds one lightning segment as a child of root (positioned at the arc start).
        /// The segment transform is local to root: never use global LookAt helpers here,
        /// because they would move the box to world-space coordinates near the origin.
        /// </summary>
        private static void AddArcSeg(Node3D root, Vector3 p0, Vector3 p1, float thick, Material mat)
        {
            Vector3 d = p1 - p0;
            float l = d.Length();
            if (l < 0.05f) return;
            Vector3 dn = d / l;
            Vector3 up = Mathf.Abs(dn.Y) > 0.95f ? Vector3.Right : Vector3.Up;
            var basis = Basis.LookingAt(dn, up);
            var mi = new MeshInstance3D
            {
                Mesh = new BoxMesh { Size = new Vector3(thick, thick, l) },
                MaterialOverride = mat,
                Transform = new Transform3D(basis, (p0 + p1) * 0.5f),
            };
            root.AddChild(mi);
        }

        public void SpawnBeam(Vector3 a, Vector3 b, Color color, float life = 0.08f, float thickness = 0.42f)
        {
            Vector3 d = b - a;
            float len = d.Length();
            if (len < 0.1f) return;
            var mat = Models.Flat(new Color(color.R, color.G, color.B, 0.9f), true, true);
            mat.BlendMode = BaseMaterial3D.BlendModeEnum.Add;
            var mi = new MeshInstance3D { Name = "Beam", Mesh = new BoxMesh { Size = new Vector3(thickness, thickness, 1f) }, MaterialOverride = mat };
            FxRoot.AddChild(mi);
            mi.Scale = new Vector3(1f, 1f, len);
            mi.LookAtFromPosition((a + b) * 0.5f, b, Vector3.Up);
            _fx.Add(new FxItem { Node = mi, Mat = mat, Age = 0f, Life = Mathf.Max(0.03f, life), BaseScale = len, Color = color, Alpha = 0.9f });
        }

        /// <summary>fx_explosion debris: tumbling armor chunks thrown out from an enemy blast.</summary>
        public void DebrisFx(Vector3 pos, float size, int count = 5)
        {
            // Dark gunmetal / scorched armour chitin, matching the charred debris of
            // the 2001 fx_explosion: low-key albedo with a faint rim emission so the
            // tumbling chunks stay readable against the dark canyon terrain.
            Color[] tints = { new Color(0.40f, 0.44f, 0.52f), new Color(0.47f, 0.39f, 0.34f), new Color(0.54f, 0.43f, 0.27f) };
            for (int i = 0; i < count; i++)
            {
                string rel = "debris" + (1 + i % 3);
                var mesh = Assets.ObjMesh(rel);
                Color tint = tints[i % tints.Length];
                var mat = Models.Mat(null, tint, 0.38f, false, true, true);
                mat.Metallic = 0.65f;
                mat.MetallicSpecular = 0.75f;
                mat.EmissionEnabled = true;
                mat.Emission = tint * 0.7f;
                mat.EmissionEnergyMultiplier = 0.30f;
                float sc = Mathf.Clamp(size * 0.14f, 0.55f, 2.2f) * (0.7f + GD.Randf() * 0.7f);
                var node = new Node3D
                {
                    Name = "Debris",
                    Position = pos + new Vector3((GD.Randf() - 0.5f) * size * 0.5f, 0.6f + GD.Randf() * size * 0.3f, (GD.Randf() - 0.5f) * size * 0.5f),
                    RotationDegrees = new Vector3(GD.Randf() * 360f, GD.Randf() * 360f, GD.Randf() * 360f),
                };
                FxRoot.AddChild(node);
                if (mesh != null)
                    node.AddChild(new MeshInstance3D { Mesh = mesh, MaterialOverride = mat, Scale = Vector3.One * sc });
                else
                    node.AddChild(new MeshInstance3D { Mesh = new BoxMesh { Size = Vector3.One * sc }, MaterialOverride = mat });
                float ang = GD.Randf() * Mathf.Tau;
                float sp = 7f + GD.Randf() * size * 1.4f;
                var vel = new Vector3(Mathf.Cos(ang) * sp, 3f + GD.Randf() * 10f, Mathf.Sin(ang) * sp);
                var spin = new Vector3((GD.Randf() - 0.5f) * 11f, (GD.Randf() - 0.5f) * 11f, (GD.Randf() - 0.5f) * 11f);
                _fx.Add(new FxItem
                {
                    Node = node, Mat = mat, Age = 0f, Life = 2.2f + GD.Randf() * 1.4f, Tumble = true,
                    Vel = vel, Spin = spin, Gravity = 20f, Drag = 0.2f, Color = tint, Alpha = 0.95f, BaseScale = sc,
                });
            }
        }

        /// <summary>Scattered Malidium ore crystals bursting from a destroyed enemy.</summary>
        public void MalidiumBurstFx(Vector3 pos, int count = 4)
        {
            // Gem-like ore chunks: the real crystal.wt mesh at collectible size,
            // with natural teal shading, a faint self-glow and no additive + halo.
            Color[] cols =
            {
                new Color(0.16f, 0.62f, 0.54f), new Color(0.20f, 0.52f, 0.64f),
                new Color(0.28f, 0.66f, 0.52f),
            };
            for (int i = 0; i < count; i++)
            {
                var mesh = Assets.ObjMesh("crystal");
                Color col = cols[i % cols.Length];
                var mat = Models.Mat(null, col, 0.24f, false, true, true, false, false, col);
                mat.Metallic = 0.12f;
                mat.MetallicSpecular = 0.35f;
                mat.EmissionEnabled = true;
                mat.Emission = col;
                mat.EmissionEnergyMultiplier = 0.38f;
                var node = new Node3D
                {
                    Name = "MalidiumCrystal",
                    Position = pos + new Vector3((GD.Randf() - 0.5f) * 4.2f, 0.8f + GD.Randf() * 1.2f, (GD.Randf() - 0.5f) * 4.2f),
                    RotationDegrees = new Vector3((GD.Randf() - 0.5f) * 50f, GD.Randf() * 360f, (GD.Randf() - 0.5f) * 50f),
                };
                FxRoot.AddChild(node);
                float sc = 0.17f + GD.Randf() * 0.16f;
                if (mesh != null)
                    node.AddChild(new MeshInstance3D { Mesh = mesh, MaterialOverride = mat, Scale = new Vector3(sc, sc * (0.85f + GD.Randf() * 0.35f), sc) });
                else
                    node.AddChild(new MeshInstance3D { Mesh = new PrismMesh { Size = new Vector3(0.34f, 0.72f, 0.34f) }, MaterialOverride = mat });
                float ang = GD.Randf() * Mathf.Tau;
                float sp = 4f + GD.Randf() * 5f;
                _fx.Add(new FxItem
                {
                    Node = node, Mat = mat, Age = 0f, Life = 2.4f + GD.Randf() * 1.2f, Crystal = true,
                    Vel = new Vector3(Mathf.Cos(ang) * sp, 6f + GD.Randf() * 5f, Mathf.Sin(ang) * sp),
                    Spin = new Vector3(90f + GD.Randf() * 160f, 120f + GD.Randf() * 200f, 90f + GD.Randf() * 160f),
                    Gravity = 14f, Drag = 0.38f, Color = col, Alpha = 1f, BaseScale = 1f,
                });
            }
        }

        public void SpawnRing(Vector3 pos, float radius, Color color, float life)
        {
            var mat = Models.Flat(new Color(color.R, color.G, color.B, 0.7f), true, true);
            mat.BlendMode = BaseMaterial3D.BlendModeEnum.Add;
            var node = new Node3D { Name = "Ring", Position = pos + new Vector3(0f, 0.6f, 0f) };
            FxRoot.AddChild(node);
            Models.Part(node, new CylinderMesh { TopRadius = 1f, BottomRadius = 1f, Height = 0.06f, RadialSegments = 24, Rings = 1 }, Vector3.Zero, mat);
            node.Scale = new Vector3(2f, 1f, 2f);
            _fx.Add(new FxItem { Node = node, Mat = mat, Age = 0f, Life = Mathf.Max(0.1f, life), Color = color, Alpha = 0.7f, Ring = true, RingRadius = radius });
        }

        private void UpdateFx(float dt)
        {
            for (int i = _fx.Count - 1; i >= 0; i--)
            {
                var f = _fx[i];
                if (f.Node == null || !IsInstanceValid(f.Node))
                {
                    _fx.RemoveAt(i);
                    continue;
                }
                f.Age += dt;
                if (f.Age >= f.Life)
                {
                    f.Node.QueueFree();
                    _fx.RemoveAt(i);
                    continue;
                }
                float localAge = f.Age - f.Delay;
                if (localAge < 0f)
                {
                    if (f.Node.Visible) f.Node.Visible = false;
                    continue;
                }
                if (f.Delay > 0f && !f.Node.Visible) f.Node.Visible = true;
                float t = Mathf.Clamp(localAge / Mathf.Max(0.01f, f.Life - f.Delay), 0f, 1f);
                if (f.Light != null && GodotObject.IsInstanceValid(f.Light))
                    f.Light.LightEnergy = f.LightBase * Mathf.Pow(1f - t, 2f);
                if (f.Sheet && f.Mat != null)
                {
                    // Advance through the 4x4 sprite sheet frames over the effect lifetime.
                    int frame = Mathf.Clamp((int)(t * f.SheetFrames), 0, f.SheetFrames - 1);
                    int cols = Mathf.Max(1, (int)f.SheetCols);
                    int rows = Mathf.Max(1, (int)f.SheetRows);
                    int col = frame % cols;
                    int row = (frame / cols) % rows;
                    f.Mat.Uv1Offset = new Vector3(col / (float)cols, row / (float)rows, 0f);
                }
                if (f.Tumble || f.Crystal)
                {
                    // Ballistic debris / Malidium crystals: fly out, tumble, fall,
                    // bounce with damping on the terrain and fade.
                    f.Vel = new Vector3(f.Vel.X * (1f - f.Drag * dt), f.Vel.Y - f.Gravity * dt, f.Vel.Z * (1f - f.Drag * dt));
                    Vector3 np = f.Node.Position + f.Vel * dt;
                    float ground = Map != null ? Map.Ground(np.X, np.Z) : -9999f;
                    if (ground > -9000f)
                    {
                        float floorY = ground + (f.Crystal ? 0.35f : 0.45f);
                        if (np.Y < floorY)
                        {
                            np.Y = floorY;
                            if (f.Vel.Y < 0f)
                            {
                                float bounce = f.Crystal ? 0.42f : 0.34f;
                                f.Vel = new Vector3(f.Vel.X * 0.62f, -f.Vel.Y * bounce, f.Vel.Z * 0.62f);
                                if (f.Vel.Y < 1.2f)
                                    f.Vel = new Vector3(f.Vel.X * 0.72f, 0f, f.Vel.Z * 0.72f);
                                f.Spin *= 0.55f;
                            }
                        }
                    }
                    f.Node.Position = np;
                    f.Node.RotateX(f.Spin.X * dt);
                    f.Node.RotateY(f.Spin.Y * dt);
                    f.Node.RotateZ(f.Spin.Z * dt);
                    if (f.Crystal)
                    {
                        float cs = f.BaseScale * (1f - 0.12f * t);
                        f.Node.Scale = new Vector3(cs, cs, cs);
                    }
                    if (f.Mat != null)
                    {
                        float a = f.Alpha * Mathf.Clamp((1f - t) * 2.4f, 0f, 1f) * Mathf.Clamp(t / 0.05f, 0f, 1f);
                        f.Mat.AlbedoColor = new Color(f.Color.R, f.Color.G, f.Color.B, a);
                    }
                    continue;
                }
                if (f.Ring)
                {
                    float s = Mathf.Lerp(2f, f.RingRadius, Mathf.Sqrt(t));
                    f.Node.Scale = new Vector3(s, 1f, s);
                }
                else if (f.Explosion)
                {
                    float s = f.Flash
                        ? f.BaseScale * (0.55f + 0.45f * t)
                        : f.BaseScale * (0.45f + f.Grow * Mathf.Min(1f, t * 1.7f));
                    f.Node.Scale = new Vector3(s, s, s);
                }
                if (f.Mat != null)
                {
                    float a;
                    if (f.Explosion)
                    {
                        a = f.Flash
                            ? (1f - t) * (1f - t) * 0.95f
                            : (t < 0.12f ? t / 0.12f : 1f) * (1f - t) * 0.98f;
                        a *= f.Alpha;
                    }
                    else a = f.Alpha * (1f - t);
                    f.Mat.AlbedoColor = new Color(f.Color.R, f.Color.G, f.Color.B, Mathf.Clamp(a, 0f, 1f));
                }
            }
        }

        private void UpdateDelayedFx(float dt)
        {
            for (int i = _delayedFx.Count - 1; i >= 0; i--)
            {
                var d = _delayedFx[i];
                if (GameTime >= d.Time)
                {
                    ExplosionFx(d.Pos, d.Size, 0.8f);
                    Audio.PlayAny(ExplosionSounds, 0.55f, 0.05f);
                    _delayedFx.RemoveAt(i);
                }
            }
        }

        public void QueueExplosion(Vector3 pos, float size, float delay)
        {
            _delayedFx.Add((GameTime + Mathf.Max(0.01f, delay), pos, size));
        }

        // ------------------------------------------------------------------ kill / death callbacks

        public void OnEnemyKilled(EnemyAI e)
        {
            switch (e.KillCategory)
            {
                case 0: KillsFighter++; break;
                case 1: KillsBonker++; break;
                case 2: KillsHider++; break;
                default: KillsTurret++; break;
            }
            TotalKills++;
            float size = e.IsBossVariant ? 16f : Mathf.Clamp(e.Radius * 2.1f, 4.5f, 11f);
            ExplosionFx(e.Pos, size, 0.75f);
            ExplosionFx(e.Pos + new Vector3((GD.Randf() - 0.5f) * e.Radius, 0.5f, (GD.Randf() - 0.5f) * e.Radius), size * 0.6f, 0.55f);
            // fx_explosion debris chunks and scattered Malidium ore crystals.
            DebrisFx(e.Pos, size, e.IsBossVariant ? 16 : (e.Kind == EnemyKind.Bonker ? 10 : 8));
            MalidiumBurstFx(e.Pos + new Vector3(0f, 1.2f, 0f), e.IsBossVariant ? 9 : 3 + (e.Tier > 1 ? 2 : 0));
            if (e.IsBossVariant)
            {
                for (int k = 0; k < 5; k++)
                    QueueExplosion(e.Pos + new Vector3((GD.Randf() - 0.5f) * 16f, 0f, (GD.Randf() - 0.5f) * 16f), 8f + GD.Randf() * 6f, 0.15f + k * 0.16f);
                Shake = Mathf.Max(Shake, 1.2f);
            }
            else
            {
                Shake = Mathf.Max(Shake, 0.22f + e.Radius * 0.015f);
            }
            // Original nme.DropStuff: roll the Drops list in order and spawn at most one
            // collectible object in the world at the enemy position.
            if (e.Def != null && Player != null)
            {
                foreach (var kv in e.Def.Drops)
                {
                    if (GD.Randf() < kv.Value)
                    {
                        SpawnEnemyDrop(kv.Key, e.Pos);
                        break;
                    }
                }
            }
            string s1 = e.Def != null ? e.Def.Sound("die") : null;
            if (!string.IsNullOrEmpty(s1)) Audio.PlayAt(s1, e.Pos, Player.Pos, 1f, 0f);
            // Multi-layered explosion SFX: two random explosion1..5 samples at slightly
            // different pitches, matching fx_explosion's double blast.
            Audio.PlayAt(ExplosionSounds[(int)(GD.Randf() * ExplosionSounds.Length) % ExplosionSounds.Length], e.Pos, Player.Pos, 1f, 0f);
            Audio.PlayAt(ExplosionSounds[(int)(GD.Randf() * ExplosionSounds.Length) % ExplosionSounds.Length], e.Pos + new Vector3(1.5f, 0f, -1.5f), Player.Pos, 0.6f, 0.08f);
        }

        private void SpawnEnemyDrop(string name, Vector3 pos)
        {
            if (string.IsNullOrEmpty(name)) return;
            if (name == "DroppedRes")
            {
                // Original drops DroppedRes as a mineable ground resource patch at the kill point.
                var o = new MapObject
                {
                    Name = "DroppedRes",
                    Position = new Vector3(pos.X, Map.PlayHeight, pos.Z),
                    Rotation = new Vector3(0f, GD.Randf() * 360f, 0f),
                };
                o.Data["itemDescriptor"] = "DroppedRes";
                Resources.Add(new GroundResourceNode(this, o));
                return;
            }
            DroppedPickups.Add(new DroppedPickup(this, name, pos));
        }

        private void UpdateDroppedPickups(float dt)
        {
            for (int i = DroppedPickups.Count - 1; i >= 0; i--)
            {
                var d = DroppedPickups[i];
                if (d.Collected) { DroppedPickups.RemoveAt(i); continue; }
                d.Update(this, dt);
                if (d.Collected) DroppedPickups.RemoveAt(i);
            }
        }

        /// <summary>Applies an enemy drop item (HealthPower1..3, EnergyPower1..3, ShieldPower1..3, FusionDrop, Techno2...).</summary>
        public void ApplyPowerup(string name)
        {
            if (string.IsNullOrEmpty(name) || Player == null) return;
            float amt = name.EndsWith("1") ? 1f : name.EndsWith("2") ? 2f : 3f;
            if (name.StartsWith("HealthPower"))
            {
                float heal = amt == 1f ? 35f : amt == 2f ? 70f : 120f;
                Player.Hull = Mathf.Min(Player.MaxHull, Player.Hull + heal);
                Notify("Hull power-up (+" + heal.ToString("0") + " hull).");
            }
            else if (name.StartsWith("EnergyPower"))
            {
                float e = amt == 1f ? 100f : amt == 2f ? 200f : 400f;
                Player.Mana = Mathf.Min(Player.MaxMana, Player.Mana + e);
                Notify("Energy power-up (+" + e.ToString("0") + " energy).");
            }
            else if (name.StartsWith("ShieldPower"))
            {
                float sh = amt == 1f ? 30f : amt == 2f ? 60f : 120f;
                Player.Shield = Mathf.Min(Player.MaxShield, Player.Shield + sh);
                Notify("Shield power-up (+" + sh.ToString("0") + " shield).");
            }
            else if (name == "FusionDrop")
            {
                Unlock(102);
                Notify("Fusion beam blueprint recovered!");
            }
            else if (name.StartsWith("Techno"))
            {
                Stash += 150;
                Notify("Techno artifact recovered (+150 Malidium).");
            }
        }

        public void SpawnMinion(string desc, Vector3 pos, float hpMult, float dmgMult)
        {
            var def = Scripts.Obj(desc);
            if (def == null || !IsEnemyDesc(desc, out var kind, out int tier)) return;
            var fake = new MapObject { Name = desc, Position = new Vector3(pos.X, Map.PlayHeight, pos.Z), Rotation = new Vector3(0f, Player.Heading + 180f, 0f) };
            fake.Data["itemDescriptor"] = desc;
            float resMult = Level.ResScaler * Difficulty.ResScaler;
            var e = new EnemyAI { Name = "Enemy_" + desc };
            EntityRoot.AddChild(e);
            e.Setup(this, fake, def, kind, tier, hpMult, dmgMult, resMult);
            Enemies.Add(e);
        }

        public void OnBossDefeated()
        {
            BossDefeated = true;
            TotalKills++;
            Stash += 1000;
            Vector3 bp = Boss != null ? Boss.Pos : Player.Pos;
            for (int k = 0; k < 10; k++)
                QueueExplosion(bp + new Vector3((GD.Randf() - 0.5f) * 44f, 0f, (GD.Randf() - 0.5f) * 44f), 12f + GD.Randf() * 10f, 0.12f * k);
            Shake = 1.6f;
            Audio.Play("sounds/nme/boss/death", 0.9f, 0.04f);
            Audio.Play("sounds/effects/explosion2", 0.8f, 0.06f);
            Notify("IceBug destroyed!");
            QueueExplosion(Player.Pos, 8f, 0.3f);
        }

        public void OnPlayerDied()
        {
            Deaths++;
            ExplosionFx(Player.Pos, 15f, 1.2f);
            for (int k = 0; k < 4; k++)
                QueueExplosion(Player.Pos + new Vector3((GD.Randf() - 0.5f) * 9f, 0f, (GD.Randf() - 0.5f) * 9f), 6f + GD.Randf() * 4f, 0.1f + 0.14f * k);
            Audio.Play("sounds/effects/explosion2", 0.85f, 0.05f);
            Audio.Play("sounds/collision/hit4", 0.7f, 0.06f);
            Shake = 1.3f;
        }

        // ------------------------------------------------------------------ save / load

        private void WriteProgress(SaveData d)
        {
            d.Difficulty = DifficultyIndex;
            d.LevelIndex = LevelIndex;
            d.Stash = Stash;
            d.HullResources = HullResources;
            d.Flags = Flags;
            d.KillsFighter = KillsFighter;
            d.KillsBonker = KillsBonker;
            d.KillsHider = KillsHider;
            d.KillsTurret = KillsTurret;
            d.Deaths = Deaths;
            d.TotalKills = TotalKills;
            d.TimePlayed = TimePlayed;
            d.BossDefeated = BossDefeated;
        }

        private void ReadProgress(SaveData d, bool loadPlayer)
        {
            DifficultyIndex = Mathf.Clamp(d.Difficulty, 0, 3);
            Stash = d.Stash;
            HullResources = d.HullResources;
            Flags = d.Flags;
            KillsFighter = d.KillsFighter;
            KillsBonker = d.KillsBonker;
            KillsHider = d.KillsHider;
            KillsTurret = d.KillsTurret;
            Deaths = d.Deaths;
            TotalKills = d.TotalKills;
            TimePlayed = d.TimePlayed;
            BossDefeated = d.BossDefeated;
        }

        private bool SaveGameInternal(bool victory)
        {
            if (Level == null || Map == null) return false;
            var d = new SaveData();
            WriteProgress(d);
            Player.WriteSave(d);
            if (Controls != null)
            {
                d.ControllerProfile = (int)Controls.Profile;
                d.ControllerProfileLocked = Controls.ProfileLocked;
                d.VibrationEnabled = Controls.VibrationEnabled;
                d.ControllerSensitivity = Controls.Sensitivity;
                d.JoyBindings = Controls.ExportJoyBindings();
            }
            d.MusicVolume = Audio.MusicVolume;
            d.SfxVolume = Audio.SfxVolume;
            bool ok = SaveSystem.Save(d);
            GD.Print($"[DarkOrbit] Save {(ok ? "OK" : "FAILED")} -> {SaveSystem.SavePath} level={d.LevelIndex} stash={d.Stash} kills={d.TotalKills}");
            return ok;
        }

        public bool SaveGame()
        {
            if (State == GameState.RepairBay || State == GameState.Paused || State == GameState.Playing)
            {
                return SaveGameInternal(false);
            }
            return false;
        }

        public bool SaveFromPause()
        {
            var d = new SaveData();
            WriteProgress(d);
            Player.WriteSave(d);
            d.MusicVolume = Audio.MusicVolume;
            d.SfxVolume = Audio.SfxVolume;
            if (Controls != null) d.ControllerSensitivity = Controls.Sensitivity;
            bool ok = SaveSystem.Save(d);
            GD.Print($"[DarkOrbit] Save {(ok ? "OK" : "FAILED")} (pause) -> {SaveSystem.SavePath}");
            return ok;
        }

        public bool LoadGame()
        {
            var d = SaveSystem.Load();
            if (d == null) return false;
            ResetNewGameDefaults();
            ReadProgress(d, true);
            MenuUi.Close();
            BayUi.Close();
            NameEntryReset();
            Audio.MusicVolume = Mathf.Clamp(d.MusicVolume, 0f, 1f);
            Audio.SfxVolume = Mathf.Clamp(d.SfxVolume, 0.001f, 1f);
            Audio.ApplyVolumes();
            if (Controls != null) Controls.SetSensitivity(d.ControllerSensitivity);
            LoadLevel(Mathf.Clamp(d.LevelIndex, 1, 5));
            Player.ApplySave(d, this);
            State = GameState.Playing;
            _zoom = 1f;
            _camSnap = true;
            _camLookInit = false;
            _dockCooldown = 1.5f;
            GD.Print($"[DarkOrbit] Loaded save: level={LevelIndex} difficulty={DifficultyIndex} stash={Stash} hull={Player.Hull}/{Player.MaxHull}");
            return true;
        }
    }
}
