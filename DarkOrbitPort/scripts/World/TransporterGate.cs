using Godot;
using DarkOrbitPort.Core;
using DarkOrbitPort.Terrain;

namespace DarkOrbitPort.World
{
    /// <summary>
    /// Teleporter building visual placed at the map's ModTransporter* objects.
    /// The original ModTransporter*.wssc Studio scenes are not in the decoded VIPM
    /// format, so this gate is assembled from the original building texture set
    /// (pad/gdoor/panel_128/paintB3/tech_blue/shield/light_64) and the original
    /// portal warp effect colours.
    /// </summary>
    public sealed partial class TransporterGate : Node3D
    {
        public TransporterGate(GameManager gm, MapObject o)
        {
            Name = "TransporterGate_" + (o.Desc ?? "ModTransporter");
            float y = gm.Map.PlayHeight - 0.3f;
            Position = new Vector3(o.Position.X, y, o.Position.Z);
            RotationDegrees = o.Rotation;

            Texture2D padTex = Assets.Texture("models/pad");
            Texture2D doorTex = Assets.Texture("models/gdoor");
            Texture2D panelTex = Assets.Texture("models/panel_128");
            Texture2D paintTex = Assets.Texture("models/paintB3");
            Texture2D techTex = Assets.Texture("models/tech_blue");
            Texture2D catwalkTex = Assets.Texture("models/Catwalk");
            Texture2D shieldTex = Assets.Texture("models/shield");

            var padMat = Models.Mat(padTex, new Color(0.72f, 0.78f, 0.9f), 0.7f);
            var doorMat = Models.Mat(doorTex, new Color(0.82f, 0.86f, 0.95f), 0.55f);
            var panelMat = Models.Mat(panelTex, new Color(0.8f, 0.84f, 0.92f), 0.6f);
            var paintMat = Models.Mat(paintTex, new Color(0.85f, 0.88f, 0.95f), 0.6f);
            var techMat = Models.Mat(techTex, new Color(0.7f, 0.8f, 0.95f), 0.5f);
            var walkMat = Models.Mat(catwalkTex, new Color(0.75f, 0.8f, 0.9f), 0.7f);
            var rimMat = Models.Mat(paintTex, new Color(0.4f, 0.8f, 1f), 0.35f, false, false, false, false, false,
                new Color(0.2f, 0.55f, 0.9f));
            var portalMat = Models.Mat(shieldTex, new Color(0.35f, 0.75f, 1f, 0.42f), 0.2f, true, true, true, false, false,
                new Color(0.15f, 0.5f, 1f));
            var glowMat = Models.Flat(new Color(0.45f, 0.9f, 1f), true);

            // Landing platform and front catwalk.
            var deck = Models.Cyl(this, 11.5f, 12.5f, 1.4f, new Vector3(0f, 0.1f, 0f), padMat);
            deck.Name = "Pad";
            Models.Box(this, new Vector3(9f, 0.35f, 6f), new Vector3(0f, 0.05f, 10.5f), walkMat);
            Models.Box(this, new Vector3(15f, 0.8f, 1.4f), new Vector3(0f, 0.2f, 13.4f), panelMat);

            // Two heavy support pylons and the gate lintel.
            for (int side = -1; side <= 1; side += 2)
            {
                Models.Box(this, new Vector3(3.0f, 10.5f, 3.4f), new Vector3(side * 8.8f, 5.6f, 0f), doorMat);
                Models.Box(this, new Vector3(3.6f, 1.2f, 4.0f), new Vector3(side * 8.8f, 0.9f, 0f), panelMat);
                Models.Box(this, new Vector3(0.8f, 9.0f, 0.6f), new Vector3(side * 10.4f, 5.6f, 1.5f), techMat);
                Models.Box(this, new Vector3(1.2f, 0.7f, 1.5f), new Vector3(side * 8.8f, 10.8f, 1.9f), rimMat);
                Models.Box(this, new Vector3(1.6f, 0.7f, 1.6f), new Vector3(side * 8.8f, 1.8f, 2.1f), glowMat);
            }
            Models.Box(this, new Vector3(20.8f, 2.6f, 3.6f), new Vector3(0f, 12.1f, 0f), paintMat);
            Models.Box(this, new Vector3(10f, 1.2f, 3.9f), new Vector3(0f, 13.3f, 0f), techMat);

            // Original portal ring (two rims) and the blue phase-field disc.
            var ring = new TorusMesh { InnerRadius = 6.1f, OuterRadius = 7.9f, Rings = 40, RingSegments = 14 };
            var ringNode = Models.Part(this, ring, new Vector3(0f, 7.5f, 0f), rimMat, new Vector3(90f, 0f, 0f));
            ringNode.Name = "PortalRing";
            var ring2 = new TorusMesh { InnerRadius = 7.8f, OuterRadius = 8.5f, Rings = 40, RingSegments = 10 };
            Models.Part(this, ring2, new Vector3(0f, 7.5f, 0f), panelMat, new Vector3(90f, 0f, 0f));
            var disc = new CylinderMesh { TopRadius = 6.15f, BottomRadius = 6.15f, Height = 0.25f, RadialSegments = 32 };
            var discNode = Models.Part(this, disc, new Vector3(0f, 7.5f, 0f), portalMat, new Vector3(90f, 0f, 0f));
            discNode.Name = "PortalField";

            // Marker lights on the ring and pylons.
            for (int i = 0; i < 8; i++)
            {
                float a = i * Mathf.Pi * 2f / 8f;
                var lp = new Vector3(Mathf.Cos(a) * 6.9f, 7.5f + Mathf.Sin(a) * 6.9f, 1.1f);
                Models.Sphere(this, 0.36f, lp, glowMat);
            }
        }
    }
}
