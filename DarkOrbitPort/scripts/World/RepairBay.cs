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
        /// <summary>When true the ModBay shell's own RepairbayFloor pad is used (no overlay landing pad).</summary>
        public bool UsesScenePad;
        /// <summary>World Y of the bay's pad plane when the ModBay deck seats on a raised
        /// station deck (BaseAlpha); -9999 when the bay uses its raw map Y.</summary>
        public float PadPlaneY = -9999f;
        /// <summary>Docked ship Y: hover above the seated pad plane on a raised station
        /// deck, else the original repairBay value bay.Y + shipBayPosOffsetY (23 on ice).</summary>
        public float DockShipY => PadPlaneY > -9000f ? PadPlaneY + Assets.StationDeckHover : Pos.Y + ShipPosOffset.Y;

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

            // Crisp RepairbayFloor plate shared with the ModBay shell pad: the texture
            // keeps its own teal/yellow border contrast instead of clipping to grey.
            var floorTex = Assets.Texture("models/RepairbayFloor");
            var floorMat = Models.RepairbayFloorMat(floorTex);

            // When a ModBay shell object is near this repair bay (boss, maze, ravines),
            // snap the octagonal landing pad flush on the ModBay.wssc pad plane
            // (local y=-10 at the scene origin) and centre it under the three arms.
            // Default slight lift: on ice the BaseAlpha pad surface is at world y=20
            // while the landing pad top was at 19.07; +0.95 puts its top flush at 20.
            Vector3 padLocal = new Vector3(0f, 0.95f, 0f);
            Vector3 padRotDeg = Vector3.Zero;
            if (gm.Map != null)
            {
                MapObject bestMb = null;
                float bestD = 34f;
                void ConsiderMb(MapObject mo)
                {
                    if (mo == null || mo.Desc != "ModBay") return;
                    float dx = mo.Position.X - Pos.X, dz = mo.Position.Z - Pos.Z;
                    float d = Mathf.Sqrt(dx * dx + dz * dz);
                    if (d < bestD) { bestD = d; bestMb = mo; }
                }
                foreach (var mo in gm.Map.GlobalObjects) ConsiderMb(mo);
                foreach (var mo in gm.Map.Objects) ConsiderMb(mo);
                if (bestMb != null)
                {
                    // Same local footprint check as the bay shell so the pad sits
                    // flush on the ModBay.wssc pad plane (local y=-10).
                    float mbY = gm.Map.StructureY(bestMb, MapData.BayFootprintRadius, -12f, 1f);
                    // (The ModBay shell is placed with the same StructureY call in GameManager.)
                    // Landing pad top surface is y=1.06879 in the decoded wsgo mesh.
                    // Sit it 0.04 above the ModBay pad plane to prevent z-fighting
                    // while keeping the RepairbayFloor landing pad cleanly visible.
                    Vector3 padPlane = new Vector3(bestMb.Position.X, mbY - 10f + 0.04f, bestMb.Position.Z);
                    Vector3 target = new Vector3(padPlane.X, padPlane.Y - 1.06879f, padPlane.Z);
                    padLocal = Node.ToLocal(target);
                    padRotDeg = new Vector3(0f, bestMb.Rotation.Y - Src.Rotation.Y, 0f);
                    // The nearby ModBay station shell (ModBay.wssc hall on the later
                    // sectors) already owns its repair bay pad plane.  Do not cover it
                    // with the separate landing pad overlay.
                    UsesScenePad = true;
                }
            }

            // Original map Repair Bay object model: models/landing pad.wsad -> landing pad.wsgo
            // (decoded VIPM octagonal pad, 40 units across, with the original RepairbayFloor texture).
            // Used on bays without a ModBay shell (ice BaseAlpha); ModBay uses its own pad.
            if (!UsesScenePad)
            {
                var padMesh = Assets.ObjMesh("buildings/landingpad");
                if (padMesh != null)
                {
                    floorMat.CullMode = BaseMaterial3D.CullModeEnum.Disabled;
                    var pad = new MeshInstance3D
                    {
                        Name = "LandingPad",
                        Mesh = padMesh,
                        MaterialOverride = floorMat,
                        Position = padLocal,
                        RotationDegrees = padRotDeg,
                        CastShadow = GeometryInstance3D.ShadowCastingSetting.Off,
                    };
                    Node.AddChild(pad);
                }
                else
                {
                    var pad = Models.Cyl(Node, 18f, 19f, 0.7f, padLocal, floorMat, padRotDeg);
                    pad.Name = "Pad";
                }
            }
            // Warm overhead bay light so the pad, arms and railing read crisply.
            var bayLight = new OmniLight3D
            {
                Name = "BayLight",
                Position = new Vector3(0f, 20f, 0f),
                LightColor = new Color(1f, 0.86f, 0.66f),
                LightEnergy = 1.25f,
                OmniRange = 64f,
                OmniAttenuation = 1.0f,
                ShadowEnabled = false,
            };
            Node.AddChild(bayLight);
        }
    }
}
