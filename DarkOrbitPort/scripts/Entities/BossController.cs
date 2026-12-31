using System;
using System.Collections.Generic;
using Godot;
using DarkOrbitPort.Core;

namespace DarkOrbitPort.Entities
{
    /// <summary>
    /// The IceBug boss from orbit.cfg (/Bosses/IceBug): a six part creature (body, head,
    /// two claws, two spawn tubes, egg sac). Uses the original decoded .wsgo part meshes
    /// (EBossMain/EBossHead/EBossLeftClaw/... from models/enemies/bugboss) with a
    /// procedural fallback if the meshes are missing.
    /// </summary>
    public sealed partial class BossController : Node3D
    {
        public sealed class Part
        {
            public string Name = "";
            public int Kind; // 0 body, 1 head, 2/3 claws, 4/5 spawn tubes, 6 egg sac
            public float Hp, MaxHp;
            public float Radius;
            public Vector3 Local;
            public Node3D Visual;
            public bool Alive = true;
            public bool IsMain;
            public BossController Boss;
            public Vector3 WorldPos => Boss.ToWorld(Local);
        }

        public readonly List<Part> Parts = new List<Part>();
        public Vector3 Pos;
        public float Heading;
        public float HpMult = 1f;
        public float DmgMult = 1f;
        public bool Awake;
        public bool Defeated;
        /// <summary>Original EBossMain wsad clip for the current state (DFNS_IDLE / OFNS_IDLE / OFNS_CLAWATTACK1 / OFNS_DEATH).</summary>
        public string WsadMotion = "EBossMain_DFNS_IDLE";
        public float Radius => 27f;
        public Vector3 Forward
        {
            get
            {
                float r = Mathf.DegToRad(Heading);
                return new Vector3(Mathf.Sin(r), 0f, Mathf.Cos(r));
            }
        }

        private Node3D _body;
        private float _boltCd = 2.2f, _spawnCd = 4.5f, _swipeCd = 2f, _sacCd = 9f, _painCd;
        private Part _main, _head, _clawL, _clawR, _tubeL, _tubeR, _sac;

        public Vector3 ToWorld(Vector3 local)
        {
            float r = Mathf.DegToRad(Heading);
            float c = MathF.Cos(r), s = MathF.Sin(r);
            return new Vector3(Pos.X + local.X * c + local.Z * s, Pos.Y + local.Y, Pos.Z - local.X * s + local.Z * c);
        }

        public void Setup(GameManager gm, Vector3 pos, float hpMult, float dmgMult)
        {
            Pos = new Vector3(pos.X, gm.Map.PlayHeight, pos.Z);
            HpMult = hpMult;
            DmgMult = dmgMult;
            Heading = 180f;
            Name = "IceBugBoss";
            _body = new Node3D { Name = "BugBody" };
            AddChild(_body);
            BuildVisual(gm);
            UpdateTransform(0f);
        }

        private Part AddPart(string name, int kind, float baseHp, float radius, Vector3 local, bool isMain = false)
        {
            var p = new Part { Name = name, Kind = kind, Boss = this, MaxHp = baseHp * HpMult, Radius = radius, Local = local, IsMain = isMain };
            p.Hp = p.MaxHp;
            p.Visual = new Node3D { Name = name + "Vis", Position = local };
            _body.AddChild(p.Visual);
            Parts.Add(p);
            return p;
        }

        private void BuildVisual(GameManager gm)
        {
            // Original IceBug actor parts assembled in the shared raw model space
            // (raw models face -Z; rotate 180 degrees so the boss faces +Z like the game).
            bool haveOriginal = Assets.HasModel("enemies/ebossmain") && Assets.HasModel("enemies/ebosshead") &&
                Assets.HasModel("enemies/ebossleftclaw") && Assets.HasModel("enemies/ebossrightclaw") &&
                Assets.HasModel("enemies/ebossleftspawntube") && Assets.HasModel("enemies/ebossrightspawntube") &&
                Assets.HasModel("enemies/ebosseggsac");
            if (!haveOriginal)
            {
                BuildProceduralVisual(gm);
                return;
            }
            Texture2D bMain = Assets.Texture("models/EBossMain_256");
            Texture2D bHead = Assets.Texture("models/EBossHead_256");
            Texture2D bClaw = Assets.Texture("models/EBossSpawnTubesAndClaws_256");
            Texture2D bSac = Assets.Texture("models/EBossEggSac_256");
            _main = AddPart("Body", 0, 1400f, 17f, new Vector3(0.10f, -1.17f, -7.55f), true);
            _head = AddPart("Head", 1, 800f, 9f, new Vector3(0.09f, -0.98f, 8.76f));
            _clawL = AddPart("LeftClaw", 2, 350f, 9f, new Vector3(4.75f, -8.84f, 16.80f));
            _clawR = AddPart("RightClaw", 3, 350f, 9f, new Vector3(-4.56f, -8.84f, 16.80f));
            _tubeL = AddPart("LeftSpawnTube", 4, 250f, 7f, new Vector3(9.34f, -2.63f, -0.37f));
            _tubeR = AddPart("RightSpawnTube", 5, 250f, 7f, new Vector3(-9.70f, -2.63f, -0.37f));
            _sac = AddPart("EggSac", 6, 450f, 11f, new Vector3(0.10f, -7.15f, -14.25f));
            AttachOriginal(_main, "enemies/ebossmain", bMain, Colors.White);
            AttachOriginal(_head, "enemies/ebosshead", bHead, new Color(0.95f, 0.92f, 1f));
            AttachOriginal(_clawL, "enemies/ebossleftclaw", bClaw, new Color(0.92f, 0.86f, 1f));
            AttachOriginal(_clawR, "enemies/ebossrightclaw", bClaw, new Color(0.92f, 0.86f, 1f));
            AttachOriginal(_tubeL, "enemies/ebossleftspawntube", bClaw, new Color(0.85f, 0.8f, 0.95f));
            AttachOriginal(_tubeR, "enemies/ebossrightspawntube", bClaw, new Color(0.85f, 0.8f, 0.95f));
            AttachOriginal(_sac, "enemies/ebosseggsac", bSac, new Color(1f, 0.85f, 0.92f));
        }

        private void AttachOriginal(Part part, string meshRel, Texture2D tex, Color tint)
        {
            var mesh = Assets.ObjMesh(meshRel);
            if (mesh == null) return;
            // Original skin plus rim light and subtle self-glow for dark snow contrast.
            var mat = Models.EnemyMat(tex, tint, new Color(0.34f, 0.32f, 0.44f));
            var mi = new MeshInstance3D
            {
                Name = meshRel,
                Mesh = mesh,
                MaterialOverride = mat,
                RotationDegrees = new Vector3(0f, 180f, 0f),
                Position = -part.Local,
            };
            part.Visual.AddChild(mi);
        }

        private void BuildProceduralVisual(GameManager gm)
        {
            Texture2D texMain = Assets.Texture("models/EBossMain_256");
            Texture2D texHead = Assets.Texture("models/EBossHead_256");
            Texture2D texClaw = Assets.Texture("models/EBossSpawnTubesAndClaws_256");
            Texture2D texSac = Assets.Texture("models/EBossEggSac_256");
            // The EBoss skins are 2x2 sheets of armour panels: map each part to one plate so
            // the creature reads as armoured chitin instead of a scrambled sheet.
            var mMain = Models.Mat(texMain, new Color(0.9f, 0.9f, 1f), 0.55f);
            mMain.Uv1Scale = new Vector3(0.48f, 0.48f, 1f);
            mMain.Uv1Offset = new Vector3(0.01f, 0.01f, 0f);
            var mDark = Models.Mat(texMain, new Color(0.78f, 0.66f, 0.72f), 0.6f);
            mDark.Uv1Scale = new Vector3(0.46f, 0.46f, 1f);
            mDark.Uv1Offset = new Vector3(0.01f, 0.51f, 0f);
            var mHead = Models.Mat(texHead, new Color(0.95f, 0.92f, 1f), 0.55f);
            mHead.Uv1Scale = new Vector3(0.48f, 0.48f, 1f);
            mHead.Uv1Offset = new Vector3(0.51f, 0.51f, 0f);
            var mSac = Models.Mat(texSac, new Color(1f, 0.75f, 0.85f), 0.5f, false, false, false, false, false, new Color(0.6f, 0.15f, 0.35f));
            var mEye = Models.Flat(new Color(1f, 0.15f, 0.1f), true);
            var mGlow = Models.Flat(new Color(0.7f, 0.4f, 1f), true);
            var mClaw = Models.Mat(texClaw, new Color(0.9f, 0.82f, 1f), 0.5f);
            mClaw.Uv1Scale = new Vector3(0.48f, 0.48f, 1f);
            mClaw.Uv1Offset = new Vector3(0.51f, 0.01f, 0f);

            // main body (abdomen)
            _main = AddPart("Body", 0, 1400f, 17f, new Vector3(0f, 0f, -6f), true);
            Models.Ellipsoid(_main.Visual, new Vector3(15f, 9f, 20f), Vector3.Zero, mMain);
            Models.Ellipsoid(_main.Visual, new Vector3(10f, 6f, 12f), new Vector3(0f, 4f, 4f), mDark);
            for (int i = 0; i < 5; i++)
            {
                Models.Cone(_main.Visual, 2.2f, 9f, new Vector3(0f, 10f, -18f + i * 7f), mDark, new Vector3(-20f, 0f, 0f));
            }
            for (int side = -1; side <= 1; side += 2)
            {
                for (int i = 0; i < 3; i++)
                {
                    Vector3 lp = new Vector3(side * 13f, -6f, -13f + i * 8f);
                    Models.Box(_main.Visual, new Vector3(3f, 2.5f, 15f), lp + new Vector3(side * 5f, -3f, 0f), mDark, new Vector3(0f, side * 28f, side * -24f));
                }
            }
            Models.Sphere(_main.Visual, 2.2f, new Vector3(0f, 6f, -20f), mGlow);

            // head
            _head = AddPart("Head", 1, 800f, 9f, new Vector3(0f, 1f, 22f));
            Models.Ellipsoid(_head.Visual, new Vector3(7.5f, 6f, 8.5f), Vector3.Zero, mHead);
            Models.Cone(_head.Visual, 2.2f, 8f, new Vector3(-3f, -2f, 7f), mClaw, new Vector3(90f, 0f, 18f));
            Models.Cone(_head.Visual, 2.2f, 8f, new Vector3(3f, -2f, 7f), mClaw, new Vector3(90f, 0f, -18f));
            for (int i = -1; i <= 1; i += 2)
            {
                Models.Sphere(_head.Visual, 1.3f, new Vector3(i * 3.4f, 1.6f, 6.6f), mEye);
                Models.Sphere(_head.Visual, 0.9f, new Vector3(i * 4.8f, 3f, 5.6f), mEye);
            }
            Models.Sphere(_head.Visual, 1.8f, new Vector3(0f, 5.2f, 1.5f), mGlow);

            // claws
            _clawL = AddPart("LeftClaw", 2, 350f, 9f, new Vector3(-19f, -1f, 13f));
            Models.Box(_clawL.Visual, new Vector3(6.5f, 4.5f, 14f), new Vector3(-3f, 0f, 2f), mClaw, new Vector3(0f, 24f, 6f));
            Models.Cone(_clawL.Visual, 3f, 11f, new Vector3(-7f, 0f, 10f), mClaw, new Vector3(90f, 24f, 0f));
            Models.Cone(_clawL.Visual, 2.2f, 9f, new Vector3(-2f, 1.5f, 11f), mClaw, new Vector3(80f, 5f, 0f));
            _clawR = AddPart("RightClaw", 3, 350f, 9f, new Vector3(19f, -1f, 13f));
            Models.Box(_clawR.Visual, new Vector3(6.5f, 4.5f, 14f), new Vector3(3f, 0f, 2f), mClaw, new Vector3(0f, -24f, -6f));
            Models.Cone(_clawR.Visual, 3f, 11f, new Vector3(7f, 0f, 10f), mClaw, new Vector3(90f, -24f, 0f));
            Models.Cone(_clawR.Visual, 2.2f, 9f, new Vector3(2f, 1.5f, 11f), mClaw, new Vector3(80f, -5f, 0f));

            // spawn tubes
            _tubeL = AddPart("LeftSpawnTube", 4, 250f, 7f, new Vector3(-10f, -3f, 5f));
            Models.Cyl(_tubeL.Visual, 4.5f, 5.5f, 13f, Vector3.Zero, mDark, new Vector3(90f, 0f, 0f));
            Models.Sphere(_tubeL.Visual, 3.4f, new Vector3(0f, 0f, 6f), mGlow);
            _tubeR = AddPart("RightSpawnTube", 5, 250f, 7f, new Vector3(10f, -3f, 5f));
            Models.Cyl(_tubeR.Visual, 4.5f, 5.5f, 13f, Vector3.Zero, mDark, new Vector3(90f, 0f, 0f));
            Models.Sphere(_tubeR.Visual, 3.4f, new Vector3(0f, 0f, 6f), mGlow);

            // egg sac
            _sac = AddPart("EggSac", 6, 450f, 11f, new Vector3(0f, 5f, -22f));
            Models.Sphere(_sac.Visual, 10.5f, Vector3.Zero, mSac);
            Models.Sphere(_sac.Visual, 5f, new Vector3(4f, 6f, -2f), mSac);
            Models.Sphere(_sac.Visual, 4f, new Vector3(-5f, 5f, 1f), mSac);
        }

        public void UpdateBoss(GameManager gm, float dt)
        {
            if (Defeated) return;
            _boltCd -= dt;
            _spawnCd -= dt;
            _swipeCd -= dt;
            _sacCd -= dt;
            _painCd -= dt;

            Vector3 pp = gm.Player.Pos;
            float dx = pp.X - Pos.X, dz = pp.Z - Pos.Z;
            float dist = Mathf.Sqrt(dx * dx + dz * dz);
            if (!Awake)
            {
                if (!gm.Player.IsDead && dist < 235f)
                {
                    Awake = true;
                    gm.Audio.Play("sounds/nme/boss/active", 0.8f, 0.05f);
                    gm.Audio.Play("sounds/nme/boss/chatter", 0.6f, 0.05f);
                    gm.Shake = Mathf.Max(gm.Shake, 0.8f);
                }
                Pos = gm.KeepEnemiesOutOfBays(Pos, 40f);
                UpdateTransform(dt);
                return;
            }

            float desired = EnemyAI.HeadingTo(Pos, pp);
            Heading = EnemyAI.Wrap360(Heading + Mathf.Clamp(EnemyAI.DeltaAngle(Heading, desired), -26f * dt, 26f * dt));
            float speed = dist > 105f ? 9f : (dist < 60f ? -5f : 0f);
            Pos += Forward * speed * dt;
            Pos.X = Mathf.Clamp(Pos.X, 40f, gm.Map.WorldWidth - 40f);
            Pos.Z = Mathf.Clamp(Pos.Z, 40f, gm.Map.WorldHeight - 40f);
            Pos = gm.KeepEnemiesOutOfBays(Pos, 40f);

            if (!gm.Player.IsDead)
            {
                gm.Player.PushOut(Pos, 25f);

                // plasma bolts from the head
                if (_head.Alive && _boltCd <= 0f && dist < 190f)
                {
                    _boltCd = 2.3f;
                    Vector3 from = _head.WorldPos + Forward * 7f;
                    float baseAng = EnemyAI.HeadingTo(from, pp);
                    for (int i = -1; i <= 1; i++)
                    {
                        float ang = baseAng + i * 9f;
                        float r = Mathf.DegToRad(ang);
                        var dir = new Vector3(Mathf.Sin(r), 0f, Mathf.Cos(r));
                        gm.SpawnEnemyProjectile(from, dir, 55f, 16f * DmgMult, gm.Items.Get(701), 1.2f, 2.8f);
                    }
                    gm.Audio.Play("sounds/nme/boss/sharpen", 0.55f, 0.08f);
                }

                // claw swipe at close range
                if (_swipeCd <= 0f)
                {
                    foreach (var claw in new[] { _clawL, _clawR })
                    {
                        if (!claw.Alive) continue;
                        Vector3 cw = claw.WorldPos;
                        float cdx = pp.X - cw.X, cdz = pp.Z - cw.Z;
                        if (cdx * cdx + cdz * cdz < 46f * 46f)
                        {
                            _swipeCd = 2.2f;
                            gm.Player.HitFor(26f * DmgMult, gm);
                            Vector3 away = new Vector3(cdx, 0f, cdz);
                            if (away.LengthSquared() < 0.01f) away = -Forward;
                            gm.Player.Knockback(away.Normalized() * 48f);
                            gm.ExplosionFx(pp, 7f, 1.4f);
                            gm.Audio.Play("sounds/nme/boss/sharpen", 0.7f, 0.1f);
                            gm.Audio.Play("sounds/collision/hit2", 0.6f, 0.1f);
                            gm.Shake = Mathf.Max(gm.Shake, 0.6f);
                            break;
                        }
                    }
                }
            }

            // spawn larva from the tubes
            if (_spawnCd <= 0f && (_tubeL.Alive || _tubeR.Alive))
            {
                _spawnCd = 7.5f;
                int minis = 0;
                foreach (var e in gm.Enemies) if (e.Alive && e.Desc == "MiniBonker") minis++;
                if (minis < 8)
                {
                    Part tube = _tubeL.Alive ? _tubeL : _tubeR;
                    if (tube.Alive && GD.Randf() < 0.5f && _tubeR.Alive) tube = _tubeR;
                    Vector3 at = tube.WorldPos + Forward * 7f;
                    gm.SpawnMinion("MiniBonker", at, HpMult, DmgMult);
                    gm.ExplosionFx(at, 2f, 0.8f);
                    gm.Audio.Play("sounds/nme/boss/sharpen", 0.5f, 0.08f);
                }
            }

            // egg sac pulses healing energy
            if (_sacCd <= 0f && _sac.Alive)
            {
                _sacCd = 10f;
                foreach (var p in Parts)
                {
                    if (p.Alive) p.Hp = Mathf.Min(p.MaxHp, p.Hp + 90f * HpMult);
                }
                gm.ExplosionFx(_sac.WorldPos, 5f, 1.6f);
            }

            UpdateTransform(dt);
        }

        private void UpdateTransform(float dt)
        {
            Position = Pos;
            Rotation = new Vector3(0f, Mathf.DegToRad(Heading), 0f);
            if (_body != null)
            {
                // Drive the body motion from the original IceBug boss wsad clips:
                // dormant DFNS_IDLE sways slowly, active OFNS_IDLE sways, and
                // OFNS_CLAWATTACK1 lunges with a fast vertical and forward sway.
                string clip = Defeated ? "EBossMain_OFNS_DEATH"
                    : !Awake ? "EBossMain_DFNS_IDLE"
                    : _swipeCd > 1.2f ? "EBossMain_OFNS_CLAWATTACK1" : "EBossMain_OFNS_IDLE";
                WsadMotion = clip;
                bool atk = clip.EndsWith("CLAWATTACK1");
                float t = Time.GetTicksMsec() / 1000f;
                float sway = atk ? Mathf.Sin(t * 6.4f) * 1.5f : Mathf.Sin(t * (Awake ? 2.2f : 1.6f)) * (Awake ? 1.1f : 0.9f);
                _body.Position = new Vector3(0f, sway, atk ? Mathf.Sin(t * 3.2f) * 1.2f : 0f);
                _body.Scale = new Vector3(1f + _painCd * 0.4f, 1f, 1f);
            }
        }

        public Part HitTest(Vector3 pos, float radius)
        {
            Part best = null;
            float bestD = float.MaxValue;
            foreach (var p in Parts)
            {
                if (!p.Alive) continue;
                Vector3 wp = p.WorldPos;
                float dx = pos.X - wp.X, dz = pos.Z - wp.Z;
                float r = radius + p.Radius;
                float d2 = dx * dx + dz * dz;
                if (d2 <= r * r && d2 < bestD)
                {
                    bestD = d2;
                    best = p;
                }
            }
            return best;
        }

        public void HitPart(Part p, float damage, GameManager gm)
        {
            if (Defeated || p == null || !p.Alive) return;
            Awake = true;
            p.Hp -= damage;
            _painCd = 0.12f;
            if (_painCd <= 0f || GD.Randf() < 0.2f) gm.Audio.Play("sounds/nme/boss/gethit", 0.25f, 0.12f);
            if (p.Hp <= 0f)
            {
                p.Alive = false;
                if (p.Visual != null) p.Visual.Visible = false;
                Vector3 wp = p.WorldPos;
                gm.ExplosionFx(wp, 16f, 2.4f);
                gm.DebrisFx(wp, 14f, 7);
                gm.MalidiumBurstFx(wp, 4);
                gm.Audio.Play("sounds/effects/explosion2", 0.8f, 0.1f);
                gm.Shake = Mathf.Max(gm.Shake, 0.7f);
                if (p.IsMain)
                {
                    Defeated = true;
                    Visible = false;
                    gm.OnBossDefeated();
                }
                else if (p.Kind == 2 || p.Kind == 3)
                {
                    gm.Notify("You destroyed one of the IceBug's claws!");
                }
                else if (p.Kind == 4 || p.Kind == 5)
                {
                    gm.Notify("Spawn tube destroyed!");
                }
                else if (p.Kind == 1)
                {
                    gm.Notify("The IceBug's head is destroyed!");
                }
                else if (p.Kind == 6)
                {
                    gm.Notify("Egg sac destroyed! The IceBug can no longer heal.");
                }
            }
            else if (GD.Randf() < 0.25f)
            {
                gm.Audio.Play("sounds/nme/boss/gethit", 0.3f, 0.15f);
            }
        }
    }
}
