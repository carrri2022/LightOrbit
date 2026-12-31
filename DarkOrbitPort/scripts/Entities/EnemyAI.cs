using System;
using System.Collections.Generic;
using Godot;
using DarkOrbitPort.Core;
using DarkOrbitPort.Data;
using DarkOrbitPort.Terrain;

namespace DarkOrbitPort.Entities
{
    public enum EnemyKind
    {
        Fighter, // nmeFighter: chases, flanks and shoots (Bloodwasp)
        Bonker,  // nmeBonker: charges and rams (Bruiser), includes MiniBonker and L4BonkerBoss
        Hider,   // nmeHider: hides in the ground, rises and fires lightning (Demonseed)
        Turret,  // nmeTurret: static gun emplacement
    }

    /// <summary>
    /// Shared enemy ship logic ported from dark.nme / nmeFighter / nmeBonker / nmeHider / nmeTurret.
    /// Stats come from objects.cfg (ObjectDef) and are scaled by level and difficulty multipliers.
    /// </summary>
    public sealed partial class EnemyAI : Node3D
    {
        public EnemyKind Kind;
        public string Desc = "";
        public string DisplayName = "Enemy";
        public ObjectDef Def;
        public Vector3 Pos;
        public Vector3 Home;
        public float Heading;
        public float Radius = 4f;
        public float Hp, MaxHp, Shield, MaxShield;
        public float Detection = 45f, Chase = 60f, Firing = 30f, MaxVel = 20f, TurnVel = 275f, Accel = 30f, StrafeVel = 25f;
        public float FlankTime = 5f, ShootTime = 4f, ChargeVel = 50f, ChargeDelay = 3.5f, ChargeRecovery = 2f, BonkDamage = 40f;
        public float RisingSpeed = 10f, TimeToHide = 3f, FallChance = 0.25f;
        public int WeaponId;
        public ItemDef Weapon;
        public int Tier = 1;
        public bool IsBossVariant;
        /// <summary>True when the enemy loaded its exact original objects.cfg .wsad mesh + skin.</summary>
        public bool UsesOriginalVisual;
        public float DmgMult = 1f;
        public float DropResources;
        public int KillCategory; // 0 fighter, 1 bonker, 2 hider, 3 turret
        public bool Alive = true;
        public bool Awake;
        public float CurSpeed;
        private float Age;

        private enum St { Idle, Chase, Charge, Recover, Hidden, Waking, Rising, Hover, Sinking }
        private St _st = St.Idle;
        private float _t;
        private float _fireCd;
        private float _flankTimer;
        private float _shootTimer;
        private float _flankOffset;
        private float _chargeTimer;
        private float _zigTimer;
        private float _zigOffset;
        // Original object/nme velocity: velVector (world XZ + Y) eases toward
        // forward * setVel(CurSpeed) each tick, while active strafe impulses add
        // sideways velocity to the same vector.  CurSpeed maps to setVel.
        private float _velX, _velY, _velZ;
        private float _desiredHeading;
        private bool _fireReleased;
        private Vector3 _targetLoc;
        private float _recoverTimer;
        private float _gasTimer;
        private bool _hasRoamTarget;
        private float _zapTimer;
        private float _attackMotionTimer;
        private float _zapSoundCd;
        private float _hitFlash;
        private float _painCd;
        private float _chatterTimer = -1f;
        // Terrain wall avoidance (heightmap clamp + push-out for non-ghost enemies).
        private bool _terrainBlocked;
        private int _terrainAvoidCount;
        private int _strafeEvents;
        // Original .wsad actor motion clip mapped to the current procedural state
        // (exported by tools/ws_anim.py into assets/data/wsad_motions.json).
        private string _wsadActor = "";
        private string _wsadMotion = "IDLE";
        public string WsadActor => _wsadActor;
        public string WsadMotion => _wsadMotion;

        private Node3D _vis;
        private Node3D _bodyRoot;
        private Node3D _wingL, _wingR;
        private Node3D _mandL, _mandR;
        private Node3D _shellL, _shellR;
        private Node3D _hiderOpenRoot;
        private StandardMaterial3D _hiderOpenMat;
        private readonly List<HiderLegPivot> _hiderLegs = new List<HiderLegPivot>();
        private readonly List<Node3D> _hiderLegTips = new List<Node3D>();
        private struct HiderLegPivot { public Node3D Pivot; public Basis BaseBasis; public float Phase; }
        private MeshInstance3D _chargeGlow;
        private StandardMaterial3D _chargeMat;
        private float _hiderOpen;
        private float _windupStartOpen = 0.75f;
        private bool _zapFiring;
        private float _zapVisualCd;
        private MeshInstance3D _engineGlowL, _engineGlowR, _engineTrail;
        private StandardMaterial3D _engineGlowMat, _trailMat;
        private bool _engineLit;
        private Color _engineCol;
        private float _bank, _pitch, _lastHeading, _animTime, _recoil;
        private Vector3 _patrolTarget;
        private float _patrolTimer;
        private bool _hasPatrolTarget;

        public float HealthFrac => MaxHp > 0f ? Mathf.Clamp(Hp / MaxHp, 0f, 1f) : 0f;
        /// <summary>Original fx_hpBar: show the HUD bar only once the enemy has taken damage.</summary>
        public bool ShowHealthBar => Alive && Targetable && Hp < MaxHp - 0.01f;
        public float HiderVisualWidth => _vis != null ? _vis.Scale.X : 0f;
        public float HiderVisualHeight => _vis != null ? _vis.Scale.Y : 0f;
        /// <summary>Current opening angle of the EHider shell halves (0 = closed egg, &gt;0 = open stance).</summary>
        public float HiderShellAngle => _shellL != null && GodotObject.IsInstanceValid(_shellL) ? Mathf.Abs(_shellL.RotationDegrees.Z) : 0f;
        /// <summary>True when this enemy's intact visual is hidden immediately on death.</summary>
        public bool VisualHidden => _vis == null || !GodotObject.IsInstanceValid(_vis) || !_vis.Visible;
        /// <summary>True while the EHider's full open-legged carapace model is shown (Rising/Hover/attack).</summary>
        public bool HiderOpenModelVisible => _hiderOpenRoot != null && GodotObject.IsInstanceValid(_hiderOpenRoot) && _hiderOpenRoot.Visible;
        /// <summary>Count of visible mesh instances inside the open-legged model (0 when hidden).</summary>
        public int HiderOpenMeshCount
        {
            get
            {
                if (_hiderOpenRoot == null || !GodotObject.IsInstanceValid(_hiderOpenRoot) || !_hiderOpenRoot.Visible) return 0;
                return CountVisibleMeshes(_hiderOpenRoot);
            }
        }
        private static int CountVisibleMeshes(Node n)
        {
            int count = 0;
            foreach (Node ch in n.GetChildren())
            {
                if (ch is Node3D n3 && !n3.Visible) continue;
                if (ch is MeshInstance3D mi && mi.Mesh != null) count++;
                count += CountVisibleMeshes(ch);
            }
            return count;
        }
        public int HiderLegCount => _hiderLegs.Count;
        public bool HiderOpenLit => _hiderOpenMat != null && _hiderOpenMat.EmissionEnabled && _hiderOpenMat.EmissionEnergyMultiplier >= 0.25f;
        /// <summary>Leg-tip span in world units of the visible open-legged Hider model (0 when hidden).</summary>
        public float HiderLegSpan
        {
            get
            {
                if (!HiderOpenModelVisible || _hiderLegTips.Count < 2) return 0f;
                float minX = float.MaxValue, maxX = float.MinValue;
                float minZ = float.MaxValue, maxZ = float.MinValue;
                foreach (var tip in _hiderLegTips)
                {
                    if (tip == null || !GodotObject.IsInstanceValid(tip)) continue;
                    Vector3 lp = _hiderOpenRoot.ToLocal(tip.GlobalPosition);
                    if (lp.X < minX) minX = lp.X;
                    if (lp.X > maxX) maxX = lp.X;
                    if (lp.Z < minZ) minZ = lp.Z;
                    if (lp.Z > maxZ) maxZ = lp.Z;
                }
                if (maxX <= minX || maxZ <= minZ) return 0f;
                float sc = _hiderOpenRoot.Scale.X * (_vis != null ? _vis.Scale.X : 1f);
                return Mathf.Max(maxX - minX, maxZ - minZ) * sc;
            }
        }

        /// <summary>
        /// Original fx_hpBar fill colour: red = min((1-pct)*511,255), green = min(pct*511,255),
        /// blue = 0, so full health is green, 50% is yellow and low health is red.
        /// </summary>
        public static Color HpColor(float frac)
        {
            frac = Mathf.Clamp(frac, 0f, 1f);
            float r = Mathf.Clamp((1f - frac) * 511f, 0f, 255f) / 255f;
            float g = Mathf.Clamp(frac * 511f, 0f, 255f) / 255f;
            return new Color(r, g, 0f, 1f);
        }

        // Group aggro: when one squadmate spots the player (or is hit), every nearby
        // idle squadmate wakes and joins the hunt (Bloodwasp packs in the canyon).
        public const float SquadAlertRadius = 110f;
        private const float BankMaxDeg = 32f;

        public bool Hidden => Kind == EnemyKind.Hider && (_st == St.Hidden || _st == St.Waking);
        public float HiderOpen => _hiderOpen;
        public int TerrainAvoidCount => _terrainAvoidCount;
        public int StrafeEvents => _strafeEvents;
        /// <summary>Test hook: disable idle patrol so a probe can measure straight-line terrain avoidance.</summary>
        public bool PatrolDisabled;
        public bool HiderWindup => Kind == EnemyKind.Hider && _attackMotionTimer > 0f;
        public bool HiderShocking => Kind == EnemyKind.Hider && _zapFiring;
        public string HiderState => _st.ToString();
        public bool Targetable => Alive && !Hidden;
        public Vector3 Forward
        {
            get
            {
                float r = Mathf.DegToRad(Heading);
                return new Vector3(Mathf.Sin(r), 0f, Mathf.Cos(r));
            }
        }

        public static float HeadingTo(Vector3 from, Vector3 to)
        {
            return Mathf.RadToDeg(Mathf.Atan2(to.X - from.X, to.Z - from.Z));
        }

        public static float DeltaAngle(float fromDeg, float toDeg)
        {
            float d = (toDeg - fromDeg) % 360f;
            if (d > 180f) d -= 360f;
            if (d < -180f) d += 360f;
            return d;
        }

        public static float Wrap360(float deg)
        {
            deg %= 360f;
            if (deg < 0f) deg += 360f;
            return deg;
        }

        public void Setup(GameManager gm, MapObject src, ObjectDef def, EnemyKind kind, int tier, float hpMult, float dmgMult, float resMult)
        {
            Kind = kind;
            Def = def;
            Tier = tier;
            DmgMult = dmgMult;
            Desc = src.Desc ?? def.Name;
            IsBossVariant = Desc == "L4BonkerBoss" || Desc == "L3HiderBoss";
            Radius = def.Radius > 0.1f ? def.Radius : 4f;
            if (Tier <= 0) Tier = 1;

            MaxHp = Mathf.Max(1f, def.V("hp", 50f) * hpMult);
            Hp = MaxHp;
            MaxShield = Mathf.Max(0f, def.V("shieldHp", 0f) * hpMult);
            Shield = MaxShield;
            // Original constructor defaults (nmeFighter/nmeBonker/nmeHider) with
            // objects.cfg Script overrides.  Engine defaults: maxVel 30, turnVel
            // 275 deg/s, acceleration 30, strafeVel 25, massAdjustment 1.
            float dDetect = kind switch { EnemyKind.Fighter => 45f, EnemyKind.Bonker => 50f, EnemyKind.Hider => 20f, _ => 95f };
            float dChase = kind switch { EnemyKind.Fighter => 90f, EnemyKind.Bonker => 80f, EnemyKind.Hider => 40f, _ => 140f };
            float dFire = kind switch { EnemyKind.Fighter => 30f, EnemyKind.Bonker => 9f, EnemyKind.Hider => 10f, _ => 60f };
            float dMaxVel = kind switch { EnemyKind.Hider => 15f, EnemyKind.Turret => 0f, _ => 30f };
            Detection = def.V("detectionRange", dDetect);
            Chase = def.V("chaseRange", dChase);
            if (kind == EnemyKind.Fighter && Chase <= Detection) Chase = Detection + 1f; // nmeFighter.ai guard
            Firing = def.V("firingRange", dFire);
            MaxVel = def.V("maxVel", dMaxVel);
            TurnVel = def.V("turnVel", 275f);
            Accel = def.V("acceleration", 30f);
            StrafeVel = def.V("strafeVel", 25f);
            FlankTime = def.V("flankTime", 5f);
            ShootTime = def.V("shootTime", 4f);
            ChargeVel = def.V("chargeVel", 50f);
            ChargeDelay = def.V("chargeDelay", 3.5f);
            ChargeRecovery = def.V("chargeRecoveryTime", 2f);
            BonkDamage = def.V("bonkDamage", 40f);
            RisingSpeed = def.V("risingSpeed", 10f);
            TimeToHide = def.V("timeToHide", 3f);
            FallChance = def.V("fallChance", 0.25f);
            WeaponId = def.VI("primaryWeapon", 0);
            Weapon = gm.Items.Get(WeaponId);

            float baseDrop = kind switch
            {
                EnemyKind.Fighter => 10f,
                EnemyKind.Bonker => 8f,
                EnemyKind.Hider => 12f,
                EnemyKind.Turret => 15f,
                _ => 10f,
            };
            if (IsBossVariant) baseDrop = 120f;
            if (Desc == "MiniBonker") baseDrop = 4f;
            DropResources = (baseDrop + def.V("resources", 0f)) * resMult;

            Home = new Vector3(src.Position.X, gm.Map.PlayHeight, src.Position.Z);
            Pos = Home;
            Heading = src.Rotation.Y;
            KillCategory = kind switch { EnemyKind.Fighter => 0, EnemyKind.Bonker => 1, EnemyKind.Hider => 2, _ => 3 };
            DisplayName = kind switch
            {
                EnemyKind.Fighter => "Bloodwasp",
                EnemyKind.Bonker => Desc == "MiniBonker" ? "Larva" : "Bruiser",
                EnemyKind.Hider => "Demonseed",
                _ => "Turret",
            };
            if (IsBossVariant) DisplayName = "Elite " + DisplayName;

            // Original constructors start fighter/bonker timers at -1 (first AI tick
            // launches the first flank/charge), and hider starts at playHeight then
            // sinks underground through rise(false).
            _flankTimer = -1f;
            _shootTimer = -1f;
            bool sideSign = GD.Randf() < 0.5f;
            // Fighters start on an orbit offset so their first pass circles at firing
            // range instead of flying straight into the ship's nose.
            _flankOffset = kind == EnemyKind.Bonker ? (GD.Randf() * 50f + 30f) * (sideSign ? -1f : 1f)
                : kind == EnemyKind.Fighter ? (GD.Randf() * 30f + 30f) * (sideSign ? -1f : 1f) : 0f;
            _fireCd = 0f;
            _chargeTimer = -1f;
            _recoverTimer = 0f;
            _gasTimer = 0f;
            _hasRoamTarget = false;
            _targetLoc = Pos;
            _desiredHeading = Heading;
            _velX = _velY = _velZ = 0f;
            _fireReleased = false;
            _zigTimer = -1f;
            _zigOffset = 0f;
            _zapTimer = -1f;
            _attackMotionTimer = 0f;
            _zapFiring = false;
            _zapVisualCd = 0f;
            _hiderOpen = 0f;
            if (kind == EnemyKind.Hider)
            {
                _st = St.Hidden;
                Pos.Y = gm.Map.PlayHeight;
                Awake = false;
            }
            else _st = St.Idle;
            if (kind == EnemyKind.Turret) _fireCd = 1.5f; // nmeTurret constructor fFireTimer
            _lastHeading = Heading;
            _bank = 0f;
            _pitch = 0f;
            _recoil = 0f;
            _animTime = GD.Randf() * 10f;
            _terrainBlocked = false;
            _terrainAvoidCount = 0;
            _strafeEvents = 0;
            _wsadActor = kind switch { EnemyKind.Fighter => "EFighter", EnemyKind.Bonker => "EBonker", EnemyKind.Hider => "EHider", _ => "ETurret" };
            _wsadMotion = kind switch { EnemyKind.Hider => "CLOSED", EnemyKind.Fighter => "IDLE", EnemyKind.Bonker => "SLEEP_IDLE", _ => "IDLE" };
            BuildVisual(gm);
            ApplyTransform(0f);
        }

        /// <summary>
        /// One enemy descriptor's original 2001 visual, audited from objects.cfg
        /// (Model = .wsad) and the ActorDef inside that .wsad (wsgo mesh + wsbm skin).
        /// </summary>
        public sealed class EnemyVisualInfo
        {
            public readonly string Def, Wsad, Mesh, Skin;
            public EnemyVisualInfo(string def, string wsad, string mesh, string skin)
            {
                Def = def; Wsad = wsad; Mesh = mesh; Skin = skin;
            }
        }

        /// <summary>
        /// Exact enemy variant catalog for all 5 sectors:
        ///   EFighter.wsgo  : Icefighter/2/3/4.wsad (pink/yellow/purp/white)
        ///   EHider.wsgo    : Icehider/2/3/4/5.wsad (64/green/red/trans/stripe)
        ///   EBonker.wsgo   : Icebonker/2/3/4.wsad + Icesleeper.wsad (blue/banded/red/yellow)
        ///   ETurret.wsgo   : Iceturret/2/3/4.wsad (64/green/red/trans)
        /// </summary>
        public static readonly EnemyVisualInfo[] OriginalVisuals =
        {
            new EnemyVisualInfo("IFighter", "Icefighter.wsad", "enemies/efighter", "models/EFighter_pink"),
            new EnemyVisualInfo("IFighter2", "Icefighter2.wsad", "enemies/efighter", "models/EFighter_yellow"),
            new EnemyVisualInfo("IFighter3", "Icefighter3.wsad", "enemies/efighter", "models/EFighter_purp"),
            new EnemyVisualInfo("Fighterfusion", "Icefighter3.wsad", "enemies/efighter", "models/EFighter_purp"),
            new EnemyVisualInfo("IFighter4", "Icefighter4.wsad", "enemies/efighter", "models/EFighter_white"),
            new EnemyVisualInfo("superfighter", "Icefighter4.wsad", "enemies/efighter", "models/EFighter_white"),
            new EnemyVisualInfo("IHider", "Icehider.wsad", "enemies/ehider", "models/EHider_64"),
            new EnemyVisualInfo("IHider2", "Icehider2.wsad", "enemies/ehider", "models/EHider_green"),
            new EnemyVisualInfo("IHiderb", "Icehider2.wsad", "enemies/ehider", "models/EHider_green"),
            new EnemyVisualInfo("IHider3", "Icehider3.wsad", "enemies/ehider", "models/EHider_red"),
            new EnemyVisualInfo("IHider4", "Icehider4.wsad", "enemies/ehider", "models/EHider_trans"),
            new EnemyVisualInfo("L3HiderBoss", "Icehider5.wsad", "enemies/ehider", "models/EHider_stripe"),
            new EnemyVisualInfo("IBonker", "Icebonker.wsad", "enemies/ebonker", "models/EBonker_blue"),
            new EnemyVisualInfo("IBonker2", "Icebonker2.wsad", "enemies/ebonker", "models/EBonker_banded"),
            new EnemyVisualInfo("IBonker3", "Icebonker3.wsad", "enemies/ebonker", "models/EBonker_red"),
            new EnemyVisualInfo("IBonker4", "Icebonker4.wsad", "enemies/ebonker", "models/EBonker_yellow"),
            new EnemyVisualInfo("L4BonkerBoss", "Icebonker4.wsad", "enemies/ebonker", "models/EBonker_yellow"),
            new EnemyVisualInfo("MiniBonker", "Icesleeper.wsad", "enemies/ebonker", "models/EBonker_yellow"),
            new EnemyVisualInfo("ISleeper", "Icesleeper.wsad", "enemies/ebonker", "models/EBonker_yellow"),
            new EnemyVisualInfo("ITurret", "Iceturret.wsad", "enemies/eturret", "models/ETurret_64"),
            new EnemyVisualInfo("ITurret2", "Iceturret2.wsad", "enemies/eturret", "models/ETurret_green"),
            new EnemyVisualInfo("ITurret3", "Iceturret3.wsad", "enemies/eturret", "models/ETurret_red"),
            new EnemyVisualInfo("ITurret4", "Iceturret4.wsad", "enemies/eturret", "models/ETurret_trans"),
        };

        public static bool TryOriginalVisual(string defName, out string meshRel, out string skinRel)
        {
            string n = defName ?? "";
            foreach (var v in OriginalVisuals)
            {
                if (!string.Equals(v.Def, n, StringComparison.Ordinal)) continue;
                meshRel = v.Mesh;
                skinRel = v.Skin;
                return true;
            }
            meshRel = null;
            skinRel = null;
            return false;
        }

        private void BuildVisual(GameManager gm)
        {
            _vis = new Node3D { Name = "Visual" };
            AddChild(_vis);
            float s = Radius / 4f;

            // Exact original mesh + skin for each enemy descriptor, from the ActorDef of
            // the .wsad named as its Model in objects.cfg (e.g. IFighter -> Icefighter.wsad
            // -> EFighter.wsgo + pink.wsbm).  No variant falls back to the Bloodwasp model
            // unless its own catalog entry resolves to EFighter.wsgo.
            string key = Def != null ? Def.Name : Desc;
            bool catalogHit = TryOriginalVisual(key, out string origMeshName, out string skinRel);
            if (!catalogHit)
            {
                skinRel = Kind switch
                {
                    EnemyKind.Fighter => "models/EFighter_pink",
                    EnemyKind.Bonker => "models/EBonker_blue",
                    EnemyKind.Hider => "models/EHider_64",
                    _ => "models/ETurret_64",
                };
                origMeshName = Kind switch
                {
                    EnemyKind.Fighter => "enemies/efighter",
                    EnemyKind.Bonker => "enemies/ebonker",
                    EnemyKind.Hider => "enemies/ehider",
                    _ => "enemies/eturret",
                };
            }
            Texture2D skin = Assets.Texture(skinRel);
            var mBody = Models.EnemyMat(skin, Colors.White);
            var mDark = Models.Mat(skin, new Color(0.35f, 0.3f, 0.35f), 0.7f);
            var mEye = Models.Flat(new Color(1f, 0.2f, 0.15f), true);
            var mGlow = Models.Flat(Kind == EnemyKind.Hider ? new Color(0.75f, 0.5f, 1f) : new Color(1f, 0.55f, 0.2f), true);

            // Original VIPM enemy geometry decoded from models/enemies/resources/*.wsgo
            // (EFighter/EHider/EBonker/ETurret, same meshes the original .wsad actors use).
            var origMesh = Assets.ObjMesh(origMeshName);
            if (origMesh != null)
            {
                UsesOriginalVisual = catalogHit && skin != null;
                // Original 2001 skin, unlit by any override, with only scene lights on it.
                var mat = Models.EnemyMat(skin, Colors.White);
                // Original WSAD enemy models face -Z in raw model space; rotate 180
                // degrees around Y so they face +Z like the game heading / forward vector.
                _bodyRoot = new Node3D { Name = "ModelPivot", RotationDegrees = new Vector3(0f, 180f, 0f) };
                _vis.AddChild(_bodyRoot);
                var split = LimbSplitFor(origMeshName, origMesh);
                if (split.Split)
                {
                    // Main body plus rigid, pivot-animated limbs cut from the same
                    // original mesh (EFighter wings / EBonker mandibles).
                    if (split.Body != null)
                        _bodyRoot.AddChild(new MeshInstance3D { Mesh = split.Body, MaterialOverride = mat, Name = origMeshName + "_body" });
                    var left = new Node3D { Name = split.IsMandible ? "LeftMandible" : split.IsShell ? "LeftShell" : "LeftWing", Position = split.PivotL };
                    left.AddChild(new MeshInstance3D { Mesh = split.Left, MaterialOverride = mat, Name = "LimbL" });
                    _bodyRoot.AddChild(left);
                    var right = new Node3D { Name = split.IsMandible ? "RightMandible" : split.IsShell ? "RightShell" : "RightWing", Position = split.PivotR };
                    right.AddChild(new MeshInstance3D { Mesh = split.Right, MaterialOverride = mat, Name = "LimbR" });
                    _bodyRoot.AddChild(right);
                    if (split.IsMandible) { _mandL = left; _mandR = right; }
                    else if (split.IsShell) { _shellL = left; _shellR = right; }
                    else { _wingL = left; _wingR = right; }
                }
                else
                {
                    _bodyRoot.AddChild(new MeshInstance3D { Mesh = origMesh, MaterialOverride = mat, Name = origMeshName });
                }
            }
            else
            switch (Kind)
            {
                case EnemyKind.Fighter:
                {
                    // Bloodwasp: wasp-like interceptor with swept blade wings, twin cannons and thrusters
                    Models.Ellipsoid(_vis, new Vector3(1.5f, 0.62f, 2.6f) * s, Vector3.Zero, mBody);
                    Models.Ellipsoid(_vis, new Vector3(0.95f, 0.5f, 1.2f) * s, new Vector3(0f, 0.25f, 0.9f) * s, mDark);
                    for (int side = -1; side <= 1; side += 2)
                    {
                        Models.Box(_vis, new Vector3(3.6f, 0.16f, 1.35f) * s, new Vector3(side * 2.2f, 0f, -0.7f) * s, mBody, new Vector3(0f, side * 26f, side * -7f));
                        Models.Box(_vis, new Vector3(0.28f, 0.55f, 1.7f) * s, new Vector3(side * 3.1f, 0.28f, -1.6f) * s, mDark, new Vector3(0f, side * 12f, side * -12f));
                        Models.Cyl(_vis, 0.36f, 0.44f, 1.6f, new Vector3(side * 1.05f, 0.05f, -2.15f) * s, mDark, new Vector3(90f, 0f, 0f));
                        Models.Cyl(_vis, 0.14f, 0.14f, 2.2f, new Vector3(side * 2.9f, -0.05f, 1.0f) * s, mDark, new Vector3(90f, 0f, 0f));
                        Models.Sphere(_vis, 0.5f * s, new Vector3(side * 0.72f, 0.55f, 0.75f) * s, mDark);
                        Models.Sphere(_vis, 0.3f * s, new Vector3(side * 0.92f, 0.48f, 1.35f) * s, mEye);
                        Models.Ellipsoid(_vis, new Vector3(0.5f, 0.22f, 0.4f) * s, new Vector3(side * 1.05f, 0.05f, -3.0f) * s, mGlow);
                    }
                    Models.Cone(_vis, 0.34f * s, 1.4f * s, new Vector3(0f, -0.1f, 2.6f) * s, mDark, new Vector3(90f, 0f, 0f));
                    break;
                }
                case EnemyKind.Bonker:
                {
                    // Bruiser: three-segment beetle shell with six legs and heavy mandibles
                    Models.Ellipsoid(_vis, new Vector3(2.3f, 1.25f, 3.0f) * s, Vector3.Zero, mBody);
                    Models.Ellipsoid(_vis, new Vector3(1.95f, 1.0f, 1.7f) * s, new Vector3(0f, 0.35f, 1.7f) * s, mBody);
                    Models.Ellipsoid(_vis, new Vector3(1.5f, 0.8f, 1.25f) * s, new Vector3(0f, 0.15f, -2.2f) * s, mDark);
                    for (int side = -1; side <= 1; side += 2)
                    {
                        for (int leg = 0; leg < 3; leg++)
                        {
                            Models.Box(_vis, new Vector3(0.32f, 0.34f, 1.9f) * s, new Vector3(side * 2.25f, -0.45f, (-1.2f + leg * 1.2f)) * s, mDark, new Vector3(0f, side * (24f - leg * 26f), side * -18f));
                        }
                        Models.Cone(_vis, 0.8f * s, 3.2f * s, new Vector3(side * 0.95f, 0.1f, 3.6f) * s, mDark, new Vector3(90f, 0f, side * 16f));
                        Models.Cone(_vis, 0.5f * s, 1.9f * s, new Vector3(side * 1.0f, 0.75f, 2.6f) * s, mDark, new Vector3(72f, 0f, side * 26f));
                        Models.Sphere(_vis, 0.36f * s, new Vector3(side * 0.75f, 0.75f, 2.3f) * s, mEye);
                        Models.Box(_vis, new Vector3(1.1f, 0.16f, 1.5f) * s, new Vector3(side * 1.65f, 0.9f, 0.2f) * s, mBody, new Vector3(0f, side * 14f, side * 34f));
                    }
                    Models.Ellipsoid(_vis, new Vector3(0.9f, 0.45f, 0.55f) * s, new Vector3(0f, 0f, -3.35f) * s, mGlow);
                    break;
                }
                case EnemyKind.Hider:
                {
                    // Demonseed: low spider-like ambusher with a domed carapace and six legs
                    Models.Ellipsoid(_vis, new Vector3(2.1f, 1.2f, 2.4f) * s, new Vector3(0f, 0.3f, 0f) * s, mBody);
                    Models.Ellipsoid(_vis, new Vector3(1.35f, 0.75f, 1.1f) * s, new Vector3(0f, 1.15f, 0.25f) * s, mDark);
                    for (int side = -1; side <= 1; side += 2)
                    {
                        for (int leg = 0; leg < 3; leg++)
                        {
                            float yaw = side * (40f + leg * 40f);
                            float a = Mathf.DegToRad(yaw);
                            float sx = Mathf.Sin(a), cz = Mathf.Cos(a);
                            Vector3 knee = new Vector3(sx * 2.2f, 0.25f, cz * 2.2f + leg * 0.25f) * s;
                            Vector3 foot = new Vector3(sx * 3.8f, -1.25f, cz * 3.8f + leg * 0.25f) * s;
                            Models.Box(_vis, new Vector3(0.3f, 0.3f, 1.6f) * s, knee, mDark, new Vector3(-38f, yaw, 0f));
                            Models.Box(_vis, new Vector3(0.22f, 0.22f, 1.7f) * s, foot, mDark, new Vector3(-18f, yaw, 0f));
                        }
                        Models.Cone(_vis, 0.5f * s, 1.7f * s, new Vector3(side * 0.75f, 0.45f, 2.2f) * s, mDark, new Vector3(90f, 0f, side * 22f));
                    }
                    Models.Sphere(_vis, 0.55f * s, new Vector3(0f, 1.45f, 1.45f) * s, mEye);
                    Models.Sphere(_vis, 0.28f * s, new Vector3(0f, 1.62f, 1.92f) * s, Models.Flat(new Color(1f, 0.95f, 0.8f), true));
                    Models.Ellipsoid(_vis, new Vector3(1.0f, 0.45f, 0.8f) * s, new Vector3(0f, -1.35f, -0.3f) * s, mGlow);
                    break;
                }
                default: // Turret
                {
                    Models.Cyl(_vis, 3.0f * s, 3.5f * s, 1.1f * s, new Vector3(0f, -0.9f * s, 0f), mDark);
                    Models.Cyl(_vis, 2.1f * s, 2.6f * s, 1.1f * s, new Vector3(0f, 0.1f * s, 0f), mBody);
                    Models.Ellipsoid(_vis, new Vector3(1.75f, 1.35f, 2.0f) * s, new Vector3(0f, 1.15f * s, 0.25f * s), mBody);
                    for (int side = -1; side <= 1; side += 2)
                    {
                        Models.Cyl(_vis, 0.36f * s, 0.46f * s, 4.6f * s, new Vector3(side * 0.82f, 1.15f * s, 3.1f * s), mDark, new Vector3(90f, 0f, 0f));
                        Models.Box(_vis, new Vector3(0.9f, 0.8f, 1.8f) * s, new Vector3(side * 1.9f, 0.35f, 0.2f) * s, mDark, new Vector3(0f, 0f, side * 18f));
                    }
                    Models.Sphere(_vis, 0.5f * s, new Vector3(0f, 2.15f * s, 1.35f * s), mEye);
                    Models.Ellipsoid(_vis, new Vector3(0.95f, 0.3f, 0.95f) * s, new Vector3(0f, 2.75f * s, 0f), mGlow);
                    break;
                }
            }

            if (Kind == EnemyKind.Hider && origMesh != null) BuildHiderOpenModel(skin);
            AddEngineFx();

            // Health bars are drawn by HudLayer from HealthFrac / ShowHealthBar; no 3D bar nodes.
        }

        public void UpdateEnemy(GameManager gm, float dt)
        {
            if (!Alive) return;
            Age += dt;
            if (_chatterTimer < 0f) _chatterTimer = 6f + GD.Randf() * 4f;
            _chatterTimer -= dt;
            _fireCd -= dt;
            _zapSoundCd -= dt;
            _painCd -= dt;
            if (_hitFlash > 0f) _hitFlash -= dt;

            Vector3 pp = gm.Player.Pos;
            float dx = pp.X - Pos.X, dz = pp.Z - Pos.Z;
            float dist = Mathf.Sqrt(dx * dx + dz * dz);
            bool playerAlive = !gm.Player.IsDead;

            // Original nme.update: every enemy chatters every 6-10 s regardless of
            // whether it is awake, with a global limit of one chatter per second.
            if (_chatterTimer <= 0f)
            {
                _chatterTimer = 6f + GD.Randf() * 4f;
                if (playerAlive && gm.GameTime - gm.LastChatterTime > 1f)
                {
                    string chatter = Def != null ? Def.Sound("chatter") : null;
                    if (!string.IsNullOrEmpty(chatter))
                    {
                        gm.LastChatterTime = gm.GameTime;
                        gm.PlayAt(chatter, Pos, 1f, 0f);
                    }
                }
            }

            // Hider and Bonker run their original AI state machines continuously:
            // Hider detects the player underground, Bonker wanders around its spawn.
            if (Kind == EnemyKind.Hider)
            {
                UpdateHider(gm, dt, dist, playerAlive);
                FinishKinematics(gm, dt);
                Awake = _st != St.Hidden && _st != St.Waking;
                Pos = gm.KeepEnemiesOutOfBays(Pos);
                ApplyTransform(dt);
                return;
            }
            if (Kind == EnemyKind.Bonker)
            {
                UpdateBonker(gm, dt, dist, playerAlive);
                Awake = _st != St.Idle || dist < Detection;
                FinishKinematics(gm, dt);
                Pos = gm.KeepEnemiesOutOfBays(Pos);
                ApplyTransform(dt);
                return;
            }
            if (Kind == EnemyKind.Turret)
            {
                // Original nmeTurret always tracks the ship (no separate wake state);
                // it fires inside sqrt(3000) ~ 54.8 units with clear terrain.
                if (playerAlive)
                {
                    if (!Awake && dist * dist <= 3000f) { Awake = true; PlayActivate(gm); }
                    UpdateTurret(gm, dt, dist, playerAlive);
                }
                ApplyTransform(dt);
                return;
            }

            // Fighter: original nmeFighter aiState 0 waits (targetAction 5, setVel=0)
            // until the player enters detectionRange, then aiState 1 chases and fires
            // while the player stays inside chaseRange; outside chaseRange it drops
            // through aiState 3 back to 0 and coasts to a stop.  Nearby squadmates
            // receive a group aggro alert when one Bloodwasp spots the player.
            if (!Awake)
            {
                if (playerAlive && dist <= Detection)
                {
                    WakeFighter(gm, true);
                }
                else
                {
                    // Idle Bloodwasp patrols at cruise speed around its home until the
                    // player enters detection range, banking into every turn.
                    _st = St.Idle;
                    UpdateFighterPatrol(gm, dt);
                    FinishKinematics(gm, dt);
                    Pos = gm.KeepEnemiesOutOfBays(Pos);
                    ApplyTransform(dt);
                    return;
                }
            }
            if (!playerAlive || dist > Chase)
            {
                Awake = false;
                _st = St.Idle;
                _desiredHeading = Heading;
                _fireReleased = true;
            }
            else
            {
                _st = St.Chase;
                UpdateFighter(gm, dt, dist, playerAlive);
            }
            FinishKinematics(gm, dt);
            // Standoff spacing: the fighter orbits at firing range and never rams or
            // clips into the player's nose.
            if (playerAlive)
            {
                float pdx = Pos.X - gm.Player.Pos.X, pdz = Pos.Z - gm.Player.Pos.Z;
                float pd = Mathf.Sqrt(pdx * pdx + pdz * pdz);
                float minSep = Radius * 1.8f + 3.5f;
                if (pd < minSep && pd > 0.01f)
                {
                    float push = minSep - pd;
                    Pos.X += pdx / pd * push;
                    Pos.Z += pdz / pd * push;
                }
            }
            Pos = gm.KeepEnemiesOutOfBays(Pos);
            ApplyTransform(dt);
        }

        private static bool TerrainBetween(GameManager gm, Vector3 a, Vector3 b)
        {
            for (int i = 1; i <= 3; i++)
            {
                float t = i / 4f;
                float x = Mathf.Lerp(a.X, b.X, t), z = Mathf.Lerp(a.Z, b.Z, t);
                if (gm.Map.TerrainBlocks(x, z, gm.Map.PlayHeight)) return true;
            }
            return false;
        }

        // ------------------------------------------------------------ original kinematics

        private void Accelerate(int dir, float minV, float maxV, float dt)
        {
            // nme.accelerate: setVel += e_acceleration * hull.massAdjustment * dt * dir
            CurSpeed += Accel * dt * dir;
            if (CurSpeed > maxV) CurSpeed = maxV;
            if (CurSpeed < minV) CurSpeed = minV;
        }

        private void Accelerate(int dir, float dt) => Accelerate(dir, -15f, MaxVel, dt);

        private void StrafeDir(int dir, float dt)
        {
            // nme.strafe: left vector (-cos,0,sin) for dir<0, right (cos,0,-sin)
            // for dir>=0; adds e_strafeVel * dt directly to velVector.
            float r = Mathf.DegToRad(Heading);
            float cs = MathF.Cos(r), sn = MathF.Sin(r);
            if (dir < 0) { _velX += -cs * StrafeVel * dt; _velZ += sn * StrafeVel * dt; }
            else { _velX += cs * StrafeVel * dt; _velZ += -sn * StrafeVel * dt; }
            _strafeEvents++;
        }

        /// <summary>True while the craft is allowed to fly through terrain (buried hider, emplacement).</summary>
        private bool IgnoresTerrain => Kind == EnemyKind.Turret ||
            (Kind == EnemyKind.Hider && (_st == St.Hidden || _st == St.Waking || _st == St.Rising || _st == St.Sinking));

        private void FinishKinematics(GameManager gm, float dt)
        {
            // nme.update: clamp heading turn by hull.massAdjustment * turnVel * dt,
            // then nme.update decelerates setVel by acceleration * dt * 0.5.
            _desiredHeading = Wrap360(_desiredHeading);
            float delta = DeltaAngle(Heading, _desiredHeading);
            float maxTurn = TurnVel * dt;
            if (MathF.Abs(delta) <= maxTurn) Heading = _desiredHeading;
            else Heading = Wrap360(Heading + MathF.Sign(delta) * maxTurn);

            float dec = Accel * dt * 0.5f;
            if (CurSpeed > dec) CurSpeed -= dec;
            else if (CurSpeed < -dec) CurSpeed += dec;
            else CurSpeed = 0f;

            // object.update: velVector eases toward forward * setVel, then
            // position += velVector * dt.  A short response time keeps the
            // momentum arcs while letting hunters chase at real pursuit speed.
            float k = Mathf.Min(1f, dt * 7f);
            float hr = Mathf.DegToRad(Heading);
            _velX += (MathF.Sin(hr) * CurSpeed - _velX) * k;
            _velZ += (MathF.Cos(hr) * CurSpeed - _velZ) * k;
            if (_velX * _velX + _velZ * _velZ < 0.0001f) { _velX = 0f; _velZ = 0f; }
            Pos.Y += _velY * dt;
            if (gm?.Map == null || IgnoresTerrain)
            {
                Pos.X += _velX * dt;
                Pos.Z += _velZ * dt;
                _terrainBlocked = false;
            }
            else
            {
                // Wall tangent steering: turn the nose toward the slide direction at a
                // reduced rate so the craft visibly banks around the ridge instead of
                // grinding into it facing the wall.
                if (ResolveTerrainMovement(gm, dt))
                {
                    float td = DeltaAngle(Heading, _desiredHeading);
                    float terrainTurn = Mathf.Max(10f, TurnVel) * 0.65f * dt;
                    Heading = Wrap360(Heading + Mathf.Clamp(td, -terrainTurn, terrainTurn));
                }
            }
            ClampWorld(gm);
        }

        /// <summary>
        /// Terrain heightmap clamp and canyon-wall push-out for non-ghost enemies
        /// (cEnemy.java does not exist in the decompiled sources; the original collision
        /// lives in nme.java / CollisionFunctions.checkLandscape and the map heightmap).
        /// The craft never advances into a cell whose terrain is at/above its flight
        /// altitude minus hull clearance, slides along the ridge, steers along the wall
        /// tangent, and climbs out to the nearest open ground if pushed inside.
        /// </summary>
        private bool ResolveTerrainMovement(GameManager gm, float dt)
        {
            var map = gm.Map;
            float clearance = Mathf.Max(1.5f, Radius * 0.4f);
            float probe = Mathf.Max(3.0f, Radius * 0.85f);
            _terrainBlocked = false;
            if (map.TerrainBlockedPoint(Pos.X, Pos.Z, Pos.Y, clearance))
            {
                // Already inside terrain (spawned on a ridge or pushed in): step out fast.
                Vector2 esc = map.TerrainEscapeDir(Pos.X, Pos.Z, Pos.Y, probe, clearance);
                if (esc != Vector2.Zero)
                {
                    float step = Mathf.Min(probe, (6f + Mathf.Abs(CurSpeed)) * dt + 0.15f);
                    Pos.X += esc.X * step;
                    Pos.Z += esc.Y * step;
                    _terrainBlocked = true;
                    _terrainAvoidCount++;
                    // Steer along the escape tangent out of the terrain wall.
                    Vector2 tA = new Vector2(esc.Y, -esc.X);
                    float er = Mathf.DegToRad(Heading);
                    float dot = tA.X * MathF.Sin(er) + tA.Y * MathF.Cos(er);
                    Vector2 t = dot >= 0f ? tA : -tA;
                    _desiredHeading = Wrap360(Mathf.RadToDeg(MathF.Atan2(t.X, t.Y)));
                    return true;
                }
                return false;
            }
            float nx = Pos.X + _velX * dt, nz = Pos.Z + _velZ * dt;
            if (map.TerrainBlockedPoint(nx, nz, Pos.Y, clearance))
            {
                // Blocked ahead: slide along whichever axis stays over open ground.
                bool xFree = !map.TerrainBlockedPoint(nx, Pos.Z, Pos.Y, clearance);
                bool zFree = !map.TerrainBlockedPoint(Pos.X, nz, Pos.Y, clearance);
                if (xFree && !zFree) { Pos.X = nx; _velZ = 0f; }
                else if (zFree && !xFree) { Pos.Z = nz; _velX = 0f; }
                else if (xFree && zFree)
                {
                    // Both single-axis slides work: pick the one closer to the escape side.
                    Vector2 esc = map.TerrainEscapeDir(Pos.X, Pos.Z, Pos.Y, probe, clearance);
                    if (MathF.Abs(esc.X) >= MathF.Abs(esc.Y)) { Pos.X = nx; _velZ = 0f; }
                    else { Pos.Z = nz; _velX = 0f; }
                }
                else { _velX = 0f; _velZ = 0f; CurSpeed = Mathf.Min(CurSpeed, 0f); }
                _terrainBlocked = true;
                _terrainAvoidCount++;
            }
            else
            {
                Pos.X = nx;
                Pos.Z = nz;
            }
            // Wall proximity: steer the desired heading along the ridge tangent so the
            // craft flies around snow walls instead of grinding into them.
            Vector2 escAhead = map.TerrainEscapeDir(Pos.X, Pos.Z, Pos.Y, probe, clearance);
            if (escAhead == Vector2.Zero) return false;
            float wantR = Mathf.DegToRad(_desiredHeading);
            Vector2 want = new Vector2(MathF.Sin(wantR), MathF.Cos(wantR));
            float look = probe + Mathf.Max(2f, Radius * 0.75f);
            bool wantBlocked = map.TerrainBlockedPoint(Pos.X + want.X * look, Pos.Z + want.Y * look, Pos.Y, clearance);
            bool movingInto = _velX * (-escAhead.X) + _velZ * (-escAhead.Y) > 0.5f;
            if (!wantBlocked && !movingInto) return false;
            Vector2 tanA = new Vector2(escAhead.Y, -escAhead.X);
            Vector2 tanB = -tanA;
            float hr = Mathf.DegToRad(Heading);
            Vector2 fwd = new Vector2(MathF.Sin(hr), MathF.Cos(hr));
            Vector2 tan = (tanA.X * fwd.X + tanA.Y * fwd.Y) >= (tanB.X * fwd.X + tanB.Y * fwd.Y) ? tanA : tanB;
            _desiredHeading = Wrap360(Mathf.RadToDeg(MathF.Atan2(tan.X, tan.Y)));
            // Remove the velocity component that drives into the wall.
            float into = _velX * (-escAhead.X) + _velZ * (-escAhead.Y);
            if (into > 0f)
            {
                _velX += escAhead.X * into;
                _velZ += escAhead.Y * into;
            }
            _terrainBlocked = true;
            _terrainAvoidCount++;
            return true;
        }

        private void ClampWorld(GameManager gm)
        {
            Pos.X = Mathf.Clamp(Pos.X, 6f, gm.Map.WorldWidth - 6f);
            Pos.Z = Mathf.Clamp(Pos.Z, 6f, gm.Map.WorldHeight - 6f);
        }

        private void FireGunAtPlayer(GameManager gm, Vector3 playerPos, float spreadDeg = 2.5f)
        {
            if (Weapon == null) return;
            float desired = HeadingTo(Pos, playerPos);
            float spread = (GD.Randf() * 2f - 1f) * spreadDeg;
            float ang = desired + spread;
            float rad = Mathf.DegToRad(ang);
            var dir = new Vector3(Mathf.Sin(rad), 0f, Mathf.Cos(rad));
            Vector3 from = Pos + Forward * (Radius * 0.7f + 0.5f);
            float speed = Weapon.MaxVel > 5f ? Weapon.MaxVel : 55f;
            float life = Mathf.Clamp(Weapon.Range, 0.7f, 5f);
            gm.SpawnEnemyProjectile(from, dir, speed, Weapon.Damage * DmgMult, Weapon, 1.0f, life);
        }

        private void TryFireGun(GameManager gm, float spreadDeg = 2.5f)
        {
            if (Weapon == null || Weapon.IsBeamWeapon || WeaponId == 702) return;
            if (_fireCd > 0f) return;
            FireGunAtPlayer(gm, gm.Player.Pos, spreadDeg);
            // Exact items.dat fire interval (Alien fighter 701: 1000 ms).
            float interval = Weapon.Delay > 0f ? Weapon.Delay / 1000f : 1f;
            _fireCd = Mathf.Max(0.15f, interval);
            string snd = Def != null ? Def.Sound("attack") : null;
            if (!string.IsNullOrEmpty(snd)) gm.PlayAt(snd, Pos, 1f, 0f);
        }

        // ------------------------------------------------------------ nmeFighter

        /// <summary>Idle patrol: fly a looping circuit of random points around Home.</summary>
        private void UpdateFighterPatrol(GameManager gm, float dt)
        {
            if (PatrolDisabled)
            {
                _desiredHeading = Heading;
                return;
            }
            _patrolTimer -= dt;
            bool reached = _hasPatrolTarget && (Pos - _patrolTarget).LengthSquared() < 64f;
            if (!_hasPatrolTarget || _patrolTimer <= 0f || reached)
            {
                _patrolTarget = PickPatrolPoint(gm);
                _patrolTimer = 5f + GD.Randf() * 4f;
                _hasPatrolTarget = true;
            }
            _desiredHeading = HeadingTo(Pos, _patrolTarget);
            float td = DeltaAngle(Heading, _desiredHeading);
            float patrolVel = Mathf.Max(6f, MaxVel * 0.45f);
            if (MathF.Abs(td) < 45f) Accelerate(1, -25f, patrolVel, dt);
            else Accelerate(-1, -25f, patrolVel, dt);
            _wsadMotion = "IDLE";
        }

        private Vector3 PickPatrolPoint(GameManager gm)
        {
            for (int k = 0; k < 8; k++)
            {
                float a = GD.Randf() * Mathf.Tau;
                float d = 18f + GD.Randf() * 36f;
                float x = Mathf.Clamp(Home.X + MathF.Cos(a) * d, 12f, gm.Map.WorldWidth - 12f);
                float z = Mathf.Clamp(Home.Z + MathF.Sin(a) * d, 12f, gm.Map.WorldHeight - 12f);
                if (gm.PointBlockedForShip(new Vector3(x, gm.Map.PlayHeight, z), Radius + 2f)) continue;
                if (gm.Map.TerrainBlockedPoint(x, z, gm.Map.PlayHeight, Mathf.Max(2.5f, Radius * 0.7f))) continue;
                return new Vector3(x, gm.Map.PlayHeight, z);
            }
            return Home;
        }

        private void UpdateFighter(GameManager gm, float dt, float dist, bool playerAlive)
        {
            if (!playerAlive) { _desiredHeading = Heading; return; }
            Vector3 playerPos = gm.Player.Pos;
            bool beam = Weapon != null && (Weapon.IsBeamWeapon || WeaponId == 702);
            float toPlayer = HeadingTo(Pos, playerPos);
            _desiredHeading = toPlayer;
            float tFloat = DeltaAngle(Heading, toPlayer);

            if (_shootTimer <= 0f)
            {
                // Flank phase: release fire, orbit at fFlankOffset for 2.5-7.5 s,
                // strafe into the turn when nearly aligned, accelerate at full.
                if (!_fireReleased)
                {
                    _fireReleased = true;
                    if (!beam) TryFireGun(gm);
                }
                _flankTimer -= dt;
                if (_flankTimer <= 0f)
                    _shootTimer = Mathf.Max(0.5f, ShootTime) * (GD.Randf() + 0.5f);
                if (MathF.Abs(tFloat) < 15f) StrafeDir(-(int)tFloat, dt);
                _desiredHeading = toPlayer + _flankOffset;
                // nmeFighter.java case 0 (flank): always accelerate(1).  The old
                // close-range brake here was a deviation from the original AI.
                Accelerate(1, -15f, MaxVel, dt);
                _wsadMotion = "IDLE";
            }
            else
            {
                _shootTimer -= dt;
                if (_shootTimer <= 0f && gm.Player.CurSpeed > 10f)
                {
                    _shootTimer = -1f;
                    _flankTimer = Mathf.Max(0.5f, FlankTime) * (GD.Randf() + 0.5f);
                    _flankOffset = (GD.Randf() * 30f + 30f) * (GD.Randf() < 0.5f ? -1f : 1f);
                }
                bool clear = !TerrainBetween(gm, Pos, playerPos);
                if (tFloat < 15f && tFloat > -15f && clear)
                {
                    _fireReleased = false;
                    _wsadMotion = "ATTACK";
                    if (!beam) TryFireGun(gm);
                }
                else if (!_fireReleased)
                {
                    _fireReleased = true;
                    if (!beam) TryFireGun(gm);
                }
                if (MathF.Abs(tFloat) >= 15f) StrafeDir((int)tFloat, dt);
                else if (dist > Firing) Accelerate(1, -15f, MaxVel, dt);
                else if (dist < Firing / Mathf.Sqrt(3f)) Accelerate(-1, -15f, MaxVel, dt);
                if (MathF.Abs(tFloat) >= 15f || !clear) _wsadMotion = "IDLE";
            }

            if (beam && dist <= Firing && MathF.Abs(tFloat) < 22f && !TerrainBetween(gm, Pos, playerPos))
            {
                gm.Player.HitFor(Weapon.Damage * 0.35f * DmgMult * dt, gm);
                gm.SpawnBeam(Pos + Forward * Radius * 0.6f + Vector3.Up, playerPos + Vector3.Up, new Color(1f, 0.5f, 0.25f), 0.3f);
                if (_zapSoundCd <= 0f)
                {
                    _zapSoundCd = 0.5f;
                    gm.PlayAt("sounds/weapons/beam", Pos, 1f, 0f);
                }
            }
        }

        // ------------------------------------------------------------ nmeBonker

        private void UpdateBonker(GameManager gm, float dt, float dist, bool playerAlive)
        {
            Vector3 playerPos = gm.Player.Pos;
            float distSq = dist * dist;
            _wsadMotion = _st switch
            {
                St.Idle => "SLEEP_IDLE",
                St.Chase => "ATTACK_IDLE",
                St.Charge => "ATTACK",
                St.Recover => "RECOVER_TO_SLEEP",
                _ => "SLEEP_IDLE",
            };
            switch (_st)
            {
                case St.Idle:
                {
                    if (playerAlive && distSq < Detection * Detection)
                    {
                        _st = St.Chase;
                        _t = 0f;
                        _chargeTimer = -1f;
                        _hasRoamTarget = false;
                        if (Def != null)
                        {
                            string act = Def.Sound("activate");
                            if (!string.IsNullOrEmpty(act)) gm.PlayAt(act, Pos, 1f, 0f);
                        }
                        break;
                    }
                    if (GD.Randf() < dt)
                    {
                        _targetLoc = new Vector3(
                            Pos.X + GD.Randf() * 20f - 10f,
                            Pos.Y,
                            Pos.Z + GD.Randf() * 20f - 10f);
                        _hasRoamTarget = true;
                    }
                    if (_hasRoamTarget)
                    {
                        _desiredHeading = HeadingTo(Pos, _targetLoc);
                        float td = DeltaAngle(Heading, _desiredHeading);
                        if (!CheckBonk(gm, distSq, td))
                        {
                            if (td < 5f && td > -5f) Accelerate(1, -15f, MaxVel, dt);
                            else Accelerate(-1, -15f, MaxVel, dt);
                        }
                    }
                    else
                    {
                        // targetAction 5: gentle station-keeping wiggle, setVel stays near 0.
                        CurSpeed += (GD.Randf() * 2f - 1f) * 0.5f;
                        _desiredHeading += GD.Randf() * 5f - 2.5f;
                    }
                    break;
                }
                case St.Chase: // original aiState 3: circle approach at targetDir offset
                {
                    if (playerAlive && distSq <= Chase * Chase)
                    {
                        _chargeTimer -= dt;
                        if (_chargeTimer <= 0f)
                        {
                            _chargeTimer = ChargeDelay;
                            _flankOffset = GD.Randf() * 90f - 45f;
                            _st = St.Charge;
                            _targetLoc = playerPos;
                            _gasTimer = 1.5f;
                            _recoil = -0.6f; // forward lunge into the charge rush
                            PlayAttackSound(gm); // nmeBonker soundFiles[2] attack sound on the charge
                            break;
                        }
                        _desiredHeading = Wrap360(HeadingTo(Pos, playerPos) + _flankOffset);
                        float td = DeltaAngle(Heading, _desiredHeading);
                        if (!CheckBonk(gm, distSq, td))
                        {
                            if (td < 5f && td > -5f) Accelerate(1, -15f, MaxVel, dt);
                            else Accelerate(-1, -15f, MaxVel, dt);
                        }
                    }
                    else
                    {
                        _st = St.Idle;
                        _hasRoamTarget = false;
                        _desiredHeading = Heading;
                    }
                    break;
                }
                case St.Charge: // original aiState 1: accelerate at targetLoc up to chargeVel
                {
                    if (!playerAlive || distSq > Chase * Chase)
                    {
                        _st = St.Idle;
                        _hasRoamTarget = false;
                        _desiredHeading = Heading;
                        break;
                    }
                    if (_recoverTimer > 0f)
                    {
                        _st = St.Recover;
                        break;
                    }
                    if ((playerPos - _targetLoc).LengthSquared() > 600f)
                    {
                        _st = St.Chase;
                        break;
                    }
                    _desiredHeading = HeadingTo(Pos, _targetLoc);
                    float tFloat = DeltaAngle(Heading, _desiredHeading);
                    if (MathF.Abs(tFloat) >= 5f || distSq <= Firing * Firing)
                    {
                        TryFireGun(gm);
                        if (!CheckBonk(gm, distSq, tFloat)) Accelerate(-1, -15f, MaxVel, dt);
                    }
                    else
                    {
                        Accelerate(1, 0f, ChargeVel, dt);
                        if (Weapon == null || MathF.Abs(tFloat) >= 4.5f)
                        {
                            _gasTimer = 1.5f;
                        }
                        else if (_gasTimer > 0f)
                        {
                            TryFireGun(gm);
                            _gasTimer -= dt;
                            if (_gasTimer <= 0f)
                            {
                                _st = St.Chase;
                                _chargeTimer = 1.0f;
                            }
                        }
                    }
                    if ((_targetLoc - Pos).LengthSquared() < 200f)
                    {
                        _st = St.Chase;
                    }
                    break;
                }
                case St.Recover: // original aiState 2: setVel = 0 while recoveryTimeLeft counts down
                {
                    _recoverTimer -= dt;
                    _desiredHeading = Heading;
                    CurSpeed = 0f;
                    if (_recoverTimer <= 0f)
                    {
                        _recoverTimer = 0f;
                        _st = St.Chase;
                        _chargeTimer = ChargeDelay;
                        _gasTimer = 0f;
                    }
                    break;
                }
            }
        }

        private bool CheckBonk(GameManager gm, float distSq, float tFloat)
        {
            if (distSq > Firing * Firing || tFloat >= 75f || tFloat <= -75f) return false;
            gm.Player.HitFor(BonkDamage * DmgMult, gm);
            gm.ExplosionFx(gm.Player.Pos, 5f, 1.2f);
            gm.Audio.Play("sounds/collision/hit2", 0.55f, 0.12f);
            _recoil = 1.9f; // visible recoil jolt on impact
            _recoverTimer = ChargeRecovery;
            _st = St.Recover;
            _desiredHeading = Heading;
            return true;
        }

        // ------------------------------------------------------------ nmeHider

        private void Rise(bool up, GameManager gm, float dt)
        {
            if (!up)
            {
                float ground = gm.Map.Ground(Pos.X, Pos.Z);
                if (ground < (Pos.Y - 2f) - RisingSpeed * dt)
                {
                    _velY -= RisingSpeed * dt;
                    if (_velY < -RisingSpeed) _velY = -RisingSpeed;
                    return;
                }
                if (_st != St.Waking) _st = St.Hidden;
                _velY = 0f;
                return;
            }
            float targetY = gm.Player.Pos.Y;
            if (MathF.Abs(targetY - Pos.Y) < 0.0001f) return;
            if (targetY > Pos.Y + RisingSpeed * dt)
            {
                _velY += RisingSpeed * dt;
                if (_velY > RisingSpeed) _velY = RisingSpeed;
            }
            else
            {
                Pos.Y = targetY;
                _velY = 0f;
            }
        }

        private void UpdateHider(GameManager gm, float dt, float dist, bool playerAlive)
        {
            Vector3 playerPos = gm.Player.Pos;
            float distSq = dist * dist;
            if (_st != St.Hidden && _st != St.Sinking && (!playerAlive || distSq > Chase * Chase))
            {
                _st = St.Sinking;
                _zapFiring = false;
                _attackMotionTimer = 0f;
            }
            switch (_st)
            {
                case St.Hidden:
                    _wsadMotion = "CLOSED";
                    Rise(false, gm, dt);
                    if (playerAlive && distSq <= Detection * Detection)
                    {
                        _st = St.Waking;
                        _t = TimeToHide * (GD.Randf() + 0.5f);
                        CurSpeed = 0f;
                    }
                    else
                    {
                        // targetAction 4/5: prowl underground toward random points.
                        if (GD.Randf() < dt)
                        {
                            _targetLoc = new Vector3(
                                Pos.X + GD.Randf() * 20f - 10f,
                                Pos.Y,
                                Pos.Z + GD.Randf() * 20f - 10f);
                            _hasRoamTarget = true;
                        }
                        if (_hasRoamTarget)
                        {
                            _desiredHeading = HeadingTo(Pos, _targetLoc);
                            float td = DeltaAngle(Heading, _desiredHeading);
                            if (td < 5f && td > -5f) Accelerate(1, -15f, MaxVel, dt);
                            else Accelerate(-1, -15f, MaxVel, dt);
                        }
                        else
                        {
                            CurSpeed += (GD.Randf() * 2f - 1f) * 0.5f;
                            _desiredHeading += GD.Randf() * 5f - 2.5f;
                        }
                    }
                    break;
                case St.Waking:
                    _wsadMotion = "OPEN";
                    Rise(false, gm, dt);
                    _desiredHeading = Heading;
                    _t -= dt;
                    if (_t < 0f)
                    {
                        _st = St.Rising;
                        _zigTimer = -1f;
                        _fireReleased = false;
                        _zapFiring = false;
                        _attackMotionTimer = 0f;
                        _zapVisualCd = 0f;
                        _wsadMotion = "IDLE";
                        // Original nmeHider: soundFiles[1] + awaken motion as the shell opens.
                        PlayActivate(gm);
                        goto case St.Rising;
                    }
                    break;
                case St.Rising:
                    _wsadMotion = "IDLE";
                    if (distSq <= Chase * Chase)
                    {
                        Rise(true, gm, dt);
                        if (distSq < Firing * Firing && MathF.Abs(Pos.Y - playerPos.Y) < 0.05f)
                        {
                            _st = St.Hover;
                            _zapTimer = -1f;
                            _attackMotionTimer = 0f;
                        }
                        else
                        {
                            _zigTimer -= dt;
                            if (_zigTimer <= 0f)
                            {
                                _zigOffset = Wrap360(HeadingTo(Pos, playerPos) + (GD.Randf() * 60f - 30f));
                                _zigTimer = GD.Randf() * 1.5f + 1.5f;
                            }
                            _desiredHeading = _zigOffset;
                            float td = DeltaAngle(Heading, _desiredHeading);
                            if (td < 5f && td > -5f) Accelerate(1, -15f, MaxVel, dt);
                            else Accelerate(-1, -15f, MaxVel, dt);
                        }
                    }
                    else _st = St.Sinking;
                    break;
                case St.Hover:
                    if (distSq <= Firing * Firing)
                    {
                        Rise(true, gm, dt);
                        _desiredHeading = HeadingTo(Pos, playerPos);
                        float tFloat = DeltaAngle(Heading, _desiredHeading);
                        if (distSq < (Firing * Firing) / 2f) Accelerate(-1, -15f, MaxVel, dt);
                        _zapTimer -= dt;
                        bool clear = !TerrainBetween(gm, Pos, playerPos);
                        bool aligned = tFloat > -30f && tFloat < 30f && clear;
                        if (_attackMotionTimer > 0f)
                        {
                            // Attack windup / telegraph: nmeHider's EHider_OPEN frames
                            // advance smoothly across the windup and reach full unfold
                            // exactly when the windup ends, BEFORE the shock arc fires.
                            _wsadMotion = "OPEN";
                            _hiderOpen = Mathf.Lerp(_windupStartOpen, 1f, 1f - Mathf.Clamp(_attackMotionTimer / 0.6f, 0f, 1f));
                            _attackMotionTimer -= dt;
                            if (_attackMotionTimer <= 0f)
                            {
                                _attackMotionTimer = 0f;
                                _hiderOpen = 1f;
                                _zapFiring = true;
                                _zapVisualCd = 0f;
                                _zapSoundCd = 0f;
                                _wsadMotion = "ATTACK";
                            }
                        }
                        else if (_zapFiring)
                        {
                            _wsadMotion = "ATTACK";
                            if (aligned)
                            {
                                float dps = (Weapon != null ? Weapon.Damage : 20f) * 0.5f * DmgMult;
                                gm.Player.HitFor(dps * dt, gm);
                                _zapVisualCd -= dt;
                                if (_zapVisualCd <= 0f)
                                {
                                    // Continuous crackling fx_lightning arc to the ship, refreshed
                                    // every few ticks while the shock beam is active.
                                    _zapVisualCd = 0.055f;
                                    Vector3 mouth = Pos + Forward * (Radius * 0.55f) + new Vector3(0f, 1.0f, 0f);
                                    gm.SpawnLightning(mouth, playerPos + new Vector3(0f, 1.0f, 0f),
                                        new Color(0.55f, 0.85f, 1f), 0.09f, 0.34f, 1.6f);
                                    if (_zapSoundCd <= 0f)
                                    {
                                        _zapSoundCd = 0.42f;
                                        PlayAttackSound(gm);
                                    }
                                }
                            }
                            if (_zapTimer < -2.5f - GD.Randf() * 2f)
                            {
                                _zapFiring = false;
                                _zapTimer = GD.Randf() * 2f + 1.5f;
                                _attackMotionTimer = 0f;
                            }
                        }
                        else if (_zapTimer < 0f && aligned && _hiderOpen >= 0.74f)
                        {
                            // Original attack motion: 0.6 s charge telegraph, then fire.
                            // Start the unfold from the current open amount so the final
                            // EHider_OPEN frames complete across the telegraph.
                            _attackMotionTimer = 0.6f;
                            _windupStartOpen = _hiderOpen;
                            _wsadMotion = "OPEN";
                            PlayAttackSound(gm);
                        }
                        else if (!_zapFiring)
                        {
                            _wsadMotion = "IDLE";
                        }
                    }
                    else
                    {
                        _zapFiring = false;
                        _attackMotionTimer = 0f;
                        _st = St.Rising;
                        _wsadMotion = "IDLE";
                    }
                    break;
                case St.Sinking:
                    _desiredHeading = Heading;
                    _zapFiring = false;
                    _attackMotionTimer = 0f;
                    _wsadMotion = "CLOSED";
                    Rise(false, gm, dt);
                    break;
            }
        }

        private void UpdateTurret(GameManager gm, float dt, float dist, bool playerAlive)
        {
            if (!playerAlive) return;
            float desired = HeadingTo(Pos, gm.Player.Pos);
            float maxTurn = TurnVel * dt;
            Heading = Wrap360(Heading + Mathf.Clamp(DeltaAngle(Heading, desired), -maxTurn, maxTurn));
        // Original nmeTurret: no wake radius of its own; it tracks the ship and
            // fires only inside sqrt(3000) ~ 54.8 units with a clear line to the ship.
            if (dist * dist > 3000f) return;
            if (Weapon != null && MathF.Abs(DeltaAngle(Heading, desired)) < 5f && _fireCd <= 0f && !TerrainBetween(gm, Pos, gm.Player.Pos))
            {
                // Original nmeTurret/I_Weapon.fire (items.dat 705/715/725/735):
                // WP_Projectile at w_velocity (60), TTL w_range (3.0 s), damage
                // w_damage (10), and the weapon soundFile1 (plasmahose / turret2).
                Vector3 from = Pos + Forward * (Radius * 0.7f + 0.6f);
                float speed = Weapon.MaxVel > 0.1f ? Weapon.MaxVel : 60f;
                float life = Weapon.Range > 0.05f ? Weapon.Range : 3f;
                gm.SpawnEnemyProjectile(from, Forward, speed, Weapon.Damage * DmgMult, Weapon, 1.0f, life);
                _fireCd = Mathf.Max(0.4f, (Weapon.Delay > 0f ? Weapon.Delay / 1000f : 1f));
                _recoil = 1f;
                _wsadMotion = "ATTACK";
                string snd = Weapon.Sound1;
                if (string.IsNullOrEmpty(snd) && Def != null) snd = Def.Sound("attack");
                if (!string.IsNullOrEmpty(snd)) gm.PlayAt(snd, Pos, 1f, 0f);
            }
            else if (_recoil <= 0.2f) _wsadMotion = "IDLE";
        }

        public void Hit(float damage, GameManager gm)
        {
            if (!Targetable) return;
            // Group aggro on damage as well as on sight: wake the victim and its squad.
            if (Kind == EnemyKind.Fighter)
            {
                if (!Awake) WakeFighter(gm, true);
                else AlertNearbySquad(gm);
            }
            else
            {
                if (Kind == EnemyKind.Bonker)
                {
                    if (_st == St.Idle)
                    {
                        _st = St.Chase;
                        _chargeTimer = -1f;
                        _hasRoamTarget = false;
                        PlayActivate(gm);
                    }
                    else if (_st == St.Charge)
                    {
                        _st = St.Chase;
                        _chargeTimer = Mathf.Min(_chargeTimer, 1f);
                    }
                }
                if (!Awake) { Awake = true; PlayActivate(gm); }
                AlertNearbySquad(gm);
            }
            float rawDamage = damage;
            float dmg = damage;
            if (Shield > 0f)
            {
                if (Shield >= dmg) { Shield -= dmg; dmg = 0f; }
                else { dmg -= Shield; Shield = 0f; }
            }
            if (dmg > 0f) Hp -= dmg;
            _hitFlash = 0.12f;
            if (Kind == EnemyKind.Hider && _st == St.Hover && FallChance > 0f && GD.Randf() < FallChance)
            {
                _st = St.Sinking;
                _t = 0f;
                _zapFiring = false;
                _attackMotionTimer = 0f;
                _wsadMotion = "CLOSED";
            }
            // Original nme.hitFor: pain sound only for hits over 2 damage, at most every 0.5 s.
            if (_painCd <= 0f && rawDamage > 2f && Def != null)
            {
                _painCd = 0.5f;
                gm.PlayAt(Def.Sound("pain"), Pos, 1f, 0f);
            }
            if (Hp <= 0f) Kill(gm);
        }

        public void Kill(GameManager gm)
        {
            if (!Alive) return;
            Alive = false;
            _zapFiring = false;
            _attackMotionTimer = 0f;
            // As soon as HP reaches 0 the intact enemy mesh disappears and is
            // freed immediately; the death explosion fireball, dark metallic
            // debris and Malidium crystals take over (nme.java death + fx_explosion).
            if (_hiderOpenRoot != null && GodotObject.IsInstanceValid(_hiderOpenRoot))
                _hiderOpenRoot.Visible = false;
            _hiderOpenRoot = null;
            if (_vis != null)
            {
                _vis.Visible = false;
                if (GodotObject.IsInstanceValid(_vis)) _vis.QueueFree();
                _vis = null;
            }
            _bodyRoot = null;
            _wingL = _wingR = null;
            _mandL = _mandR = null;
            _shellL = _shellR = null;
            _chargeGlow = null;
            _engineGlowL = _engineGlowR = _engineTrail = null;
            _hiderLegs.Clear();
            _hiderLegTips.Clear();
            Visible = false;
            gm.OnEnemyKilled(this);
        }

        private void ApplyTransform(float dt)
        {
            Position = Pos;
            Rotation = new Vector3(0f, Mathf.DegToRad(Heading), 0f);
            // Dead enemies never re-show their intact body mesh.
            if (!Alive) { if (_vis != null && GodotObject.IsInstanceValid(_vis)) _vis.Visible = false; return; }
            if (_vis == null || !GodotObject.IsInstanceValid(_vis)) return;
            bool hider = Kind == EnemyKind.Hider;
            if (hider) _vis.Visible = true;
            // Clip selection from the exported wsad catalog drives the procedural rig:
            // *_ATTACK clips flap/chomp fast, *_SLEEP_IDLE / CLOSED clips are slow and tucked.
            bool attackClip = _wsadMotion == "ATTACK" || _wsadMotion == "ATTACK_IDLE";
            bool sleepClip = _wsadMotion == "SLEEP_IDLE" || _wsadMotion == "CLOSED";
            if (dt > 0f)
            {
                _animTime += dt;
                // Continuous flight bob: flying enemies follow the wsad wing/body cycle
                // instead of sliding as rigid props.
                float bobAmp = Kind == EnemyKind.Hider || Kind == EnemyKind.Turret ? 0f : Mathf.Min(0.22f, Radius * 0.035f);
                if (bobAmp > 0f)
                {
                    float bobRate = attackClip ? 6.4f : sleepClip ? 1.6f : 3.1f;
                    float bobScale = attackClip ? 1.35f : sleepClip ? 0.55f : 1f;
                    _vis.Position = new Vector3(0f, Mathf.Sin(_animTime * bobRate) * bobAmp * bobScale, 0f);
                }
                // Roll into turns and pitch slightly with speed, like the original actor.
                float maxStep = Mathf.Max(0.001f, TurnVel * dt);
                float turnRatio = Mathf.Clamp(DeltaAngle(_lastHeading, Heading) / maxStep, -1f, 1f);
                _lastHeading = Heading;
                float bankTarget = Kind == EnemyKind.Turret ? 0f : -BankMaxDeg * turnRatio;
                float pitchTarget = Kind == EnemyKind.Turret ? 0f : -5f * Mathf.Clamp(CurSpeed / Mathf.Max(1f, MaxVel), -1f, 1f);
                if (attackClip && Kind == EnemyKind.Fighter) pitchTarget -= 3.5f;
                _bank = Mathf.MoveToward(_bank, bankTarget, 170f * dt);
                _pitch = Mathf.MoveToward(_pitch, pitchTarget, 55f * dt);
                _recoil = Mathf.MoveToward(_recoil, 0f, 5.5f * dt);
                if (hider)
                {
                    // Progressive shell unfold/close, mapped to the original EHider
                    // wsad clips: closed (dormant) -> opening on wake -> resting half-open
                    // -> EHider_OPEN across the 0.6 s telegraph -> EHider_ATTACK shock ->
                    // closing frames over the sink back to dormant shell mode.
                    if (_st == St.Hover && _attackMotionTimer > 0f)
                    {
                        _hiderOpen = Mathf.Lerp(_windupStartOpen, 1f, 1f - Mathf.Clamp(_attackMotionTimer / 0.6f, 0f, 1f));
                    }
                    else
                    {
                        float openTarget = _st switch
                        {
                            St.Waking => 0.50f,
                            St.Rising => 1f,
                            St.Hover => 1f,
                            _ => 0f,
                        };
                        float rate = _hiderOpen < openTarget ? 2.6f : 2.4f;
                        _hiderOpen = Mathf.MoveToward(_hiderOpen, openTarget, rate * dt);
                    }
                }
            }
            _vis.Rotation = new Vector3(Mathf.DegToRad(_pitch), 0f, Mathf.DegToRad(_bank));
            float hs = _hitFlash > 0f ? 1.08f : 1f;
            _vis.Scale = new Vector3(hs, hs, hs);
            if (hider)
            {
                // Egg tremor while dormant/waking, then pop open as the shell unfolds.
                float shake = _st == St.Waking ? Mathf.Sin(_animTime * 40f) * 4f : 0f;
                _vis.Rotation = new Vector3(Mathf.DegToRad(_pitch + shake), 0f, Mathf.DegToRad(_bank + shake * 0.6f));
                // Compact dormant egg (uniform 0.60) opens to the authentic unmorphed
                // EHider proportions at uniform 1.0.  The two axes stay equal so the
                // expanded creature is never stretched wider than it is tall; the
                // shell halves supply the open-stance silhouette.
                float openK = Mathf.Clamp(_hiderOpen, 0f, 1f);
                float s = Mathf.Lerp(0.60f, 1.0f, openK) * hs;
                _vis.Scale = new Vector3(s, s, s);
                if (_hiderOpenRoot != null)
                {
                    // Switch from the compact buried egg to the full open-legged
                    // Demonseed once the shell has started to open, so every unhidden
                    // (Rising/Hover/attacking) Hider shows legs, carapace and a lit body.
                    // The closed egg shell stays visible through the hidden/waking
                    // countdown; the true open-legged mesh takes over only once the
                    // Hider is actually unhidden (Rising/Hover) and swaps back when
                    // it sinks to dormant.
                    bool unhiddenState = _st == St.Rising || _st == St.Hover;
                    // Never hide the closed body unless the open model actually has
                    // a visible mesh descendant (the light node alone is not enough);
                    // the Hider must always have a visible body.
                    bool openHasMesh = CountVisibleMeshes(_hiderOpenRoot) > 0;
                    bool showOpen = unhiddenState && openK >= 0.35f && openHasMesh;
                    if (_hiderOpenRoot.Visible != showOpen) _hiderOpenRoot.Visible = showOpen;
                    if (_bodyRoot != null) _bodyRoot.Visible = !showOpen;
                    if (showOpen)
                    {
                        float openScale = Mathf.Lerp(0.55f, 1f, Mathf.Clamp((openK - 0.35f) / 0.65f, 0f, 1f));
                        _hiderOpenRoot.Scale = new Vector3(openScale, openScale, openScale);
                        _hiderOpenRoot.Position = new Vector3(0f,
                            Mathf.Sin(_animTime * (6.5f + (_zapFiring ? 4f : 0f))) * 0.08f * openK, 0f);
                        float tuck = (1f - openK) * 1.0f;
                        float gaitDeg = _zapFiring ? 6f : 2.8f;
                        for (int li = 0; li < _hiderLegs.Count; li++)
                        {
                            var leg = _hiderLegs[li];
                            if (leg.Pivot == null || !GodotObject.IsInstanceValid(leg.Pivot)) continue;
                            float swing = Mathf.DegToRad(Mathf.Sin(_animTime * (7.5f + li * 1.3f) + leg.Phase) * gaitDeg);
                            float tilt = -tuck + swing;
                            leg.Pivot.Transform = new Transform3D(leg.BaseBasis * new Basis(Vector3.Back, tilt), leg.Pivot.Position);
                        }
                    }
                }
            }
            float speedRatio = MaxVel > 0.01f ? Mathf.Clamp(Mathf.Abs(CurSpeed) / MaxVel, 0f, 1f) : 0f;

            if (_bodyRoot != null) _bodyRoot.Position = new Vector3(0f, 0f, -_recoil * 0.55f);

            // Wing flap (EFighter) / mandible open-close (EBonker) on the original
            // geometry, following the original wsad/wt idle and attack motions.
            if (_wingL != null && _wingR != null)
            {
                float glide = (attackClip ? 6f : 4f) + (attackClip ? 10f : 7f) * speedRatio;
                float flapRate = attackClip ? 9.5f + 4f * speedRatio : 2.6f + 4.2f * speedRatio;
                float flap = Mathf.Sin(_animTime * flapRate) * glide;
                float sweep = Mathf.Cos(_animTime * (attackClip ? 3.2f : 1.7f)) * (attackClip ? 5.5f : 2.5f);
                if (attackClip) flap += Mathf.Sin(_animTime * 19f) * 2.2f;
                _wingL.RotationDegrees = new Vector3(sweep, 0f, flap);
                _wingR.RotationDegrees = new Vector3(sweep, 0f, -flap);
            }
            if (_mandL != null && _mandR != null)
            {
                float chompRate = attackClip ? 9.5f : sleepClip ? 1.4f : 3.2f;
                float chompAmp = attackClip ? 6f : sleepClip ? 1.5f : 3f;
                float open = 5f + Mathf.Sin(_animTime * chompRate) * chompAmp + (Awake && !sleepClip ? 6f : 0f) + (_st == St.Charge ? 12f : 0f);
                float bob = Mathf.Sin(_animTime * (attackClip ? 5.2f : 2.1f)) * (attackClip ? 3.2f : 2f);
                _mandL.RotationDegrees = new Vector3(bob, open, 0f);
                _mandR.RotationDegrees = new Vector3(bob, -open, 0f);
            }
            // EHider shell unfold: halves splay open as it rises, wider during the
            // lightning windup and crackling while the shock arc is firing.
            if (_shellL != null && _shellR != null)
            {
                float windup = _st == St.Hover && _attackMotionTimer > 0f
                    ? 8f * (1f - Mathf.Clamp(_attackMotionTimer / 0.6f, 0f, 1f)) : 0f;
                float firing = _zapFiring ? 5f + Mathf.Sin(_animTime * 46f) * 2.5f : 0f;
                float open = 28f * _hiderOpen + (_st == St.Waking ? Mathf.Sin(_animTime * 36f) * 2f : 0f) + windup + firing;
                _shellL.RotationDegrees = new Vector3(0f, 0f, open);
                _shellR.RotationDegrees = new Vector3(0f, 0f, -open);
            }
            if (hider && _chargeGlow != null && _chargeMat != null)
            {
                float charge = 0f;
                if (_st == St.Waking) charge = 0.30f + 0.18f * Mathf.Sin(_animTime * 16f);
                else if (_st == St.Rising) charge = 0.50f + 0.22f * Mathf.Sin(_animTime * 14f);
                else if (_st == St.Hover)
                {
                    if (_attackMotionTimer > 0f) charge = 0.35f + 0.65f * (1f - Mathf.Clamp(_attackMotionTimer / 0.6f, 0f, 1f));
                    else if (_zapFiring) charge = 0.90f + 0.10f * Mathf.Sin(_animTime * 42f);
                }
                _chargeGlow.Visible = charge > 0.02f;
                if (_chargeGlow.Visible)
                {
                    float flick = 0.9f + 0.1f * Mathf.Sin(_animTime * 37f);
                    _chargeMat.AlbedoColor = new Color(0.42f, 0.80f, 1f, Mathf.Clamp(0.9f * charge * flick, 0f, 1f));
                    float cs = (0.35f + 0.95f * charge) * flick;
                    _chargeGlow.Scale = new Vector3(cs, cs, 1f);
                }
            }

            // Subtle engine glow and exhaust trail, driven by current speed.
            if (_engineLit)
            {
                float pulse = 0.8f + 0.2f * Mathf.Sin(_animTime * 12f);
                float sp = 0.45f + 0.55f * speedRatio;
                if (_engineGlowMat != null)
                {
                    _engineGlowMat.AlbedoColor = new Color(_engineCol.R, _engineCol.G * 0.78f, _engineCol.B * 0.62f, Mathf.Clamp(0.85f * pulse * sp, 0f, 1f));
                    float g = pulse * (0.85f + 0.35f * speedRatio);
                    if (_engineGlowL != null) _engineGlowL.Scale = new Vector3(g, g, 1f);
                    if (_engineGlowR != null) _engineGlowR.Scale = new Vector3(g, g, 1f);
                }
                if (_trailMat != null)
                {
                    _trailMat.AlbedoColor = new Color(_engineCol.R, _engineCol.G * 0.7f, _engineCol.B * 0.55f, Mathf.Clamp(0.10f + 0.38f * speedRatio, 0f, 1f));
                    if (_engineTrail != null) _engineTrail.Scale = new Vector3(1f, 0.55f + 1.25f * speedRatio, 1f);
                }
            }
        }

        // ------------------------------------------------------------ squad aggro + visuals

        private void PlayActivate(GameManager gm)
        {
            if (gm == null || Def == null) return;
            string act = Def.Sound("activate");
            if (!string.IsNullOrEmpty(act)) gm.PlayAt(act, Pos, 1f, 0f);
        }

        private void PlayAttackSound(GameManager gm)
        {
            if (gm == null || Def == null) return;
            string snd = Def.Sound("attack");
            if (!string.IsNullOrEmpty(snd)) gm.PlayAt(snd, Pos, 1f, 0f);
        }

        /// <summary>nmeFighter aiState 0 -> 1: spot the player, reset flank/shoot timers and alert the squad.</summary>
        private void WakeFighter(GameManager gm, bool alertSquad)
        {
            if (Awake) return;
            Awake = true;
            _st = St.Chase;
            _flankTimer = -1f;
            _shootTimer = -1f;
            _fireReleased = false;
            PlayActivate(gm);
            if (alertSquad) AlertNearbySquad(gm);
        }

        /// <summary>Group aggro: nearby idle squadmates join the hunt when one spots the player or is hit.</summary>
        private void AlertNearbySquad(GameManager gm)
        {
            if (gm == null || Kind == EnemyKind.Hider) return;
            for (int i = 0; i < gm.Enemies.Count; i++)
            {
                var e = gm.Enemies[i];
                if (e == null || ReferenceEquals(e, this) || !e.Alive || e.Awake) continue;
                if (e.Kind == EnemyKind.Hider) continue; // ambushers stay buried until the ship is close
                float dx = e.Pos.X - Pos.X, dz = e.Pos.Z - Pos.Z;
                if (dx * dx + dz * dz > SquadAlertRadius * SquadAlertRadius) continue;
                e.ForceAlert(gm);
            }
        }

        /// <summary>Wakes this enemy from a squadmate's alert without chaining further alerts.</summary>
        public void ForceAlert(GameManager gm)
        {
            if (!Alive || Awake) return;
            switch (Kind)
            {
                case EnemyKind.Fighter:
                    WakeFighter(gm, false);
                    break;
                case EnemyKind.Bonker:
                    if (_st == St.Idle)
                    {
                        _st = St.Chase;
                        _chargeTimer = -1f;
                        _hasRoamTarget = false;
                        PlayActivate(gm);
                    }
                    break;
                case EnemyKind.Turret:
                    Awake = true;
                    PlayActivate(gm);
                    break;
            }
        }

        private sealed class LimbSplit
        {
            public ArrayMesh Body, Left, Right;
            public Vector3 PivotL, PivotR;
            public bool IsMandible;
            public bool IsShell;
            public bool Split => Left != null && Right != null;
        }

        private static readonly Dictionary<string, LimbSplit> _limbCache = new Dictionary<string, LimbSplit>();

        /// <summary>
        /// Splits the original enemy mesh into rigid animated limbs around their pivot
        /// (EFighter wings, EBonker mandibles) so the idle/flight motions move the
        /// original geometry instead of a flat static prop.
        /// </summary>
        private static LimbSplit LimbSplitFor(string key, ArrayMesh mesh)
        {
            if (_limbCache.TryGetValue(key, out var cached)) return cached;
            var sp = new LimbSplit();
            if (key == "enemies/efighter")
            {
                sp.PivotL = new Vector3(-1.45f, 0.25f, -0.6f);
                sp.PivotR = new Vector3(1.45f, 0.25f, -0.6f);
                sp.Left = Assets.FilterMesh(mesh, (a, b, c) => (a.X + b.X + c.X) / 3f < -1.45f, sp.PivotL);
                sp.Right = Assets.FilterMesh(mesh, (a, b, c) => (a.X + b.X + c.X) / 3f > 1.45f, sp.PivotR);
                sp.Body = Assets.FilterMesh(mesh, (a, b, c) =>
                {
                    float x = (a.X + b.X + c.X) / 3f;
                    return x >= -1.45f && x <= 1.45f;
                }, Vector3.Zero);
            }
            else if (key == "enemies/ebonker")
            {
                sp.IsMandible = true;
                sp.PivotL = new Vector3(-0.85f, 0.15f, 2.9f);
                sp.PivotR = new Vector3(0.85f, 0.15f, 2.9f);
                sp.Left = Assets.FilterMesh(mesh, (a, b, c) =>
                    (a.X + b.X + c.X) / 3f <= 0f && (a.Z + b.Z + c.Z) / 3f > 2.9f, sp.PivotL);
                sp.Right = Assets.FilterMesh(mesh, (a, b, c) =>
                    (a.X + b.X + c.X) / 3f > 0f && (a.Z + b.Z + c.Z) / 3f > 2.9f, sp.PivotR);
                sp.Body = Assets.FilterMesh(mesh, (a, b, c) => (a.Z + b.Z + c.Z) / 3f <= 2.9f, Vector3.Zero);
            }
            else if (key == "enemies/ehider")
            {
                // EHider (Demonseed) is an egg-shaped shell: the original bind mesh
                // is split down its vertical seam into two shell halves hinged at
                // the buried base, so the shell unfolds like the EHider_OPEN wsad
                // motion (petals splaying outward) without stretching the mesh.
                sp.IsShell = true;
                sp.PivotL = new Vector3(0f, -1.25f, 0f);
                sp.PivotR = new Vector3(0f, -1.25f, 0f);
                sp.Left = Assets.FilterMesh(mesh, (a, b, c) => (a.X + b.X + c.X) / 3f < 0f, sp.PivotL);
                sp.Right = Assets.FilterMesh(mesh, (a, b, c) => (a.X + b.X + c.X) / 3f >= 0f, sp.PivotR);
            }
            _limbCache[key] = sp;
            return sp;
        }

        /// <summary>
        /// Full open-legged EHider (Demonseed) body shown whenever the ambusher is
        /// unhidden.  The original actor skeleton has four legs (Front/Back Left/Right
        /// Leg Root/Knee/Foot), a tail and three tentacle chains; the closed egg mesh
        /// only shows while dormant.  Uses the enemy's original EHider skin with a
        /// lightly lit chitin material, layered carapace, four pivoted segmented legs,
        /// mandible tentacles, glowing eyes and a local light so it reads immediately.
        /// Restored from the 02af779/0744826 renderer: the exported nmeHider_open.obj
        /// pose collapses into thin spike triangles and vanished in game, so the
        /// open stance is built procedurally again.
        /// </summary>
        private void BuildHiderOpenModel(Texture2D skin)
        {
            _hiderOpenRoot = new Node3D { Name = "HiderOpenModel", Visible = false };
            _vis.AddChild(_hiderOpenRoot);
            _hiderOpenMat = Models.Mat(skin, new Color(1.22f, 1.16f, 1.08f), 0.58f, false, false, true);
            _hiderOpenMat.Metallic = 0.16f;
            _hiderOpenMat.Roughness = 0.55f;
            _hiderOpenMat.EmissionEnabled = true;
            _hiderOpenMat.Emission = new Color(0.32f, 0.29f, 0.24f);
            _hiderOpenMat.EmissionEnergyMultiplier = 0.38f;
            var darkMat = Models.Mat(skin, new Color(0.64f, 0.56f, 0.50f), 0.66f, false, false, true);
            darkMat.Metallic = 0.12f;
            darkMat.EmissionEnabled = true;
            darkMat.Emission = new Color(0.16f, 0.13f, 0.10f);
            darkMat.EmissionEnergyMultiplier = 0.25f;
            var clawMat = Models.Mat(skin, new Color(0.96f, 0.84f, 0.68f), 0.48f, false, false, true);
            clawMat.EmissionEnabled = true;
            clawMat.Emission = new Color(0.34f, 0.28f, 0.18f);
            clawMat.EmissionEnergyMultiplier = 0.35f;
            var eyeMat = Models.Mat(null, new Color(0.55f, 0.95f, 1f), 1f, true, false, false, false, false, new Color(0.45f, 0.88f, 1f));
            eyeMat.EmissionEnergyMultiplier = 2.4f;

            // Layered shell: wide abdomen, raised dorsal shield, thorax and head.
            Models.Ellipsoid(_hiderOpenRoot, new Vector3(1.45f, 0.82f, 2.15f), new Vector3(0f, 0.58f, -0.15f), _hiderOpenMat);
            Models.Ellipsoid(_hiderOpenRoot, new Vector3(1.58f, 0.74f, 1.16f), new Vector3(0f, 0.74f, -0.50f), _hiderOpenMat);
            Models.Ellipsoid(_hiderOpenRoot, new Vector3(1.30f, 0.66f, 0.95f), new Vector3(0f, 0.60f, 0.85f), darkMat);
            Models.Ellipsoid(_hiderOpenRoot, new Vector3(0.88f, 0.56f, 0.80f), new Vector3(0f, 0.48f, 1.58f), _hiderOpenMat);
            // Dorsal crest spines sweeping back over the carapace.
            float[] spineZ = { -1.35f, -0.45f, 0.45f };
            float[] spineH = { 0.90f, 1.25f, 1.05f };
            for (int i = 0; i < 3; i++)
                Models.Cone(_hiderOpenRoot, 0.26f, spineH[i], new Vector3(0f, 1.40f + (i == 1 ? 0.12f : 0f), spineZ[i]), clawMat, new Vector3(-24f, 0f, 0f));
            // Tail segment and backward stinger.
            Models.Ellipsoid(_hiderOpenRoot, new Vector3(0.55f, 0.45f, 0.95f), new Vector3(0f, 0.48f, -2.05f), darkMat);
            Models.Cone(_hiderOpenRoot, 0.26f, 1.25f, new Vector3(0f, 0.62f, -2.75f), clawMat, new Vector3(-82f, 0f, 0f));
            for (int side = -1; side <= 1; side += 2)
            {
                // Side carapace spikes.
                Models.Cone(_hiderOpenRoot, 0.20f, 0.95f, new Vector3(side * 1.35f, 0.95f, -0.85f), clawMat, new Vector3(-18f, 0f, side * -72f));
                Models.Cone(_hiderOpenRoot, 0.18f, 0.80f, new Vector3(side * 1.30f, 0.85f, 0.15f), clawMat, new Vector3(-10f, 0f, side * -78f));
                // Tentacle mandibles and forward secondary feelers.
                Models.Cone(_hiderOpenRoot, 0.18f, 1.55f, new Vector3(side * 0.52f, 0.46f, 2.38f), clawMat, new Vector3(78f, side * -14f, 0f));
                Models.Cone(_hiderOpenRoot, 0.13f, 1.05f, new Vector3(side * 0.86f, 0.70f, 1.95f), darkMat, new Vector3(62f, side * -32f, 0f));
                // Glowing electric eyes.
                Models.Sphere(_hiderOpenRoot, 0.16f, new Vector3(side * 0.42f, 0.70f, 2.06f), eyeMat);
                Models.Sphere(_hiderOpenRoot, 0.10f, new Vector3(side * 0.72f, 0.62f, 1.92f), eyeMat);
            }
            // Glowing shock mouth at the front of the head.
            Models.Sphere(_hiderOpenRoot, 0.22f, new Vector3(0f, 0.42f, 2.25f), eyeMat);
            // Four big segmented legs corresponding to the original skeleton's
            // FrontLeft/Right and BackLeft/Right Leg Root/Knee/Foot chains.
            BuildHiderLeg(new Vector3(1.05f, 0.55f, 0.95f), -38f, 0f, false, darkMat, clawMat);
            BuildHiderLeg(new Vector3(1.05f, 0.55f, -0.95f), 38f, 1.7f, false, darkMat, clawMat);
            BuildHiderLeg(new Vector3(-1.05f, 0.55f, 0.95f), 38f, 3.4f, true, darkMat, clawMat);
            BuildHiderLeg(new Vector3(-1.05f, 0.55f, -0.95f), -38f, 5.1f, true, darkMat, clawMat);
            _hiderOpenRoot.AddChild(new OmniLight3D
            {
                Name = "HiderOpenLight", Position = new Vector3(0f, 1.4f, 0.3f),
                LightColor = new Color(0.72f, 0.88f, 1f), LightEnergy = 1.05f,
                OmniRange = 16f, OmniAttenuation = 1.1f, ShadowEnabled = false,
            });
        }

        private void BuildHiderLeg(Vector3 hip, float yawDeg, float phase, bool mirrored,
            StandardMaterial3D darkMat, StandardMaterial3D clawMat)
        {
            var basis = new Basis(Vector3.Up, Mathf.DegToRad(yawDeg));
            if (mirrored) basis = basis * new Basis(Vector3.Up, Mathf.Pi);
            var pivot = new Node3D { Name = mirrored ? "HiderLegL" : "HiderLegR", Transform = new Transform3D(basis, hip) };
            _hiderOpenRoot.AddChild(pivot);
            // Hip socket and armored femur rising to a raised knee.
            Models.Sphere(pivot, 0.40f, new Vector3(0.10f, 0.06f, 0f), _hiderOpenMat);
            Models.Box(pivot, new Vector3(2.05f, 0.34f, 0.38f), new Vector3(1.02f, 0.26f, 0f), _hiderOpenMat, new Vector3(0f, 0f, 12f));
            Models.Box(pivot, new Vector3(1.15f, 0.14f, 0.44f), new Vector3(0.78f, 0.40f, 0f), darkMat, new Vector3(0f, 0f, 12f));
            Models.Sphere(pivot, 0.38f, new Vector3(2.05f, 0.52f, 0f), darkMat);
            // Tibia dropping outward to the foot, with an armor shin plate and claw.
            Models.Box(pivot, new Vector3(1.85f, 0.30f, 0.32f), new Vector3(2.66f, -0.10f, 0f), _hiderOpenMat, new Vector3(0f, 0f, -46f));
            Models.Box(pivot, new Vector3(1.20f, 0.12f, 0.40f), new Vector3(2.62f, 0.02f, 0f), darkMat, new Vector3(0f, 0f, -46f));
            Models.Cone(pivot, 0.24f, 0.85f, new Vector3(3.52f, -0.92f, 0f), clawMat, new Vector3(0f, 0f, -135f));
            var tip = new Node3D { Name = "HiderLegTip", Position = new Vector3(3.70f, -1.05f, 0f) };
            pivot.AddChild(tip);
            _hiderLegTips.Add(tip);
            _hiderLegs.Add(new HiderLegPivot { Pivot = pivot, BaseBasis = basis, Phase = phase });
        }

        private void AddEngineFx()
        {
            if (_vis == null) return;
            _engineCol = Kind switch
            {
                EnemyKind.Fighter => new Color(1f, 0.50f, 0.18f),
                EnemyKind.Bonker => new Color(1f, 0.40f, 0.14f),
                EnemyKind.Hider => new Color(0.70f, 0.44f, 1f),
                _ => new Color(1f, 0.62f, 0.25f),
            };
            if (Kind == EnemyKind.Turret) return; // static emplacement: no engine
            Texture2D glowTex = Assets.Texture("art/ships/weapons/pulse_laser_alpha");
            if (Kind == EnemyKind.Hider)
            {
                // Shock enemy: no engine.  A blue-white charge orb at the mouth grows
                // during the wake-up and attack windup as the electric telegraph.
                _chargeMat = Models.Mat(glowTex, new Color(0.42f, 0.80f, 1f, 0f), 1f, true, true, false, true, false);
                _chargeMat.BlendMode = BaseMaterial3D.BlendModeEnum.Add;
                _chargeMat.BillboardMode = BaseMaterial3D.BillboardModeEnum.Enabled;
                _chargeMat.BillboardKeepScale = true;
                _chargeMat.CullMode = BaseMaterial3D.CullModeEnum.Disabled;
                float cr = Mathf.Max(2.2f, Radius);
                _chargeGlow = Models.Part(_vis, new QuadMesh { Size = new Vector2(cr * 1.7f, cr * 1.7f) },
                    new Vector3(0f, 0.9f, cr * 0.85f), _chargeMat);
                _chargeGlow.Name = "HiderChargeGlow";
                _chargeGlow.Visible = false;
                _engineLit = false;
                return;
            }
            _engineGlowMat = Models.Mat(glowTex, new Color(_engineCol.R, _engineCol.G, _engineCol.B, 0.75f), 1f, true, true, false, true, false);
            _engineGlowMat.BlendMode = BaseMaterial3D.BlendModeEnum.Add;
            _engineGlowMat.BillboardMode = BaseMaterial3D.BillboardModeEnum.Enabled;
            _engineGlowMat.BillboardKeepScale = true;
            _engineGlowMat.CullMode = BaseMaterial3D.CullModeEnum.Disabled;
            _trailMat = Models.Mat(glowTex, new Color(_engineCol.R, _engineCol.G, _engineCol.B, 0.3f), 1f, true, true, false, false, false);
            _trailMat.BlendMode = BaseMaterial3D.BlendModeEnum.Add;
            _trailMat.CullMode = BaseMaterial3D.CullModeEnum.Disabled;

            float r = Mathf.Max(2.2f, Radius);
            float gs = r * 0.52f;
            float rear = r * (Kind == EnemyKind.Fighter ? 1.08f : 0.98f);
            if (Kind == EnemyKind.Fighter)
            {
                _engineGlowL = Models.Part(_vis, new QuadMesh { Size = new Vector2(gs, gs) }, new Vector3(-r * 0.32f, 0.06f, -rear), _engineGlowMat);
                _engineGlowL.Name = "EngineGlowL";
                _engineGlowR = Models.Part(_vis, new QuadMesh { Size = new Vector2(gs, gs) }, new Vector3(r * 0.32f, 0.06f, -rear), _engineGlowMat);
                _engineGlowR.Name = "EngineGlowR";
            }
            else
            {
                _engineGlowL = Models.Part(_vis, new QuadMesh { Size = new Vector2(gs * 1.3f, gs * 1.3f) }, new Vector3(0f, 0.1f, -rear), _engineGlowMat);
                _engineGlowL.Name = "EngineGlow";
            }
            float trailLen = r * 1.4f;
            _engineTrail = Models.Part(_vis, new CylinderMesh { TopRadius = 0.02f, BottomRadius = r * 0.2f, Height = trailLen, RadialSegments = 12, Rings = 1 },
                new Vector3(0f, 0.05f, -rear - trailLen * 0.5f), _trailMat, new Vector3(-90f, 0f, 0f));
            _engineTrail.Name = "EngineTrail";
            _engineLit = true;
        }


        public Vector3 Center => Pos + new Vector3(0f, 1.2f, 0f);
    }
}
