using Godot;
using DarkOrbitPort.Core;
using DarkOrbitPort.Terrain;

namespace DarkOrbitPort.World
{
    /// <summary>A docking pad (Repair Bay object from the map) where the player repairs, banks cargo and opens the shop.</summary>
    public sealed class RepairBayPad
    {
        public MapObject Src;
        public Vector3 Pos;
        public float Radius = 30f;
        public float LeaveOffsetZ = -20f;
        public float BayRotation = 180f;
        public Node3D Node;

        public RepairBayPad(GameManager gm, MapObject src, bool globalObject = false)
        {
            Src = src;
            Pos = src.Position;
            Pos.Y = gm.Map.PlayHeight;
            LeaveOffsetZ = src.F("shipLeavingOffsetZ", -20f);
            BayRotation = src.F("shipBayRotation", 180f);
            Node = new Node3D { Name = "RepairBay" };
            gm.WorldRoot.AddChild(Node);
            Node.Position = Pos;

            var floorMat = Models.Mat(Assets.Texture("models/RepairbayFloor"), new Color(0.7f, 0.78f, 0.9f), 0.6f);
            var pad = Models.Cyl(Node, 13f, 14f, 0.7f, new Vector3(0f, -0.4f, 0f), floorMat);
            pad.Name = "Pad";
            var armMat = Models.Mat(Assets.Texture("models/RepairBayArm_128"), new Color(0.8f, 0.85f, 0.95f), 0.5f);
            Models.Box(Node, new Vector3(1.6f, 9f, 1.6f), new Vector3(-13f, 4.5f, -3f), armMat);
            Models.Box(Node, new Vector3(1.6f, 9f, 1.6f), new Vector3(13f, 4.5f, -3f), armMat);
            Models.Box(Node, new Vector3(27f, 1.2f, 1.6f), new Vector3(0f, 9.5f, -3f), armMat);
            var glowMat = Models.Flat(new Color(0.3f, 0.9f, 1f, 0.85f), true, true);
            Models.Sphere(Node, 1.1f, new Vector3(-11f, 8.8f, -3f), glowMat);
            Models.Sphere(Node, 1.1f, new Vector3(11f, 8.8f, -3f), glowMat);
            var ring = Models.Cyl(Node, 15.5f, 15.5f, 0.15f, new Vector3(0f, 0.05f, 0f), Models.Flat(new Color(0.2f, 0.8f, 1f, 0.22f), true, true));
            ring.Name = "Ring";

            var label = new Label3D
            {
                Text = "REPAIR BAY  [ENTER]",
                FontSize = 40,
                PixelSize = 0.07f,
                Billboard = BaseMaterial3D.BillboardModeEnum.Enabled,
                Modulate = new Color(0.45f, 0.95f, 1f),
                OutlineSize = 8,
                Position = new Vector3(0f, 15f, 0f),
            };
            Node.AddChild(label);
        }
    }
}
