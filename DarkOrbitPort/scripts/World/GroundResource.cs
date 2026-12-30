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
        private float _spin;

        public GroundResourceNode(GameManager gm, MapObject src)
        {
            Src = src;
            Desc = src.Desc ?? "gResource";
            Pos = src.Position;
            float ground = gm.Map.Ground(Pos.X, Pos.Z);
            Pos.Y = ground;
            var def = gm.Scripts.Obj(Desc);
            float baseRes = def != null ? def.V("resources", 25f) : 25f;
            float scale = def != null && def.Has("Scale") ? def.V("Scale", 1f) : 1f;
            Amount = baseRes * gm.Level.ResScaler * gm.Difficulty.ResScaler;
            MaxAmount = Mathf.Max(1f, Amount);
            if (Desc == "bigResource") Radius = 13f;

            Node = new Node3D { Name = "Resource_" + Desc };
            gm.WorldRoot.AddChild(Node);
            Node.Position = Pos + new Vector3(0f, 0.4f, 0f);

            string tex = "models/groundresource";
            var patch = Assets.ModelNode("models/groundresource.wt", tex, new Color(0.85f, 0.9f, 0.95f), 9f * Mathf.Max(1f, scale), false);
            if (patch != null) Node.AddChild(patch);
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

        public void Update(GameManager gm, float dt)
        {
            if (Node == null) return;
            _spin += dt * 25f;
            Node.RotationDegrees = new Vector3(0f, _spin, 0f);
            float frac = MaxAmount > 0f ? Mathf.Clamp(Amount / MaxAmount, 0f, 1f) : 0f;
            Node.Scale = new Vector3(Mathf.Lerp(0.45f, 1f, frac), Mathf.Lerp(0.35f, 1f, frac), Mathf.Lerp(0.45f, 1f, frac));
            Node.Visible = Amount > 0.01f;
        }
    }
}
