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
            // original grill_64 texture around the pad rim (local y=-8, r=6.3),
            // leaving a wide entry-ramp opening on the local -Z side.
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
            // The ModTransporter.wssc model has no railing mesh, so build the missing
            // perimeter guardrail from the original steel textures around the pad rim
            // (the paintB3 walkway ring just inside the tech_blue housing), with the
            // entry-ramp opening kept clear at local -Z where the ring model opens.
            var root = new Node3D { Name = "GuardRail" };
            AddChild(root);
            var railMat = Models.SceneMat("catwalk", "modtransporter");
            var postMat = Models.SceneMat("dam2", "modtransporter");
            var capMat = Models.SceneMat("paintb3", "modtransporter");
            const float radius = 10.45f;
            const float deckY = -2f; // paintB3 rim deck (top of the pad housing ring)
            const float gapDeg = 46f; // entry ramp opening, centred on local -Z
            float start = 180f + gapDeg * 0.5f;
            float sweep = 360f - gapDeg;
            int segs = 28;
            float[] barY = { 0.80f, 1.80f, 2.80f };
            for (int i = 0; i < segs; i++)
            {
                float a0 = Mathf.DegToRad(start + sweep * i / segs);
                float a1 = Mathf.DegToRad(start + sweep * (i + 1) / segs);
                Vector3 p0 = new Vector3(Mathf.Sin(a0) * radius, 0f, Mathf.Cos(a0) * radius);
                Vector3 p1 = new Vector3(Mathf.Sin(a1) * radius, 0f, Mathf.Cos(a1) * radius);
                Vector3 mid = (p0 + p1) * 0.5f;
                Vector3 d = p1 - p0;
                float len = d.Length();
                float yaw = Mathf.RadToDeg(Mathf.Atan2(d.X, d.Z));
                for (int r = 0; r < barY.Length; r++)
                {
                    // Middle rail uses the blue paintB3 trim, top and bottom the steel Catwalk.
                    var bar = Models.Box(root, new Vector3(0.24f, 0.24f, len + 0.10f),
                        new Vector3(mid.X, deckY + barY[r], mid.Z), r == 1 ? capMat : railMat, new Vector3(0f, yaw, 0f));
                    bar.Name = "Rail";
                }
                if (i % 2 == 0)
                {
                    var post = Models.Cyl(root, 0.26f, 0.32f, 3.4f,
                        new Vector3(p0.X, deckY + 1.70f, p0.Z), postMat);
                    post.Name = "RailPost";
                    var cap = Models.Sphere(root, 0.38f,
                        new Vector3(p0.X, deckY + 3.42f, p0.Z), capMat);
                    cap.Name = "RailCap";
                }
            }
        }
    }
}
