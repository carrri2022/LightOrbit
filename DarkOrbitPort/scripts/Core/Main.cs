using Godot;

namespace DarkOrbitPort.Core
{
    /// <summary>Scene root of Main.tscn. Creates the GameManager and boots the port.</summary>
    public partial class Main : Node3D
    {
        public override void _Ready()
        {
            GD.Print("[DarkOrbit] Starting Dark Orbit (Godot 4 / C# port)...");
            var gm = new GameManager { Name = "GameManager" };
            AddChild(gm);
            gm.Initialize();
        }
    }
}
