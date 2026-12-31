using System;
using System.Collections.Generic;
using Godot;
using DarkOrbitPort.Combat;
using DarkOrbitPort.Core;
using DarkOrbitPort.Data;

namespace DarkOrbitPort.Entities
{
    /// <summary>
    /// Player ship physics, weapons and survival logic (port of dark.player / I_Weapon).
    /// Flight uses a single flight plane at map.PlayHeight with an XZ velocity for strafing/knockback.
    /// </summary>
    public sealed partial class PlayerController : Node3D
    {
        public Vector3 Pos;
        public float Heading;
        public float Bank;
        public float CurSpeed;
        public Vector3 Velocity;
        public float Hull;
        public float Shield;
        public float Mana;
        public float MaxHull = 100f;
        public float MaxShield;
        public float MaxMana = 400f;
        public float ShieldRecharge;
        public float ManaRecharge = 15f;
        public float MaxVel = 30f;
        public float MinVel = 20f;
        public float TurnVel = 250f;
        public float Accel = 30f;
        public float StrafeVel = 20f;
        public float MassAdj = 1f;
        public int GunSlots = 1;
        public float BaseCargo = 150f;

        public int HullId = 601, EngineId = 501, ShieldId = 401;
        public readonly int[] Primary = { 101, 0, 0, 0 };
        public readonly bool[] PrimaryEnabled = { true, true, true, true };
        public readonly SecondarySlotData[] Secondary =
        {
            new SecondarySlotData { ItemId = 201, Ammo = 10 },
            new SecondarySlotData(),
            new SecondarySlotData(),
        };
        public readonly HashSet<int> Unlocked = new HashSet<int>();
        public readonly HashSet<int> Owned = new HashSet<int>();
        public int CargoBonus;
        public float Cargo;
        public float CargoCapacity => BaseCargo + CargoBonus;
        public int SecondaryIdx;
        public Vector3 RespawnPoint;
        public float RespawnHeading = 0f;
        public bool IsDead;
        public float DeathTimer;

        private float[] _slotCd = new float[4];
        private bool[] _charging = new bool[4];
        private float[] _chargeTime = new float[4];
        private Projectile[] _chargeProj = new Projectile[4];
        private float _secCd;
        private bool _qWasDown;
        private float _shieldDelay;
        private float _shieldFlash;
        private Vector3 _shieldBase = Vector3.One;
        private float _hitSoundCd;
        private float _beamSoundCd;
        private readonly bool[] _beamFiring = new bool[4];
        private float _thrustSoundCd;
        private float _ammoWarnCd;
        private int _gunCycle = -1;
        private float _desiredHeading;
        private float _joyTurnRate;
        private Vector2 _lastMousePos;
        private SpotLight3D _shipLight;
        private OmniLight3D _shipPointLight;
        private Node3D _visual;
        private MeshInstance3D _engineGlow;
        private Node3D _contrailNode;
        private ImmediateMesh _contrailMesh;
        private StandardMaterial3D _contrailMat;
        private readonly List<Vector3> _trailL = new List<Vector3>();
        private readonly List<Vector3> _trailR = new List<Vector3>();
        private const int ContrailSamples = 18;
        private const float ContrailSpacing = 0.75f;
        private float _rearNozzleZ = -2.35f;
        private Color _trailColor = new Color(0.45f, 0.8f, 1f);
        private float _contrailFade;
        private int _contrailSegmentsCache;
        private int _contrailRibbonVerts;
        private int _contrailVertexCount;
        private float _contrailHeadWidth;
        private float _contrailTailWidth;
        private float _contrailCurvedDeg;
        public int ContrailSegments => _contrailSegmentsCache;
        public int ContrailVertexCount => _contrailVertexCount;
        public float ContrailHeadWidth => _contrailHeadWidth;
        public float ContrailTailWidth => _contrailTailWidth;
        public float ContrailCurvedDeg => _contrailCurvedDeg;
        public bool ContrailVisible => _contrailNode != null && GodotObject.IsInstanceValid(_contrailNode) && _contrailNode.Visible;
        private Vector3 _glowBase = Vector3.One;
        private MeshInstance3D _shieldBubble;
        private readonly MeshInstance3D[] _mounts = new MeshInstance3D[4];
        private readonly Node3D[] _mountRoots = new Node3D[4];

        // 2001 traversal scale.  items.dat / player.java values stay exact
        // (Engine 1: maxVel=30, minVel=-20, accel=30, strafeVel=20, turnVel=250)
        // for the HUD and per-tick maths, while cruise reaches the original
        // afterburner-class 60 units/s and strafe tops at 50 units/s so ice.wdat
        // cross-time matches the 2001 original.  Acceleration uses 3x the
        // 30 Hz tick impulse (90 u/s^2) for the same time-to-cruise.
        public const float CruiseScale = 2f;
        public const float StrafeScale = 2.5f;
        public const float ThrustScale = 3f;
        public const float ReverseScale = 2f;
        public float TopSpeed => MaxVel * CruiseScale;
        public float TopStrafe => StrafeVel * StrafeScale;
        public float ThrottlePct => TopSpeed > 0f ? Mathf.Clamp(CurSpeed / TopSpeed, 0f, 1f) : 0f;
        public float ShieldDelayLeft => _shieldDelay;
        public Vector3 Forward
        {
            get
            {
                float r = Mathf.DegToRad(Heading);
                return new Vector3(Mathf.Sin(r), 0f, Mathf.Cos(r));
            }
        }

        private static readonly Vector3[] MountLocal =
        {
            new Vector3(-1.55f, 0.38f, 1.2f),
            new Vector3(1.55f, 0.38f, 1.2f),
            new Vector3(-2.5f, 0.22f, -0.2f),
            new Vector3(2.5f, 0.22f, -0.2f),
        };

        public bool SlotAllowed(int slot)
        {
            if (slot <= 0) return true;
            return slot < GunSlots;
        }

        public static bool IsAllowedSlot(int slot, int gunSlots)
        {
            return slot <= 0 || slot < gunSlots;
        }

        public void RecomputeStats(GameManager gm, bool full)
        {
            float oldMaxHull = MaxHull, oldMaxShield = MaxShield, oldMaxMana = MaxMana;
            var hull = gm.Items.Get(HullId);
            var eng = gm.Items.Get(EngineId);
            var sh = gm.Items.Get(ShieldId);
            MaxHull = hull != null && hull.Hp > 0f ? hull.Hp : 100f;
            BaseCargo = hull != null && hull.Res > 0f ? hull.Res : 150f;
            MaxShield = sh != null && sh.Hp > 0f ? sh.Hp : 0f;
            ShieldRecharge = sh != null ? Mathf.Max(0f, sh.Recharge) : 0f;
            MaxMana = eng != null && eng.Res > 0f ? eng.Res : 400f;
            ManaRecharge = eng != null && eng.Recharge > 0f ? eng.Recharge : 12f;
            MaxVel = eng != null && eng.MaxVel > 0f ? eng.MaxVel : 20f;
            MinVel = eng != null && MathF.Abs(eng.MinVel) > 0.1f ? MathF.Abs(eng.MinVel) : 20f;
            TurnVel = eng != null && eng.TurnVel > 0f ? eng.TurnVel : 120f;
            Accel = eng != null && eng.Accel > 0f ? eng.Accel : 20f;
            StrafeVel = eng != null && eng.StrafeVel > 0f ? eng.StrafeVel : 8f;
            MassAdj = hull != null && hull.MassAdjust > 0f ? hull.MassAdjust : 1f;
            var slots = gm.ShipSlots(HullId);
            GunSlots = slots != null ? Mathf.Max(1, slots.GunCount) : 1;
            if (full)
            {
                Hull = MaxHull;
                Shield = MaxShield;
                Mana = MaxMana;
            }
            else
            {
                if (MaxHull > oldMaxHull) Hull += MaxHull - oldMaxHull;
                if (MaxShield > oldMaxShield) Shield += MaxShield - oldMaxShield;
                if (MaxMana > oldMaxMana) Mana += MaxMana - oldMaxMana;
                Hull = Mathf.Clamp(Hull, 1f, MaxHull);
                Shield = Mathf.Clamp(Shield, 0f, MaxShield);
                Mana = Mathf.Clamp(Mana, 0f, MaxMana);
            }
        }

        private void EnsureShipLights()
        {
            if (_shipLight != null) return;
            // Original player.java: shipLight is a forward spot at (0,5,5), umbra 50,
            // penumbra 110, range 100, pitched 10 degrees down; shipPointLight is an omni
            // at (0,4,0) with constant 0.8 + linear 0.05 attenuation.  In Godot units the
            // omni gets range 52 so it paints a natural local pool on terrain and walls.
            _shipLight = new SpotLight3D
            {
                Name = "ShipLight",
                Position = new Vector3(0f, 5f, 4f),
                RotationDegrees = new Vector3(-14f, 180f, 0f),
                LightColor = new Color(0.80f, 0.92f, 1f),
                // Original player.java light is a gentle forward pool, not a floodlight;
                // 7.5 here blew nearby enemy skins out to flat white under Linear tonemap.
                LightEnergy = 2.4f,
                SpotRange = 150f,
                SpotAngle = 62f,
                SpotAngleAttenuation = 0.42f,
                SpotAttenuation = 0.55f,
                ShadowEnabled = false,
            };
            AddChild(_shipLight);
            _shipPointLight = new OmniLight3D
            {
                Name = "ShipPointLight",
                Position = new Vector3(0f, 4f, 0f),
                LightColor = new Color(0.80f, 0.92f, 1f),
                LightEnergy = 1.05f,
                OmniRange = 64f,
                OmniAttenuation = 1.0f,
                ShadowEnabled = false,
            };
            AddChild(_shipPointLight);
        }

        public void SyncDesiredHeading()
        {
            _desiredHeading = Heading;
        }

        public void RebuildVisuals(GameManager gm)
        {
            EnsureShipLights();
            if (_visual != null)
            {
                _visual.QueueFree();
                _visual = null;
            }
            for (int i = 0; i < 4; i++)
            {
                _mounts[i] = null;
                _mountRoots[i] = null;
            }
            _visual = Models.PlayerShipVisual(HullId, out _engineGlow, out _shieldBubble);
            _glowBase = _engineGlow != null ? _engineGlow.Scale : Vector3.One;
            _shieldBase = _shieldBubble != null ? _shieldBubble.Scale : Vector3.One;
            _shieldFlash = 0f;
            // Original fx_Contrail: twin additive ribbons trailing from the engine nozzles.
            _rearNozzleZ = HullId switch { 602 => -3.6f, 603 => -2.4f, 604 => -3.5f, _ => -2.35f };
            _trailColor = HullId switch
            {
                602 => new Color(0.35f, 0.72f, 1f),
                603 => new Color(0.3f, 0.95f, 1f),
                604 => new Color(0.7f, 0.45f, 1f),
                _ => new Color(0.45f, 0.8f, 1f),
            };
            ResetContrail();
            AddChild(_visual);
            EnsureContrailNode(gm);
            RebuildMounts(gm);
        }

        private void EnsureContrailNode(GameManager gm)
        {
            if (_contrailNode != null && GodotObject.IsInstanceValid(_contrailNode)) return;
            _contrailMesh = new ImmediateMesh();
            _contrailMat = Models.Flat(Colors.White, true, true);
            _contrailMat.BlendMode = BaseMaterial3D.BlendModeEnum.Add;
            _contrailMat.VertexColorUseAsAlbedo = true;
            _contrailMat.CullMode = BaseMaterial3D.CullModeEnum.Disabled;
            _contrailNode = new MeshInstance3D
            {
                Name = "ThrusterRibbon",
                Mesh = _contrailMesh,
                MaterialOverride = _contrailMat,
                CastShadow = GeometryInstance3D.ShadowCastingSetting.Off,
                Visible = false,
            };
            Node host = (Node)gm.FxRoot ?? gm;
            host.AddChild(_contrailNode);
        }

        public void ResetContrail()
        {
            _trailL.Clear();
            _trailR.Clear();
            _contrailFade = 0f;
            _contrailSegmentsCache = 0;
            _contrailVertexCount = 0;
            _contrailHeadWidth = 0f;
            _contrailTailWidth = 0f;
            _contrailCurvedDeg = 0f;
            if (_contrailMesh != null) _contrailMesh.ClearSurfaces();
            if (_contrailNode != null && GodotObject.IsInstanceValid(_contrailNode)) _contrailNode.Visible = false;
        }

        /// <summary>
        /// Original fx_Contrail: record nozzle world positions, then build two tapered,
        /// fading triangle ribbons that keep the ship's curved flight path behind them.
        /// </summary>
        private void UpdateContrail(GameManager gm, float dt)
        {
            if (gm == null) return;
            if (_contrailNode == null || !GodotObject.IsInstanceValid(_contrailNode)) EnsureContrailNode(gm);
            if (_contrailNode == null) return;
            if (IsDead || gm.State != GameState.Playing)
            {
                if (_trailL.Count > 0 || _contrailNode.Visible) ResetContrail();
                return;
            }
            float thr = Mathf.Clamp(Mathf.Max(ThrottlePct, Velocity.Length() / Mathf.Max(1f, TopSpeed)), 0f, 1f);
            if (CurSpeed > 1f) thr = Mathf.Max(thr, Mathf.Clamp(Mathf.Abs(CurSpeed) / Mathf.Max(1f, TopSpeed), 0f, 1f) * 0.85f);
            Basis basis = Basis.FromEuler(new Vector3(0f, Mathf.DegToRad(Heading), 0f)) * Basis.FromEuler(new Vector3(0f, 0f, Mathf.DegToRad(Bank)));
            Vector3 nl = Pos + basis * new Vector3(-0.62f, 0.05f, _rearNozzleZ + 0.15f);
            Vector3 nr = Pos + basis * new Vector3(0.62f, 0.05f, _rearNozzleZ + 0.15f);
            bool moved = _trailL.Count == 0 || nl.DistanceTo(_trailL[0]) >= ContrailSpacing;
            if (_trailL.Count == 0)
            {
                _trailL.Add(nl);
                _trailR.Add(nr);
            }
            else if (moved)
            {
                _trailL.Insert(0, nl);
                _trailR.Insert(0, nr);
                while (_trailL.Count > ContrailSamples)
                {
                    _trailL.RemoveAt(_trailL.Count - 1);
                    _trailR.RemoveAt(_trailR.Count - 1);
                }
            }
            else
            {
                // Head follows the nozzle smoothly between distance samples.
                _trailL[0] = nl;
                _trailR[0] = nr;
            }
            if (thr < 0.05f && !moved)
            {
                _contrailFade += dt;
                if (_contrailFade >= 0.05f)
                {
                    _contrailFade = 0f;
                    if (_trailL.Count > 1)
                    {
                        _trailL.RemoveAt(_trailL.Count - 1);
                        _trailR.RemoveAt(_trailR.Count - 1);
                    }
                }
            }
            else _contrailFade = 0f;

            int n = Mathf.Min(_trailL.Count, _trailR.Count);
            if (n < 2 || (thr < 0.02f && n < 3))
            {
                _contrailMesh.ClearSurfaces();
                _contrailNode.Visible = false;
                _contrailVertexCount = 0;
                _contrailSegmentsCache = 0;
                _contrailHeadWidth = 0f;
                _contrailTailWidth = 0f;
                _contrailCurvedDeg = 0f;
                return;
            }
            _contrailSegmentsCache = n;
            float headHalf = 0.26f + 0.30f * thr;
            const float tailHalf = 0.02f;
            float amp = Mathf.Clamp(0.32f + 0.68f * thr, 0f, 1f);
            _contrailMesh.ClearSurfaces();
            _contrailMesh.SurfaceBegin(Mesh.PrimitiveType.Triangles, _contrailMat);
            _contrailRibbonVerts = 0;
            BuildRibbonStrip(_trailL, n, headHalf, tailHalf, amp);
            BuildRibbonStrip(_trailR, n, headHalf, tailHalf, amp);
            _contrailMesh.SurfaceEnd();
            _contrailNode.Visible = true;
            _contrailHeadWidth = headHalf * 2f;
            _contrailTailWidth = tailHalf * 2f;
            _contrailVertexCount = _contrailRibbonVerts;
            Vector3 t0 = _trailL[0] - _trailL[1];
            Vector3 t1 = _trailL[n - 2] - _trailL[n - 1];
            t0.Y = 0f; t1.Y = 0f;
            _contrailCurvedDeg = t0.LengthSquared() > 1e-5f && t1.LengthSquared() > 1e-5f
                ? Mathf.RadToDeg(Mathf.Acos(Mathf.Clamp(t0.Normalized().Dot(t1.Normalized()), -1f, 1f))) : 0f;
        }

        private void BuildRibbonStrip(List<Vector3> pts, int n, float headHalf, float tailHalf, float amp)
        {
            // ImmediateMesh has no index buffer, so build the two triangle edges per
            // sample and emit each ribbon quad as two triangles (6 vertices).
            Color head = _trailColor;
            var vL = new Vector3[n];
            var vR = new Vector3[n];
            var cL = new Color[n];
            var cR = new Color[n];
            for (int i = 0; i < n; i++)
            {
                Vector3 p = pts[i];
                Vector3 a = i == 0 ? pts[0] : pts[i - 1];
                Vector3 b = i == 0 ? pts[1] : p;
                Vector3 tan = a - b;
                tan.Y = 0f;
                if (tan.LengthSquared() < 1e-6f) tan = new Vector3(0f, 0f, -1f);
                tan = tan.Normalized();
                Vector3 side = tan.Cross(Vector3.Up).Normalized();
                if (side.LengthSquared() < 1e-6f) side = Vector3.Right;
                float t = n > 1 ? i / (float)(n - 1) : 0f;
                float half = Mathf.Lerp(headHalf, tailHalf, Mathf.Pow(t, 0.8f));
                float alpha = Mathf.Clamp(Mathf.Pow(1f - t, 1.45f) * amp, 0f, 1f);
                float cr = Mathf.Lerp(head.R, head.R * 0.4f, t);
                float cg = Mathf.Lerp(head.G, head.G * 0.55f, t);
                float cb = head.B;
                vL[i] = p + side * half;
                vR[i] = p - side * half;
                cL[i] = new Color(cr, cg, cb, alpha);
                cR[i] = new Color(cr, cg, cb, alpha * 0.62f);
            }
            for (int i = 0; i < n - 1; i++)
            {
                EmitRibbonVert(vL[i], cL[i]);
                EmitRibbonVert(vR[i], cR[i]);
                EmitRibbonVert(vL[i + 1], cL[i + 1]);
                EmitRibbonVert(vR[i], cR[i]);
                EmitRibbonVert(vR[i + 1], cR[i + 1]);
                EmitRibbonVert(vL[i + 1], cL[i + 1]);
                _contrailRibbonVerts += 6;
            }
        }

        private void EmitRibbonVert(Vector3 v, Color c)
        {
            _contrailMesh.SurfaceSetColor(c);
            _contrailMesh.SurfaceAddVertex(v);
        }

        public void RebuildMounts(GameManager gm)
        {
            for (int i = 0; i < 4; i++)
            {
                if (_mountRoots[i] != null)
                {
                    _mountRoots[i].QueueFree();
                    _mountRoots[i] = null;
                    _mounts[i] = null;
                }
            }
            if (_visual == null) return;
            for (int i = 0; i < 4; i++)
            {
                int id = Primary[i];
                if (id == 0) continue;
                var item = gm.Items.Get(id);
                if (item == null) continue;
                var root = new Node3D { Name = "Mount" + i, Position = MountLocal[i] };
                _visual.AddChild(root);
                _mountRoots[i] = root;
                Color col = new Color(item.R / 255f, item.G / 255f, item.B / 255f);
                MeshInstance3D mi = null;
                string model = item.Models != null && item.Models.Length > 0 ? item.Models[0] : null;
                if (!string.IsNullOrEmpty(model) && model != "0")
                {
                    mi = Assets.ModelNode(model, item.Texture, new Color(0.85f, 0.9f, 1f), 2.4f);
                }
                if (mi == null)
                {
                    mi = Models.Box(root, new Vector3(0.28f, 0.28f, 1.9f), new Vector3(0f, 0f, 0.6f), Models.Flat(col, false));
                    if (mi.GetParent() == null) root.AddChild(mi);
                }
                else
                {
                    root.AddChild(mi);
                    mi.RotateY(Mathf.Pi);
                }
                _mounts[i] = mi;
                root.Visible = SlotAllowed(i) && PrimaryEnabled[i];
            }
        }

        public void ResetForLevel(GameManager gm)
        {
            EnsureShipLights();
            Pos = new Vector3(RespawnPoint.X, gm.Map.PlayHeight, RespawnPoint.Z);
            Heading = RespawnHeading;
            _desiredHeading = Heading;
            _lastMousePos = gm.GetViewport().GetMousePosition();
            Bank = 0f;
            _joyTurnRate = 0f;
            CurSpeed = 0f;
            Velocity = Vector3.Zero;
            IsDead = false;
            DeathTimer = 0f;
            _shieldDelay = 0f;
            for (int i = 0; i < 4; i++)
            {
                _charging[i] = false;
                _chargeProj[i] = null;
                _chargeTime[i] = 0f;
                _slotCd[i] = 0f;
            }
            _secCd = 0f;
            if (_visual != null) _visual.Visible = true;
            RecomputeStats(gm, true);
            if (_visual == null) RebuildVisuals(gm);
            UpdateVisuals(gm, 0f);
        }

        public Vector3 MuzzlePos(int slot)
        {
            float r = Mathf.DegToRad(Heading);
            float c = MathF.Cos(r), s = MathF.Sin(r);
            Vector3 l = MountLocal[slot & 3];
            return new Vector3(Pos.X + l.X * c + l.Z * s, Pos.Y + l.Y, Pos.Z - l.X * s + l.Z * c);
        }

        public Vector3 AimDir(GameManager gm)
        {
            // In joypad mode fixed-distance forward aim keeps normal guns pointing forward;
            // mortar and lightning use the softly snapped gm.JoyAimPoint separately.
            if (gm.Controls != null && gm.Controls.IsJoypadActive) return Forward;
            Vector3 d = gm.MouseWorld - Pos;
            d.Y = 0f;
            if (d.LengthSquared() < 4f) return Forward;
            return d.Normalized();
        }

        private static Vector3 DirFromDeg(float deg)
        {
            float r = Mathf.DegToRad(deg);
            return new Vector3(Mathf.Sin(r), 0f, Mathf.Cos(r));
        }

        public void UpdatePlayer(GameManager gm, float dt)
        {
            if (dt <= 0f) return;
            _hitSoundCd -= dt;
            _beamSoundCd -= dt;
            _thrustSoundCd -= dt;
            _ammoWarnCd -= dt;
            _shieldDelay -= dt;
            _shieldFlash = Mathf.MoveToward(_shieldFlash, 0f, 2.6f * dt);

            if (IsDead)
            {
                DeathTimer -= dt;
                Pos += Velocity * dt;
                Velocity = Velocity.MoveToward(Vector3.Zero, 10f * dt);
                Heading = EnemyAI.Wrap360(Heading + 90f * dt);
                Bank = Mathf.MoveToward(Bank, 0f, 80f * dt);
                UpdateVisuals(gm, dt);
                if ((gm.Controls.JustPressed(Controls.Fire) || gm.Controls.JustPressed(Controls.AdvanceText)) && DeathTimer < 0f)
                {
                    Respawn(gm);
                }
                return;
            }

            var c = gm.Controls;
            float manaCostScale = 0.6f;

            // Keyboard thrust plus analog controller thrust/brake/cruise.  The analog
            // value scales acceleration, while mass, energy drain, speed clamp and turn
            // rate limits stay exactly the same as the keyboard flight model.
            // Keyboard input is digital full-scale (1.0) and never passes through the
            // controller sensitivity multiplier or StickCurve power curve.  Analog
            // pad/stick axes only fill in when the keyboard is not pressing that axis.
            bool joy = c.IsJoypadActive;
            bool flight = joy && c.IsFlightProfile;
            float kbMove = (c.KeyDown(Controls.Forward) ? 1f : 0f) - (c.KeyDown(Controls.Backward) ? 1f : 0f);
            float moveIn = kbMove;
            float joySens = c.Sensitivity;
            bool singleStick = false;
            if (joy)
            {
                if (flight)
                {
                    float fy = c.FlightMoveAxis() * joySens;
                    if (MathF.Abs(kbMove) < 0.01f && MathF.Abs(fy) > 0.01f) moveIn = fy;
                }
                else
                {
                    c.GamepadTurnStick(out float rx0, out float ry0);
                    singleStick = MathF.Abs(rx0) < 0.01f && MathF.Abs(ry0) < 0.01f;
                    float jy = c.GamepadMoveAxis() * joySens;
                    if (MathF.Abs(kbMove) < 0.01f && MathF.Abs(jy) > 0.01f) moveIn = jy;
                }
            }
            // player.java accelerate(): setVel += accel * massAdj * tick * input.
            // One dt multiply only (no double delta); ReverseScale keeps the
            // original minVel ratio and ThrustScale reaches TopSpeed at 90 u/s^2.
            if (moveIn > 0f) CurSpeed += Accel * MassAdj * ThrustScale * moveIn * dt;
            else if (moveIn < 0f) CurSpeed += Accel * MassAdj * ThrustScale * moveIn * dt;
            else CurSpeed = Mathf.MoveToward(CurSpeed, 0f, 0.5f * Accel * dt);
            // Flight stick base throttle slider: cruise toward the selected throttle speed.
            if (flight && MathF.Abs(kbMove) < 0.01f)
            {
                float th = c.FlightThrottle();
                if (th >= 0f)
                    CurSpeed = Mathf.MoveToward(CurSpeed, TopSpeed * th, Accel * MassAdj * ThrustScale * dt);
            }
            CurSpeed = Mathf.Clamp(CurSpeed, -MinVel * ReverseScale, TopSpeed);

            // Keyboard strafe (±1.0 raw) plus analog gamepad stick / flight twist rudder.
            // Keyboard strafe stays at 100% player.java impulse and is never scaled by
            // the analog sensitivity multiplier or StickCurve power curve.
            float kbStrafe = (c.KeyDown(Controls.StrafeRight) ? 1f : 0f) - (c.KeyDown(Controls.StrafeLeft) ? 1f : 0f);
            float strafeIn = kbStrafe;
            if (joy)
            {
                if (flight)
                {
                    float fs = c.FlightStrafeAxis() * joySens;
                    if (MathF.Abs(kbStrafe) < 0.01f && MathF.Abs(fs) > 0.01f) strafeIn = fs;
                }
                else if (!singleStick)
                {
                    float gs = c.GamepadStrafeAxis() * joySens;
                    if (MathF.Abs(kbStrafe) < 0.01f && MathF.Abs(gs) > 0.01f) strafeIn = gs;
                }
            }
            if (MathF.Abs(strafeIn) > 0.001f)
            {
                // Original camControl left-handed view (screen right = up x forward, so
                // +X/up the map is on the right at heading 0): strafe right = +X at
                // heading 0, the same vector as original player.java strafe(1).
                float r = Mathf.DegToRad(Heading);
                Vector3 right = new Vector3(Mathf.Cos(r), 0f, -Mathf.Sin(r));
                // player.java strafe(): velVector += strafeVec * e_strafeVel * massAdjust * tick
                // (keyboard strafe is not scaled by any controller sensitivity/curve).
                // ThrustScale makes the sideways impulse match the forward glide.
                Velocity += right * strafeIn * StrafeVel * MassAdj * ThrustScale * dt;
                if (Mana > 0f) Mana = Mathf.Max(0f, Mana - dt * ManaRecharge * 0.3f * MathF.Abs(strafeIn));
            }
            else
            {
                float dv = Velocity.Length();
                if (dv > 0.001f)
                    Velocity = Velocity.MoveToward(Vector3.Zero, (dv * 3.2f * MassAdj + StrafeVel * 0.3f) * dt);
            }
            float maxStrafe = Mathf.Max(45f, TopStrafe);
            float vlen = Velocity.Length();
            if (vlen > maxStrafe) Velocity = Velocity * (maxStrafe / vlen);

            float tFloat = MassAdj * TurnVel * dt;
            float applied = 0f;
            float sens = joy ? c.Sensitivity : 1f;
            // Full stick deflection turns at about 95% of the original player.java turn rate;
            // the sensitivity multiplier only nudges that, so the ship never feels sluggish.
            float sensScale = Mathf.Clamp(sens / 0.75f, 0.35f, 1.05f);
            float maxJoyTurn = TurnVel * MassAdj * 0.95f * sensScale;
            if (flight)
            {
                // Logitech stick X rotates heading smoothly with responsive inertia.
                float wantRate = -c.FlightTurnAxis() * maxJoyTurn;
                _joyTurnRate = Mathf.MoveToward(_joyTurnRate, wantRate, maxJoyTurn * 10f * dt);
                applied = _joyTurnRate * dt;
                Heading = EnemyAI.Wrap360(Heading + applied);
                _desiredHeading = Heading;
            }
            else if (joy)
            {
                // Standard gamepad: right stick gives smooth directional facing; when the
                // right stick is neutral the left stick X also turns the ship.
                c.GamepadTurnStick(out float rx, out float ry);
                bool active = MathF.Abs(rx) > 0.01f || MathF.Abs(ry) > 0.01f;
                if (!active && singleStick)
                {
                    float lx = c.GamepadLeftX;
                    if (MathF.Abs(lx) > 0.01f)
                    {
                        rx = lx;
                        ry = 0.8f;
                        active = true;
                    }
                }
                if (active)
                {
                    float off = Mathf.RadToDeg(MathF.Atan2(rx, -ry));
                    _desiredHeading = EnemyAI.Wrap360(Heading - off);
                }
                float delta = EnemyAI.DeltaAngle(Heading, _desiredHeading);
                float targetRate = dt > 0.0001f ? Mathf.Clamp(delta / dt, -maxJoyTurn, maxJoyTurn) : 0f;
                _joyTurnRate = Mathf.MoveToward(_joyTurnRate, targetRate, maxJoyTurn * 10f * dt);
                applied = _joyTurnRate * dt;
                Heading = EnemyAI.Wrap360(Heading + applied);
            }
            else
            {
                _joyTurnRate = Mathf.MoveToward(_joyTurnRate, 0f, TurnVel * 4f * dt);
                // Original TWTIO: desiredHeading changes only when the mouse actually moves.
                // Holding an arrow key must not curve the ship towards a stale cursor point.
                Vector2 mp = gm.GetViewport().GetMousePosition();
                if ((mp - _lastMousePos).LengthSquared() > 0.25f)
                {
                    _lastMousePos = mp;
                    _desiredHeading = EnemyAI.HeadingTo(Pos, gm.MouseWorld);
                }
                float delta = EnemyAI.DeltaAngle(Heading, _desiredHeading);
                applied = Mathf.Clamp(delta, -tFloat, tFloat);
                Heading = EnemyAI.Wrap360(Heading + applied);
            }
            float turnRatio = tFloat > 0.0001f ? applied / tFloat : 0f;
            Bank = Mathf.MoveToward(Bank, -45f * turnRatio * MassAdj - 18f * strafeIn, 260f * dt);

            // move on the flight plane
            Vector3 next = Pos + Forward * CurSpeed * dt + Velocity * dt;
            next.X = Mathf.Clamp(next.X, 4f, gm.Map.WorldWidth - 4f);
            next.Z = Mathf.Clamp(next.Z, 4f, gm.Map.WorldHeight - 4f);
            next.Y = Pos.Y;
            // Live flight ignores terrain slope checks (original player.java only
            // samples GetHeight for the destroyed-wreck fall).  Blocking on terrain
            // height trapped the ship in low pads ringed by steep snow slopes after
            // an action 12 -> action 13 local teleport.  Building clip meshes still
            // push the ship out below.
            // Original building scenes carry clip* collision meshes; push the ship
            // out so gates, doors, spawn rooms, towers and the base are solid.
            next = gm.ResolveBuildingCollision(Pos, next, 4.2f, out bool hitBuilding);
            if (hitBuilding)
            {
                if (CurSpeed > 5f || Velocity.LengthSquared() > 16f)
                {
                    CurSpeed *= 0.55f;
                    Velocity = Vector3.Zero;
                    if (_thrustSoundCd <= 0f)
                    {
                        _thrustSoundCd = 0.35f;
                        gm.Audio.Play("sounds/collision/hit3", 0.24f, 0.15f);
                    }
                }
            }
            Pos = next;

            // shield and mana regeneration
            if (_shieldDelay <= 0f && Shield < MaxShield && ShieldRecharge > 0f)
            {
                Shield = Mathf.Min(MaxShield, Shield + ShieldRecharge * 3f * dt);
            }
            Mana = Mathf.Min(MaxMana, Mana + ManaRecharge * dt);

            UpdateFiring(gm, dt, manaCostScale);
            UpdateVisuals(gm, dt);
        }

        // ---------------------------------------------------------------- weapons

        private void UpdateFiring(GameManager gm, float dt, float manaScale)
        {
            var c = gm.Controls;
            bool fireHeld = c.IsDown(Controls.Fire) && !gm.UiBlockingInput;

            for (int i = 0; i < 4; i++)
            {
                _slotCd[i] -= dt;
                int id = Primary[i];
                var item = id != 0 ? gm.Items.Get(id) : null;
                if (item == null || !PrimaryEnabled[i] || !SlotAllowed(i))
                {
                    EndCharge(gm, i, false);
                    if (_beamFiring[i])
                    {
                        int bid = Primary[i];
                        var bi = bid != 0 ? gm.Items.Get(bid) : null;
                        string ss = bi != null ? Assets.StripExt(bi.Sound2) : "";
                        if (!string.IsNullOrEmpty(ss)) gm.Audio.Play(ss, 0.4f, 0.05f);
                    }
                    _beamFiring[i] = false;
                    if (_mountRoots[i] != null) _mountRoots[i].Visible = false;
                    continue;
                }
                if (_mountRoots[i] != null) _mountRoots[i].Visible = true;

                if (item.IsBeamWeapon)
                {
                    UpdateBeam(gm, i, item, dt, fireHeld);
                    continue;
                }
                if (_beamFiring[i])
                {
                    _beamFiring[i] = false;
                    string stopSnd = Assets.StripExt(item.Sound2);
                    if (!string.IsNullOrEmpty(stopSnd)) gm.Audio.Play(stopSnd, 0.4f, 0.05f);
                }
                if (item.IsChargeWeapon)
                {
                    UpdateCharge(gm, i, item, dt, fireHeld, manaScale);
                    continue;
                }
                if (!fireHeld || _slotCd[i] > 0f) continue;

                float cost = item.Energy * manaScale;
                if (Mana < cost || Mana <= 0.5f)
                {
                    // Original ammoWarning beep when a weapon cannot fire.
                    if (_ammoWarnCd <= 0f) { _ammoWarnCd = 0.8f; gm.Audio.Play("sounds/bay/beep2", 0.35f); }
                    continue;
                }
                Vector3 dir = AimDir(gm);
                if (FirePrimaryItem(gm, i, item, dir))
                {
                    Mana = Mathf.Max(0f, Mana - cost);
                    _slotCd[i] = Mathf.Max(0.05f, item.Delay / 1000f);
                    // Subtle firing pulse, scaled by weapon class (heavier guns kick more).
                    float wgt = Mathf.Clamp(item.Damage / 500f, 0f, 1f);
                    gm.TriggerRumble(0.08f + 0.12f * wgt, 0.04f + 0.1f * wgt, 0.06f + 0.04f * wgt);
                }
            }

            // secondary weapons
            _secCd -= dt;
            if (c.JustPressed(Controls.Toggle1)) TogglePrimary(0, gm);
            if (c.JustPressed(Controls.Toggle2)) TogglePrimary(1, gm);
            if (c.JustPressed(Controls.Toggle3)) TogglePrimary(2, gm);
            if (c.JustPressed(Controls.Toggle4)) TogglePrimary(3, gm);
            if (c.JustPressed(Controls.CycleGun))
            {
                // Gamepad X / flight stick top buttons cycle gun slots 1-4 on/off.
                for (int k = 1; k <= 4; k++)
                {
                    int slot = (_gunCycle + k) % 4;
                    if (Primary[slot] != 0 && SlotAllowed(slot))
                    {
                        _gunCycle = slot;
                        TogglePrimary(slot, gm);
                        break;
                    }
                }
            }
            bool qNow = Input.IsKeyPressed(Key.Q);
            bool qPressed = qNow && !_qWasDown;
            _qWasDown = qNow;
            if (c.JustPressed(Controls.CycleWeapon) || qPressed)
            {
                CycleSecondary(gm);
            }
            if (!gm.UiBlockingInput)
            {
                var sec = Secondary[SecondaryIdx];
                if ((sec == null || sec.ItemId == 0 || sec.Ammo <= 0) && c.JustPressed(Controls.SecondaryFire) && _ammoWarnCd <= 0f)
                {
                    _ammoWarnCd = 0.5f;
                    gm.Audio.Play("sounds/bay/beep2", 0.4f);
                }
                if (sec != null && sec.ItemId != 0)
                {
                    var item = gm.Items.Get(sec.ItemId);
                    if (item == null || sec.Ammo <= 0)
                    {
                        CycleSecondary(gm);
                    }
                    else if (c.IsDown(Controls.SecondaryFire) && _secCd <= 0f)
                    {
                        if (FireSecondaryItem(gm, item))
                        {
                            sec.Ammo--;
                            _secCd = Mathf.Max(0.12f, item.Delay / 1000f);
                            // Medium thump on missile / torpedo / bomb launch.
                            bool big = item.Id == 203 || item.Id == 208 || item.Id == 206 || item.Id == 209;
                            gm.TriggerRumble(big ? 0.4f : 0.28f, big ? 0.6f : 0.42f, big ? 0.24f : 0.16f);
                            if (sec.Ammo <= 0)
                            {
                                // Original player.fireSecondary ammo warning when the last round is used.
                                gm.Audio.Play("sounds/bay/beep2", 0.4f);
                                CycleSecondary(gm);
                            }
                        }
                    }
                }
            }
            bool anyBeam = false;
            for (int k = 0; k < 4; k++) if (_beamFiring[k]) anyBeam = true;
            if (!anyBeam) gm.Audio.StopBeamLoop();
        }

        public float ChargeFraction(int slot)
        {
            return _charging[slot] ? Mathf.Clamp(_chargeTime[slot] / 2.0f, 0f, 1f) : 0f;
        }

        public void TogglePrimary(int slot, GameManager gm)
        {
            if (slot < 0 || slot > 3) return;
            int id = Primary[slot];
            if (id == 0 || !SlotAllowed(slot))
            {
                gm.Audio.Play("sounds/bay/menudown", 0.35f);
                return;
            }
            PrimaryEnabled[slot] = !PrimaryEnabled[slot];
            if (!PrimaryEnabled[slot]) EndCharge(gm, slot, false);
            gm.Audio.Play("sounds/bay/beep", 0.4f);
            if (_mountRoots[slot] != null) _mountRoots[slot].Visible = PrimaryEnabled[slot];
        }

        public void CycleSecondary(GameManager gm = null)
        {
            for (int k = 1; k <= 3; k++)
            {
                int idx = (SecondaryIdx + k) % 3;
                if (Secondary[idx] != null && Secondary[idx].ItemId != 0 && Secondary[idx].Ammo > 0)
                {
                    SecondaryIdx = idx;
                    if (gm != null) gm.Audio.Play("sounds/bay/beep", 0.35f);
                    return;
                }
            }
            if (gm != null) gm.Audio.Play("sounds/bay/beep2", 0.35f);
        }

        private void UpdateBeam(GameManager gm, int slot, ItemDef item, float dt, bool fireHeld)
        {
            if (!fireHeld || Mana <= 1f)
            {
                // Release: stop the looped fire sound and play the item's Sound2 (cook).
                if (_beamFiring[slot])
                {
                    _beamFiring[slot] = false;
                    string stopSnd = Assets.StripExt(item.Sound2);
                    if (!string.IsNullOrEmpty(stopSnd)) gm.Audio.Play(stopSnd, 0.4f, 0.05f);
                }
                return;
            }
            float drain = item.Energy * 2.2f * dt;
            Mana = Mathf.Max(0f, Mana - drain);
            Vector3 from = MuzzlePos(slot);
            Vector3 dir = AimDir(gm);
            // Lightning Gun (108) softly snaps its chain target to the joypad aim point.
            if (item.Id == 108 && gm.Controls != null && gm.Controls.IsJoypadActive)
            {
                Vector3 jd = gm.JoyAimPoint - Pos;
                jd.Y = 0f;
                if (jd.LengthSquared() > 1f) dir = jd.Normalized();
            }
            float range = Mathf.Clamp(item.Range > 1f ? item.Range : 40f, 12f, 70f);
            bool pierce = item.Id == 102;
            Color col = item.Id == 102 ? new Color(1f, 0.55f, 0.2f) : new Color(0.55f, 0.78f, 1f);
            float dmg = item.Damage * (pierce ? 0.9f : 1.6f) * dt;
            gm.BeamTick(from, dir, range, pierce ? 7f : 30f, dmg, col, pierce);
            _beamFiring[slot] = true;
            // Exact items.dat Sound1 looped for the held beam (I_Weapon.currentSound).
            string loopSnd = Assets.StripExt(item.Sound1);
            if (string.IsNullOrEmpty(loopSnd)) loopSnd = item.Id == 102 ? "sounds/weapons/beam" : "sounds/weapons/lightning";
            gm.Audio.StartBeamLoop(loopSnd, 0.4f);
        }

        private void UpdateCharge(GameManager gm, int slot, ItemDef item, float dt, bool fireHeld, float manaScale)
        {
            if (!_charging[slot])
            {
                if (fireHeld && _slotCd[slot] <= 0f && Mana > item.Energy * 0.3f)
                {
                    _charging[slot] = true;
                    _chargeTime[slot] = 0f;
                    Vector3 dir = AimDir(gm);
                    Vector3 at = MuzzlePos(slot) + dir * 2.5f;
                    _chargeProj[slot] = gm.SpawnPlayerProjectile(at, dir, 0f, item.Damage * 0.25f, 1.5f, 999f, item, kind: ProjectileKind.ChargeBall);
                    string csnd = Assets.StripExt(item.Sound1);
                    gm.Audio.Play(string.IsNullOrEmpty(csnd) ? "sounds/weapons/plasmoid" : csnd, 0.45f, 0.1f);
                }
                return;
            }

            _chargeTime[slot] += dt;
            if (Mana <= 0.5f)
            {
                EndCharge(gm, slot, false);
                _slotCd[slot] = 0.4f;
                return;
            }
            Mana = Mathf.Max(0f, Mana - dt * item.Energy * 0.35f);
            Vector3 dir2 = AimDir(gm);
            Vector3 holdPos = MuzzlePos(slot) + dir2 * (3f + Mathf.Min(1.5f, _chargeTime[slot] * 0.5f));
            var ball = _chargeProj[slot];
            float power = Mathf.Clamp(_chargeTime[slot] / 2.0f, 0.2f, 1f);
            if (ball != null)
            {
                ball.Pos = holdPos;
                ball.Dir = dir2;
                ball.Damage = item.Damage * (0.2f + 0.8f * power);
                if (ball.Visual != null)
                {
                    ball.Visual.Position = ball.Pos;
                    float sc = 0.55f + power * 1.1f;
                    ball.Visual.Scale = new Vector3(sc, sc, sc);
                }
            }
            if (!fireHeld)
            {
                EndCharge(gm, slot, true, power, manaScale);
                _slotCd[slot] = Mathf.Max(0.35f, item.Delay / 1000f + 0.25f);
            }
        }

        private void EndCharge(GameManager gm, int slot, bool release, float power = 0f, float manaScale = 0.6f)
        {
            if (!_charging[slot]) return;
            _charging[slot] = false;
            var ball = _chargeProj[slot];
            _chargeProj[slot] = null;
            if (ball == null) return;
            if (!release || power <= 0f)
            {
                gm.KillProjectile(ball);
                return;
            }
            var item = gm.Items.Get(Primary[slot]);
            if (item == null) { gm.KillProjectile(ball); return; }
            Mana = Mathf.Max(0f, Mana - item.Energy * manaScale);
            ball.Speed = 45f;
            ball.Life = 2.4f;
            ball.Age = 0f;
            ball.Damage = item.Damage * (0.2f + 0.8f * power);
            ball.Radius = 1.4f + power * 0.6f;
            if (ball.Visual != null)
            {
                float sc = 0.7f + power * 0.7f;
                ball.Visual.Scale = new Vector3(sc, sc, sc);
            }
            string rsnd = Assets.StripExt(item.Sound2);
            gm.Audio.Play(string.IsNullOrEmpty(rsnd) ? "sounds/weapons/plasfire" : rsnd, 0.6f, 0.08f);
            gm.ExplosionFx(ball.Pos, 2.2f + power * 2f, 0.35f);
        }

        private bool FirePrimaryItem(GameManager gm, int slot, ItemDef item, Vector3 dir)
        {
            Vector3 from = MuzzlePos(slot);
            // Original I_Weapon plays the item's Sound1/Sound2 from items.dat.
            string snd1 = Assets.StripExt(item.Sound1);
            string snd2 = Assets.StripExt(item.Sound2);
            switch (item.Id)
            {
                case 101:
                    gm.SpawnPlayerProjectile(from, dir, 52f, item.Damage, 0.85f, 1.5f, item, kind: ProjectileKind.Bolt);
                    gm.Audio.PlayRandom(snd1, snd2, 0.45f);
                    return true;
                case 103:
                    gm.SpawnPlayerProjectile(from, dir, 90f, item.Damage, 0.7f, 0.95f, item, kind: ProjectileKind.Bolt);
                    gm.Audio.PlayRandom(snd1, snd2, 0.42f);
                    return true;
                case 104:
                    gm.FireRail(from, dir, item.Damage, item);
                    gm.Audio.Play(string.IsNullOrEmpty(snd1) ? "sounds/weapons/rail" : snd1, 0.6f, 0.06f);
                    return true;
                case 105:
                    gm.SpawnPlayerProjectile(from, dir, 62f, item.Damage, 1.25f, 1.7f, item, kind: ProjectileKind.Bolt, spinSpeed: 900f);
                    gm.Audio.PlayRandom(snd1, snd2, 0.5f);
                    return true;
                case 107:
                    gm.PlayerAreaBlast(Pos, 30f, item.Damage, item);
                    gm.Audio.PlayRandom(snd1, snd2, 0.65f);
                    gm.Shake = Mathf.Max(gm.Shake, 0.35f);
                    return true;
                case 109:
                    gm.SpawnPlayerProjectile(from, dir, 34f, item.Damage, 2.0f, 2.8f, item,
                        splashRadius: 22f, splashDamage: 400f, kind: ProjectileKind.Nuke);
                    gm.Audio.PlayRandom(snd1, snd2, 0.65f);
                    return true;
                default:
                    gm.SpawnPlayerProjectile(from, dir, 55f, item.Damage, 0.9f, 1.5f, item, kind: ProjectileKind.Bolt);
                    gm.Audio.PlayRandom(snd1, snd2, 0.45f);
                    return true;
            }
        }

        private bool FireSecondaryItem(GameManager gm, ItemDef item)
        {
            Vector3 dir = AimDir(gm);
            Vector3 from = MuzzlePos(SecondaryIdx & 3);
            string snd1 = Assets.StripExt(item.Sound1);
            string snd2 = Assets.StripExt(item.Sound2);
            switch (item.Id)
            {
                case 201:
                    gm.SpawnPlayerProjectile(from, dir, 62f, item.Damage, 0.85f, 1.35f, item, kind: ProjectileKind.Missile);
                    gm.Audio.PlayRandom(snd1, snd2, 0.55f);
                    return true;
                case 202:
                    // Original WSP_Missile lock tone before launch (/Sounds/Player/missileLock = beep).
                    gm.Audio.Play("sounds/bay/beep", 0.32f, 0.02f);
                    gm.SpawnPlayerProjectile(from, dir, 46f, item.Damage, 0.9f, 2.5f, item, kind: ProjectileKind.Missile, homing: true, turnRate: 150f);
                    gm.Audio.PlayRandom(snd1, snd2, 0.55f);
                    return true;
                case 203:
                {
                    float baseAng = Mathf.RadToDeg(Mathf.Atan2(dir.X, dir.Z));
                    float[] offs = { -14f, -5f, 5f, 14f };
                    foreach (float o in offs)
                    {
                        gm.SpawnPlayerProjectile(from, DirFromDeg(baseAng + o), 42f, item.Damage, 0.7f, 1.9f, item, kind: ProjectileKind.Missile);
                    }
                    gm.Audio.PlayRandom(snd1, snd2, 0.55f);
                    return true;
                }
                case 204:
                {
                    float baseAng = Mathf.RadToDeg(Mathf.Atan2(dir.X, dir.Z));
                    for (int k = 0; k < 4; k++)
                    {
                        float a = baseAng + (GD.Randf() * 2f - 1f) * 26f;
                        gm.SpawnPlayerProjectile(from, DirFromDeg(a), 42f, item.Damage, 0.75f, 1.5f, item, kind: ProjectileKind.Missile, spinSpeed: 500f);
                    }
                    gm.Audio.PlayRandom(snd1, snd2, 0.5f);
                    return true;
                }
                case 205:
                    gm.SpawnPlayerProjectile(from, dir, 52f, item.Damage, 1.2f, 2.6f, item, kind: ProjectileKind.Missile);
                    gm.Audio.PlayRandom(snd1, snd2, 0.55f);
                    return true;
                case 206:
                {
                    Vector3 aim = gm.Controls != null && gm.Controls.IsJoypadActive ? gm.JoyAimPoint : gm.MouseWorld;
                    Vector3 d = aim - Pos;
                    d.Y = 0f;
                    float dist = d.Length();
                    if (dist > 75f) aim = Pos + d.Normalized() * 75f;
                    if (dist < 6f) aim = Pos + Forward * 12f;
                    gm.SpawnPlayerMortar(from, aim, item.Damage, item);
                    gm.Audio.PlayRandom(snd1, snd2, 0.55f);
                    return true;
                }
                case 207:
                    gm.SpawnPlayerMine(Pos - Forward * 3f, item.Damage, item);
                    gm.Audio.PlayRandom(snd1, snd2, 0.45f);
                    return true;
                case 208:
                    gm.SpawnPlayerProjectile(from, dir, 30f, item.Damage, 1.9f, 3.4f, item,
                        splashRadius: 30f, splashDamage: 260f, kind: ProjectileKind.Nuke);
                    gm.Audio.PlayRandom(snd1, snd2, 0.65f);
                    return true;
                case 209:
                {
                    Vector3 rp = new Vector3(RespawnPoint.X, Pos.Y, RespawnPoint.Z);
                    if (Pos.DistanceTo(rp) > 50f)
                    {
                        gm.ExplosionFx(Pos, 3.5f, 0.45f);
                        gm.Audio.Play("sounds/effects/teleport3", 0.55f, 0.08f);
                        Pos = rp;
                        Velocity = Vector3.Zero;
                        CurSpeed = 0f;
                        gm.ExplosionFx(Pos, 3.5f, 0.45f);
                        return true;
                    }
                    gm.Notify("Translocator: you are already near the respawn point.");
                    return false;
                }
                case 210:
                    Hull = Mathf.Min(MaxHull, Hull + 50f);
                    gm.ExplosionFx(Pos, 2.5f, 0.4f);
                    gm.Audio.Play("sounds/effects/powerboost", 0.6f, 0.05f);
                    return true;
                default:
                    return false;
            }
        }

        // ---------------------------------------------------------------- damage / respawn

        public void HitFor(float dmg, GameManager gm)
        {
            if (IsDead || dmg <= 0f) return;
            _shieldDelay = 1.3f;
            float d = dmg;
            if (Shield > 0f)
            {
                // Shield impact: bright flash on the translucent blue shield bubble.
                _shieldFlash = 1f;
                if (Shield >= d) { Shield -= d; d = 0f; }
                else { d -= Shield; Shield = 0f; }
            }
            if (d > 0f) Hull -= d;
            if (d <= 0f) gm.TriggerRumble(0.38f, 0.12f, 0.12f);
            else gm.TriggerRumble(0.25f, 0.7f, 0.22f);
            if (_hitSoundCd <= 0f)
            {
                _hitSoundCd = 0.1f;
                // Original player.hitFor: random /Sounds/Player/shieldHit1..2, else hullHit1..4.
                if (d <= 0f)
                {
                    gm.Audio.Play(GD.Randf() < 0.5f ? "sounds/collision/hitshield" : "sounds/collision/hitshield2", 0.55f);
                }
                else
                {
                    int k = (int)(GD.Randf() * 4f) % 4;
                    gm.Audio.Play("sounds/collision/hit" + (k == 0 ? "" : (k + 1).ToString()), 0.6f);
                }
            }
            if (Hull <= 0f) Die(gm);
        }

        public void Heal(float amount)
        {
            Hull = Mathf.Min(MaxHull, Hull + amount);
        }

        public void Knockback(Vector3 impulse)
        {
            Velocity += new Vector3(impulse.X, 0f, impulse.Z);
            float l = Velocity.Length();
            if (l > 70f) Velocity = Velocity * (70f / l);
        }

        public void PushOut(Vector3 center, float minDist)
        {
            Vector3 d = Pos - center;
            d.Y = 0f;
            float len = d.Length();
            if (len < minDist)
            {
                if (len < 0.01f) d = new Vector3(1f, 0f, 0f);
                Vector3 np = center + d.Normalized() * minDist;
                Pos = new Vector3(np.X, Pos.Y, np.Z);
            }
        }

        private void Die(GameManager gm)
        {
            if (IsDead) return;
            IsDead = true;
            DeathTimer = 1.3f;
            Hull = 0f;
            Shield = 0f;
            Velocity = Forward * (CurSpeed * 0.4f);
            CurSpeed = 0f;
            if (_visual != null) _visual.Visible = false;
            gm.Audio.SetEngine(0f);
            gm.Audio.StopBeamLoop();
            for (int i = 0; i < 4; i++) _beamFiring[i] = false;
            ResetContrail();
            gm.OnPlayerDied();
        }

        public void Respawn(GameManager gm)
        {
            Pos = new Vector3(RespawnPoint.X, gm.Map.PlayHeight, RespawnPoint.Z);
            Heading = RespawnHeading;
            _desiredHeading = Heading;
            _lastMousePos = gm.GetViewport().GetMousePosition();
            Bank = 0f;
            _joyTurnRate = 0f;
            CurSpeed = 0f;
            Velocity = Vector3.Zero;
            IsDead = false;
            DeathTimer = 0f;
            _shieldDelay = 0f;
            for (int i = 0; i < 4; i++) { _charging[i] = false; _chargeProj[i] = null; _chargeTime[i] = 0f; _slotCd[i] = 0f; _beamFiring[i] = false; }
            ResetContrail();
            if (_visual != null) _visual.Visible = true;
            RecomputeStats(gm, true);
            gm.ExplosionFx(Pos, 3.5f, 0.5f);
            gm.Audio.Play("sounds/effects/teleport3", 0.55f, 0.06f);
        }

        public void UpdateVisuals(GameManager gm, float dt)
        {
            // Original /Sounds/Player/engine loop: volume = 70/127 * |speed / max speed|.
            gm.Audio.SetEngine(IsDead ? 0f : Mathf.Clamp(Mathf.Abs(CurSpeed) / Mathf.Max(1f, TopSpeed), 0f, 1f));
            if (_shipLight != null) _shipLight.Visible = !IsDead;
            if (_shipPointLight != null) _shipPointLight.Visible = !IsDead;
            Position = Pos;
            Rotation = new Vector3(0f, Mathf.DegToRad(Heading), 0f);
            if (_visual != null)
            {
                _visual.Rotation = new Vector3(0f, 0f, Mathf.DegToRad(Bank));
            }
            if (_engineGlow != null)
            {
                float t = (float)Time.GetTicksMsec() / 1000f;
                float p = 0.7f + ThrottlePct * 0.85f + Mathf.Sin(t * 31f) * 0.07f;
                _engineGlow.Visible = !IsDead;
                _engineGlow.Scale = new Vector3(_glowBase.X * p, _glowBase.Y * p, _glowBase.Z * p);
            }
            UpdateContrail(gm, dt);
            if (_shieldBubble != null)
            {
                float flash = Mathf.Clamp(_shieldFlash, 0f, 1f);
                bool show = !IsDead && ((Shield > 0.5f && (_shieldDelay > 0f || Shield < MaxShield - 0.5f)) || flash > 0.01f);
                _shieldBubble.Visible = show;
                if (show)
                {
                    float pulse = 0.20f + 0.10f * Mathf.Sin(gm.GameTime * 7f);
                    var mat = _shieldBubble.MaterialOverride as StandardMaterial3D;
                    if (mat != null)
                    {
                        float frac = MaxShield > 0f ? Shield / MaxShield : 0f;
                        float a = Mathf.Clamp(pulse * (0.5f + 0.5f * frac) + flash * 0.66f, 0f, 0.94f);
                        Color c = new Color(0.62f, 0.8f, 1f).Lerp(new Color(0.88f, 0.97f, 1f), flash);
                        mat.AlbedoColor = new Color(c.R, c.G, c.B, a);
                    }
                    float sc = 1f + flash * 0.09f;
                    _shieldBubble.Scale = _shieldBase * sc;
                }
            }
            if (IsDead && _visual != null)
            {
                _visual.Visible = false;
            }
            else if (_visual != null && !_visual.Visible)
            {
                _visual.Visible = true;
            }
            for (int i = 0; i < 4; i++)
            {
                if (_mountRoots[i] != null) _mountRoots[i].Visible = Primary[i] != 0 && PrimaryEnabled[i] && SlotAllowed(i);
            }
        }

        // ---------------------------------------------------------------- save helpers

        public void WriteSave(SaveData d)
        {
            d.PosX = Pos.X;
            d.PosY = Pos.Y;
            d.PosZ = Pos.Z;
            d.Heading = Heading;
            d.HullId = HullId;
            d.EngineId = EngineId;
            d.ShieldId = ShieldId;
            d.Primary = (int[])Primary.Clone();
            d.PrimaryEnabled = (bool[])PrimaryEnabled.Clone();
            d.Secondary = new[]
            {
                new SecondarySlotData { ItemId = Secondary[0].ItemId, Ammo = Secondary[0].Ammo },
                new SecondarySlotData { ItemId = Secondary[1].ItemId, Ammo = Secondary[1].Ammo },
                new SecondarySlotData { ItemId = Secondary[2].ItemId, Ammo = Secondary[2].Ammo },
            };
            d.Unlocked = new List<int>(Unlocked);
            d.Owned = new List<int>(Owned);
            d.CargoBonus = CargoBonus;
            d.HullHp = Hull;
            d.ShieldHp = Shield;
            d.Mana = Mana;
        }

        public void ApplySave(SaveData d, GameManager gm)
        {
            HullId = d.HullId >= 601 && d.HullId <= 604 ? d.HullId : 601;
            EngineId = d.EngineId >= 500 && d.EngineId <= 504 ? d.EngineId : 501;
            ShieldId = d.ShieldId >= 400 && d.ShieldId <= 404 ? d.ShieldId : 401;
            for (int i = 0; i < 4; i++)
            {
                Primary[i] = d.Primary != null && i < d.Primary.Length ? d.Primary[i] : 0;
                PrimaryEnabled[i] = d.PrimaryEnabled != null && i < d.PrimaryEnabled.Length ? d.PrimaryEnabled[i] : true;
            }
            for (int i = 0; i < 3; i++)
            {
                var src = d.Secondary != null && i < d.Secondary.Length ? d.Secondary[i] : null;
                Secondary[i] = new SecondarySlotData { ItemId = src?.ItemId ?? 0, Ammo = src?.Ammo ?? 0 };
            }
            Unlocked.Clear();
            if (d.Unlocked != null) foreach (int id in d.Unlocked) Unlocked.Add(id);
            Owned.Clear();
            if (d.Owned != null) foreach (int id in d.Owned) Owned.Add(id);
            if (Owned.Count == 0) { Owned.Add(HullId); Owned.Add(EngineId); Owned.Add(ShieldId); }
            CargoBonus = d.CargoBonus;
            RecomputeStats(gm, true);
            Hull = Mathf.Clamp(d.HullHp > 0f ? d.HullHp : MaxHull, 1f, MaxHull);
            Shield = Mathf.Clamp(d.ShieldHp, 0f, MaxShield);
            Mana = Mathf.Clamp(d.Mana > 0f ? d.Mana : MaxMana, 0f, MaxMana);
            Pos = new Vector3(d.PosX, gm.Map.PlayHeight, d.PosZ);
            Heading = d.Heading;
            _desiredHeading = Heading;
            _lastMousePos = gm.GetViewport().GetMousePosition();
            Bank = 0f;
            CurSpeed = 0f;
            Velocity = Vector3.Zero;
            IsDead = false;
            DeathTimer = 0f;
            RebuildVisuals(gm);
        }
    }
}
