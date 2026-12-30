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
        // Original repairBay.update: docks when squared XZ distance < 140.
        public float Radius = 11.832f;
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

            var floorMat = Models.Mat(Assets.Texture("models/RepairbayFloor"), new Color(0.82f, 0.86f, 0.95f), 0.6f);
            // Original map Repair Bay object model: models/landing pad.wsad -> landing pad.wsgo
            // (decoded VIPM octagonal pad with the original RepairbayFloor texture).
            var padMesh = Assets.ObjMesh("models/buildings/landingpad");
            if (padMesh != null)
            {
                floorMat.CullMode = BaseMaterial3D.CullModeEnum.Disabled;
                var pad = new MeshInstance3D
                {
                    Name = "LandingPad",
                    Mesh = padMesh,
                    MaterialOverride = floorMat,
                    Position = new Vector3(0f, -1.1f, 0f),
                };
                Node.AddChild(pad);
            }
            else
            {
                var pad = Models.Cyl(Node, 13f, 14f, 0.7f, new Vector3(0f, -0.4f, 0f), floorMat);
                pad.Name = "Pad";
            }
        }
    }
}
