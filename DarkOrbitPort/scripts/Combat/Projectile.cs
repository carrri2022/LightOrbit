using System.Collections.Generic;
using Godot;
using DarkOrbitPort.Data;
using DarkOrbitPort.Entities;

namespace DarkOrbitPort.Combat
{
    public enum ProjectileKind
    {
        Bolt,        // straight laser / plasma bolt (101, 103, 105, enemy guns)
        Missile,     // missiles, torpedoes, swarmer, flares (optional homing)
        Mortar,      // lobbed shell that lands on the mouse target (206)
        Mine,        // stationary mine (207)
        Nuke,        // The Bomb (208) / The Reaper (109): big splash warhead
        EnemyBolt,
        ChargeBall,  // Plasmoid release (106)
    }

    /// <summary>Runtime projectile state; GameManager moves, draws and resolves it.</summary>
    public sealed class Projectile
    {
        public ProjectileKind Kind = ProjectileKind.Bolt;
        public bool FromPlayer = true;
        public Vector3 Pos;
        public Vector3 Dir = Vector3.Back;
        public float Speed = 50f;
        public float Damage = 10f;
        public float Radius = 0.6f;
        public float Life = 2f;
        public float Age;
        public ItemDef Weapon;
        public float SplashRadius;
        public float SplashDamage;
        public bool Homing;
        public float TurnRate = 120f;
        public object Target; // EnemyAI or BossController.Part
        public bool Piercing;
        public readonly HashSet<EnemyAI> HitEnemies = new HashSet<EnemyAI>();
        public readonly HashSet<BossController.Part> HitParts = new HashSet<BossController.Part>();
        public Node3D Visual;
        public float SpinSpeed;
        public bool Dead;
        public bool Armed = true;
        public float ArmTime;
        public Vector3 Start;
        public Vector3 Aim;
        public float ArcHeight;
        public float Flight = 1f;
        public float HitFxCooldown;
        public float BaseY;
    }
}
