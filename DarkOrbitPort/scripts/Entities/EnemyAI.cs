using System;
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
        public float Detection = 45f, Chase = 60f, Firing = 30f, MaxVel = 20f, TurnVel = 150f, Accel = 60f;
        public float FlankTime = 2f, ShootTime = 3f, ChargeVel = 40f, ChargeDelay = 2f, ChargeRecovery = 1f, BonkDamage = 10f;
        public float RisingSpeed = 15f, TimeToHide = 2f, FallChance = 0.1f;
        public int WeaponId;
        public ItemDef Weapon;
        public int Tier = 1;
        public bool IsBossVariant;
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
        private float _zigTimer;
        private float _zigOffset;
        private Vector3 _drift;
        private float _flankSide = 1f;
        private float _chargeTimer;
        private float _hideTimer;
        private float _zapSoundCd;
        private float _hitFlash;
        private float _painCd;
        private float _chatterTimer = -1f;

        private Node3D _vis;
        private Node3D _barRoot;
        private MeshInstance3D _barFill;
        private float _barWidth = 5f;

        public bool Hidden => Kind == EnemyKind.Hider && (_st == St.Hidden || _st == St.Waking);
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
            Detection = def.V("detectionRange", 45f);
            Chase = def.V("chaseRange", 60f);
            Firing = def.V("firingRange", 30f);
            MaxVel = def.V("maxVel", 20f);
            TurnVel = def.V("turnVel", kind == EnemyKind.Turret ? 105f : 150f);
            Accel = def.V("acceleration", Mathf.Max(20f, MaxVel * 2.5f));
            FlankTime = def.V("flankTime", 2f);
            ShootTime = def.V("shootTime", 4f);
            ChargeVel = def.V("chargeVel", 45f);
            ChargeDelay = def.V("chargeDelay", 2f);
            ChargeRecovery = def.V("chargeRecoveryTime", 1f);
            BonkDamage = def.V("bonkDamage", 15f);
            RisingSpeed = def.V("risingSpeed", 15f);
            TimeToHide = def.V("timeToHide", 2f);
            FallChance = def.V("fallChance", 0.1f);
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

            if (kind == EnemyKind.Hider)
            {
                _st = St.Hidden;
                _hideTimer = 0.5f + GD.Randf() * 1.5f;
                Pos.Y = gm.Map.Ground(Pos.X, Pos.Z) - 6f;
            }
            _flankTimer = Mathf.Max(1f, FlankTime) * (0.5f + GD.Randf());
            _shootTimer = Mathf.Max(1.5f, ShootTime) * (0.5f + GD.Randf());
            _flankSide = GD.Randf() < 0.5f ? -1f : 1f;
            _flankOffset = _flankSide * (30f + GD.Randf() * 30f);
            _fireCd = GD.Randf() * 1.2f;
            _chargeTimer = GD.Randf() * ChargeDelay;
            _drift = Vector3.Zero;
            BuildVisual(gm);
            _st = kind == EnemyKind.Hider ? _st : St.Chase;
            ApplyTransform();
        }

        private string SkinFor(string defName, EnemyKind kind)
        {
            string n = defName ?? "";
            switch (n)
            {
                case "IFighter": return "models/EFighter_pink";
                case "IFighter2": return "models/EFighter_yellow";
                case "IFighter3":
                case "Fighterfusion": return "models/EFighter_purp";
                case "IFighter4":
                case "superfighter": return "models/EFighter_white";
                case "IHider": return "models/EHider_64";
                case "IHiderb":
                case "IHider2": return "models/EHider_green";
                case "IHider3": return "models/EHider_red";
                case "IHider4": return "models/EHider_trans";
                case "L3HiderBoss": return "models/EHider_stripe";
                case "IBonker": return "models/EBonker_blue";
                case "IBonker2": return "models/EBonker_banded";
                case "IBonker3": return "models/EBonker_red";
                case "IBonker4":
                case "L4BonkerBoss":
                case "MiniBonker": return "models/EBonker_yellow";
                case "ITurret": return "models/ETurret_64";
                case "ITurret2": return "models/ETurret_green";
                case "ITurret3": return "models/ETurret_red";
                case "ITurret4": return "models/ETurret_trans";
            }
            return kind switch
            {
                EnemyKind.Fighter => "models/EFighter_pink",
                EnemyKind.Bonker => "models/EBonker_blue",
                EnemyKind.Hider => "models/EHider_64",
                _ => "models/ETurret_64",
            };
        }

        private void BuildVisual(GameManager gm)
        {
            _vis = new Node3D { Name = "Visual" };
            AddChild(_vis);
            float s = Radius / 4f;

            // Exact original skin for each enemy descriptor, from the ActorDef of the .wsad named
            // as its Model in objects.cfg (e.g. IFighter -> Icefighter.wsad -> EFighter_pink).
            string skinRel = SkinFor(Def != null ? Def.Name : Desc, Kind);
            Texture2D skin = Assets.Texture(skinRel);
            var mBody = Models.Mat(skin, Colors.White, 0.55f);
            var mDark = Models.Mat(skin, new Color(0.35f, 0.3f, 0.35f), 0.7f);
            var mEye = Models.Flat(new Color(1f, 0.2f, 0.15f), true);
            var mGlow = Models.Flat(Kind == EnemyKind.Hider ? new Color(0.75f, 0.5f, 1f) : new Color(1f, 0.55f, 0.2f), true);

            // Original VIPM enemy geometry decoded from models/enemies/resources/*.wsgo
            // (EFighter/EHider/EBonker/ETurret, same meshes the original .wsad actors use).
            string origMeshName = Kind switch
            {
                EnemyKind.Fighter => "enemies/efighter",
                EnemyKind.Bonker => "enemies/ebonker",
                EnemyKind.Hider => "enemies/ehider",
                _ => "enemies/eturret",
            };
            var origMesh = Assets.ObjMesh(origMeshName);
            if (origMesh != null)
            {
                var mat = Models.Mat(skin, Colors.White, 0.5f);
                mat.CullMode = BaseMaterial3D.CullModeEnum.Disabled;
                // Original WSAD enemy models face -Z in raw model space; rotate 180
                // degrees around Y so they face +Z like the game heading / forward vector.
                var orig = new MeshInstance3D
                {
                    Mesh = origMesh,
                    MaterialOverride = mat,
                    Name = origMeshName,
                    RotationDegrees = new Vector3(0f, 180f, 0f),
                };
                _vis.AddChild(orig);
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

            _barWidth = Mathf.Max(4.5f, Radius * 1.25f);
            _barRoot = new Node3D { Name = "HpBar" };
            gm.WorldRoot.AddChild(_barRoot);
            var bg = Models.Part(_barRoot, new QuadMesh { Size = new Vector2(1f, 1f) }, Vector3.Zero,
                Models.Mat(null, new Color(0f, 0f, 0f, 0.65f), 1f, true, true, false, true, true), null, new Vector3(_barWidth, 0.55f, 1f));
            bg.Name = "Bg";
            Color fillCol = Kind switch
            {
                EnemyKind.Fighter => new Color(1f, 0.75f, 0.2f),
                EnemyKind.Bonker => new Color(1f, 0.35f, 0.2f),
                EnemyKind.Hider => new Color(0.85f, 0.35f, 1f),
                _ => new Color(1f, 0.55f, 0.25f),
            };
            _barFill = Models.Part(_barRoot, new QuadMesh { Size = new Vector2(1f, 1f) }, Vector3.Zero,
                Models.Mat(null, fillCol, 1f, true, true, false, true, true), null, new Vector3(_barWidth, 0.36f, 1f));
            _barFill.Name = "Fill";
            _barRoot.Position = Pos + new Vector3(0f, Radius + 3.2f, 0f);
            _barRoot.Visible = false;
        }

        private float ActivationRange()
        {
            // Original nmeFighter/nmeBonker/nmeHider wake when the player enters detectionRange.
            if (Kind == EnemyKind.Turret) return Mathf.Max(95f, Detection);
            return Mathf.Max(10f, Detection);
        }

        public void UpdateEnemy(GameManager gm, float dt)
        {
            if (!Alive) return;
            Age += dt;
            if (_chatterTimer < 0f) _chatterTimer = 6f + GD.Randf() * 4f;
            _chatterTimer -= dt;
            _fireCd -= dt;
            _chargeTimer -= dt;
            _hideTimer -= dt;
            _zapSoundCd -= dt;
            _painCd -= dt;
            if (_hitFlash > 0f) _hitFlash -= dt;

            Vector3 pp = gm.Player.Pos;
            float dx = pp.X - Pos.X, dz = pp.Z - Pos.Z;
            float dist = Mathf.Sqrt(dx * dx + dz * dz);
            bool playerAlive = !gm.Player.IsDead;

            // Original nme.update: every enemy chatters every 6-10 s regardless of
            // whether it is awake, with a global limit of one chatter per second.
            // The original distance curve keeps distant chatter audible (floor 10/127),
            // so the player hears enemies long before the darkness reveals them.
            if (_chatterTimer <= 0f)
            {
                _chatterTimer = 6f + GD.Randf() * 4f;
                if (playerAlive && gm.GameTime - gm.LastChatterTime > 1f)
                {
                    string chatter = Def != null ? Def.Sound("chatter") : null;
                    if (!string.IsNullOrEmpty(chatter))
                    {
                        gm.LastChatterTime = gm.GameTime;
                        gm.PlayAt(chatter, Pos, 0.85f, 0.04f);
                    }
                }
            }

            if (!Awake)
            {
                if (playerAlive && dist < ActivationRange())
                {
                    Awake = true;
                    // Original nmeFighter/nmeBonker play the activate sound when they
                    // first notice the player; Hider plays it when it starts to rise.
                    if (Kind != EnemyKind.Hider && Def != null)
                    {
                        string activate = Def.Sound("activate");
                        if (!string.IsNullOrEmpty(activate))
                            gm.PlayAt(activate, Pos, 0.9f, 0.08f);
                    }
                }
                else
                {
                    if (Kind == EnemyKind.Hider)
                    {
                        float groundY = gm.Map.Ground(Pos.X, Pos.Z) - 6f;
                        if (_st == St.Hidden || _st == St.Waking)
                        {
                            _st = St.Hidden;
                            Pos.Y = groundY;
                        }
                        else
                        {
                            // Sink smoothly back underground instead of teleporting.
                            Pos.Y = Mathf.MoveToward(Pos.Y, groundY, Mathf.Max(4f, RisingSpeed) * dt);
                            CurSpeed = Mathf.MoveToward(CurSpeed, 0f, Accel * dt);
                            Pos += Forward * CurSpeed * dt + _drift * dt;
                            _drift = Vector3.Zero;
                            if (Pos.Y <= groundY + 0.05f)
                            {
                                Pos.Y = groundY;
                                _st = St.Hidden;
                                CurSpeed = 0f;
                                _hideTimer = 1f + GD.Randf();
                            }
                        }
                    }
                    else
                    {
                        // Deactivated ships coast to a stop like original targetAction 5.
                        CurSpeed = Mathf.MoveToward(CurSpeed, 0f, Accel * dt);
                        if (Mathf.Abs(CurSpeed) > 0.01f) Pos += Forward * CurSpeed * dt;
                        _drift = Vector3.Zero;
                    }
                    Pos = gm.KeepEnemiesOutOfBays(Pos);
                    ApplyTransform();
                    UpdateBar();
                    return;
                }
            }

            switch (Kind)
            {
                case EnemyKind.Fighter: UpdateFighter(gm, dt, dist, playerAlive); break;
                case EnemyKind.Bonker: UpdateBonker(gm, dt, dist, playerAlive); break;
                case EnemyKind.Hider: UpdateHider(gm, dt, dist, playerAlive); break;
                case EnemyKind.Turret: UpdateTurret(gm, dt, dist, playerAlive); break;
            }
            Pos = gm.KeepEnemiesOutOfBays(Pos);
            ApplyTransform();
            UpdateBar();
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

        private void Steer(float desiredHeading, float speedTarget, float dt)
        {
            float delta = DeltaAngle(Heading, desiredHeading);
            float maxTurn = TurnVel * dt;
            Heading = Wrap360(Heading + Mathf.Clamp(delta, -maxTurn, maxTurn));
            CurSpeed = Mathf.MoveToward(CurSpeed, speedTarget, Accel * dt);
            // Original enemies combine forward setVel with sideways velVector
            // (strafe impulses) and keep that inertia for a short time.
            Pos += (Forward * CurSpeed + _drift) * dt;
            float dl = _drift.Length();
            if (dl > 0.001f)
                _drift = _drift.MoveToward(Vector3.Zero, (dl * 2.4f + 1.5f) * dt);
        }

        private void Strafe(float amount, float dt)
        {
            if (Mathf.Abs(amount) < 0.01f) return;
            float r = Mathf.DegToRad(Heading);
            var right = new Vector3(Mathf.Cos(r), 0f, -Mathf.Sin(r));
            _drift += right * Mathf.Clamp(amount, -1f, 1f) * Mathf.Max(10f, MaxVel * 0.9f) * 2.4f * dt;
            float cap = Mathf.Max(18f, MaxVel * 1.1f);
            float dl = _drift.Length();
            if (dl > cap) _drift = _drift.Normalized() * cap;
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

        private void UpdateFighter(GameManager gm, float dt, float dist, bool playerAlive)
        {
            if (!playerAlive)
            {
                Steer(Heading + 25f, MaxVel * 0.3f, dt);
                ClampWorld(gm);
                return;
            }
            float toPlayer = HeadingTo(Pos, gm.Player.Pos);
            float aimDelta = DeltaAngle(Heading, toPlayer);
            float faceDelta = MathF.Abs(aimDelta);
            bool shooting = _shootTimer > 0f;
            if (shooting)
            {
                _shootTimer -= dt;
                // Original nmeFighter shooting phase: face the target, strafe to align
                // when off-axis, keep firing range and close or open to it.
                if (faceDelta >= 15f) Strafe(MathF.Sign(aimDelta) * Mathf.Min(1f, faceDelta / 45f), dt);
                float speed = dist > Firing ? MaxVel
                    : (dist < Firing * 0.577f ? 0f : MaxVel * 0.55f);
                Steer(toPlayer, speed, dt);
            }
            else
            {
                // Original nmeFighter flank phase: fly at a 30-60 degree offset around
                // the player at full speed, strafing into the turn, then shoot again.
                _flankTimer -= dt;
                if (_flankTimer <= 0f)
                {
                    _shootTimer = Mathf.Max(1.5f, ShootTime) * (0.5f + GD.Randf());
                    _flankTimer = Mathf.Max(1f, FlankTime) * (0.5f + GD.Randf());
                    _flankSide = -_flankSide;
                    _flankOffset = _flankSide * (30f + GD.Randf() * 30f);
                }
                float desired = toPlayer + _flankOffset;
                if (Mathf.Abs(DeltaAngle(Heading, desired)) < 15f)
                    Strafe(-Mathf.Clamp(aimDelta / 30f, -1f, 1f) * 0.75f, dt);
                Steer(desired, MaxVel, dt);
            }
            ClampWorld(gm);

            if (dist > Chase && _hitFlash <= 0f)
            {
                Awake = false;
                CurSpeed = 0f;
                _drift = Vector3.Zero;
                return;
            }
            if (Weapon != null && (Weapon.IsBeamWeapon || WeaponId == 702))
            {
                // Fusion beam fighter: continuous damage while the player is in the cone.
                if (dist <= Firing && faceDelta < 22f && !TerrainBetween(gm, Pos, gm.Player.Pos))
                {
                    gm.Player.HitFor(Weapon.Damage * 0.35f * DmgMult * dt, gm);
                    gm.SpawnBeam(Pos + Forward * Radius * 0.6f + Vector3.Up, gm.Player.Pos + Vector3.Up, new Color(1f, 0.5f, 0.25f), 0.3f);
                    if (_zapSoundCd <= 0f)
                    {
                        _zapSoundCd = 0.5f;
                        gm.PlayAt("sounds/weapons/beam", Pos, 0.5f, 0.1f);
                    }
                }
                return;
            }
            if (dist <= Firing && faceDelta < 15f && _fireCd <= 0f && !TerrainBetween(gm, Pos, gm.Player.Pos))
            {
                FireGunAtPlayer(gm, gm.Player.Pos);
                _fireCd = Mathf.Max(0.3f, (Weapon.Delay > 0f ? Weapon.Delay / 1000f : 1f)) * (0.85f + GD.Randf() * 0.3f);
                gm.PlayAt(Def.Sound("attack"), Pos, 0.6f, 0.12f);
            }
        }

        private void UpdateBonker(GameManager gm, float dt, float dist, bool playerAlive)
        {
            Vector3 playerPos = gm.Player.Pos;
            switch (_st)
            {
                case St.Idle:
                    _st = St.Chase;
                    break;
                case St.Chase:
                    if (!playerAlive) { Steer(Heading + 20f, 0f, dt); ClampWorld(gm); break; }
                    {
                        float desired = HeadingTo(Pos, playerPos);
                        float speed = dist > Mathf.Max(10f, Firing) ? MaxVel : 0f;
                        Steer(desired, speed, dt);
                        ClampWorld(gm);
                        float chargeRange = Def.V("chargeRange", 0f);
                        float triggerDist = chargeRange > 0f ? chargeRange : Mathf.Max(Firing + 20f, Detection * 0.85f);
                        if ((dist < triggerDist || dist < Radius + 22f) && _chargeTimer <= 0f && MathF.Abs(DeltaAngle(Heading, desired)) < 35f)
                        {
                            _st = St.Charge;
                            _t = 0f;
                            CurSpeed = Mathf.Max(CurSpeed, MaxVel);
                            gm.PlayAt(Def.Sound("attack"), Pos, 0.65f, 0.12f);
                        }
                        if (dist > Chase && _hitFlash <= 0f)
                        {
                            Awake = false;
                            CurSpeed = 0f;
                            _drift = Vector3.Zero;
                        }
                    }
                    break;
                case St.Charge:
                    _t += dt;
                    if (playerAlive)
                    {
                        float des = HeadingTo(Pos, playerPos);
                        Heading = Wrap360(Heading + Mathf.Clamp(DeltaAngle(Heading, des), -40f * dt, 40f * dt));
                    }
                    CurSpeed = Mathf.MoveToward(CurSpeed, Mathf.Max(ChargeVel, MaxVel), Mathf.Max(20f, Accel) * dt);
                    Pos += (Forward * CurSpeed + _drift) * dt;
                    _drift = _drift.MoveToward(Vector3.Zero, (_drift.Length() * 2.5f + 1f) * dt);
                    ClampWorld(gm);
                    if (playerAlive && dist < Radius + 3.4f)
                    {
                        gm.Player.HitFor(BonkDamage * DmgMult, gm);
                        Vector3 away = (playerPos - Pos);
                        away.Y = 0f;
                        if (away.LengthSquared() < 0.01f) away = -Forward;
                        gm.Player.Knockback(away.Normalized() * 34f + Forward * 12f);
                        gm.ExplosionFx(gm.Player.Pos, 5f, 1.2f);
                        gm.Audio.Play("sounds/collision/hit2", 0.55f, 0.12f);
                        _st = St.Recover;
                        _t = 0f;
                        _chargeTimer = ChargeDelay;
                    }
                    else if (_t > 2.4f)
                    {
                        _st = St.Recover;
                        _t = 0f;
                        _chargeTimer = ChargeDelay;
                    }
                    break;
                case St.Recover:
                    _t += dt;
                    CurSpeed = Mathf.MoveToward(CurSpeed, 0f, Mathf.Max(20f, Accel) * 1.5f * dt);
                    Heading = Wrap360(Heading + 50f * dt * _flankSide);
                    Pos += (Forward * CurSpeed + _drift) * dt;
                    _drift = _drift.MoveToward(Vector3.Zero, (_drift.Length() * 2.5f + 1f) * dt);
                    ClampWorld(gm);
                    if (_t >= ChargeRecovery) _st = St.Chase;
                    break;
            }
        }

        private void UpdateHider(GameManager gm, float dt, float dist, bool playerAlive)
        {
            float ground = gm.Map.Ground(Pos.X, Pos.Z);
            switch (_st)
            {
                case St.Idle:
                    _st = St.Hidden;
                    _hideTimer = 0.6f + GD.Randf();
                    break;
                case St.Hidden:
                    Pos.Y = ground - 6f;
                    CurSpeed = 0f;
                    _drift = Vector3.Zero;
                    // Original nmeHider: when the player enters detectionRange, wait
                    // timeToHide * (0.5..1.5) underground, then play the activate sound
                    // and rise.  The sound comes before the enemy is visible.
                    if (_hideTimer <= 0f && playerAlive && dist < Detection)
                    {
                        _st = St.Waking;
                        _t = Mathf.Max(0.4f, TimeToHide) * (0.5f + GD.Randf());
                    }
                    break;
                case St.Waking:
                    Pos.Y = ground - 6f;
                    CurSpeed = 0f;
                    _t -= dt;
                    if (_t <= 0f)
                    {
                        _st = St.Rising;
                        if (gm != null && gm.Audio != null && Def != null)
                        {
                            string activate = Def.Sound("activate");
                            if (!string.IsNullOrEmpty(activate)) gm.PlayAt(activate, Pos, 0.9f, 0.1f);
                        }
                    }
                    break;
                case St.Rising:
                    Pos.Y = Mathf.MoveToward(Pos.Y, gm.Map.PlayHeight, Mathf.Max(4f, RisingSpeed) * dt);
                    if (Pos.Y >= gm.Map.PlayHeight - 0.05f)
                    {
                        Pos.Y = gm.Map.PlayHeight;
                        _st = St.Hover;
                        _zigTimer = 0f;
                        _zigOffset = 0f;
                        CurSpeed = 0f;
                        _fireCd = 0f;
                    }
                    break;
                case St.Hover:
                    if (!playerAlive)
                    {
                        Steer(Heading + 25f, MaxVel * 0.25f, dt);
                    }
                    else
                    {
                        float toPlayer = HeadingTo(Pos, gm.Player.Pos);
                        float aimDelta = DeltaAngle(Heading, toPlayer);
                        float faceDelta = MathF.Abs(aimDelta);
                        if (dist <= Firing)
                        {
                            // Original state 3: close on the target and fire lightning.
                            float speed = dist < Firing * 0.5f ? -MaxVel * 0.25f : 0f;
                            Steer(toPlayer, speed, dt);
                            if (faceDelta < 32f && Weapon != null && !TerrainBetween(gm, Pos, gm.Player.Pos))
                            {
                                float dps = Weapon.Damage * 0.5f * DmgMult;
                                gm.Player.HitFor(dps * dt, gm);
                                gm.SpawnBeam(Pos + Forward * Radius * 0.5f + new Vector3(0f, 1.4f, 0f), gm.Player.Pos + new Vector3(0f, 1f, 0f), new Color(0.65f, 0.85f, 1f), 0.4f);
                                if (_zapSoundCd <= 0f)
                                {
                                    _zapSoundCd = 0.55f;
                                    gm.PlayAt("sounds/weapons/lightning", Pos, 0.6f, 0.12f);
                                }
                            }
                        }
                        else
                        {
                            // Original state 2: zigzag approach, heading to target +/-30 deg,
                            // picking a new zigzag angle every 1.5-3.0 s.
                            _zigTimer -= dt;
                            if (_zigTimer <= 0f)
                            {
                                _zigTimer = 1.5f + GD.Randf() * 1.5f;
                                _zigOffset = GD.Randf() * 60f - 30f;
                            }
                            float desired = toPlayer + _zigOffset;
                            if (Mathf.Abs(DeltaAngle(Heading, desired)) < 15f)
                                Strafe(-Mathf.Clamp(aimDelta / 35f, -1f, 1f) * 0.65f, dt);
                            Steer(desired, MaxVel, dt);
                        }
                    }
                    ClampWorld(gm);
                    if (dist > Chase && _hitFlash <= 0f)
                    {
                        _st = St.Sinking;
                    }
                    break;
                case St.Sinking:
                    CurSpeed = Mathf.MoveToward(CurSpeed, 0f, Accel * dt);
                    Pos += (Forward * CurSpeed + _drift) * dt;
                    _drift = _drift.MoveToward(Vector3.Zero, (_drift.Length() * 2.5f + 1f) * dt);
                    Pos.Y -= Mathf.Max(4f, RisingSpeed) * dt;
                    if (Pos.Y <= ground - 6f)
                    {
                        Pos.Y = ground - 6f;
                        CurSpeed = 0f;
                        _drift = Vector3.Zero;
                        _st = St.Hidden;
                        _hideTimer = 1.4f + GD.Randf() * 1.6f;
                        Awake = false;
                    }
                    break;
            }
        }

        private void UpdateTurret(GameManager gm, float dt, float dist, bool playerAlive)
        {
            if (!playerAlive) return;
            float desired = HeadingTo(Pos, gm.Player.Pos);
            float maxTurn = 100f * dt;
            Heading = Wrap360(Heading + Mathf.Clamp(DeltaAngle(Heading, desired), -maxTurn, maxTurn));
            if (dist > 95f) return;
            if (Weapon != null && MathF.Abs(DeltaAngle(Heading, desired)) < 8f && _fireCd <= 0f)
            {
                Vector3 from = Pos + Forward * (Radius * 0.7f + 0.6f);
                float speed = Weapon.MaxVel > 5f ? Weapon.MaxVel : 55f;
                float life = Mathf.Clamp(Weapon.Range, 0.8f, 4.5f);
                gm.SpawnEnemyProjectile(from, Forward, speed, Weapon.Damage * DmgMult, Weapon, 1.0f, life);
                _fireCd = Mathf.Max(0.4f, (Weapon.Delay > 0f ? Weapon.Delay / 1000f : 1f));
                gm.PlayAt(Def.Sound("attack"), Pos, 0.6f, 0.08f);
            }
        }

        public void Hit(float damage, GameManager gm)
        {
            if (!Targetable) return;
            Awake = true;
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
            }
            // Original nme.hitFor: pain sound only for hits over 2 damage, at most every 0.5 s.
            if (_painCd <= 0f && rawDamage > 2f && Def != null)
            {
                _painCd = 0.5f;
                gm.PlayAt(Def.Sound("pain"), Pos, 0.55f, 0.12f);
            }
            if (Hp <= 0f) Kill(gm);
        }

        public void Kill(GameManager gm)
        {
            if (!Alive) return;
            Alive = false;
            Visible = false;
            if (_barRoot != null) _barRoot.Visible = false;
            gm.OnEnemyKilled(this);
        }

        private void ApplyTransform()
        {
            Position = Pos;
            Rotation = new Vector3(0f, Mathf.DegToRad(Heading), 0f);
            if (_vis != null && Kind == EnemyKind.Hider)
            {
                _vis.Visible = _st != St.Hidden && _st != St.Waking;
            }
            if (_vis != null && _hitFlash > 0f)
            {
                _vis.Scale = new Vector3(1.1f, 1.1f, 1.1f);
            }
            else if (_vis != null)
            {
                _vis.Scale = Vector3.One;
            }
        }

        private void UpdateBar()
        {
            if (_barRoot == null) return;
            bool show = Alive && Awake && Targetable && Hp < MaxHp - 0.01f;
            _barRoot.Visible = show;
            if (!show) return;
            _barRoot.Position = Pos + new Vector3(0f, Radius + 3.2f, 0f);
            float frac = MaxHp > 0f ? Mathf.Clamp(Hp / MaxHp, 0f, 1f) : 0f;
            if (_barFill != null) _barFill.Scale = new Vector3(Mathf.Max(0.001f, _barWidth * frac), 0.36f, 1f);
        }

        public Vector3 Center => Pos + new Vector3(0f, 1.2f, 0f);
    }
}
