using Godot;
using DarkOrbitPort.Core;
using DarkOrbitPort.Terrain;

namespace DarkOrbitPort.World
{
    /// <summary>Collectible pickup placed by the map (keys, hull/engine blueprints, canisters, power cells).</summary>
    public sealed class Pickup
    {
        public MapObject Src;
        public string Desc;
        public Vector3 Pos;
        public Node3D Node;
        public float BaseY;
        public int InventoryFlags;
        public bool Collected;
        private float _spin;

        public Pickup(GameManager gm, MapObject src)
        {
            Src = src;
            Desc = src.Desc ?? "";
            Pos = src.Position;
            BaseY = gm.Map.PlayHeight;
            Pos.Y = BaseY;
            InventoryFlags = src.I("inventoryFlags", 0);
            Node = new Node3D { Name = "Pickup_" + Desc };
            gm.WorldRoot.AddChild(Node);
            Node.Position = Pos;

            string model = gm.Scripts.Obj(Desc)?.Model;
            string tex = null;
            if (src.Textures.Length > 0 && src.Textures[0] >= 0 && src.Textures[0] < gm.Map.Textures.Count)
                tex = gm.Map.Textures[src.Textures[0]];
            float size = Desc switch
            {
                "Key1" or "Key2" or "Key3" => 5.5f,
                "Hull2" or "Hull3" or "Hull4" => 6.5f,
                "Engine3" or "Engine4" => 5.5f,
                "Power1" or "Power2" => 5f,
                "Techno1" => 5.5f,
                "Canister" => 5.5f,
                "FusionDrop" => 7f,
                "explosives" => 8f,
                "abandonedprocessor" => 15f,
                _ => 5.5f,
            };
            var mi = Assets.ModelNode(model, tex, null, size);
            if (mi != null)
            {
                Node.AddChild(mi);
            }
            else
            {
                Color c = Desc.StartsWith("Key") ? new Color(1f, 0.8f, 0.2f) : new Color(0.3f, 0.9f, 1f);
                Models.Sphere(Node, 2f, Vector3.Zero, Models.Flat(c));
            }
            // small marker so pickups read clearly from the top-down camera
            var halo = Models.Sphere(Node, 3.4f, Vector3.Zero, Models.Mat(null, new Color(1f, 0.9f, 0.5f, 0.16f), 1f, true, true, false, false, true));
            halo.Scale = new Vector3(1f, 0.25f, 1f);
            halo.Name = "Halo";
        }

        public void Update(GameManager gm, float dt)
        {
            if (Collected || Node == null) return;
            _spin += dt * 70f;
            Node.RotationDegrees = new Vector3(0f, _spin, 0f);
            float bob = Mathf.Sin(gm.GameTime * 2.2f + Pos.X * 0.05f) * 0.6f;
            Node.Position = new Vector3(Pos.X, BaseY + bob, Pos.Z);
        }
    }
}
