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
        public Vector3 ShipPosOffset = new Vector3(0f, 5f, 0f);
        public Vector3 CamOffset = new Vector3(-15f, 30f, -15f);
        public Vector2 LeaveOffsetXZ = new Vector2(10f, 10f);
        public float BayRotation = 200f;
        public Node3D Node;

        public RepairBayPad(GameManager gm, MapObject src, bool globalObject = false)
        {
            Src = src;
            // Original objects keep their map Y coordinate; the bay module and the
            // landing pad are positioned in the map's world space (see repairBay.java).
            Pos = src.Position;
            ShipPosOffset = new Vector3(
                src.F("shipBayPosOffsetX", 0f),
                src.F("shipBayPosOffsetY", 5f),
                src.F("shipBayPosOffsetZ", 0f));
            CamOffset = new Vector3(
                src.F("camBayPosOffsetX", -15f),
                src.F("camBayPosOffsetY", 30f),
                src.F("camBayPosOffsetZ", -15f));
            LeaveOffsetXZ = new Vector2(
                src.F("shipLeavingOffsetX", 10f),
                src.F("shipLeavingOffsetZ", -20f));
            BayRotation = src.F("shipBayRotation", 200f);
            Node = new Node3D { Name = "RepairBay" };
            gm.WorldRoot.AddChild(Node);
            Node.Position = Pos;
            Node.RotationDegrees = src.Rotation;

            var floorMat = Models.Mat(Assets.Texture("models/RepairbayFloor"), new Color(0.5f, 0.52f, 0.58f), 0.6f);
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
                    Position = Vector3.Zero,
                };
                Node.AddChild(pad);
            }
            else
            {
                var pad = Models.Cyl(Node, 13f, 14f, 0.7f, new Vector3(0f, 0.6f, 0f), floorMat);
                pad.Name = "Pad";
            }
        }
    }
}
