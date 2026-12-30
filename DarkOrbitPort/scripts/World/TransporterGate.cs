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
                LightEnergy = 2.0f,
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
                LightColor = new Color(0.82f, 0.89f, 1f),
                LightEnergy = 2.4f,
                OmniRange = 70f,
                OmniAttenuation = 0.95f,
                ShadowEnabled = false,
            });
        }
    }
}
