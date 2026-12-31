using System;
using System.Collections.Generic;
using System.Globalization;
using System.IO;
using System.Text;
using Godot;

namespace DarkOrbitPort.Terrain
{
    public sealed class BrushDef
    {
        public int Id;
        public string Name = "";
        public string Alpha = "";
        public bool Blend;
        public string TexRel => Core.Assets.StripExt(Name);
    }

    public sealed class MapObject
    {
        public int Id;
        public string Name = "";
        public int Type;
        public int Subtype;
        public Vector3 Position;
        public Vector3 LocalPosition;
        public Vector3 Rotation;
        public Vector3 Scaling = Vector3.One;
        public Vector3 BBoxMin, BBoxMax;
        public int CollisionMask;
        public string Mesh;
        public string[] Parts = Array.Empty<string>();
        public int[] Textures = Array.Empty<int>();
        public readonly Dictionary<string, object> Data = new Dictionary<string, object>();

        public string Desc => Data.TryGetValue("itemDescriptor", out var v) ? v as string : null;

        public bool Has(string key) => Data.ContainsKey(key);

        public float F(string key, float def = 0f)
        {
            if (!Data.TryGetValue(key, out var v)) return def;
            if (v is float f) return f;
            if (v is int i) return i;
            if (v is string s && float.TryParse(s, NumberStyles.Float, CultureInfo.InvariantCulture, out var p)) return p;
            return def;
        }

        public int I(string key, int def = 0) => (int)MathF.Round(F(key, def));

        public string S(string key, string def = null)
        {
            if (!Data.TryGetValue(key, out var v)) return def;
            return v as string ?? def;
        }
    }

    /// <summary>Decoded map (DAT101A) with terrain data and world-space objects.</summary>
    public sealed class MapData
    {
        public string Version = "";
        public int MapWidth, MapHeight, PatchSize, TileSize;
        public int TilesWide, TilesHigh, VertsWide, VertsHigh;
        public float FaceWidth, MaxHeight, MinHeight, PlayHeight, WorldWidth, WorldHeight;
        public string MapName = "", TileSet = "";
        public string SourceName = "";
        public readonly List<BrushDef> Brushes = new List<BrushDef>();
        public readonly List<string> Textures = new List<string>();
        public readonly List<string> Parts = new List<string>();
        public readonly List<string> DataNames = new List<string>();
        public readonly List<string> Meshes = new List<string>();
        public readonly List<MapObject> GlobalObjects = new List<MapObject>();
        public readonly List<MapObject> Objects = new List<MapObject>();
        public ushort[] Tiles = Array.Empty<ushort>();
        public byte[] Heights = Array.Empty<byte>();
        public int[] VertexColors = Array.Empty<int>();
        public bool HasTerrainTiles;
        public MapObject PlayerStart;

        public static float HScale(float maxHeight, float minHeight) => 255f / (maxHeight - minHeight);

        /// <summary>Returns the terrain height at (x,z) or -9999 when outside / hidden (port of TMAPDEF.GetHeight).</summary>
        public float GetHeight(float x, float z)
        {
            if (x < 0f || x > WorldWidth || z < 0f || z > WorldHeight || Tiles.Length == 0) return -9999f;
            float fx = MathF.Floor(x / FaceWidth);
            float fz = MathF.Floor(z / FaceWidth);
            int tidx = (int)fx + (int)fz * TilesWide;
            if (tidx < 0 || tidx >= Tiles.Length) return -9999f;
            int vidx = (int)(fx + fz * VertsWide);
            ushort tileId = Tiles[tidx];
            if (tileId == 0xFFFF) return -9999f;
            float offX = (x / FaceWidth) - fx;
            float offZ = 1f - ((z / FaceWidth) - fz);
            if (vidx < 0 || vidx + VertsWide + 1 >= Heights.Length) return -9999f;
            float topLeft = Heights[vidx + VertsWide];
            float topRight = Heights[vidx + 1 + VertsWide];
            float bottomLeft = Heights[vidx];
            float bottomRight = Heights[vidx + 1];
            float h;
            if (offX < offZ)
            {
                float h1 = topLeft + (bottomLeft - topLeft) * offZ;
                float h2 = (bottomRight - (bottomLeft - topLeft)) + (bottomLeft - topLeft) * offZ;
                h = h1 + (h2 - h1) * offX;
            }
            else
            {
                float h2 = topRight + (bottomRight - topRight) * offZ;
                float h1 = topLeft + (bottomRight - topRight) * offZ;
                h = h1 + (h2 - h1) * offX;
            }
            float scale = HScale(MaxHeight, MinHeight);
            return (h / scale) + MinHeight;
        }

        /// <summary>Height used for gameplay placement: 0 for maps without terrain (the hub).</summary>
        public float Ground(float x, float z)
        {
            float h = GetHeight(x, z);
            return h <= -9000f ? 0f : h;
        }

        /// <summary>Highest terrain height in a disc around (x,z), or -9999 when no terrain is visible there.</summary>
        /// <summary>Highest terrain height inside one face tile around (x,z), used for local pad clearance.</summary>
        public float MaxTerrainAround(float x, float z, float radius, float step = 5f)
        {
            float best = -9999f;
            int n = Math.Max(1, Mathf.CeilToInt(radius / step));
            for (int ix = -n; ix <= n; ix++)
            {
                float dx = ix * step;
                for (int iz = -n; iz <= n; iz++)
                {
                    float dz = iz * step;
                    if (dx * dx + dz * dz > radius * radius) continue;
                    float h = GetHeight(x + dx, z + dz);
                    if (h > best) best = h;
                }
            }
            return best;
        }

        /// <summary>Highest ice.wdat terrain elevation in an XZ rectangle, sampled with
        /// GetHeight (hidden terrain patches return -9999 and are ignored).</summary>
        public float MaxTerrainInRect(float x0, float x1, float z0, float z1, float step = 1f)
        {
            if (x1 < x0) { float t = x0; x0 = x1; x1 = t; }
            if (z1 < z0) { float t = z0; z0 = z1; z1 = t; }
            if (step <= 0f) step = 1.5f;
            float best = -9999f;
            for (float z = z0; z <= z1 + 0.001f; z += step)
            {
                float zz = Mathf.Min(z, z1);
                for (float x = x0; x <= x1 + 0.001f; x += step)
                {
                    float h = GetHeight(Mathf.Min(x, x1), zz);
                    if (h > best) best = h;
                }
            }
            return best;
        }

        /// <summary>World XZ footprint (x0,x1,z0,z1) of the BaseAlpha station's 13 interior parts.</summary>
        public static bool BaseAlphaFootprint(MapObject o, out float x0, out float x1, out float z0, out float z1)
        {
            x0 = x1 = z0 = z1 = 0f;
            if (o == null || o.Desc != "BaseAlpha") return false;
            x0 = o.Position.X + Core.Assets.BaseAlphaFootprintMinX;
            x1 = o.Position.X + Core.Assets.BaseAlphaFootprintMaxX;
            z0 = o.Position.Z + Core.Assets.BaseAlphaFootprintMinZ;
            z1 = o.Position.Z + Core.Assets.BaseAlphaFootprintMaxZ;
            return true;
        }

        /// <summary>True when the BaseAlpha station is lifted above its authored map Y
        /// (the rendered snow mesh must then cut out its footprint so no snow pokes
        /// through the raised deck, reactor pits or doorway terrace).</summary>
        public bool BaseAlphaLifted(MapObject o)
            => o != null && o.Desc == "BaseAlpha" && BaseAlphaLiftY(o) > o.Position.Y + 1f;

        /// <summary>Lifted world Y for the BaseAlpha scene origin (TMAPOBJECT position
        /// plus the terrain clearance lift).  Samples the maximum ice.wdat elevation
        /// beneath the station footprint (TMAPOBJECT/scape height queries) and raises the
        /// station until its deck (local +6), reactor pit grates (local -11) and cyan
        /// doorway terrace (local -14) all clear that terrain.</summary>
        public float BaseAlphaLiftY(MapObject o)
        {
            if (o == null) return 0f;
            if (o.Desc != "BaseAlpha") return o.Position.Y;
            float floor = o.Position.Y + Core.Assets.BaseAlphaFloorLocalY;
            float c = Core.Assets.BaseAlphaClearance;
            if (BaseAlphaFootprint(o, out float x0, out float x1, out float z0, out float z1))
            {
                float footprintMax = MaxTerrainInRect(x0, x1, z0, z1);
                if (footprintMax > -9000f) floor = MathF.Max(floor, footprintMax + c);
            }
            float reactorMax = MaxTerrainInRect(
                o.Position.X + Core.Assets.BaseAlphaReactorMinX, o.Position.X + Core.Assets.BaseAlphaReactorMaxX,
                o.Position.Z + Core.Assets.BaseAlphaReactorMinZ, o.Position.Z + Core.Assets.BaseAlphaReactorMaxZ);
            if (reactorMax > -9000f)
                floor = MathF.Max(floor, reactorMax + c + (Core.Assets.BaseAlphaFloorLocalY - Core.Assets.BaseAlphaReactorTopLocalY));
            float doorwayMax = MaxTerrainInRect(
                o.Position.X + Core.Assets.BaseAlphaDoorwayMinX, o.Position.X + Core.Assets.BaseAlphaDoorwayMaxX,
                o.Position.Z + Core.Assets.BaseAlphaDoorwayMinZ, o.Position.Z + Core.Assets.BaseAlphaDoorwayMaxZ);
            if (doorwayMax > -9000f)
                floor = MathF.Max(floor, doorwayMax + c + (Core.Assets.BaseAlphaFloorLocalY - Core.Assets.BaseAlphaDoorwayTopLocalY));
            return floor - Core.Assets.BaseAlphaFloorLocalY;
        }

        /// <summary>
        /// Raises a map object only when terrain inside its own footprint would cover
        /// the authored local floor/pad.  Objects that already sit high enough keep
        /// their exact map Y (1:1 TMAPOBJECT position); the check never uses the
        /// distant hillside, so buildings are not lifted onto a floating pedestal.
        /// </summary>
        public float StructureY(MapObject o, float footprintRadius, float localFloorY, float clearance = 1f)
        {
            float y = o.Position.Y;
            float ground = MaxTerrainAround(o.Position.X, o.Position.Z, footprintRadius);
            if (ground > -9000f) y = MathF.Max(y, ground + clearance - localFloorY);
            return y;
        }

        /// <summary>Local clearing radius used by the repair bay and its landing pad.</summary>
        public const float BayFootprintRadius = 20f;

        /// <summary>True when terrain rises to the flight plane and blocks ships (port of the player death check).</summary>
        public bool TerrainBlocks(float x, float z, float altitude)
        {
            float h = GetHeight(x, z);
            return h > -9000f && h >= altitude - 1f;
        }

        /// <summary>Terrain wall test with a hull clearance: true when the heightmap at (x,z)
        /// reaches or passes the craft's flight altitude minus clearance (non-ghost enemies).</summary>
        public bool TerrainBlockedPoint(float x, float z, float altitude, float clearance = 1f)
        {
            float h = GetHeight(x, z);
            return h > -9000f && h >= altitude - Mathf.Max(0.5f, clearance);
        }

        /// <summary>
        /// Steering / push-out direction for a craft that must stay out of terrain walls.
        /// Samples 8 points around (x,z) at probeRadius.  Returns Zero when the centre and
        /// every probe are over open ground; otherwise the unit XZ direction toward the
        /// clearest (lowest, unblocked) probe so the AI can slide along a ridge or climb out.
        /// </summary>
        public Vector2 TerrainEscapeDir(float x, float z, float altitude, float probeRadius, float clearance = 1f)
        {
            if (Heights == null || Heights.Length == 0) return Vector2.Zero;
            float limit = altitude - Mathf.Max(0.5f, clearance);
            float hc = GetHeight(x, z);
            bool anyBlocked = hc > -9000f && hc >= limit;
            float best = float.MaxValue;
            Vector2 bestDir = Vector2.Zero;
            float r = Mathf.Max(0.5f, probeRadius);
            for (int i = 0; i < 8; i++)
            {
                float a = i * Mathf.Pi / 4f;
                var d = new Vector2(Mathf.Sin(a), Mathf.Cos(a));
                float h = GetHeight(x + d.X * r, z + d.Y * r);
                bool solid = h > -9000f && h >= limit;
                if (solid) anyBlocked = true;
                // Prefer open probes, then the lowest terrain (downhill out of the bowl).
                float score = (solid ? 100000f : 0f) + (h > -9000f ? h : -200f);
                if (score < best) { best = score; bestDir = d; }
            }
            return anyBlocked ? bestDir : Vector2.Zero;
        }
    }

    /// <summary>Binary reader for the decoded maps/*.dat terrain files (format DAT101A).</summary>
    public static class MapLoader
    {
        private sealed class Reader
        {
            public readonly byte[] D;
            public int P;
            public Reader(byte[] data) { D = data; }
            public byte[] Bytes(int n)
            {
                if (P + n > D.Length) throw new System.IO.EndOfStreamException("map read past end");
                var b = new byte[n];
                Array.Copy(D, P, b, 0, n);
                P += n;
                return b;
            }
            public byte U8() => Bytes(1)[0];
            public short I16() => BitConverter.ToInt16(D, Take(2));
            public ushort U16() => BitConverter.ToUInt16(D, Take(2));
            public int I32() => BitConverter.ToInt32(D, Take(4));
            public float F32() => BitConverter.ToSingle(D, Take(4));
            private int Take(int n)
            {
                if (P + n > D.Length) throw new System.IO.EndOfStreamException("map read past end");
                int p = P;
                P += n;
                return p;
            }
            public string BStr()
            {
                U16();
                int n = U16();
                var s = Bytes(Math.Max(0, n - 2));
                U16();
                return Encoding.Latin1.GetString(s);
            }
        }

        private static MapObject ReadObject(Reader r, List<string> parts, List<string> data, List<string> meshes)
        {
            var o = new MapObject();
            o.Id = r.I16();
            o.Name = r.BStr();
            o.Type = r.I16();
            o.Subtype = r.I16();
            o.Position = new Vector3(r.F32(), r.F32(), r.F32());
            o.Rotation = new Vector3(r.F32(), r.F32(), r.F32());
            o.Scaling = new Vector3(r.F32(), r.F32(), r.F32());
            o.BBoxMin = new Vector3(r.F32(), r.F32(), r.F32());
            o.BBoxMax = new Vector3(r.F32(), r.F32(), r.F32());
            o.CollisionMask = r.I32();
            if (r.U8() == 1) { r.U8(); r.U8(); r.U8(); r.U8(); }
            if (r.U8() == 1)
            {
                r.U8(); r.U8(); r.U8();
                r.F32();
                r.U8(); r.U8(); r.U8();
            }
            int meshId = r.I16();
            o.Mesh = meshId >= 0 && meshId < meshes.Count ? meshes[meshId] : null;
            int tcount = r.U8();
            var usedParts = new List<string>();
            var usedTex = new List<int>();
            for (int i = 0; i < tcount; i++)
            {
                int pi = r.I16();
                int ti = r.I16();
                usedParts.Add(pi >= 0 && pi < parts.Count ? parts[pi] : pi.ToString(CultureInfo.InvariantCulture));
                usedTex.Add(ti);
            }
            o.Parts = usedParts.ToArray();
            o.Textures = usedTex.ToArray();
            int dcount = r.U8();
            for (int i = 0; i < dcount; i++)
            {
                int nameIdx = r.I16();
                byte dtype = r.U8();
                object val;
                switch (dtype)
                {
                    case 0: val = r.BStr(); break;
                    case 1: val = (int)r.U8(); break;
                    case 2: val = (int)r.I16(); break;
                    case 3: val = r.F32(); break;
                    case 4: val = r.I32(); break;
                    default: throw new InvalidOperationException("bad map data type " + dtype);
                }
                string name = nameIdx >= 0 && nameIdx < data.Count ? data[nameIdx] : "data_" + nameIdx;
                o.Data[name] = val;
            }
            return o;
        }

        public static MapData Load(string resPath)
        {
            byte[] bytes = Godot.FileAccess.GetFileAsBytes(resPath);
            if (bytes == null || bytes.Length == 0) throw new InvalidOperationException("map not found: " + resPath);
            var loaded = Parse(bytes);
            int slash = resPath.LastIndexOf('/');
            string file = slash >= 0 ? resPath.Substring(slash + 1) : resPath;
            loaded.SourceName = file.EndsWith(".dat", StringComparison.OrdinalIgnoreCase) ? file.Substring(0, file.Length - 4) : file;
            return loaded;
        }

        public static MapData Parse(byte[] data)
        {
            var r = new Reader(data);
            var m = new MapData();
            int w = r.I16();
            if (w == 9999)
            {
                m.Version = Encoding.Latin1.GetString(r.Bytes(7));
                w = r.I16();
            }
            else m.Version = "DAT0000";
            m.MapWidth = w;
            m.MapHeight = r.I16();
            m.PatchSize = r.U8();
            m.TileSize = r.I16();
            int ps = m.PatchSize;
            m.TilesWide = m.MapWidth * ps;
            m.TilesHigh = m.MapHeight * ps;
            m.VertsWide = m.MapWidth * (ps + 1);
            m.VertsHigh = m.MapHeight * (ps + 1);
            m.WorldWidth = m.MapWidth * m.TileSize;
            m.WorldHeight = m.MapHeight * m.TileSize;
            m.FaceWidth = (float)m.TileSize / ps;
            m.MaxHeight = r.F32();
            m.MinHeight = r.F32();
            m.PlayHeight = r.F32();
            m.MapName = r.BStr();
            m.TileSet = r.BStr();
            r.BStr();
            r.BStr(); // resPath

            int brushCount = r.U16();
            var brushTmp = new List<BrushDef>();
            for (int i = 0; i < brushCount; i++)
            {
                int bid = r.I16();
                string bname = r.BStr();
                string alpha = r.BStr();
                byte btype = r.U8();
                string ext = btype == 0 ? ".png" : btype == 1 ? ".wpg" : btype == 2 ? ".wjp" : "";
                brushTmp.Add(new BrushDef { Id = bid, Name = bname + ext, Alpha = alpha, Blend = btype == 0 });
            }
            brushTmp.Sort((a, b) => a.Id.CompareTo(b.Id));
            m.Brushes.AddRange(brushTmp);

            if (m.Version.StartsWith("DAT101", StringComparison.Ordinal) && r.U8() > 0)
            {
                int ww = r.U16();
                int wh = r.U16();
                r.Bytes((ww + 1) * (wh + 1));
            }
            int txn = r.U16();
            for (int i = 0; i < txn; i++) m.Textures.Add(r.BStr());
            int pn = r.U16();
            for (int i = 0; i < pn; i++) m.Parts.Add(r.BStr());
            int dn = r.U16();
            for (int i = 0; i < dn; i++) m.DataNames.Add(r.BStr());
            int mn = r.U16();
            for (int i = 0; i < mn; i++) m.Meshes.Add(r.BStr());

            int gc = r.U16();
            for (int i = 0; i < gc; i++)
            {
                var g = ReadObject(r, m.Parts, m.DataNames, m.Meshes);
                g.LocalPosition = g.Position;
                m.GlobalObjects.Add(g);
                if (g.Desc == "Player" && m.PlayerStart == null) m.PlayerStart = g;
            }

            int tw = m.TilesWide, th = m.TilesHigh, vw = m.VertsWide, vh = m.VertsHigh;
            m.Tiles = new ushort[tw * th];
            for (int i = 0; i < m.Tiles.Length; i++) m.Tiles[i] = 0xFFFF;
            m.Heights = new byte[vw * vh];
            m.VertexColors = new int[vw * vh];
            bool hasColors = m.Version.StartsWith("DAT101A", StringComparison.Ordinal);

            int guard = 0;
            int patchId = r.I16();
            while (patchId >= 0)
            {
                if (++guard > 100000) throw new InvalidOperationException("patch loop runaway");
                int px = patchId % m.MapWidth;
                int py = patchId / m.MapWidth;
                float north = r.F32(), east = r.F32(), south = r.F32(), west = r.F32();
                bool hidden = false;
                if (m.Version.StartsWith("DAT101", StringComparison.Ordinal) && r.U8() == 0) hidden = true;
                int tx = px * ps, ty = py * ps;
                if (!hidden)
                {
                    for (int iy = 0; iy < ps; iy++)
                    {
                        for (int ix = 0; ix < ps; ix++)
                        {
                            m.Tiles[tx + ix + (ty + iy) * tw] = r.U8();
                        }
                    }
                    for (int iy = 0; iy <= ps; iy++)
                    {
                        for (int ix = 0; ix <= ps; ix++)
                        {
                            int idx = tx + ix + (ty + iy) * vw;
                            m.Heights[idx] = r.U8();
                            m.VertexColors[idx] = hasColors ? r.I32() : -16777217;
                        }
                    }
                }
                int objCount = r.I16();
                float wox = px * m.TileSize, woz = py * m.TileSize;
                for (int k = 0; k < Math.Max(0, objCount); k++)
                {
                    var o = ReadObject(r, m.Parts, m.DataNames, m.Meshes);
                    o.LocalPosition = o.Position;
                    o.Position = new Vector3(o.Position.X + wox, o.Position.Y, o.Position.Z + woz);
                    m.Objects.Add(o);
                }
                if (patchId == 0) break;
                patchId = r.I16();
            }

            m.HasTerrainTiles = false;
            foreach (var t in m.Tiles)
            {
                if (t != 0xFFFF) { m.HasTerrainTiles = true; break; }
            }
            return m;
        }
    }
}
