using System;
using System.Collections.Generic;
using Godot;
using DarkOrbitPort.Core;

namespace DarkOrbitPort.Terrain
{
    /// <summary>Builds the Godot terrain mesh from a decoded map (heights, per-tile brush textures, vertex colours).</summary>
    public static class TerrainBuilder
    {
        public static Node3D Build(MapData map)
        {
            var root = new Node3D { Name = "Terrain" };
            if (!map.HasTerrainTiles)
            {
                root.AddChild(BuildFlatFloor(map));
                return root;
            }

            int tw = map.TilesWide, th = map.TilesHigh, vw = map.VertsWide;
            float fw = map.FaceWidth;
            float hscale = MapData.HScale(map.MaxHeight, map.MinHeight);

            Vector3 V(int idx, int fx, int fz)
            {
                float y = (map.Heights[idx] / hscale) + map.MinHeight;
                return new Vector3(fx * fw, y, fz * fw);
            }

            Color C(int idx)
            {
                int c = map.VertexColors[idx];
                if (c == 0) return Colors.White;
                float r = ((c >> 16) & 0xFF) / 255f;
                float g = ((c >> 8) & 0xFF) / 255f;
                float b = (c & 0xFF) / 255f;
                if (r < 0.01f && g < 0.01f && b < 0.01f) return Colors.White;
                return new Color(r, g, b);
            }

            var byBrush = new Dictionary<int, List<int>>();
            for (int fz = 0; fz < th; fz++)
            {
                for (int fx = 0; fx < tw; fx++)
                {
                    int tid = fx + fz * tw;
                    ushort b = map.Tiles[tid];
                    if (b == 0xFFFF || b == 0xFFFE) continue;
                    if (!byBrush.TryGetValue(b, out var list))
                    {
                        list = new List<int>();
                        byBrush[b] = list;
                    }
                    list.Add(tid);
                }
            }

            foreach (var kv in byBrush)
            {
                var verts = new List<Vector3>();
                var norms = new List<Vector3>();
                var uvs = new List<Vector2>();
                var cols = new List<Color>();
                var indices = new List<int>();
                float uvScale = 1f / 96f;

                void AddTri(Vector3 a, Vector3 b, Vector3 c, Color ca, Color cb, Color cc)
                {
                    var n = (b - a).Cross(c - a);
                    if (n.LengthSquared() < 1e-12f) n = Vector3.Up;
                    n = n.Normalized();
                    int start = verts.Count;
                    verts.Add(a); verts.Add(b); verts.Add(c);
                    norms.Add(n); norms.Add(n); norms.Add(n);
                    uvs.Add(new Vector2(a.X * uvScale, a.Z * uvScale));
                    uvs.Add(new Vector2(b.X * uvScale, b.Z * uvScale));
                    uvs.Add(new Vector2(c.X * uvScale, c.Z * uvScale));
                    cols.Add(ca); cols.Add(cb); cols.Add(cc);
                    indices.Add(start); indices.Add(start + 1); indices.Add(start + 2);
                }

                foreach (int tid in kv.Value)
                {
                    int fx = tid % tw;
                    int fz = tid / tw;
                    int vBL = fx + fz * vw;
                    int vBR = vBL + 1;
                    int vTL = vBL + vw;
                    int vTR = vTL + 1;
                    Vector3 bl = V(vBL, fx, fz);
                    Vector3 br = V(vBR, fx + 1, fz);
                    Vector3 tl = V(vTL, fx, fz + 1);
                    Vector3 tr = V(vTR, fx + 1, fz + 1);
                    Color cbl = C(vBL), cbr = C(vBR), ctl = C(vTL), ctr = C(vTR);
                    // Diagonal runs from top-left to bottom-right (matches TMAPDEF.GetHeight).
                    AddTri(tl, tr, br, ctl, ctr, cbr);
                    AddTri(tl, br, bl, ctl, cbr, cbl);
                }

                var arrays = new Godot.Collections.Array();
                arrays.Resize((int)Godot.Mesh.ArrayType.Max);
                arrays[(int)Godot.Mesh.ArrayType.Vertex] = verts.ToArray();
                arrays[(int)Godot.Mesh.ArrayType.Normal] = norms.ToArray();
                arrays[(int)Godot.Mesh.ArrayType.TexUV] = uvs.ToArray();
                arrays[(int)Godot.Mesh.ArrayType.Color] = cols.ToArray();
                arrays[(int)Godot.Mesh.ArrayType.Index] = indices.ToArray();
                var mesh = new ArrayMesh();
                mesh.AddSurfaceFromArrays(Godot.Mesh.PrimitiveType.Triangles, arrays);

                BrushDef brush = map.Brushes.Find(b => b.Id == kv.Key);
                Texture2D tex = null;
                if (brush != null) tex = Assets.Texture(brush.TexRel);
                var mat = Models.Mat(tex, tex != null ? new Color(0.95f, 0.95f, 0.95f) : new Color(0.42f, 0.44f, 0.48f), 1f);
                mat.VertexColorUseAsAlbedo = tex != null;
                mat.CullMode = BaseMaterial3D.CullModeEnum.Disabled;
                mat.TextureFilter = BaseMaterial3D.TextureFilterEnum.LinearWithMipmaps;
                mat.Metallic = 0.0f;
                var mi = new MeshInstance3D
                {
                    Name = "Terrain_" + (brush != null ? System.IO.Path.GetFileName(brush.TexRel) : kv.Key.ToString()),
                    Mesh = mesh,
                    MaterialOverride = mat,
                };
                root.AddChild(mi);
            }
            return root;
        }

        private static Node3D BuildFlatFloor(MapData map)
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
