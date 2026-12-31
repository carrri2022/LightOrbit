using System;
using System.Collections.Generic;
using Godot;

namespace DarkOrbitPort.Core
{
    /// <summary>Material and procedural mesh helpers (player ships, enemies, pickups, projectiles).</summary>
    public static class Models
    {
        private static Dictionary<string, string[]> _wsadMotions;

        /// <summary>
        /// Original enemy .wsad actor motion catalog exported by tools/ws_anim.py from the
        /// WildTangent setup archive (Icefighter.wsad -> ActorDef EFighter_pink, motions
        /// EFighter_IDLE/ATTACK/DEATH; Icehider.wsad -> EHider_CLOSED/OPEN/IDLE/ATTACK/DEATH;
        /// Icebonker.wsad -> EBonker_SLEEP_IDLE/SLEEP_TO_ATTACK/ATTACK_IDLE/RECOVER_TO_SLEEP/DEATH;
        /// Iceturret.wsad -> ETurret_IDLE/ATTACK).  EnemyAI selects these clip names for
        /// each AI state and drives the procedural wing/shell rig with them.
        /// </summary>
        public static string[] WsadMotionsFor(string actor)
        {
            if (_wsadMotions == null)
            {
                _wsadMotions = new Dictionary<string, string[]>(StringComparer.OrdinalIgnoreCase);
                const string path = "res://assets/data/wsad_motions.json";
                if (FileAccess.FileExists(path))
                {
                    Variant parsed = Json.ParseString(FileAccess.GetFileAsString(path));
                    if (parsed.VariantType == Variant.Type.Dictionary)
                    {
                        var doc = parsed.AsGodotDictionary();
                        if (doc.ContainsKey("actors") && doc["actors"].VariantType == Variant.Type.Dictionary)
                        {
                            foreach (var kv in doc["actors"].AsGodotDictionary())
                            {
                                if (kv.Value.VariantType != Variant.Type.Dictionary) continue;
                                var ad = kv.Value.AsGodotDictionary();
                                if (!ad.ContainsKey("motions")) continue;
                                var arr = ad["motions"].AsGodotArray();
                                var list = new List<string>(arr.Count);
                                foreach (var mv in arr) list.Add(mv.AsString());
                                _wsadMotions[kv.Key.AsString()] = list.ToArray();
                            }
                        }
                    }
                }
            }
            return _wsadMotions.TryGetValue(actor ?? "", out var m) ? m : Array.Empty<string>();
        }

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
            // Everything renders two-sided: the 3D camera uses the original left-handed
            // camControl basis (mirrored X axis, see GameManager.ApplyCameraOrbit), which
            // flips triangle winding, and WildTangent building/door meshes are single-sided.
            m.CullMode = BaseMaterial3D.CullModeEnum.Disabled;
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

        /// <summary>
        /// Enemy ship material: the original dark chitin/armour skin with the bright
        /// 2001-model shine removed.  The source skins include near-white silver and
        /// pink variants which clipped to white under the ship's headlight; the warm,
        /// sub-unit tint keeps the red/amber edge highlights while the low metallic /
        /// specular and high roughness stop the light from blowing the meshes out.
        /// </summary>
        public static StandardMaterial3D EnemyMat(Texture2D tex, Color tint)
        {
            var dark = new Color(
                Mathf.Min(1f, tint.R * 0.72f),
                Mathf.Min(1f, tint.G * 0.62f),
                Mathf.Min(1f, tint.B * 0.56f),
                tint.A);
            var m = Mat(tex, dark, 0.86f, false, false, true);
            m.CullMode = BaseMaterial3D.CullModeEnum.Disabled;
            m.Metallic = 0.08f;
            m.MetallicSpecular = 0.14f;
            return m;
        }

        /// <summary>
        /// Crisp RepairbayFloor plate shared by the ModBay shell pad and the
        /// landing pad.wsgo overlay.  Only a small self-textured emission lifts the
        /// artwork in the dark hangar: the old flat white emission + strong local
        /// lights clipped the grey plate into an untextured-looking light octagon.
        /// </summary>
        public static StandardMaterial3D RepairbayFloorMat(Texture2D tex)
        {
            var m = Mat(tex, new Color(1f, 0.99f, 0.97f), 0.82f, false, false, true);
            m.Metallic = 0.02f;
            m.MetallicSpecular = 0.10f;
            if (tex != null)
            {
                m.EmissionEnabled = true;
                m.Emission = Colors.White;
                m.EmissionTexture = tex;
                m.EmissionEnergyMultiplier = 0.12f;
            }
            return m;
        }

        /// <summary>Material for a decoded .wssc building scene texture (models/&lt;tex&gt;).</summary>
        public static StandardMaterial3D SceneMat(string texName, string sceneName = null)
        {
            string low = (texName ?? "").ToLowerInvariant();
            string scene = (sceneName ?? "").ToLowerInvariant();
            bool bay = scene == "modbay";
            bool gate = scene.StartsWith("modtransporter", StringComparison.Ordinal);
            Texture2D tex = string.IsNullOrEmpty(texName) ? null : Assets.Texture("models/" + texName);
            if (bay && low == "pad")
            {
                // ModBay's own octagonal pad plane: the original pad material maps the
                // tiled pad.jpg and reads as a flat grey octagon.  Use the crisp
                // RepairbayFloor plate (Assets remaps the octagon UVs 0..1) instead.
                var floorTex = Assets.Texture("models/RepairbayFloor");
                if (floorTex != null) return RepairbayFloorMat(floorTex);
            }
            if (low == "light_64" || low == "lightb_64" || low == "lightg_64" || low == "lightr_64")
            {
                // Soft additive light pods.  The old 2.0x white emission clipped the
                // light_64 fixture texture into harsh solid white blocks; keep the
                // original texture as a dim emission map so the pods read as warm lights.
                var m = Mat(tex, new Color(1f, 0.93f, 0.78f, 0.55f), 0.35f, true, true, true, false, false, new Color(0.55f, 0.50f, 0.38f));
                m.BlendMode = BaseMaterial3D.BlendModeEnum.Add;
                m.EmissionTexture = tex;
                m.Emission = Colors.White;
                m.EmissionEnergyMultiplier = 0.55f;
                return m;
            }
            if (low == "cyanlight")
            {
                // Glowing teal energy doorway panels on BaseAlpha.
                var m = Mat(tex, Colors.White, 0.4f, true, true, true, false, false, new Color(0.10f, 1f, 0.86f));
                m.BlendMode = BaseMaterial3D.BlendModeEnum.Add;
                m.EmissionTexture = tex;
                m.Emission = Colors.White;
                m.EmissionEnergyMultiplier = 1.5f;
                return m;
            }
            if (low == "yellow")
            {
                // Unshaded reactor floor grates: show the original yellow/orange
                // albedo texture directly with a 1.5x self-textured emission glow.
                var m = Mat(tex, new Color(1f, 0.94f, 0.78f), 0.5f, true, false, true);
                m.EmissionEnabled = true;
                m.Emission = Colors.White;
                m.EmissionTexture = tex;
                m.EmissionEnergyMultiplier = 1.5f;
                return m;
            }
            if (low == "tech_blue")
            {
                // Translucent additive blue energy ring of the ModTransporter chamber.
                var m = Mat(tex, gate ? new Color(0.46f, 0.80f, 1f, 0.94f) : new Color(0.52f, 0.80f, 1f, 0.86f), 0.4f, true, true, true);
                m.Transparency = BaseMaterial3D.TransparencyEnum.Alpha;
                m.BlendMode = BaseMaterial3D.BlendModeEnum.Add;
                m.EmissionEnabled = true;
                m.Emission = new Color(0.30f, 0.70f, 1f);
                m.EmissionTexture = tex;
                m.EmissionEnergyMultiplier = 1.15f;
                return m;
            }
            if (low == "paintb3")
            {
                // Bright metallic blue housing ring around the transporter pad.
                var m = Mat(tex, gate ? new Color(0.58f, 0.82f, 1f) : new Color(0.46f, 0.70f, 1f), 0.55f, false, false, true);
                m.Metallic = 0.38f;
                m.EmissionEnabled = true;
                m.Emission = new Color(0.16f, 0.42f, 1f);
                m.EmissionEnergyMultiplier = gate ? 0.9f : 0.55f;
                return m;
            }
            if (low == "grill_64")
            {
                // Catwalk railings (ModBay Railing and the transporter guardrails):
                // brushed steel with a faint cold rim glow so the bars read clearly
                // around the dark transporter rim and bay catwalk.
                var m = Mat(tex, new Color(0.86f, 0.92f, 1f), 0.46f, false, false, true);
                m.Metallic = 0.32f;
                m.EmissionEnabled = true;
                m.Emission = new Color(0.48f, 0.56f, 0.68f);
                m.EmissionEnergyMultiplier = 0.5f;
                return m;
            }
            if (low == "zapper")
            {
                var m = Mat(tex, Colors.White, 0.3f, true, true, true, false, false, new Color(1f, 0.85f, 0.65f));
                m.BlendMode = BaseMaterial3D.BlendModeEnum.Add;
                return m;
            }
            if (low == "paintr1")
                return Mat(tex, new Color(1f, 0.32f, 0.26f), 0.6f, false, false, true);
            // The original station scenes use dark blue ambient lighting; these
            // tints match the reference bay image (dark blue #141b27 floor tiles).
            // Original metallic station textures stay un-emissive with full contrast.
            // All scene mats are two-sided so WildTangent's left-handed winding and
            // inward-facing corridor walls never vanish.
            Color tint = low switch
            {
                // BaseAlpha dark-green ribbed steel walls / hull plating.  The ModBay
                // interior hall and the transporter rim use bright brushed steel.
                "catwalk" => bay ? new Color(0.68f, 0.78f, 0.88f) : gate ? new Color(0.76f, 0.86f, 1f) : new Color(0.40f, 0.60f, 0.47f),
                "wallx" => new Color(0.38f, 0.58f, 0.45f),
                "stonejade" => new Color(0.42f, 0.66f, 0.50f),
                "paintw" => new Color(0.76f, 0.80f, 0.72f),
                "crate" => new Color(0.66f, 0.74f, 0.68f),
                "gdoor" => new Color(0.72f, 0.80f, 0.76f),
                "panel_128" => bay || gate ? new Color(0.72f, 0.80f, 0.94f) : new Color(0.55f, 0.62f, 0.78f),
                "dam2" => bay || gate ? new Color(0.86f, 0.90f, 1f) : new Color(0.68f, 0.72f, 0.8f),
                "pad" => new Color(0.80f, 0.84f, 0.95f),
                "rubber" => new Color(0.20f, 0.21f, 0.24f),
                _ => new Color(0.75f, 0.8f, 0.92f),
            };
            var mat = Mat(tex, tint, 0.78f, false, false, true);
            bool steel = low == "catwalk" || low == "wallx" || low == "stonejade" || low == "dam2";
            mat.Metallic = steel ? 0.34f : 0.12f;
            mat.Roughness = steel ? 0.52f : 0.82f;
            return mat;
        }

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
            var mesh = new SphereMesh { Radius = radius, Height = radius * 2f, RadialSegments = 28, Rings = 14 };
            return Part(parent, mesh, pos, mat, null, scale);
        }

        public static MeshInstance3D Ellipsoid(Node3D parent, Vector3 radii, Vector3 pos, Material mat, Vector3? rotDeg = null)
        {
            var mesh = new SphereMesh { Radius = 1f, Height = 2f, RadialSegments = 32, Rings = 16 };
            return Part(parent, mesh, pos, mat, rotDeg, radii);
        }

        public static MeshInstance3D Cyl(Node3D parent, float rTop, float rBottom, float height, Vector3 pos, Material mat, Vector3? rotDeg = null)
        {
            var mesh = new CylinderMesh { TopRadius = rTop, BottomRadius = rBottom, Height = height, RadialSegments = 22, Rings = 1 };
            return Part(parent, mesh, pos, mat, rotDeg);
        }

        public static MeshInstance3D Cone(Node3D parent, float radius, float height, Vector3 pos, Material mat, Vector3? rotDeg = null)
        {
            var mesh = new CylinderMesh { TopRadius = 0f, BottomRadius = radius, Height = height, RadialSegments = 18, Rings = 1 };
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
            string hullModel = hullId switch { 602 => "ships/ship2", 603 => "ships/ship3", 604 => "ships/ship4", _ => "ships/ship1" };
            string engineModel = hullId switch { 602 => "ships/engine2", 603 => "ships/e3ship3", 604 => "ships/engine4", _ => "ships/engine1" };
            string engineTex = hullId switch { 602 => "models/e2finaltexture", 603 => "models/e3finaltexture", 604 => "models/e4finaltexture", _ => "models/e1finaltexture" };
            float rear = hullId switch { 602 => -3.6f, 603 => -2.4f, 604 => -3.5f, _ => -2.35f };
            // Original .wsad ships (ship1-4.wsgo) use the original shipped skins and
            // original engine meshes (engine1/engine2/e3ship3/engine4). Raw models face
            // -Z in the original actor space, so the pivot rotates them to +Z here.
            var pivot = new Node3D { Name = "RawPivot", RotationDegrees = new Vector3(0f, 180f, 0f) };
            root.AddChild(pivot);
            var hullMesh = Assets.ObjMesh(hullModel);
            var hullMat = Mat(skin, Colors.White, 0.5f, false, false, true);
            hullMat.Metallic = 0.25f;
            hullMat.Roughness = 0.45f;
            if (hullMesh != null)
            {
                pivot.AddChild(new MeshInstance3D { Mesh = hullMesh, MaterialOverride = hullMat, Name = "HullMesh" });
            }
            else
            {
                var mBody = Mat(skin, new Color(0.85f, 0.9f, 0.95f));
                Box(root, hullId == 602 ? new Vector3(2.0f, 0.7f, 5.4f) : new Vector3(2.4f, 0.7f, 4.2f), Vector3.Zero, mBody);
            }
            var engMesh = Assets.ObjMesh(engineModel);
            if (engMesh != null)
            {
                var em = Mat(Assets.Texture(engineTex), Colors.White, 0.45f, false, false, true);
                em.Metallic = 0.2f;
                pivot.AddChild(new MeshInstance3D { Mesh = engMesh, MaterialOverride = em, Name = "EngineMesh" });
            }
            engineGlow = Ellipsoid(root, new Vector3(0.9f, 0.3f, 0.45f), new Vector3(0f, 0.05f, rear - 0.15f), Flat(accent));
            // Original shield.wsgo mesh with the original shield skin on the energy bubble.
            var bubbleMat = Mat(Assets.Texture("models/shield"), new Color(0.62f, 0.8f, 1f, 0.34f), 0.1f, true, true, true);
            var shieldMesh = Assets.ObjMesh("ships/shield");
            if (shieldMesh != null)
            {
                // Raw shield.wsgo has radius ~0.85; scale it to the old 4.4-unit bubble radius.
                shieldBubble = new MeshInstance3D
                {
                    Mesh = shieldMesh,
                    MaterialOverride = bubbleMat,
                    Name = "ShieldBubble",
                    Scale = new Vector3(5.2f, 5.2f, 5.2f),
                };
                root.AddChild(shieldBubble);
            }
            else
            {
                shieldBubble = Sphere(root, 4.4f, Vector3.Zero, bubbleMat);
                shieldBubble.Name = "ShieldBubble";
            }
            shieldBubble.Visible = false;
            return root;
        }
    }
}
