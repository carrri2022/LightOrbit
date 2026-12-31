using Godot;
using DarkOrbitPort.Core;
using DarkOrbitPort.Terrain;

namespace DarkOrbitPort.World
{
    /// <summary>
    /// Teleporter building visual placed at the map's ModTransporter* objects.
    /// Uses the decoded original ModTransporter.wssc scene (tech_blue circular
    /// chamber, pad, crates, paintB3 panels, dam2 and Catwalk shell) with the
    /// original building textures and the map object position / rotation.
    /// </summary>
    public sealed partial class TransporterGate : Node3D
    {
        // Top lip of the transporter ring: tech_blue housing top is local y=3.0
        // and the glowing energy ring sits at local y=3.4.  The ship hovers
        // HoverClearance above that top rim (slightly more than its 4.2 radius)
        // so it never drops into the recessed pad bowl or touches the rim collider.
        public const float RimLocalY = 3.4f;
        public const float HoverClearance = 4.8f;
        public const float PadZoneRadius = 22f;
        // Outer stone rim of the tech_blue housing: y=0 at r=20, bevel rising to
        // r=11 at y=3.  The guardrail ring sits on that outer rim and leaves a
        // 50-degree entry-ramp opening centred on local -Z.
        public const float GuardRailRadius = 19.2f;
        public const float GuardRailGapDeg = 50f;
        public const float GuardRailBaseY = 0.16f;
        public const float GuardRailHeight = 1.6f;
        public const int GuardRailSegments = 36;
        // ModSpawn2 (MineCo base landing pad) tech_blue mesh: two lobes whose top
        // circles are centred at local z=+0.4 and local z=-35.2 (modspawn2_Default_tech_blue).
        public const float Spawn2LobeAOffsetZ = 0.4f;
        public const float Spawn2LobeBOffsetZ = -35.2f;

        /// <summary>Exact TMAPOBJECT Y placement (raw map Y; no heuristic lift).</summary>
        public static float PlacedY(MapObject o) => o.Position.Y;

        public static float TopWorldY(MapObject o) => PlacedY(o) + RimLocalY;

        public static float HoverY(MapObject o) => TopWorldY(o) + HoverClearance;

        public TransporterGate(GameManager gm, MapObject o, float elevatedY)
        {
            Name = "TransporterGate_" + (o.Desc ?? "ModTransporter");
            Position = new Vector3(o.Position.X, elevatedY, o.Position.Z);
            RotationDegrees = o.Rotation;

            string sceneName = (o.Desc ?? "") switch
            {
                "ModTransporter2" => "modtransporter2",
                "ModTransporter3" => "modtransporter3",
                "ModTransporter4" => "modtransporter4",
                _ => "modtransporter",
            };
            var scene = Assets.ModelScene(sceneName);
            if (scene != null)
            {
                AddChild(scene);
            }
            else
            {
                // Fallback only when the decoded scene manifest is missing.
                var padMat = Models.Mat(Assets.Texture("models/pad"), new Color(0.72f, 0.78f, 0.9f), 0.7f);
                var deck = Models.Cyl(this, 11.5f, 12.5f, 1.4f, new Vector3(0f, 0.1f, 0f), padMat);
                deck.Name = "Pad";
            }
            // The raw ModTransporter scene has no Railing mesh (ModBay uses its
            // Railing/grill_64 prop).  Add the missing perimeter guardrail from the
            // original grill_64 texture on the visible top rim of the tech_blue
            // housing (local y=3, r=11), leaving the entry-ramp opening on local -Z.
            BuildGuardRails();
            // Glowing concentric blue energy rings over the original tech_blue housing
            // so the transporter reads as an active portal even in the dark sector.
            var ringMat = Models.Flat(new Color(0.20f, 0.58f, 1f, 0.75f), true, true);
            ringMat.BlendMode = BaseMaterial3D.BlendModeEnum.Add;
            var ringMat2 = Models.Flat(new Color(0.35f, 0.82f, 1f, 0.6f), true, true);
            ringMat2.BlendMode = BaseMaterial3D.BlendModeEnum.Add;
            var ring1 = new MeshInstance3D
            {
                Name = "EnergyRingOuter",
                Mesh = new TorusMesh { InnerRadius = 6.8f, OuterRadius = 8.0f, Rings = 48, RingSegments = 12 },
                MaterialOverride = ringMat,
                Position = new Vector3(0f, 2.2f, 0f),
                CastShadow = GeometryInstance3D.ShadowCastingSetting.Off,
            };
            AddChild(ring1);
            var ring2 = new MeshInstance3D
            {
                Name = "EnergyRingInner",
                Mesh = new TorusMesh { InnerRadius = 4.2f, OuterRadius = 5.2f, Rings = 40, RingSegments = 10 },
                MaterialOverride = ringMat2,
                Position = new Vector3(0f, 3.4f, 0f),
                CastShadow = GeometryInstance3D.ShadowCastingSetting.Off,
            };
            AddChild(ring2);
            AddChild(new OmniLight3D
            {
                Name = "TransporterGlow",
                Position = new Vector3(0f, 4f, 0f),
                LightColor = new Color(0.25f, 0.62f, 1f),
                LightEnergy = 2.8f,
                OmniRange = 46f,
                OmniAttenuation = 1.1f,
                ShadowEnabled = false,
            });
            // Soft neutral work light over the metallic housing so the beveled
            // Catwalk/DAM2/paintB3/pad rings stay readable around the blue portal.
            AddChild(new OmniLight3D
            {
                Name = "TransporterHousingLight",
                Position = new Vector3(0f, 12f, 0f),
                LightColor = new Color(0.86f, 0.92f, 1f),
                LightEnergy = 3.0f,
                OmniRange = 74f,
                OmniAttenuation = 0.95f,
                ShadowEnabled = false,
            });
        }

        private void BuildGuardRails()
        {
            // Segmented perimeter guardrail on the outer stone rim of the tech_blue
            // housing (r=19.2, local y=0.16..1.76), with a clear 50-degree entry-ramp
            // opening centred on local -Z.  Panels use ModBay's grill_64 railing
            // texture with a faint rim glow plus yellow hazard toe and post caps so
            // the rail ring reads clearly in the dark sector.
            AddGuardRailRing(this, "GuardRail", 0f, GuardRailRadius, GuardRailBaseY, 180f, GuardRailGapDeg, GuardRailSegments);
        }

        /// <summary>
        /// Builds one segmented perimeter guardrail ring (ModBay grill_64 railing
        /// material) around local XZ centre (0, centerZ).  A gapDeg opening is left
        /// centred on gapCenterDeg (0 deg = local +Z, 180 deg = local -Z).  Returns
        /// the ring node; its meta stores centerZ, radius, baseY, gapCenterDeg, gapDeg.
        /// </summary>
        public static Node3D AddGuardRailRing(Node3D parent, string name, float centerZ, float radius,
            float baseY, float gapCenterDeg, float gapDeg, int segs = GuardRailSegments)
        {
            var root = new Node3D { Name = name };
            root.SetMeta("centerZ", centerZ);
            root.SetMeta("radius", radius);
            root.SetMeta("baseY", baseY);
            root.SetMeta("gapCenterDeg", gapCenterDeg);
            root.SetMeta("gapDeg", gapDeg);
            parent.AddChild(root);
            var grillMat = Models.SceneMat("grill_64", "modtransporter");
            var postMat = Models.SceneMat("dam2", "modtransporter");
            var capMat = Models.Mat(Assets.Texture("models/paintb3"), new Color(1f, 0.76f, 0.18f), 0.50f, false, false, true);
            capMat.Metallic = 0.25f;
            capMat.EmissionEnabled = true;
            capMat.Emission = new Color(1f, 0.58f, 0.10f);
            capMat.EmissionEnergyMultiplier = 0.60f;
            float railH = GuardRailHeight;
            float start = gapCenterDeg + gapDeg * 0.5f;
            float sweep = 360f - gapDeg;
            Vector3 center = new Vector3(0f, 0f, centerZ);
            const float infillH = 1.16f;
            for (int i = 0; i < segs; i++)
            {
                float a0 = Mathf.DegToRad(start + sweep * i / segs);
                float a1 = Mathf.DegToRad(start + sweep * (i + 1) / segs);
                Vector3 p0 = center + new Vector3(Mathf.Sin(a0) * radius, 0f, Mathf.Cos(a0) * radius);
                Vector3 p1 = center + new Vector3(Mathf.Sin(a1) * radius, 0f, Mathf.Cos(a1) * radius);
                Vector3 mid = (p0 + p1) * 0.5f;
                Vector3 d = p1 - p0;
                float len = d.Length();
                float yaw = Mathf.RadToDeg(Mathf.Atan2(d.X, d.Z));
                // grill_64 infill panel between the toe board and handrail.
                var panel = Models.Box(root, new Vector3(0.12f, infillH, len + 0.08f),
                    new Vector3(mid.X, baseY + 0.22f + infillH * 0.5f, mid.Z), grillMat, new Vector3(0f, yaw, 0f));
                panel.Name = "GuardRailPanel";
                // Steel handrail and yellow hazard kick plate.
                var top = Models.Box(root, new Vector3(0.22f, 0.20f, len + 0.14f),
                    new Vector3(mid.X, baseY + railH, mid.Z), grillMat, new Vector3(0f, yaw, 0f));
                top.Name = "GuardRailTop";
                var toe = Models.Box(root, new Vector3(0.20f, 0.20f, len + 0.12f),
                    new Vector3(mid.X, baseY + 0.12f, mid.Z), capMat, new Vector3(0f, yaw, 0f));
                toe.Name = "GuardRailToe";
                if (i % 2 == 0)
                {
                    var post = Models.Cyl(root, 0.21f, 0.27f, railH + 0.32f,
                        new Vector3(p0.X, baseY + (railH + 0.32f) * 0.5f, p0.Z), postMat);
                    post.Name = "RailPost";
                    var cap = Models.Sphere(root, 0.30f,
                        new Vector3(p0.X, baseY + railH + 0.14f, p0.Z), capMat);
                    cap.Name = "RailCap";
                }
            }
            return root;
        }
    }
}
