using Godot;
using DarkOrbitPort.Core;
using DarkOrbitPort.Terrain;

namespace DarkOrbitPort.World
{
    /// <summary>A ground resource patch (gResource / bigResource / DroppedRes) that is mined by flying close to it.</summary>
    public sealed class GroundResourceNode
    {
        public MapObject Src;
        public string Desc;
        public Vector3 Pos;
        public Node3D Node;
        public float Amount;
        public float MaxAmount;
        public float Radius = 9f;
        private Node3D _model;
        private Vector3 _baseScale = Vector3.One;

        public GroundResourceNode(GameManager gm, MapObject src)
        {
            Src = src;
            Desc = src.Desc ?? "gResource";
            Pos = src.Position;
            float ground = gm.Map.Ground(Pos.X, Pos.Z);
            Pos.Y = ground;
            var def = gm.Scripts.Obj(Desc);
            // Original groundResource starts at 200 resources for dropped crystals (DroppedRes).
            float baseRes = def != null ? def.V("resources", 25f) : (Desc == "DroppedRes" ? 200f : 25f);
            // Scale comes from the map object when the editor set one, else from the cfg Scale block
            // (big Resource Patch is 3x3x3).
            Vector3 sc = src.Scaling;
            if (Mathf.Abs(sc.X) + Mathf.Abs(sc.Y) + Mathf.Abs(sc.Z) < 0.01f) sc = Vector3.One;
            if (sc.IsEqualApprox(Vector3.One) && def != null) sc = def.Scale;
            Amount = baseRes * gm.Level.ResScaler * gm.Difficulty.ResScaler;
            MaxAmount = Mathf.Max(1f, Amount);
            if (Desc == "bigResource") Radius = 13f;

            Node = new Node3D { Name = "Resource_" + Desc };
            gm.WorldRoot.AddChild(Node);
            Node.Position = Pos + new Vector3(0f, 0.35f, 0f);
            Node.RotationDegrees = new Vector3(0f, src.Rotation.Y, 0f);

            // Original resource models: crystal.wt for dropped crystals, groundresource.wt for ore piles.
            string model = Desc == "DroppedRes" ? "models/crystal.wt" : "models/groundresource.wt";
            string rel = Assets.StripExt(Assets.StripModelPrefix(model));
            var mesh = Assets.ObjMesh(rel);
            Texture2D tex = null;
            if (src.Textures.Length > 0 && src.Textures[0] >= 0 && src.Textures[0] < gm.Map.Textures.Count)
                tex = Assets.TextureFromDataPath(gm.Map.Textures[src.Textures[0]]);
            if (tex == null)
                tex = Assets.Texture("models/groundresource");
            if (mesh != null)
            {
                var mat = Models.Mat(tex, new Color(0.95f, 0.97f, 1f), 0.8f, false, false, true);
                _model = new Node3D { Name = "Model" };
                _model.AddChild(new MeshInstance3D { Mesh = mesh, MaterialOverride = mat });
                _baseScale = sc;
                _model.Scale = _baseScale;
                Node.AddChild(_model);
            }
            else
            {
                Color c = Desc == "DroppedRes" ? new Color(0.35f, 0.85f, 1f) : new Color(0.45f, 0.95f, 0.75f);
                var m = Models.Mat(null, c, 0.2f, true, false, false, false, false, c);
                for (int i = 0; i < 3; i++)
                {
                    float ang = i * 2.094f;
                    Vector3 off = new Vector3(Mathf.Cos(ang) * 1.8f, 0.9f, Mathf.Sin(ang) * 1.8f);
                    var crystal = Models.Cone(Node, 0.7f, 2.4f, off, m);
                    crystal.RotationDegrees = new Vector3(12f, i * 50f, 10f);
                }
            }
        }

        public void Update(GameManager gm, float dt)
        {
            if (Node == null) return;
            float frac = MaxAmount > 0f ? Mathf.Clamp(Amount / MaxAmount, 0f, 1f) : 0f;
            // Original groundResource fades opacity with the remaining amount; scale reads the same way.
            if (_model != null)
                _model.Scale = _baseScale * Mathf.Max(0.02f, frac);
            Node.Visible = Amount > 0.01f;
        }
    }
}
