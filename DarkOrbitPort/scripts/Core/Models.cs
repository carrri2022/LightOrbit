using System;
using Godot;

namespace DarkOrbitPort.Core
{
    /// <summary>Material and procedural mesh helpers (player ships, enemies, pickups, projectiles).</summary>
    public static class Models
    {
        public static StandardMaterial3D Mat(Texture2D tex, Color tint, float rough = 0.75f, bool unshaded = false,
            bool transparent = false, bool twoSided = false, bool billboard = false, bool noDepth = false, Color? emission = null)
        {
            var m = new StandardMaterial3D();
            m.AlbedoColor = tint;
            if (tex != null)
            {
                m.AlbedoTexture = tex;
                m.TextureFilter = BaseMaterial3D.TextureFilterEnum.LinearWithMipmaps;
            }
            m.Roughness = rough;
            m.Metallic = 0.15f;
            if (unshaded) m.ShadingMode = BaseMaterial3D.ShadingModeEnum.Unshaded;
            if (transparent) m.Transparency = BaseMaterial3D.TransparencyEnum.Alpha;
            if (twoSided) m.CullMode = BaseMaterial3D.CullModeEnum.Disabled;
            if (billboard) m.BillboardMode = BaseMaterial3D.BillboardModeEnum.Enabled;
            if (noDepth) m.NoDepthTest = true;
            if (emission.HasValue)
            {
                m.EmissionEnabled = true;
                m.Emission = emission.Value;
                m.EmissionEnergyMultiplier = 1.6f;
            }
            return m;
        }

        public static StandardMaterial3D Flat(Color c, bool unshaded = true, bool transparent = false)
            => Mat(null, c, 1f, unshaded, transparent);

        public static MeshInstance3D Part(Node3D parent, Mesh mesh, Vector3 pos, Material mat, Vector3? rotDeg = null, Vector3? scale = null)
        {
            var mi = new MeshInstance3D { Mesh = mesh, MaterialOverride = mat, Position = pos };
            if (rotDeg.HasValue) mi.RotationDegrees = rotDeg.Value;
            if (scale.HasValue) mi.Scale = scale.Value;
            parent.AddChild(mi);
            return mi;
        }

        public static MeshInstance3D Box(Node3D parent, Vector3 size, Vector3 pos, Material mat, Vector3? rotDeg = null)
        {
            var mesh = new BoxMesh { Size = size };
            return Part(parent, mesh, pos, mat, rotDeg);
        }

        public static MeshInstance3D Sphere(Node3D parent, float radius, Vector3 pos, Material mat, Vector3? scale = null)
        {
            var mesh = new SphereMesh { Radius = radius, Height = radius * 2f, RadialSegments = 12, Rings = 6 };
            return Part(parent, mesh, pos, mat, null, scale);
        }

        public static MeshInstance3D Ellipsoid(Node3D parent, Vector3 radii, Vector3 pos, Material mat, Vector3? rotDeg = null)
        {
            var mesh = new SphereMesh { Radius = 1f, Height = 2f, RadialSegments = 14, Rings = 8 };
            return Part(parent, mesh, pos, mat, rotDeg, radii);
        }

        public static MeshInstance3D Cyl(Node3D parent, float rTop, float rBottom, float height, Vector3 pos, Material mat, Vector3? rotDeg = null)
        {
            var mesh = new CylinderMesh { TopRadius = rTop, BottomRadius = rBottom, Height = height, RadialSegments = 10, Rings = 1 };
            return Part(parent, mesh, pos, mat, rotDeg);
        }

        public static MeshInstance3D Cone(Node3D parent, float radius, float height, Vector3 pos, Material mat, Vector3? rotDeg = null)
        {
            var mesh = new CylinderMesh { TopRadius = 0f, BottomRadius = radius, Height = height, RadialSegments = 8, Rings = 1 };
            return Part(parent, mesh, pos, mat, rotDeg);
        }

        /// <summary>Procedural player ship model (the original ship meshes are .wsad actor files).</summary>
        public static Node3D PlayerShipVisual(int hullId, out MeshInstance3D engineGlow, out MeshInstance3D shieldBubble)
        {
            Texture2D skin = Assets.Texture(hullId switch
            {
                602 => "models/s2texture3",
                603 => "models/s3finaltexture2",
                604 => "models/s4finaltexture2",
                _ => "models/s1finaltexture",
            });
            Color accent = hullId switch
            {
                602 => new Color(0.95f, 0.45f, 0.2f),
                603 => new Color(0.35f, 0.85f, 0.95f),
                604 => new Color(0.8f, 0.3f, 0.8f),
                _ => new Color(0.95f, 0.8f, 0.25f),
            };
            var root = new Node3D { Name = "Hull" };
            var mBody = Mat(skin, new Color(0.85f, 0.9f, 0.95f));
            var mDark = Mat(skin, new Color(0.28f, 0.3f, 0.36f));
            var mAccent = Flat(accent, false);
            var mMetal = Flat(new Color(0.5f, 0.55f, 0.62f), false);

            switch (hullId)
            {
                case 602:
                    Box(root, new Vector3(2.0f, 0.7f, 5.4f), new Vector3(0, 0, 0.1f), mBody);
                    Box(root, new Vector3(6.4f, 0.18f, 1.9f), new Vector3(0, -0.05f, -0.7f), mBody);
                    Box(root, new Vector3(1.2f, 0.5f, 2.2f), new Vector3(0, 0.35f, 1.0f), mAccent);
                    Box(root, new Vector3(0.35f, 0.35f, 3.6f), new Vector3(-2.2f, 0, 1.2f), mDark);
                    Box(root, new Vector3(0.35f, 0.35f, 3.6f), new Vector3(2.2f, 0, 1.2f), mDark);
                    Cyl(root, 0.38f, 0.38f, 1.5f, new Vector3(-0.9f, 0.1f, -2.9f), mMetal, new Vector3(90, 0, 0));
                    Cyl(root, 0.38f, 0.38f, 1.5f, new Vector3(0.9f, 0.1f, -2.9f), mMetal, new Vector3(90, 0, 0));
                    engineGlow = Ellipsoid(root, new Vector3(0.75f, 0.35f, 0.5f), new Vector3(0, 0.1f, -3.75f), Flat(new Color(1f, 0.65f, 0.2f)));
                    break;
                case 603:
                    Ellipsoid(root, new Vector3(1.0f, 0.55f, 3.9f), Vector3.Zero, mBody);
                    Box(root, new Vector3(5.0f, 0.14f, 1.3f), new Vector3(0, 0.05f, -1.3f), mBody);
                    Sphere(root, 0.5f, new Vector3(0, 0.42f, 0.6f), mAccent);
                    Box(root, new Vector3(0.16f, 1.0f, 1.8f), new Vector3(0, 0.6f, -2.6f), mAccent);
                    Cyl(root, 0.3f, 0.3f, 1.4f, new Vector3(-0.65f, 0, -3.3f), mMetal, new Vector3(90, 0, 0));
                    Cyl(root, 0.3f, 0.3f, 1.4f, new Vector3(0.65f, 0, -3.3f), mMetal, new Vector3(90, 0, 0));
                    engineGlow = Ellipsoid(root, new Vector3(0.55f, 0.3f, 0.5f), new Vector3(0, 0, -4.05f), Flat(new Color(0.4f, 0.85f, 1f)));
                    break;
                case 604:
                    Box(root, new Vector3(2.9f, 0.95f, 6.2f), new Vector3(0, 0, 0), mBody);
                    Box(root, new Vector3(7.2f, 0.22f, 2.3f), new Vector3(0, -0.1f, -1.0f), mBody);
                    Box(root, new Vector3(1.6f, 0.7f, 2.4f), new Vector3(0, 0.55f, 1.3f), mAccent);
                    Box(root, new Vector3(0.5f, 0.5f, 2.2f), new Vector3(-3.1f, 0, 0.5f), mDark);
                    Box(root, new Vector3(0.5f, 0.5f, 2.2f), new Vector3(3.1f, 0, 0.5f), mDark);
                    Cyl(root, 0.5f, 0.5f, 1.6f, new Vector3(-1.5f, 0.05f, -3.4f), mMetal, new Vector3(90, 0, 0));
                    Cyl(root, 0.5f, 0.5f, 1.6f, new Vector3(0f, 0.05f, -3.4f), mMetal, new Vector3(90, 0, 0));
                    Cyl(root, 0.5f, 0.5f, 1.6f, new Vector3(1.5f, 0.05f, -3.4f), mMetal, new Vector3(90, 0, 0));
                    engineGlow = Ellipsoid(root, new Vector3(1.5f, 0.42f, 0.5f), new Vector3(0, 0.05f, -4.3f), Flat(new Color(1f, 0.45f, 0.85f)));
                    break;
                default: // 601 MC Skimmer
                    Box(root, new Vector3(1.5f, 0.55f, 4.8f), new Vector3(0, 0, 0.1f), mBody);
                    Box(root, new Vector3(4.6f, 0.16f, 1.5f), new Vector3(0, -0.05f, -0.7f), mBody);
                    Box(root, new Vector3(0.9f, 0.45f, 1.6f), new Vector3(0, 0.35f, 0.8f), mAccent);
                    Box(root, new Vector3(0.3f, 0.3f, 2.4f), new Vector3(-1.65f, 0, 0.1f), mDark);
                    Box(root, new Vector3(0.3f, 0.3f, 2.4f), new Vector3(1.65f, 0, 0.1f), mDark);
                    Cyl(root, 0.32f, 0.32f, 1.4f, new Vector3(-0.85f, 0.05f, -2.6f), mMetal, new Vector3(90, 0, 0));
                    Cyl(root, 0.32f, 0.32f, 1.4f, new Vector3(0.85f, 0.05f, -2.6f), mMetal, new Vector3(90, 0, 0));
                    engineGlow = Ellipsoid(root, new Vector3(0.6f, 0.28f, 0.45f), new Vector3(0, 0.05f, -3.35f), Flat(new Color(1f, 0.7f, 0.25f)));
                    break;
            }
            var bubbleMat = Mat(null, new Color(0.3f, 0.75f, 1f, 0.28f), 0.1f, true, true, true);
            shieldBubble = Sphere(root, 4.4f, Vector3.Zero, bubbleMat);
            shieldBubble.Name = "ShieldBubble";
            shieldBubble.Visible = false;
            return root;
        }
    }
}
