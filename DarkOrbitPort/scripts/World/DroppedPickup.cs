using Godot;
using DarkOrbitPort.Core;

namespace DarkOrbitPort.World
{
    /// <summary>
    /// Enemy drop collectible (dark.collectible from nme.DropStuff): spawns at the killed
    /// enemy, rises to the flight plane, spins, and gives its bonus only when the player
    /// flies into it. EnergyPower/ShieldPower/HealthPower use the original power pickup
    /// models; FusionDrop and Techno2 use their original pickup models.
    /// </summary>
    public sealed class DroppedPickup
    {
        public string Name;
        public Vector3 Pos;
        public Node3D Node;
        public bool Collected;
        public float Age;
        public float BaseY;
        private float _spin;
        private float _velY = 15f;
        private bool _settled;

        public DroppedPickup(GameManager gm, string dropName, Vector3 pos)
        {
            Name = dropName;
            BaseY = gm.Map.PlayHeight;
            Pos = new Vector3(pos.X, Mathf.Max(pos.Y, BaseY), pos.Z);
            Node = new Node3D { Name = "Drop_" + dropName };
            gm.WorldRoot.AddChild(Node);
            Node.Position = Pos;

            string model;
            string tex;
            float size;
            if (dropName == "FusionDrop")
            {
                model = "models/pickupitems/alienfocusxtl.wt";
                tex = "models/pickupitems/alienfocusxtl";
                size = 7f;
            }
            else if (dropName.StartsWith("Techno"))
            {
                model = "models/pickupitems/techno2.wt";
                tex = "models/pickupitems/techno2";
                size = 6f;
            }
            else if (dropName.StartsWith("EnergyPower"))
            {
                model = "models/powerups/enginepowerup.wt";
                tex = "models/powerups/powerups";
                size = 6.5f;
            }
            else if (dropName.StartsWith("ShieldPower"))
            {
                model = "models/powerups/shieldpowerup.wt";
                tex = "models/powerups/powerups";
                size = 6.5f;
            }
            else
            {
                // HealthPower uses its own original pickup model.
                model = "models/powerups/healthpowerup.wt";
                tex = "models/powerups/powerups";
                size = 6.5f;
            }

            var mi = Assets.ModelNode(model, tex, Colors.White, size);
            if (mi != null)
            {
                Node.AddChild(mi);
            }
            else
            {
                Color c = dropName.StartsWith("EnergyPower") ? new Color(0.35f, 0.75f, 1f)
                    : dropName.StartsWith("ShieldPower") ? new Color(0.4f, 0.9f, 1f)
                    : new Color(1f, 0.85f, 0.35f);
                Models.Sphere(Node, 2f, Vector3.Zero, Models.Flat(c));
            }
        }

        public void Update(GameManager gm, float dt)
        {
            if (Collected || Node == null) return;
            Age += dt;
            // Original collectible spins at 40 degrees per second.
            _spin = (_spin + 40f * dt) % 360f;
            Node.RotationDegrees = new Vector3(0f, _spin, 0f);

            if (!_settled)
            {
                // Original collectible rises from the kill height, then settles on playHeight.
                // The spring always runs while spawning, even when it starts exactly on BaseY.
                if (Mathf.Abs(Pos.Y - BaseY) > 0.001f || _velY > 0f)
                {
                    _velY += ((BaseY - Pos.Y) - _velY) * dt * 2f;
                    Pos.Y += _velY * dt;
                }
                if (Mathf.Abs(Pos.Y - BaseY) < 0.2f && _velY <= 0f)
                {
                    _velY = 0f;
                    Pos.Y = BaseY;
                    _settled = true;
                }
                Node.Position = Pos;
                return;
            }

            float dx = gm.Player.Pos.X - Pos.X, dy = gm.Player.Pos.Y - Pos.Y, dz = gm.Player.Pos.Z - Pos.Z;
            // Original collectible.update: squared 3D distance < 25.
            if (dx * dx + dy * dy + dz * dz < 25f)
            {
                Collected = true;
                // Original collectible: /Sounds/Player/powerup plays when the pickup is absorbed.
                gm.Audio.Play(gm.Scripts.Sound("/Sounds/Player/powerup", "sounds/effects/powerboost"), 0.5f, 0.03f);
                gm.ApplyPowerup(Name);
                gm.ExplosionFx(Pos, 2.4f, 0.4f);
                if (Node != null && GodotObject.IsInstanceValid(Node)) Node.QueueFree();
            }
        }
    }
}
