using System;
using System.Collections.Generic;
using System.Globalization;
using Godot;
using DarkOrbitPort.Data;

namespace DarkOrbitPort.Core
{
    /// <summary>
    /// Runtime asset loader. Reads the converted original game files straight from
    /// res://assets (textures, audio, data, OBJ models) so the project runs without
    /// a manual editor import step.
    /// </summary>
    public static class Assets
    {
        private static readonly Dictionary<string, Texture2D> _textures = new Dictionary<string, Texture2D>();
        private static readonly HashSet<string> _missingTextures = new HashSet<string>();
        private static readonly Dictionary<string, AudioStreamWav> _sounds = new Dictionary<string, AudioStreamWav>();
        private static readonly HashSet<string> _missingSounds = new HashSet<string>();
        private static readonly Dictionary<string, ArrayMesh> _meshes = new Dictionary<string, ArrayMesh>();
        private static readonly HashSet<string> _missingMeshes = new HashSet<string>();
        private static readonly Dictionary<string, (Vector3 Min, Vector3 Max)> _meshBounds = new Dictionary<string, (Vector3, Vector3)>();
        private static readonly Dictionary<string, List<Vector3[]>> _colliderTris = new Dictionary<string, List<Vector3[]>>();

        public static string StripExt(string path)
        {
            if (string.IsNullOrEmpty(path)) return path;
            int slash = path.LastIndexOf('/');
            int dot = path.LastIndexOf('.');
            if (dot > slash) return path.Substring(0, dot);
            return path;
        }

        public static string StripModelPrefix(string path)
        {
            if (string.IsNullOrEmpty(path)) return path;
            var p = path.Replace('\\', '/');
            if (p.StartsWith("models/", StringComparison.OrdinalIgnoreCase)) p = p.Substring(7);
            return p;
        }

        private static readonly Dictionary<string, Dictionary<string, string>> _dirFiles =
            new Dictionary<string, Dictionary<string, string>>(StringComparer.Ordinal);
        private static readonly Dictionary<string, string> _resolvedTexPaths =
            new Dictionary<string, string>(StringComparer.Ordinal);

        /// <summary>Loads a texture by path relative to assets/textures, without extension.</summary>
        public static Texture2D Texture(string relNoExt)
        {
            if (string.IsNullOrEmpty(relNoExt)) return null;
            relNoExt = relNoExt.Replace('\\', '/');
            // Case-insensitive cache key: "models/Catwalk" and "models/catwalk" resolve to
            // the same on-disk file and must share one Texture2D instance.
            string cacheKey = relNoExt.ToLowerInvariant();
            if (_textures.TryGetValue(cacheKey, out var cached)) return cached;
            if (_missingTextures.Contains(cacheKey)) return null;
            foreach (var ext in new[] { ".png", ".jpg" })
            {
                // Resolve the exact on-disk file name (case-insensitively from a cached
                // directory listing) before opening it.  Requesting a wrong-case path
                // (e.g. paintb3.jpg for paintB3.jpg) works on Windows but logs a Godot
                // "Case mismatch opening requested file" warning and fails on Linux.
                string res = ResolveTextureFile(relNoExt + ext);
                if (res == null) continue;
                byte[] bytes = FileAccess.GetFileAsBytes(res);
                if (bytes == null || bytes.Length == 0) continue;
                var img = new Image();
                Error err = ext == ".png" ? img.LoadPngFromBuffer(bytes) : img.LoadJpgFromBuffer(bytes);
                if (err != Error.Ok) continue;
                img.GenerateMipmaps();
                var tex = ImageTexture.CreateFromImage(img);
                _textures[cacheKey] = tex;
                return tex;
            }
            _missingTextures.Add(cacheKey);
            return null;
        }

        /// <summary>Finds the exact on-disk res:// path for assets/textures/&lt;relFile&gt;
        /// (e.g. models/paintb3.jpg -> res://assets/textures/models/paintB3.jpg) using a
        /// cached case-insensitive directory index, so no wrong-case path is ever opened.</summary>
        private static string ResolveTextureFile(string relFile)
        {
            if (_resolvedTexPaths.TryGetValue(relFile, out var known)) return known;
            int cut = relFile.LastIndexOf('/');
            string dir = cut >= 0 ? relFile.Substring(0, cut) : "";
            string name = cut >= 0 ? relFile.Substring(cut + 1) : relFile;
            string dirRes = "res://assets/textures" + (dir.Length > 0 ? "/" + dir : "");
            if (!_dirFiles.TryGetValue(dirRes, out var index))
            {
                index = new Dictionary<string, string>(StringComparer.OrdinalIgnoreCase);
                var da = DirAccess.Open(dirRes);
                if (da != null)
                    foreach (string fn in da.GetFiles()) index[fn] = fn;
                _dirFiles[dirRes] = index;
            }
            string res = index.TryGetValue(name, out string actual) ? dirRes + "/" + actual : null;
            _resolvedTexPaths[relFile] = res;
            return res;
        }

        /// <summary>Loads a texture referenced by data files (with extension, e.g. "art/bay/icon_pulse.wpg").</summary>
        public static Texture2D TextureFromDataPath(string path)
        {
            if (string.IsNullOrEmpty(path)) return null;
            return Texture(StripExt(path));
        }

        /// <summary>Colour sprite texture for a projectile, using the merged RGBA PNG when available.</summary>
        public static Texture2D ShotTexture(ItemDef item)
        {
            if (item == null || string.IsNullOrEmpty(item.ShotTexture)) return null;
            string shot = StripExt(item.ShotTexture);
            if (!string.IsNullOrEmpty(item.ShotAlpha))
            {
                string merged = shot;
                if (merged.EndsWith("_color", StringComparison.OrdinalIgnoreCase)) merged = merged.Substring(0, merged.Length - 6);
                var tex = Texture(merged);
                if (tex != null) return tex;
            }
            return Texture(shot);
        }

        public static Texture2D MinimapTexture(string mapName)
        {
            if (string.IsNullOrEmpty(mapName)) return null;
            return Texture("maps/" + mapName + "_mm");
        }

        /// <summary>Loads a WAV from assets/audio (path relative to assets/audio, with or without .wwv/.wav).</summary>
        public static AudioStreamWav Sound(string rel)
        {
            if (string.IsNullOrEmpty(rel)) return null;
            string key = StripExt(rel.Replace('\\', '/'));
            if (_sounds.TryGetValue(key, out var cached)) return cached;
            if (_missingSounds.Contains(key)) return null;
            string res = "res://assets/audio/" + key + ".wav";
            if (FileAccess.FileExists(res))
            {
                byte[] bytes = FileAccess.GetFileAsBytes(res);
                var wav = ParseWav(bytes);
                if (wav != null)
                {
                    _sounds[key] = wav;
                    return wav;
                }
            }
            _missingSounds.Add(key);
            return null;
        }

        /// <summary>Returns a looping copy of a converted WAV, without changing the cached one-shot stream.</summary>
        public static AudioStreamWav SoundLoop(string rel)
        {
            var src = Sound(rel);
            if (src == null) return null;
            int frames = Mathf.Max(1, (int)(src.GetLength() * src.MixRate));
            return new AudioStreamWav
            {
                MixRate = src.MixRate,
                Stereo = src.Stereo,
                Format = src.Format,
                Data = src.Data,
                LoopMode = AudioStreamWav.LoopModeEnum.Forward,
                LoopBegin = 0,
                LoopEnd = frames,
            };
        }

        public static AudioStreamWav ParseWav(byte[] b)
        {
            if (b == null || b.Length < 44) return null;
            if (b[0] != 'R' || b[1] != 'I' || b[2] != 'F' || b[3] != 'F') return null;
            if (b[8] != 'W' || b[9] != 'A' || b[10] != 'V' || b[11] != 'E') return null;
            int pos = 12;
            int channels = 1, rate = 22050, bits = 16;
            byte[] data = null;
            while (pos + 8 <= b.Length)
            {
                string id = "" + (char)b[pos] + (char)b[pos + 1] + (char)b[pos + 2] + (char)b[pos + 3];
                int size = BitConverter.ToInt32(b, pos + 4);
                int p = pos + 8;
                if (id == "fmt " && p + 16 <= b.Length)
                {
                    channels = BitConverter.ToUInt16(b, p + 2);
                    rate = BitConverter.ToInt32(b, p + 4);
                    bits = BitConverter.ToUInt16(b, p + 14);
                }
                else if (id == "data")
                {
                    int len = Math.Min(size, b.Length - p);
                    data = new byte[len];
                    Array.Copy(b, p, data, 0, len);
                }
                if (size < 0) break;
                pos = p + size + (size & 1);
            }
            if (data == null || data.Length == 0) return null;
            var wav = new AudioStreamWav
            {
                MixRate = rate,
                Stereo = channels >= 2,
                Format = bits <= 8 ? AudioStreamWav.FormatEnum.Format8Bits : AudioStreamWav.FormatEnum.Format16Bits,
                Data = data,
            };
            return wav;
        }

        /// <summary>Loads a converted PWT model (OBJ in assets/models) as a single-surface ArrayMesh.</summary>
        public static ArrayMesh ObjMesh(string modelRelNoExt)
        {
            if (string.IsNullOrEmpty(modelRelNoExt)) return null;
            string key = modelRelNoExt.Replace('\\', '/');
            if (_meshes.TryGetValue(key, out var cached)) return cached;
            if (_missingMeshes.Contains(key)) return null;
            string res = "res://assets/models/" + key + ".obj";
            if (!FileAccess.FileExists(res))
            {
                _missingMeshes.Add(key);
                return null;
            }
            string text = FileAccess.GetFileAsString(res);
            var verts = new List<Vector3>();
            var uvs = new List<Vector2>();
            var norms = new List<Vector3>();
            var vidx = new List<int>();
            var nidx = new List<int>();
            var tidx = new List<int>();
            foreach (var raw in text.Split('\n'))
            {
                var line = raw.Trim();
                if (line.Length == 0 || line[0] == '#') continue;
                var p = line.Split(' ', StringSplitOptions.RemoveEmptyEntries);
                if (p.Length == 0) continue;
                if (p[0] == "v" && p.Length >= 4)
                {
                    verts.Add(new Vector3(CF(p[1]), CF(p[2]), CF(p[3])));
                }
                else if (p[0] == "vt" && p.Length >= 3)
                {
                    uvs.Add(new Vector2(CF(p[1]), CF(p[2])));
                }
                else if (p[0] == "vn" && p.Length >= 4)
                {
                    norms.Add(new Vector3(CF(p[1]), CF(p[2]), CF(p[3])));
                }
                else if (p[0] == "f" && p.Length >= 4)
                {
                    int[] tri = new int[3];
                    int[] triN = new int[3];
                    int[] triT = new int[3];
                    for (int k = 0; k < 3; k++)
                    {
                        var parts = p[1 + k].Split('/');
                        int vi = parts.Length > 0 ? ParseIdx(parts[0], verts.Count) : 0;
                        int ti = parts.Length > 1 && parts[1].Length > 0 ? ParseIdx(parts[1], uvs.Count) : vi;
                        int ni = parts.Length > 2 && parts[2].Length > 0 ? ParseIdx(parts[2], norms.Count) : vi;
                        tri[k] = vi;
                        triT[k] = ti;
                        triN[k] = ni;
                    }
                    // Build de-indexed surfaces would be heavy; reuse vertex indices only when
                    // normals/uvs share the vertex index (true for our exporter).
                    vidx.Add(tri[0]); vidx.Add(tri[1]); vidx.Add(tri[2]);
                    nidx.Add(triN[0]); nidx.Add(triN[1]); nidx.Add(triN[2]);
                    tidx.Add(triT[0]); tidx.Add(triT[1]); tidx.Add(triT[2]);
                }
            }
            if (verts.Count == 0 || vidx.Count == 0)
            {
                _missingMeshes.Add(key);
                return null;
            }
            // De-index to per-corner vertices so vt/vn arrays always have the same length as
            // the vertex array (PWT/WSGO exports can have a different normal count than
            // vertex count, and face normal/UV indices differ from vertex indices).
            var outVerts = new Vector3[vidx.Count];
            var outUvs = new Vector2[vidx.Count];
            var outNorms = new Vector3[vidx.Count];
            for (int i = 0; i < vidx.Count; i++)
            {
                outVerts[i] = verts[Mathf.Clamp(vidx[i], 0, verts.Count - 1)];
                outUvs[i] = uvs.Count > 0 ? uvs[Mathf.Clamp(tidx[i], 0, uvs.Count - 1)] : Vector2.Zero;
                outNorms[i] = norms.Count > 0 ? norms[Mathf.Clamp(nidx[i], 0, norms.Count - 1)] : Vector3.Up;
            }
            var arrays = new Godot.Collections.Array();
            arrays.Resize((int)Godot.Mesh.ArrayType.Max);
            arrays[(int)Godot.Mesh.ArrayType.Vertex] = outVerts;
            arrays[(int)Godot.Mesh.ArrayType.TexUV] = outUvs;
            arrays[(int)Godot.Mesh.ArrayType.Normal] = outNorms;
            var mesh = new ArrayMesh();
            mesh.AddSurfaceFromArrays(Godot.Mesh.PrimitiveType.Triangles, arrays);
            Vector3 mn = new Vector3(float.MaxValue, float.MaxValue, float.MaxValue);
            Vector3 mx = new Vector3(float.MinValue, float.MinValue, float.MinValue);
            foreach (var v in verts)
            {
                mn = new Vector3(Math.Min(mn.X, v.X), Math.Min(mn.Y, v.Y), Math.Min(mn.Z, v.Z));
                mx = new Vector3(Math.Max(mx.X, v.X), Math.Max(mx.Y, v.Y), Math.Max(mx.Z, v.Z));
            }
            _meshBounds[key] = (mn, mx);
            _meshes[key] = mesh;
            return mesh;
        }

        /// <summary>Returns a copy of src with UVs projected planar 0..1 across its XZ bounds.</summary>
        public static ArrayMesh RemapPlanarUV(ArrayMesh src)
        {
            if (src == null || src.GetSurfaceCount() == 0) return src;
            var arrays = src.SurfaceGetArrays(0);
            if (arrays.Count <= (int)Godot.Mesh.ArrayType.Vertex) return src;
            Vector3[] verts = arrays[(int)Godot.Mesh.ArrayType.Vertex].AsVector3Array();
            if (verts.Length == 0) return src;
            Vector3 mn = verts[0], mx = verts[0];
            foreach (var v in verts)
            {
                mn = new Vector3(Math.Min(mn.X, v.X), Math.Min(mn.Y, v.Y), Math.Min(mn.Z, v.Z));
                mx = new Vector3(Math.Max(mx.X, v.X), Math.Max(mx.Y, v.Y), Math.Max(mx.Z, v.Z));
            }
            float sx = Mathf.Max(0.001f, mx.X - mn.X), sz = Mathf.Max(0.001f, mx.Z - mn.Z);
            var uv = new Vector2[verts.Length];
            for (int i = 0; i < verts.Length; i++)
                uv[i] = new Vector2((verts[i].X - mn.X) / sx, (verts[i].Z - mn.Z) / sz);
            arrays[(int)Godot.Mesh.ArrayType.TexUV] = uv;
            var mesh = new ArrayMesh();
            mesh.AddSurfaceFromArrays(Godot.Mesh.PrimitiveType.Triangles, arrays);
            return mesh;
        }

        /// <summary>
        /// Builds a new ArrayMesh from the triangles of src where keep() is true,
        /// with every vertex shifted by -pivot so a sub-part can rotate around its pivot.
        /// </summary>
        public static ArrayMesh FilterMesh(ArrayMesh src, Func<Vector3, Vector3, Vector3, bool> keep, Vector3 pivot)
        {
            if (src == null || src.GetSurfaceCount() == 0 || keep == null) return null;
            var arrays = src.SurfaceGetArrays(0);
            if (arrays.Count <= (int)Godot.Mesh.ArrayType.Vertex) return null;
            Vector3[] verts = arrays[(int)Godot.Mesh.ArrayType.Vertex].AsVector3Array();
            Vector2[] uvs = arrays.Count > (int)Godot.Mesh.ArrayType.TexUV ? arrays[(int)Godot.Mesh.ArrayType.TexUV].AsVector2Array() : Array.Empty<Vector2>();
            Vector3[] norms = arrays.Count > (int)Godot.Mesh.ArrayType.Normal ? arrays[(int)Godot.Mesh.ArrayType.Normal].AsVector3Array() : Array.Empty<Vector3>();
            var outV = new List<Vector3>();
            var outUv = new List<Vector2>();
            var outN = new List<Vector3>();
            for (int i = 0; i + 2 < verts.Length; i += 3)
            {
                Vector3 a = verts[i], b = verts[i + 1], c = verts[i + 2];
                if (!keep(a, b, c)) continue;
                outV.Add(a - pivot); outV.Add(b - pivot); outV.Add(c - pivot);
                if (uvs.Length >= i + 3) { outUv.Add(uvs[i]); outUv.Add(uvs[i + 1]); outUv.Add(uvs[i + 2]); }
                if (norms.Length >= i + 3) { outN.Add(norms[i]); outN.Add(norms[i + 1]); outN.Add(norms[i + 2]); }
            }
            if (outV.Count == 0) return null;
            var outArrays = new Godot.Collections.Array();
            outArrays.Resize((int)Godot.Mesh.ArrayType.Max);
            outArrays[(int)Godot.Mesh.ArrayType.Vertex] = outV.ToArray();
            if (outUv.Count == outV.Count) outArrays[(int)Godot.Mesh.ArrayType.TexUV] = outUv.ToArray();
            if (outN.Count == outV.Count) outArrays[(int)Godot.Mesh.ArrayType.Normal] = outN.ToArray();
            var mesh = new ArrayMesh();
            mesh.AddSurfaceFromArrays(Godot.Mesh.PrimitiveType.Triangles, outArrays);
            return mesh;
        }

        public static bool TryMeshBounds(string modelRelNoExt, out Vector3 min, out Vector3 max)
        {
            min = max = Vector3.Zero;
            if (string.IsNullOrEmpty(modelRelNoExt)) return false;
            string key = modelRelNoExt.Replace('\\', '/');
            if (!_meshBounds.ContainsKey(key)) ObjMesh(key);
            if (_meshBounds.TryGetValue(key, out var b))
            {
                min = b.Min;
                max = b.Max;
                return true;
            }
            return false;
        }

        /// <summary>True when a converted original PWT model exists in assets/models.</summary>
        public static bool HasModel(string modelRelNoExt)
        {
            if (string.IsNullOrEmpty(modelRelNoExt)) return false;
            string key = StripExt(StripModelPrefix(modelRelNoExt));
            return FileAccess.FileExists("res://assets/models/" + key + ".obj");
        }

        /// <summary>True when a decoded original .wssc building scene manifest exists.</summary>
        public static bool HasScene(string sceneName)
            => !string.IsNullOrEmpty(sceneName) && FileAccess.FileExists("res://assets/models/scenes/" + sceneName + ".json");

        /// <summary>
        /// Builds a node from a decoded .wssc scene manifest (one textured OBJ per material).
        /// The scene objects are placed at the map object position / rotation by the caller.
        /// </summary>
        public static Node3D ModelScene(string sceneName)
        {
            if (string.IsNullOrEmpty(sceneName)) return null;
            string path = "res://assets/models/scenes/" + sceneName + ".json";
            if (!FileAccess.FileExists(path)) return null;
            Variant parsed = Json.ParseString(FileAccess.GetFileAsString(path));
            if (parsed.VariantType != Variant.Type.Dictionary) return null;
            var doc = parsed.AsGodotDictionary();
            if (!doc.ContainsKey("parts")) return null;
            var parts = doc["parts"].AsGodotArray();
            var root = new Node3D { Name = "Scene_" + sceneName };
            Node3D catwalkRoom = null;
            foreach (var pv in parts)
            {
                if (pv.VariantType != Variant.Type.Dictionary) continue;
                var part = pv.AsGodotDictionary();
                string obj = part.ContainsKey("obj") ? part["obj"].AsString() : null;
                string tex = part.ContainsKey("texture") ? part["texture"].AsString() : null;
                string material = part.ContainsKey("material") ? part["material"].AsString() : "";
                // BaseAlpha: re-enable the full 2001 interior station (Stonejade hull
                // plates, crate walls, gdoor doorway pillars, pad platforms, paintW
                // trim, rubber, yellow reactor grates, plat*/WallT + cyanlight energy
                // doorways, all with their emissive glow).  Hide only the outer
                // ceiling/enclosure shell: BaseAlpha2, BaseAlphaRoof and the outer
                // Default WallT wall block (texture WallX) that protrudes outside the
                // canyon walls.  The plat*/plat1/plat2 WallT pillars stay visible.
                string meshName = part.ContainsKey("mesh") ? part["mesh"].AsString() : "";
                bool baseAlphaScene = sceneName.Equals("basealpha", StringComparison.OrdinalIgnoreCase);
                bool outerBaseAlphaShell = baseAlphaScene &&
                    (material.Equals("BaseAlpha2", StringComparison.OrdinalIgnoreCase) ||
                     material.Equals("BaseAlphaRoof", StringComparison.OrdinalIgnoreCase) ||
                     (material.Equals("WallT", StringComparison.OrdinalIgnoreCase) &&
                      meshName.Equals("Default", StringComparison.OrdinalIgnoreCase)));
                // ModTransporter keeps its authored housing without the huge
                // Default/Catwalk room shell.
                bool outerShellPart = outerBaseAlphaShell ||
                    (sceneName.StartsWith("modtransporter", StringComparison.OrdinalIgnoreCase) &&
                     material.Equals("Catwalk", StringComparison.OrdinalIgnoreCase));
                if (outerShellPart) continue;
                // Gate/tower/spawn interior shells stay hidden outside so they do
                // not paint across open terrain.
                bool gatedRoomScene = sceneName.StartsWith("moddoor", StringComparison.OrdinalIgnoreCase) ||
                    sceneName.Equals("modtower", StringComparison.OrdinalIgnoreCase) ||
                    sceneName.Equals("hub", StringComparison.OrdinalIgnoreCase) ||
                    sceneName.StartsWith("modspawn", StringComparison.OrdinalIgnoreCase);
                bool hugeCatwalk = gatedRoomScene && string.Equals(tex, "Catwalk", StringComparison.OrdinalIgnoreCase) &&
                    PartFootprintHuge(part);
                var mesh = ObjMesh(obj);
                if (mesh == null) continue;
                // The ModBay octagonal pad uses tiled UVs into pad.jpg; remap it to the
                // full 0..1 RepairbayFloor plate so the floor artwork reads crisply.
                bool bayPadPart = sceneName.Equals("modbay", StringComparison.OrdinalIgnoreCase) &&
                    material.Equals("pad", StringComparison.OrdinalIgnoreCase);
                if (bayPadPart) mesh = RemapPlanarUV(mesh);
                var sceneMat = Models.SceneMat(tex, sceneName);
                bool isBayHall = sceneName.Equals("modbay", StringComparison.OrdinalIgnoreCase) &&
                    material.Equals("Catwalk", StringComparison.OrdinalIgnoreCase);
                if (isBayHall)
                {
                    // Split the ModBay hall ceiling (authored at local y=160) into its own
                    // node so the game can hide only the overhead canopy while docked and
                    // keep the walls, catwalk decks and column ring visible.
                    static bool IsRoof(Vector3 a, Vector3 b, Vector3 c) => a.Y >= 150f && b.Y >= 150f && c.Y >= 150f;
                    var wallMesh = FilterMesh(mesh, (a, b, c) => !IsRoof(a, b, c), Vector3.Zero);
                    var roofMesh = FilterMesh(mesh, IsRoof, Vector3.Zero);
                    if (wallMesh != null)
                    {
                        root.AddChild(new MeshInstance3D { Name = "Default_Catwalk", Mesh = wallMesh, MaterialOverride = sceneMat });
                    }
                    if (roofMesh != null)
                    {
                        var roofRoot = new Node3D { Name = "BayRoofCanopy" };
                        roofRoot.AddChild(new MeshInstance3D { Name = "Roof", Mesh = roofMesh, MaterialOverride = sceneMat });
                        root.AddChild(roofRoot);
                    }
                    continue;
                }
                var mi = new MeshInstance3D
                {
                    Name = bayPadPart ? "Pad_RepairbayFloor" : (part.ContainsKey("mesh") ? part["mesh"].AsString() : "part") + "_" + (tex ?? "mat"),
                    Mesh = mesh,
                    MaterialOverride = sceneMat,
                };
                if (bayPadPart)
                {
                    // The authored ModBay pad plane is radius 13.5 around the
                    // 19.5 m panel recess; enlarge it in XZ so the crisp
                    // RepairbayFloor fills the octagonal rim hole cleanly.
                    mi.Scale = new Vector3(1.62f, 1f, 1.62f);
                }
                if (baseAlphaScene && (meshName.Equals("plat", StringComparison.OrdinalIgnoreCase) ||
                    meshName.Equals("plat1", StringComparison.OrdinalIgnoreCase) ||
                    meshName.Equals("plat2", StringComparison.OrdinalIgnoreCase)))
                {
                    // Lift the buried plat*/WallT + cyanlight doorway terrace back
                    // above the snow so the three teal energy doorways read in the
                    // world instead of sitting 30 m underground.
                    mi.Position = new Vector3(0f, BaseAlphaDoorwayLiftY, 0f);
                }
                if (hugeCatwalk)
                {
                    // Huge Catwalk room shell.  It is shown only when the player is
                    // docked at that building's repair bay or close to a gate, so it
                    // supplies the room interior without becoming giant navy walls
                    // on the open terrain.  Hidden by default.
                    if (catwalkRoom == null)
                    {
                        catwalkRoom = new Node3D { Name = "CatwalkRoom", Visible = false };
                        var mn = part["boundsMin"].AsGodotArray();
                        var mx = part["boundsMax"].AsGodotArray();
                        catwalkRoom.SetMeta("boundsMin", new Vector3(mn[0].AsSingle(), mn[1].AsSingle(), mn[2].AsSingle()));
                        catwalkRoom.SetMeta("boundsMax", new Vector3(mx[0].AsSingle(), mx[1].AsSingle(), mx[2].AsSingle()));
                        root.AddChild(catwalkRoom);
                    }
                    catwalkRoom.AddChild(mi);
                }
                else
                {
                    root.AddChild(mi);
                }
            }
            return root;
        }

        /// <summary>
        /// Single-pad Repair Bay assembly for maps whose RepairBay object has no
        /// ModBay building.  The original landing pad.wsgo (landingpad.obj, crisp
        /// RepairbayFloor texture) sits completely open and flush on a dark-green
        /// ribbed Catwalk deck at its authored 1:1 scale; the Railing/grill_64 guard
        /// rail, three RepairBayArm actors and corner light_64 fixtures surround its
        /// perimeter.  The station hall (Default/Catwalk), DAM2 tower, gdoor
        /// superstructure, raised light_64 collar and grey panel_128 rim are omitted.
        /// Local y=+0.10 is the landing pad / walking plane.
        /// </summary>
        public const float ModBayPadPlaneY = 0.10f;
        /// <summary>Local Y of the ModBay.wssc pad sub-mesh (authored y=-10).</summary>
        public const float ModBayPadLocalY = -10f;
        // ModBay's Railing and arm actors are authored around the Default block
        // origin (8,0,2); applying it centres their ring on the pad at (0,0).
        public const float ModBayPartOffsetX = 8f;
        public const float ModBayPartOffsetZ = 2f;
        /// <summary>Corner radius of the compact octagonal Catwalk bay deck.  It
        /// encloses the Railing ring (bounds +-23 m, corner radius 24 m) and stops
        /// just outside it, so the pad reads as an open flush landing platform.</summary>
        public const float ModBayCatwalkRadius = 26f;
        /// <summary>Catwalk deck top surface: 2 cm under the pad top so the
        /// RepairbayFloor octagon sits flush with the ribbed deck.</summary>
        public const float ModBayDeckTopY = ModBayPadPlaneY - 0.02f;
        /// <summary>Local Y of the BaseAlpha station deck surface (top of the decoded
        /// 'pad' platform, local y=+6, which is also the original dock Y 17+6=23).  The
        /// whole station is lifted so this deck sits cleanly above the ice.wdat terrain
        /// under its footprint (MapData.BaseAlphaLiftY / GameManager.SpawnMapObject).</summary>
        public const float BaseAlphaFloorLocalY = 6f;
        /// <summary>Clearance kept between the lifted station deck, reactor pit grates
        /// and cyan doorway terrace and the highest terrain under BaseAlpha.</summary>
        public const float BaseAlphaClearance = 0.6f;
        /// <summary>Local XZ footprint of BaseAlpha's 13 interior parts (decoded scene
        /// bounds): the rectangle sampled for the maximum terrain elevation beneath it.</summary>
        public const float BaseAlphaFootprintMinX = -52f;
        public const float BaseAlphaFootprintMaxX = 136f;
        public const float BaseAlphaFootprintMinZ = -42f;
        public const float BaseAlphaFootprintMaxZ = 81f;
        /// <summary>Yellow reactor pit bounds (local) and grate top local Y.</summary>
        public const float BaseAlphaReactorMinX = -39f;
        public const float BaseAlphaReactorMaxX = 112.5f;
        public const float BaseAlphaReactorMinZ = 20.5f;
        public const float BaseAlphaReactorMaxZ = 53.5f;
        public const float BaseAlphaReactorTopLocalY = -11f;
        /// <summary>plat*/cyanlight doorway terrace bounds (local) and top local Y after
        /// the BaseAlphaDoorwayLiftY lift (-46 + 32 = -14).</summary>
        public const float BaseAlphaDoorwayMinX = 106f;
        public const float BaseAlphaDoorwayMaxX = 116f;
        public const float BaseAlphaDoorwayMinZ = 20f;
        public const float BaseAlphaDoorwayMaxZ = 54f;
        public const float BaseAlphaDoorwayLiftY = 32f;
        public const float BaseAlphaDoorwayTopLocalY = -46f + BaseAlphaDoorwayLiftY;
        /// <summary>Ship hover height above a raised station deck / RepairbayFloor pad:
        /// docked ship 3 m over the pad plane (original dock Y 23 over pad 20), and the
        /// flight altitude glides to deck + this clearance over the raised BaseAlpha
        /// footprint, like the ModTransporter energy-ring glide.</summary>
        public const float StationDeckHover = 3f;
        /// <summary>Width of the glide ramp around the raised BaseAlpha footprint: the
        /// flight altitude climbs from the map play height to deck + hover across this
        /// distance before reaching the station deck.</summary>
        public const float BaseAlphaGlideRamp = 45f;
        /// <summary>Depth of the lowered rim skirt below the compact Catwalk deck
        /// top (local y).  A thin 0.45 m rim only: the deck sits flush on the
        /// BaseAlpha station floor (GameManager.EnsureRepairBayShells puts the deck top
        /// at that floor), so no tall octagonal cylinder drum hangs below the bay.</summary>
        public const float ModBayDeckSkirtDepth = 0.45f;
        /// <summary>Authored landingpad.wsgo top surface height (local model Y).</summary>
        public const float ModBayLandingPadTopLocalY = 1.06879f;
        /// <summary>Low light_64 fixtures placed on the deck corners around the pad
        /// (24.5 m keeps each 2.4x0.7 m pod fully inside the 24.0 m deck flat edge).</summary>
        public const int ModBayCornerLightCount = 8;
        public const float ModBayCornerLightRadius = 24.5f;

        /// <summary>
        /// Compact octagonal Catwalk deck (flush top plate around the pad plus a low
        /// rim skirt).  Built instead of the authored ModBay panel_128 88x88 m slab
        /// and DAM2 drum so the ice Repair Bay sits flush in the BaseAlpha station
        /// floor and the dark-green ribbed Catwalk reads around the open pad.
        /// </summary>
        public static ArrayMesh OctagonalDeckMesh(float innerR, float outerR, float bottomY, float topY)
        {
            var verts = new List<Vector3>();
            var uvs = new List<Vector2>();
            var norms = new List<Vector3>();
            void AddTri(Vector3 a, Vector3 b, Vector3 c, Vector3 n, Vector2 ua, Vector2 ub, Vector2 uc)
            {
                verts.Add(a); verts.Add(b); verts.Add(c);
                norms.Add(n); norms.Add(n); norms.Add(n);
                uvs.Add(ua); uvs.Add(ub); uvs.Add(uc);
            }
            Vector3 Pt(float angleDeg, float r, float y)
            {
                float a = Mathf.DegToRad(angleDeg);
                return new Vector3(Mathf.Sin(a) * r, y, Mathf.Cos(a) * r);
            }
            const int sides = 8;
            const float step = 360f / sides;
            // Skirt U follows the perimeter arc (so the tall face tiles instead of
            // smearing vertically); V follows local Y.
            float perimeterTiles = 2f * Mathf.Pi * outerR / 12f;
            for (int s = 0; s < sides; s++)
            {
                float a0 = (s + 0.5f) * step, a1 = (s + 1.5f) * step;
                Vector3 i0 = Pt(a0, innerR, topY), i1 = Pt(a1, innerR, topY);
                Vector3 o0 = Pt(a0, outerR, topY), o1 = Pt(a1, outerR, topY);
                AddTri(i0, o0, o1, Vector3.Up,
                    new Vector2(i0.X, i0.Z) / 12f, new Vector2(o0.X, o0.Z) / 12f, new Vector2(o1.X, o1.Z) / 12f);
                AddTri(i0, o1, i1, Vector3.Up,
                    new Vector2(i0.X, i0.Z) / 12f, new Vector2(o1.X, o1.Z) / 12f, new Vector2(i1.X, i1.Z) / 12f);
                float midA = (s + 1f) * step;
                Vector3 outN = new Vector3(Mathf.Sin(Mathf.DegToRad(midA)), 0f, Mathf.Cos(Mathf.DegToRad(midA)));
                Vector3 b0 = Pt(a0, outerR, bottomY), b1 = Pt(a1, outerR, bottomY);
                Vector2 u0 = new Vector2(perimeterTiles * s / sides, topY / 12f);
                Vector2 u1 = new Vector2(perimeterTiles * (s + 1) / sides, topY / 12f);
                Vector2 v0 = new Vector2(perimeterTiles * s / sides, bottomY / 12f);
                Vector2 v1 = new Vector2(perimeterTiles * (s + 1) / sides, bottomY / 12f);
                AddTri(o0, b0, b1, outN, u0, v0, v1);
                AddTri(o0, b1, o1, outN, u0, v1, u1);
            }
            var arrays = new Godot.Collections.Array();
            arrays.Resize((int)Godot.Mesh.ArrayType.Max);
            arrays[(int)Godot.Mesh.ArrayType.Vertex] = verts.ToArray();
            arrays[(int)Godot.Mesh.ArrayType.TexUV] = uvs.ToArray();
            arrays[(int)Godot.Mesh.ArrayType.Normal] = norms.ToArray();
            var mesh = new ArrayMesh();
            mesh.AddSurfaceFromArrays(Godot.Mesh.PrimitiveType.Triangles, arrays);
            return mesh;
        }

        public static Node3D ModBayPadScene()
        {
            var root = new Node3D { Name = "Scene_modbay" };
            void AddPart(string nodeName, string objRel, string tex, Vector3 pos)
            {
                var mesh = ObjMesh(objRel);
                if (mesh == null) return;
                root.AddChild(new MeshInstance3D
                {
                    Name = nodeName, Mesh = mesh, MaterialOverride = Models.SceneMat(tex, "modbay"), Position = pos,
                });
            }
            // Dark-green ribbed steel Catwalk deck: top plate at y=0.08 flush with
            // the landing pad (top y=0.10) and only a low 0.45 m rim skirt (the
            // lowered wall skirt).  No panel_128 grey slab, no DAM2 drum and no
            // raised rim around the pad.
            var deckMesh = OctagonalDeckMesh(16f, ModBayCatwalkRadius, -ModBayDeckSkirtDepth, 0f);
            root.AddChild(new MeshInstance3D
            {
                Name = "Deck_Catwalk", Mesh = deckMesh, MaterialOverride = Models.SceneMat("Catwalk"),
                Position = new Vector3(0f, ModBayDeckTopY, 0f),
            });
            // Perimeter Railing/grill_64 at the authored ModBay.wssc transform
            // (actor ring centred with the Default block offset +8,+2; authored
            // y -5..-2 above the pad plane).
            AddPart("Railing_grill_64", "buildings/modbay_Railing_grill_64", "grill_64",
                new Vector3(ModBayPartOffsetX, ModBayPadPlaneY + 5f, ModBayPartOffsetZ));
            // Corner bay lights: low additive light_64 pods on the deck rim (the
            // original light_64 trim texture) replacing the raised central collar.
            var lightMat = Models.SceneMat("light_64", "modbay");
            var lightMesh = new BoxMesh { Size = new Vector3(2.4f, 0.3f, 0.7f) };
            for (int i = 0; i < ModBayCornerLightCount; i++)
            {
                float deg = 22.5f + i * 45f;
                float a = Mathf.DegToRad(deg);
                root.AddChild(new MeshInstance3D
                {
                    Name = "Corner_light_64_" + i, Mesh = lightMesh, MaterialOverride = lightMat,
                    Position = new Vector3(Mathf.Sin(a) * ModBayCornerLightRadius, ModBayDeckTopY + 0.16f, Mathf.Cos(a) * ModBayCornerLightRadius),
                    RotationDegrees = new Vector3(0f, deg, 0f),
                    CastShadow = GeometryInstance3D.ShadowCastingSetting.Off,
                });
            }
            var floorMat = Models.RepairbayFloorMat(Texture("models/RepairbayFloor"));
            floorMat.CullMode = BaseMaterial3D.CullModeEnum.Disabled;
            var padMesh = ObjMesh("buildings/landingpad");
            if (padMesh != null)
            {
                // Original landing pad.wsgo at its authored 1:1 scale: open
                // RepairbayFloor octagon (flat radius 18.815 m, corner radius
                // 20.365 m), top surface flush with the Catwalk deck (+2 cm).
                root.AddChild(new MeshInstance3D
                {
                    Name = "Pad_RepairbayFloor", Mesh = padMesh, MaterialOverride = floorMat,
                    Position = new Vector3(0f, ModBayPadPlaneY - ModBayLandingPadTopLocalY, 0f),
                    Scale = Vector3.One,
                    CastShadow = GeometryInstance3D.ShadowCastingSetting.Off,
                });
            }
            else
            {
                var fallback = ObjMesh("buildings/modbay_Default_pad");
                if (fallback != null)
                {
                    root.AddChild(new MeshInstance3D
                    {
                        Name = "Pad_RepairbayFloor", Mesh = RemapPlanarUV(fallback), MaterialOverride = floorMat,
                        Position = new Vector3(0f, ModBayPadPlaneY + 10f, 0f),
                        Scale = Vector3.One * 1.66f,
                        CastShadow = GeometryInstance3D.ShadowCastingSetting.Off,
                    });
                }
            }
            return root;
        }

        private static bool PartFootprintHuge(Godot.Collections.Dictionary part)
        {
            if (!part.ContainsKey("boundsMin") || !part.ContainsKey("boundsMax")) return false;
            var mn = part["boundsMin"].AsGodotArray();
            var mx = part["boundsMax"].AsGodotArray();
            if (mn.Count < 3 || mx.Count < 3) return false;
            float dx = mx[0].AsSingle() - mn[0].AsSingle();
            float dz = mx[2].AsSingle() - mn[2].AsSingle();
            return dx > 300f && dz > 300f;
        }

        public sealed class SceneActorInfo
        {
            public string Name = "";
            public string Wbgo = "";
            public Vector3 Position;
            public Basis Basis = Basis.Identity;
        }

        /// <summary>Reads the actor placements (meshes placed by the scene) from a decoded .wssc manifest.</summary>
        public static List<SceneActorInfo> SceneActors(string sceneName)
        {
            var result = new List<SceneActorInfo>();
            if (string.IsNullOrEmpty(sceneName)) return result;
            string path = "res://assets/models/scenes/" + sceneName + ".json";
            if (!FileAccess.FileExists(path)) return result;
            Variant parsed = Json.ParseString(FileAccess.GetFileAsString(path));
            if (parsed.VariantType != Variant.Type.Dictionary) return result;
            var doc = parsed.AsGodotDictionary();
            if (!doc.ContainsKey("actors")) return result;
            foreach (var av in doc["actors"].AsGodotArray())
            {
                if (av.VariantType != Variant.Type.Dictionary) continue;
                var a = av.AsGodotDictionary();
                var info = new SceneActorInfo();
                info.Name = a.ContainsKey("name") ? a["name"].AsString() : "";
                info.Wbgo = a.ContainsKey("wbgo") ? a["wbgo"].AsString() : "";
                if (a.ContainsKey("position"))
                {
                    var p = a["position"].AsGodotArray();
                    if (p.Count >= 3) info.Position = new Vector3(p[0].AsSingle(), p[1].AsSingle(), p[2].AsSingle());
                }
                if (a.ContainsKey("rows"))
                {
                    var r = a["rows"].AsGodotArray();
                    if (r.Count >= 3)
                    {
                        var r0 = r[0].AsGodotArray();
                        var r1 = r[1].AsGodotArray();
                        var r2 = r[2].AsGodotArray();
                        if (r0.Count >= 3 && r1.Count >= 3 && r2.Count >= 3)
                        {
                            // JSON rows are row-major (v' = M*v); Godot Basis takes columns.
                            info.Basis = new Basis(
                                new Vector3(r0[0].AsSingle(), r1[0].AsSingle(), r2[0].AsSingle()),
                                new Vector3(r0[1].AsSingle(), r1[1].AsSingle(), r2[1].AsSingle()),
                                new Vector3(r0[2].AsSingle(), r1[2].AsSingle(), r2[2].AsSingle()));
                        }
                    }
                }
                result.Add(info);
            }
            return result;
        }

        /// <summary>Loads the clip-mesh triangles of a decoded .wssc scene (local space).</summary>
        public static List<Vector3[]> SceneColliderTriangles(string sceneName)
        {
            if (string.IsNullOrEmpty(sceneName)) return null;
            if (_colliderTris.TryGetValue(sceneName, out var cached)) return cached;
            var result = new List<Vector3[]>();
            string path = "res://assets/models/scenes/" + sceneName + ".json";
            if (!FileAccess.FileExists(path)) { _colliderTris[sceneName] = result; return result; }
            Variant parsed = Json.ParseString(FileAccess.GetFileAsString(path));
            if (parsed.VariantType == Variant.Type.Dictionary)
            {
                var doc = parsed.AsGodotDictionary();
                var loaded = new HashSet<string>(StringComparer.OrdinalIgnoreCase);
                void LoadObj(string obj)
                {
                    if (string.IsNullOrEmpty(obj) || !loaded.Add(obj)) return;
                    string res = "res://assets/models/" + obj + ".obj";
                    if (!FileAccess.FileExists(res)) return;
                    var verts = new List<Vector3>();
                    foreach (var raw in FileAccess.GetFileAsString(res).Split('\n'))
                    {
                        var line = raw.Trim();
                        if (line.StartsWith("v "))
                        {
                            var p = line.Split(' ', StringSplitOptions.RemoveEmptyEntries);
                            if (p.Length >= 4) verts.Add(new Vector3(CF(p[1]), CF(p[2]), CF(p[3])));
                        }
                        else if (line.StartsWith("f "))
                        {
                            var p = line.Split(' ', StringSplitOptions.RemoveEmptyEntries);
                            if (p.Length < 4) continue;
                            int i0 = ParseIdx(p[1].Split('/')[0], verts.Count);
                            for (int k = 2; k < p.Length - 1; k++)
                            {
                                int i1 = ParseIdx(p[k].Split('/')[0], verts.Count);
                                int i2 = ParseIdx(p[k + 1].Split('/')[0], verts.Count);
                                result.Add(new[] { verts[i0], verts[i1], verts[i2] });
                            }
                        }
                    }
                }
                if (doc.ContainsKey("colliders"))
                {
                    foreach (var cv in doc["colliders"].AsGodotArray())
                    {
                        if (cv.VariantType != Variant.Type.Dictionary) continue;
                        var c = cv.AsGodotDictionary();
                        string obj = c.ContainsKey("obj") ? c["obj"].AsString() : null;
                        LoadObj(obj);
                    }
                }
                // ModDoor gates carry almost no authored clip mesh.  Use their solid
                // visible parts as collision too so closed gate doors block the ship.
                // BaseAlpha walls and gdoor thresholds stay passable/aligned so the
                // ship can fly into the corridors and past the Repair Bay (the
                // authored clipbarrel crates remain solid).
                bool sparse = sceneName.StartsWith("moddoor", StringComparison.OrdinalIgnoreCase);
                if (sparse && doc.ContainsKey("parts"))
                {
                    foreach (var pv in doc["parts"].AsGodotArray())
                    {
                        if (pv.VariantType != Variant.Type.Dictionary) continue;
                        var part = pv.AsGodotDictionary();
                        string obj = part.ContainsKey("obj") ? part["obj"].AsString() : null;
                        string tex = part.ContainsKey("texture") ? part["texture"].AsString() : "";
                        if (!string.IsNullOrEmpty(tex) && (tex.Equals("cyanlight", StringComparison.OrdinalIgnoreCase) ||
                            tex.Equals("paintr1", StringComparison.OrdinalIgnoreCase) ||
                            tex.Equals("catwalk", StringComparison.OrdinalIgnoreCase) ||
                            tex.Equals("pad", StringComparison.OrdinalIgnoreCase) ||
                            tex.Equals("paintw", StringComparison.OrdinalIgnoreCase) ||
                            tex.Equals("rubber", StringComparison.OrdinalIgnoreCase) ||
                            tex.Equals("yellow", StringComparison.OrdinalIgnoreCase))) continue;
                        // Skip huge boundary shells; BaseAlpha collision must stay on solid
                        // outer structures, never across the canyon path or doorway thresholds.
                        if (part.ContainsKey("boundsMin") && part.ContainsKey("boundsMax"))
                        {
                            var bmn = part["boundsMin"].AsGodotArray();
                            var bmx = part["boundsMax"].AsGodotArray();
                            float bdx = bmx[0].AsSingle() - bmn[0].AsSingle();
                            float bdz = bmx[2].AsSingle() - bmn[2].AsSingle();
                            if (bdx > 300f && bdz > 300f) continue;
                        }
                        LoadObj(obj);
                    }
                }
            }
            _colliderTris[sceneName] = result;
            return result;
        }

        private static int ParseIdx(string s, int count)
        {
            if (!int.TryParse(s, NumberStyles.Integer, CultureInfo.InvariantCulture, out int v)) return 0;
            if (v < 0) v = count + v;
            else v -= 1;
            return Math.Clamp(v, 0, Math.Max(0, count - 1));
        }

        private static float CF(string s) => float.TryParse(s, NumberStyles.Float, CultureInfo.InvariantCulture, out var v) ? v : 0f;

        /// <summary>
        /// Creates a textured MeshInstance3D for a converted .wt model, scaled so its largest
        /// dimension equals desiredSize (the original models are authored at wildly different scales).
        /// </summary>
        public static MeshInstance3D ModelNode(string modelPath, string textureDataPath, Color? tint = null, float desiredSize = 5f, bool center = true)
        {
            if (string.IsNullOrEmpty(modelPath)) return null;
            string rel = StripExt(StripModelPrefix(modelPath));
            var mesh = ObjMesh(rel);
            if (mesh == null) return null;
            var mat = Models.Mat(TextureFromDataPath(textureDataPath), tint ?? Colors.White);
            var mi = new MeshInstance3D { Mesh = mesh, MaterialOverride = mat, Name = System.IO.Path.GetFileName(rel) };
            if (_meshBounds.TryGetValue(rel, out var b))
            {
                Vector3 size = b.Max - b.Min;
                float maxDim = Math.Max(size.X, Math.Max(size.Y, size.Z));
                float sc = maxDim > 0.0001f ? desiredSize / maxDim : 1f;
                mi.Scale = new Vector3(sc, sc, sc);
                if (center) mi.Position = -(b.Min + b.Max) * 0.5f * sc;
            }
            return mi;
        }
    }
}
