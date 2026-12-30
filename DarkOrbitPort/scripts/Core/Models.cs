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
                m.TextureFilter = BaseMaterial3D.TextureFilterEnum.LinearWithMipmapsAnisotropic;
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
            // Only solid lit parts cast shadows: glows, shield bubbles, halos, projectiles,
            // beams, explosions and billboard bars must not darken other models.
            if (mat is StandardMaterial3D sm &&
                (sm.ShadingMode == BaseMaterial3D.ShadingModeEnum.Unshaded ||
                 sm.Transparency != BaseMaterial3D.TransparencyEnum.Disabled ||
                 sm.BillboardMode != BaseMaterial3D.BillboardModeEnum.Disabled ||
                 sm.NoDepthTest))
                mi.CastShadow = GeometryInstance3D.ShadowCastingSetting.Off;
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
            var mesh = new SphereMesh { Radius = radius, Height = radius * 2f, RadialSegments = 20, Rings = 10 };
            return Part(parent, mesh, pos, mat, null, scale);
        }

        public static MeshInstance3D Ellipsoid(Node3D parent, Vector3 radii, Vector3 pos, Material mat, Vector3? rotDeg = null)
        {
            var mesh = new SphereMesh { Radius = 1f, Height = 2f, RadialSegments = 24, Rings = 12 };
            return Part(parent, mesh, pos, mat, rotDeg, radii);
        }

        public static MeshInstance3D Cyl(Node3D parent, float rTop, float rBottom, float height, Vector3 pos, Material mat, Vector3? rotDeg = null)
        {
            var mesh = new CylinderMesh { TopRadius = rTop, BottomRadius = rBottom, Height = height, RadialSegments = 16, Rings = 1 };
            return Part(parent, mesh, pos, mat, rotDeg);
        }

        public static MeshInstance3D Cone(Node3D parent, float radius, float height, Vector3 pos, Material mat, Vector3? rotDeg = null)
        {
            var mesh = new CylinderMesh { TopRadius = 0f, BottomRadius = radius, Height = height, RadialSegments = 14, Rings = 1 };
            return Part(parent, mesh, pos, mat, rotDeg);
        }

        /// <summary>
        /// Player ship model. Hulls 2-4 use the original PWT hull meshes that ship as the
        /// blueprint pickups (ship2/3/4pickup.wt) with their original wsbm skins; the starter
        /// hull has no PWT mesh in the archive and keeps a procedural stand-in.
        /// </summary>
        public static Node3D PlayerShipVisual(int hullId, out MeshInstance3D engineGlow, out MeshInstance3D shieldBubble)
        {
            string skinRel = hullId switch
            {
                602 => "models/s2texture3",
                603 => "models/s3finaltexture2",
                604 => "models/s4finaltexture2",
                _ => "models/s1finaltexture",
            };
            Texture2D skin = Assets.Texture(skinRel);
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

            string hullObj = hullId switch
            {
                602 => "pickupitems/ship2pickup",
                603 => "pickupitems/ship3pickup",
                604 => "pickupitems/ship4pickup",
                _ => null,
            };
            ArrayMesh hullMesh = hullObj != null ? Assets.ObjMesh(hullObj) : null;
            if (hullMesh != null && Assets.TryMeshBounds(hullObj, out var bmin, out var bmax))
            {
                Vector3 size = bmax - bmin;
                Vector3 center = (bmin + bmax) * 0.5f;
                float scale, length;
                Vector3 rotDeg;
                if (hullId == 602)
                {
                    // ship2pickup is authored upright (long axis Y): lay it flat, nose +Y -> +Z.
                    scale = 7.4f / Mathf.Max(0.001f, size.Y);
                    length = 7.4f;
                    rotDeg = new Vector3(90f, 0f, 0f);
                }
                else if (hullId == 603)
                {
                    scale = 0.74f;
                    length = size.Z * scale;
                    rotDeg = new Vector3(0f, 180f, 0f);
                }
                else
                {
                    scale = 0.6f;
                    length = size.Z * scale;
                    rotDeg = new Vector3(0f, 180f, 0f);
                }
                Vector3 rc = hullId == 602 ? new Vector3(center.X, -center.Z, center.Y) : new Vector3(-center.X, center.Y, -center.Z);
                var mat = Mat(skin, new Color(0.92f, 0.95f, 1f), 0.6f);
                mat.Metallic = 0.2f;
                var mi = new MeshInstance3D { Mesh = hullMesh, MaterialOverride = mat, Name = "HullMesh" };
                mi.RotationDegrees = rotDeg;
                mi.Position = -rc;
                var pivot = new Node3D { Name = "HullPivot", Scale = new Vector3(scale, scale, scale) };
                pivot.AddChild(mi);
                root.AddChild(pivot);
                float rear = -length * 0.48f;
                Vector3 glowSize = hullId == 604 ? new Vector3(1.5f, 0.42f, 0.5f) : hullId == 603 ? new Vector3(0.9f, 0.35f, 0.45f) : new Vector3(0.75f, 0.35f, 0.5f);
                engineGlow = Ellipsoid(root, glowSize, new Vector3(0f, 0.05f, rear - 0.25f), Flat(accent));
            }
            else
            {
                switch (hullId)
                {
                    case 602:
                        Box(root, new Vector3(2.0f, 0.7f, 5.4f), new Vector3(0, 0, 0.1f), mBody);
                        Box(root, new Vector3(6.4f, 0.18f, 1.9f), new Vector3(0, -0.05f, -0.7f), mBody);
                        Box(root, new Vector3(1.2f, 0.5f, 2.2f), new Vector3(0, 0.35f, 1.0f), mAccent);
                        Box(root, new Vector3(0.35f, 0.35f, 3.6f), new Vector3(-2.2f, 0, 1.2f), mDark);
                        Box(root, new Vector3(0.35f, 0.35f, 3.6f), new Vector3(2.2f, 0, 1.2f), mDark);
                        engineGlow = Ellipsoid(root, new Vector3(0.75f, 0.35f, 0.5f), new Vector3(0, 0.1f, -3.75f), Flat(new Color(1f, 0.65f, 0.2f)));
                        break;
                    case 603:
                        Ellipsoid(root, new Vector3(1.0f, 0.55f, 3.9f), Vector3.Zero, mBody);
                        Box(root, new Vector3(5.0f, 0.14f, 1.3f), new Vector3(0, 0.05f, -1.3f), mBody);
                        Sphere(root, 0.5f, new Vector3(0, 0.42f, 0.6f), mAccent);
                        engineGlow = Ellipsoid(root, new Vector3(0.55f, 0.3f, 0.5f), new Vector3(0, 0, -4.05f), Flat(new Color(0.4f, 0.85f, 1f)));
                        break;
                    case 604:
                        Box(root, new Vector3(2.9f, 0.95f, 6.2f), new Vector3(0, 0, 0), mBody);
                        Box(root, new Vector3(7.2f, 0.22f, 2.3f), new Vector3(0, -0.1f, -1.0f), mBody);
                        Box(root, new Vector3(1.6f, 0.7f, 2.4f), new Vector3(0, 0.55f, 1.3f), mAccent);
                        engineGlow = Ellipsoid(root, new Vector3(1.5f, 0.42f, 0.5f), new Vector3(0, 0.05f, -4.3f), Flat(new Color(1f, 0.45f, 0.85f)));
                        break;
                    default: // 601 MC Skimmer: round saucer hull with ring wing and side pods, like HUD ship_1
                        Cyl(root, 2.3f, 2.6f, 0.55f, Vector3.Zero, mBody);
                        Cyl(root, 1.5f, 1.7f, 0.4f, new Vector3(0f, 0.3f, 0f), mBody);
                        Ellipsoid(root, new Vector3(0.85f, 0.45f, 1.15f), new Vector3(0f, 0.52f, 0.45f), mAccent);
                        for (int i = 0; i < 16; i++)
                        {
                            float a = i * Mathf.Pi * 2f / 16f;
                            Vector3 p = new Vector3(Mathf.Cos(a) * 3.05f, 0f, Mathf.Sin(a) * 3.05f);
                            Box(root, new Vector3(1.3f, 0.3f, 0.42f), p, mDark, new Vector3(0f, -Mathf.RadToDeg(a) - 90f, 0f));
                        }
                        for (int i = 0; i < 4; i++)
                        {
                            float a = i * Mathf.Pi / 2f + Mathf.Pi / 4f;
                            Vector3 p = new Vector3(Mathf.Cos(a) * 1.95f, 0f, Mathf.Sin(a) * 1.95f);
                            Box(root, new Vector3(1.5f, 0.16f, 0.34f), p, mDark, new Vector3(0f, -Mathf.RadToDeg(a), 0f));
                        }
                        for (int side = -1; side <= 1; side += 2)
                        {
                            Box(root, new Vector3(0.36f, 0.36f, 2.5f), new Vector3(side * 1.55f, 0.12f, -1.35f), mBody, new Vector3(0f, side * 8f, 0f));
                            Ellipsoid(root, new Vector3(0.42f, 0.34f, 1.35f), new Vector3(side * 2.75f, 0.05f, -0.55f), mAccent);
                            Cyl(root, 0.3f, 0.36f, 1.2f, new Vector3(side * 0.95f, 0.05f, -2.3f), mMetal, new Vector3(90f, 0f, 0f));
                        }
                        engineGlow = Ellipsoid(root, new Vector3(1.05f, 0.32f, 0.5f), new Vector3(0f, 0.05f, -2.95f), Flat(new Color(1f, 0.7f, 0.25f)));
                        break;
                }
            }
            // Original shield.wsad skin (models/shield.jpg) on the energy bubble. The pulse
            // colour is updated in PlayerController.UpdateVisuals.
            var bubbleMat = Mat(Assets.Texture("models/shield"), new Color(0.62f, 0.8f, 1f, 0.34f), 0.1f, true, true, true);
            shieldBubble = Sphere(root, 4.4f, Vector3.Zero, bubbleMat);
            shieldBubble.Name = "ShieldBubble";
            shieldBubble.Visible = false;
            return root;
        }
    }
}
