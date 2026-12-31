using System;
using System.Collections.Generic;
using Godot;
using DarkOrbitPort.Core;

namespace DarkOrbitPort.Terrain
{
    /// <summary>
    /// Builds the Godot terrain from a decoded map. Uses the baked original tile atlases
    /// (tools/terrain_bake.py, a port of TTILESET/TileTree/TMAPDEF): each map cell shows
    /// one 64x64 brush tile, blended from its four corner brushes with the original alpha
    /// masks. The mesh uses smooth normals and per-vertex colours like formPatch().
    /// </summary>
    public static class TerrainBuilder
    {
        // Sheet layout shared with tools/terrain_bake.py (8x8 tiles of 64 px on a 512 px sheet).
        private const int AtlasCols = 8;
        private const int AtlasTiles = AtlasCols * AtlasCols;
        // Wider inset than the original 0.5 px: mipmap filtering then cannot sample the
        // neighbouring 64x64 atlas tile and darken the seam between terrain tiles.
        private const float UvInset = 1.5f;

        public static Node3D Build(MapData map)
        {
            var root = new Node3D { Name = "Terrain" };
            // Lifted building complexes (BaseAlpha on ice.wdat) sit above the original
            // terrain under their footprint; cut those cells out of the rendered snow
            // mesh so no snow bowl or hillside pokes through the raised station deck,
            // reactor pits or cyan doorway terrace.
            var cuts = new List<Rect2>();
            void AddCut(MapObject o)
            {
                if (o != null && map.BaseAlphaLifted(o) &&
                    MapData.BaseAlphaFootprint(o, out float x0, out float x1, out float z0, out float z1))
                    cuts.Add(new Rect2(x0, z0, x1 - x0, z1 - z0));
            }
            foreach (var o in map.GlobalObjects) AddCut(o);
            foreach (var o in map.Objects) AddCut(o);
            if (!BuildBaked(map, root, cuts))
            {
                // Fallback for maps without baked tiles: the original hub hides every terrain
                // patch (its station is the Hub.wssc scene), so draw a flat station floor.
                root.AddChild(BuildStationFloor(map));
            }
            return root;
        }

        // ------------------------------------------------------------------ baked original tiles

        private struct CellInfo
        {
            public int Fx, Fz, Sheet, Slot;
        }

        private static bool BuildBaked(MapData map, Node3D root, List<Rect2> cuts = null)
        {
            string key = string.IsNullOrEmpty(map.SourceName) ? map.MapName.ToLowerInvariant() : map.SourceName;
            string path = "res://assets/data/maps/terrain_" + key + ".json";
            if (!Godot.FileAccess.FileExists(path)) return false;
            Variant parsed = Json.ParseString(Godot.FileAccess.GetFileAsString(path));
            if (parsed.VariantType != Variant.Type.Dictionary) return false;
            var doc = parsed.AsGodotDictionary();
            int tw = map.TilesWide, th = map.TilesHigh, vw = map.VertsWide, vh = map.VertsHigh;
            if (!doc.ContainsKey("cells")) return false;
            var cellsVar = doc["cells"].AsGodotArray();
            if (cellsVar.Count < tw * th) return false;
            int sheets = doc.ContainsKey("sheets") ? (int)doc["sheets"].AsDouble() : 1;
            if (sheets <= 0) return false;
            float tilePx = doc.ContainsKey("tile") ? (float)doc["tile"].AsDouble() : 64f;
            if (tilePx <= 0f) tilePx = 64f;
            float atlasSize = AtlasCols * tilePx;

            var cells = new List<CellInfo>[sheets];
            for (int i = 0; i < sheets; i++) cells[i] = new List<CellInfo>();
            for (int fz = 0; fz < th; fz++)
            {
                for (int fx = 0; fx < tw; fx++)
                {
                    int code = (int)cellsVar[fx + fz * tw].AsDouble();
                    if (code < 0) continue;
                    if (cuts != null && cuts.Count > 0)
                    {
                        float cx0 = fx * map.FaceWidth, cx1 = cx0 + map.FaceWidth;
                        float cz0 = fz * map.FaceWidth, cz1 = cz0 + map.FaceWidth;
                        bool cut = false;
                        for (int ci = 0; ci < cuts.Count && !cut; ci++)
                        {
                            var r = cuts[ci];
                            if (cx1 > r.Position.X && cx0 < r.End.X && cz1 > r.Position.Y && cz0 < r.End.Y) cut = true;
                        }
                        if (cut) continue;
                    }
                    int sheet = code / AtlasTiles;
                    if (sheet < 0 || sheet >= sheets) continue;
                    cells[sheet].Add(new CellInfo { Fx = fx, Fz = fz, Sheet = sheet, Slot = code % AtlasTiles });
                }
            }

            float fw = map.FaceWidth;
            float hscale = MapData.HScale(map.MaxHeight, map.MinHeight);
            float yMin = map.MinHeight;

            float H(int gx, int gz)
            {
                gx = Math.Clamp(gx, 0, vw - 1);
                gz = Math.Clamp(gz, 0, vh - 1);
                return yMin + map.Heights[gx + gz * vw] / hscale;
            }

            // Smooth normal from the height field (TMAPDEF.formPatch uses updateNormals + averaged patch edges).
            Vector3 NormalAt(int gx, int gz)
            {
                int x0 = Math.Max(0, gx - 1), x1 = Math.Min(vw - 1, gx + 1);
                int z0 = Math.Max(0, gz - 1), z1 = Math.Min(vh - 1, gz + 1);
                float dx = (H(x1, gz) - H(x0, gz)) / Math.Max(1, x1 - x0) / fw;
                float dz = (H(gx, z1) - H(gx, z0)) / Math.Max(1, z1 - z0) / fw;
                return new Vector3(-dx, 1f, -dz).Normalized();
            }

            // Under buildings the original editor stored black vertex colours (the terrain
            // was hidden there).  Fill those vertices from the nearest coloured neighbour so
            // the newly exposed ground is not black.
            int[] colorGrid = new int[vw * vh];
            Array.Copy(map.VertexColors, colorGrid, Math.Min(colorGrid.Length, map.VertexColors.Length));
            var cq = new Queue<int>();
            for (int i = 0; i < colorGrid.Length; i++)
                if ((colorGrid[i] & 0xFFFFFF) != 0) cq.Enqueue(i);
            while (cq.Count > 0)
            {
                int idx = cq.Dequeue();
                int cx = idx % vw, cz = idx / vw;
                if (cx > 0 && (colorGrid[idx - 1] & 0xFFFFFF) == 0) { colorGrid[idx - 1] = colorGrid[idx]; cq.Enqueue(idx - 1); }
                if (cx + 1 < vw && (colorGrid[idx + 1] & 0xFFFFFF) == 0) { colorGrid[idx + 1] = colorGrid[idx]; cq.Enqueue(idx + 1); }
                if (cz > 0 && (colorGrid[idx - vw] & 0xFFFFFF) == 0) { colorGrid[idx - vw] = colorGrid[idx]; cq.Enqueue(idx - vw); }
                if (cz + 1 < vh && (colorGrid[idx + vw] & 0xFFFFFF) == 0) { colorGrid[idx + vw] = colorGrid[idx]; cq.Enqueue(idx + vw); }
            }

            Color C(int gx, int gz)
            {
                int c = colorGrid[gx + gz * vw];
                return new Color(((c >> 0) & 0xFF) / 255f, ((c >> 8) & 0xFF) / 255f, ((c >> 16) & 0xFF) / 255f, 1f);
            }

            for (int s = 0; s < sheets; s++)
            {
                if (cells[s].Count == 0) continue;
                Texture2D tex = Assets.Texture("terrain/" + key + "_" + s);
                if (tex == null) continue;
                var verts = new List<Vector3>(cells[s].Count * 4);
                var norms = new List<Vector3>(cells[s].Count * 4);
                var uvs = new List<Vector2>(cells[s].Count * 4);
                var cols = new List<Color>(cells[s].Count * 4);
                var idx = new List<int>(cells[s].Count * 6);

                foreach (var c in cells[s])
                {
                    int fx = c.Fx, fz = c.Fz;
                    // Tile image: left = west (-X), top = south (+Z) (matches TileTree mask quadrants).
                    float u0 = ((c.Slot % AtlasCols) * tilePx + UvInset) / atlasSize;
                    float v0 = ((c.Slot / AtlasCols) * tilePx + UvInset) / atlasSize;
                    float u1 = u0 + (tilePx - 1f) / atlasSize;
                    float v1 = v0 + (tilePx - 1f) / atlasSize;

                    Vector3 nw = new Vector3(fx * fw, H(fx, fz), fz * fw);
                    Vector3 ne = new Vector3((fx + 1) * fw, H(fx + 1, fz), fz * fw);
                    Vector3 sw = new Vector3(fx * fw, H(fx, fz + 1), (fz + 1) * fw);
                    Vector3 se = new Vector3((fx + 1) * fw, H(fx + 1, fz + 1), (fz + 1) * fw);
                    int b = verts.Count;
                    verts.Add(nw); verts.Add(ne); verts.Add(sw); verts.Add(se);
                    norms.Add(NormalAt(fx, fz)); norms.Add(NormalAt(fx + 1, fz));
                    norms.Add(NormalAt(fx, fz + 1)); norms.Add(NormalAt(fx + 1, fz + 1));
                    uvs.Add(new Vector2(u0, v1)); uvs.Add(new Vector2(u1, v1));
                    uvs.Add(new Vector2(u0, v0)); uvs.Add(new Vector2(u1, v0));
                    cols.Add(C(fx, fz)); cols.Add(C(fx + 1, fz));
                    cols.Add(C(fx, fz + 1)); cols.Add(C(fx + 1, fz + 1));
                    // Diagonal top-left -> bottom-right like TMAPDEF.GetHeight.
                    idx.Add(b + 2); idx.Add(b + 3); idx.Add(b + 1);
                    idx.Add(b + 2); idx.Add(b + 1); idx.Add(b + 0);
                }

                var arrays = new Godot.Collections.Array();
                arrays.Resize((int)Godot.Mesh.ArrayType.Max);
                arrays[(int)Godot.Mesh.ArrayType.Vertex] = verts.ToArray();
                arrays[(int)Godot.Mesh.ArrayType.Normal] = norms.ToArray();
                arrays[(int)Godot.Mesh.ArrayType.TexUV] = uvs.ToArray();
                arrays[(int)Godot.Mesh.ArrayType.Color] = cols.ToArray();
                arrays[(int)Godot.Mesh.ArrayType.Index] = idx.ToArray();
                var mesh = new ArrayMesh();
                mesh.AddSurfaceFromArrays(Godot.Mesh.PrimitiveType.Triangles, arrays);

                // Lit terrain: the original ice world is dark away from the ship's
                // headlight, so distant enemies stay hidden in the darkness.  The
                // baked tile texture and map vertex colours are the albedo.
                var mat = Models.Mat(tex, Colors.White, 0.95f, unshaded: false);
                mat.Roughness = 0.92f;
                mat.VertexColorUseAsAlbedo = true;
                mat.CullMode = BaseMaterial3D.CullModeEnum.Disabled;
                mat.TextureFilter = BaseMaterial3D.TextureFilterEnum.LinearWithMipmapsAnisotropic;
                mat.Metallic = 0f;
                mat.TextureRepeat = false;
                var mi = new MeshInstance3D
                {
                    Name = "Terrain_" + key + "_" + s,
                    Mesh = mesh,
                    MaterialOverride = mat,
                    CastShadow = GeometryInstance3D.ShadowCastingSetting.Off,
                };
                root.AddChild(mi);
            }
            return true;
        }

        private static Node3D BuildStationFloor(MapData map)
        {
            var root = new Node3D { Name = "StationFloor" };
            var plane = new PlaneMesh { Size = new Vector2(map.WorldWidth, map.WorldHeight), SubdivideWidth = 1, SubdivideDepth = 1 };
            var tex = Assets.Texture("art/rock/ssdarkmetal00");
            var mat = Models.Mat(tex, new Color(0.55f, 0.6f, 0.7f), 0.9f);
            mat.Uv1Scale = new Vector3(map.WorldWidth / 96f, map.WorldHeight / 96f, 1f);
            var floor = new MeshInstance3D
            {
                Name = "Floor",
                Mesh = plane,
                MaterialOverride = mat,
                Position = new Vector3(map.WorldWidth / 2f, 0f, map.WorldHeight / 2f),
            };
            root.AddChild(floor);
            return root;
        }
    }
}
