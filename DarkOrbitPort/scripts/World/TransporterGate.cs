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
        public TransporterGate(GameManager gm, MapObject o)
        {
            Name = "TransporterGate_" + (o.Desc ?? "ModTransporter");
            // Seat the ring on the terrain surface instead of sinking the scene (pad at local
            // y=-8) into a snowbank; the arch still spans the play plane above it.
            float ground = gm != null && gm.Map != null ? gm.Map.GetHeight(o.Position.X, o.Position.Z) : -9999f;
            float y = ground > -9000f ? Mathf.Max(o.Position.Y, ground + 8f) : o.Position.Y;
            Position = new Vector3(o.Position.X, y, o.Position.Z);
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
                return;
            }
            // Fallback only when the decoded scene manifest is missing.
            var padMat = Models.Mat(Assets.Texture("models/pad"), new Color(0.72f, 0.78f, 0.9f), 0.7f);
            var deck = Models.Cyl(this, 11.5f, 12.5f, 1.4f, new Vector3(0f, 0.1f, 0f), padMat);
            deck.Name = "Pad";
        }
    }
}
