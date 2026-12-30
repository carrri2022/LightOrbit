using System;
using System.Collections.Generic;
using System.Globalization;
using Godot;

namespace DarkOrbitPort.Data
{
    public sealed class LevelDef
    {
        public int Index;
        public string Name = "";
        public string MapFile = "";
        public float HpScaler = 1f;
        public float DmgScaler = 1f;
        public float ResScaler = 1f;
        public string Minimap;
        public string SoundSet;
        public float[] Cam = { -27f, 70f, -40f };
        public bool HasFog;
        public float FogStart = 250f, FogEnd = 600f;
        public Color FogColor = new Color(0.35f, 0.35f, 0.45f);

        public string MapName => System.IO.Path.GetFileNameWithoutExtension(MapFile ?? "");
    }

    public sealed class DifficultyDef
    {
        public int Index;
        public string Name = "";
        public float HpScaler = 1f;
        public float DmgScaler = 1f;
        public float ResScaler = 1f;
    }

    /// <summary>An entry of the Objects section in objects.cfg (enemy, pickup, building...).</summary>
    public sealed class ObjectDef
    {
        public string Name = "";
        public int Type;
        public int Team;
        public int Mask;
        public float Radius = 2f;
        public string Model;
        public Vector3 Scale = Vector3.One;
        public readonly Dictionary<string, float> Vals = new Dictionary<string, float>();
        public readonly Dictionary<string, string> Sounds = new Dictionary<string, string>();
        public readonly Dictionary<string, float> Drops = new Dictionary<string, float>();

        public float V(string key, float def = 0f) => Vals.TryGetValue(key, out var v) ? v : def;
        public int VI(string key, int def = 0) => (int)MathF.Round(V(key, def));
        public bool Has(string key) => Vals.ContainsKey(key);

        public string Sound(string key)
        {
            return Sounds.TryGetValue(key, out var s) ? s : null;
        }
    }

    public sealed class LoadTextDef
    {
        public float X, Y, Width;
        public string Text = "";
    }

    /// <summary>A loadscreen entry from orbit.cfg (TSCRIPTEDSEQUENCE constructor + TLOADMETER).</summary>
    public sealed class LoadScreenDef
    {
        public string Key = "default";
        public string Pic = "art/load/1to1";
        public readonly List<LoadTextDef> Texts = new List<LoadTextDef>();
        public bool HasDot;
        public float X1, Y1, X2, Y2;
    }

    /// <summary>All original configuration scripts: orbit.cfg, messages.cfg, objects.cfg, dark.cfg.</summary>
    public sealed class GameScripts
    {
        public CfgSection Orbit;
        public CfgSection Messages;
        public CfgSection ObjectsRoot;
        public CfgSection Dark;

        public readonly List<LevelDef> Levels = new List<LevelDef>();
        public readonly List<DifficultyDef> Difficulties = new List<DifficultyDef>();
        public readonly Dictionary<string, ObjectDef> ObjectDefs = new Dictionary<string, ObjectDef>();

        public static string CfgText(string name)
        {
            return FileAccess.GetFileAsString("res://assets/data/cfg/" + name);
        }

        public static GameScripts Load()
        {
            var gs = new GameScripts();
            gs.Orbit = ConfigScript.Parse(CfgText("orbit.cfg"));
            gs.Messages = ConfigScript.Parse(CfgText("messages.cfg"));
            gs.ObjectsRoot = ConfigScript.Parse(CfgText("objects.cfg"));
            gs.Dark = ConfigScript.Parse(CfgText("dark.cfg"));

            var levels = gs.Orbit.Sec("levels");
            if (levels != null)
            {
                for (int i = 1; i < 64; i++)
                {
                    string k = i.ToString(CultureInfo.InvariantCulture);
                    string map = levels.Str(k);
                    if (string.IsNullOrEmpty(map) || !map.EndsWith(".wdat", StringComparison.OrdinalIgnoreCase)) break;
                    var lv = new LevelDef
                    {
                        Index = i,
                        MapFile = map,
                        Name = levels.Str(k + "name", "Level " + i),
                        HpScaler = levels.Num(k + "h", 1f),
                        DmgScaler = levels.Num(k + "d", 1f),
                        ResScaler = levels.Num(k + "r", 1f),
                        Minimap = levels.Str(k + "map"),
                        SoundSet = levels.Str(k + "snd"),
                    };
                    var cam = levels.NumList(k + "cam");
                    if (cam.Count >= 3) lv.Cam = new[] { cam[0], cam[1], cam[2] };
                    if (levels.Has(k + "FogSD") && levels.Has(k + "FogED"))
                    {
                        lv.HasFog = true;
                        lv.FogStart = levels.Num(k + "FogSD", 100f);
                        lv.FogEnd = levels.Num(k + "FogED", 200f);
                        lv.FogColor = new Color(levels.Num(k + "FogR", 0f) / 255f, levels.Num(k + "FogG", 0f) / 255f, levels.Num(k + "FogB", 0f) / 255f);
                    }
                    else
                    {
                        // Original 2001 Awakenings atmosphere: orbit.cfg carries the
                        // dormant black distance-fog template (#1FogSD=90, #1FogED=150,
                        // black).  Distant ridges and un-aggroed enemies fade into
                        // darkness just outside the ship's sensor/headlight pool.
                        lv.HasFog = true;
                        lv.FogStart = 90f;
                        lv.FogEnd = 150f;
                        lv.FogColor = Colors.Black;
                    }
                    gs.Levels.Add(lv);
                }
            }

            var diff = gs.Orbit.Sec("difficulty");
            if (diff != null)
            {
                foreach (var kv in diff.ChildSections())
                {
                    if (!int.TryParse(kv.Key, out int idx)) continue;
                    var s = kv.Value;
                    gs.Difficulties.Add(new DifficultyDef
                    {
                        Index = idx,
                        Name = s.Str("name", "Level " + idx),
                        HpScaler = s.Num("enemyhpscaler", 1f),
                        DmgScaler = s.Num("enemydmgscaler", 1f),
                        ResScaler = s.Num("resscaler", 1f),
                    });
                }
            }

            var objs = gs.ObjectsRoot.Sec("Objects");
            if (objs != null)
            {
                foreach (var kv in objs.ChildSections())
                {
                    var sec = kv.Value;
                    var od = new ObjectDef
                    {
                        Name = kv.Key,
                        Type = sec.Int("Type", 0),
                        Team = sec.Int("Team", 2),
                        Mask = sec.Int("Mask", 0),
                        Radius = sec.Num("Radius", 2f),
                        Model = sec.Str("Model"),
                    };
                    var scaleSec = sec.Sec("Scale");
                    if (scaleSec != null)
                        od.Scale = new Vector3(scaleSec.Num("X", 1f), scaleSec.Num("Y", 1f), scaleSec.Num("Z", 1f));
                    var script = sec.Sec("Script");
                    if (script != null)
                    {
                        foreach (var k in script.Keys)
                        {
                            if (script.Raw(k) is string sv) od.Vals[k] = CfgSection.ParseValue(sv, 0f);
                        }
                    }
                    var sounds = sec.Sec("Sounds");
                    if (sounds != null)
                    {
                        foreach (var k in sounds.Keys)
                        {
                            if (sounds.Raw(k) is string sv) od.Sounds[k] = sv;
                        }
                    }
                    var drops = sec.Sec("Drops");
                    if (drops != null)
                    {
                        foreach (var k in drops.Keys)
                        {
                            if (drops.Raw(k) is string sv) od.Drops[k] = CfgSection.ParseValue(sv, 0f);
                        }
                    }
                    gs.ObjectDefs[od.Name] = od;
                }
            }
            return gs;
        }

        public ObjectDef Obj(string name)
        {
            return ObjectDefs.TryGetValue(name, out var o) ? o : null;
        }

        public LevelDef Level(int index)
        {
            foreach (var l in Levels) if (l.Index == index) return l;
            return Levels.Count > 0 ? Levels[0] : new LevelDef { Index = index };
        }

        public DifficultyDef Difficulty(int index)
        {
            foreach (var d in Difficulties) if (d.Index == index) return d;
            return Difficulties.Count > 1 ? Difficulties[1] : new DifficultyDef();
        }

        /// <summary>Resolve a message key such as "hub/HubStart", "l4FindMortar" or "hi".</summary>
        public string Msg(string key)
        {
            if (string.IsNullOrEmpty(key) || key == "hi") return "";
            if (key.Contains('/'))
            {
                var v = Messages.PathStr(key);
                if (!string.IsNullOrEmpty(v)) return v;
            }
            var direct = Messages.Raw(key) as string;
            if (!string.IsNullOrEmpty(direct)) return direct;
            // menu/bay helpers: "menus/main/new" etc. work through the path branch above
            return "";
        }

        public string MenuText(params string[] path)
        {
            var s = Messages.Sec("menus");
            foreach (var p in path)
            {
                if (s == null) return p;
                s = s.Sec(p);
            }
            return s?.Str("_text") ?? "";
        }

        public string HudText(string key) => Messages.Sec("hud")?.Str(key, "") ?? "";
        public string GeneralText(string key) => Messages.Sec("general")?.Str(key, key) ?? key;

        /// <summary>Looks up any message path such as "menus/main/new" or "load/1to2" in messages.cfg.</summary>
        public string Text(string path, string def = "") => Messages.PathStr(path, def);

        /// <summary>Original control descriptions from the dark.cfg controlnames section.</summary>
        public string ControlName(string action) => Dark?.Sec("controlnames")?.Str(action, action) ?? action;

        /// <summary>The original world ambience block (/Sounds/World in orbit.cfg).</summary>
        public CfgSection SoundsWorld() => Orbit?.Sec("Sounds")?.Sec("World");

        /// <summary>
        /// Resolves orbit.cfg /loadscreen/&lt;from&gt;to&lt;to&gt;, then /loadscreen/&lt;to&gt;,
        /// then /loadscreen/default, exactly like TSCRIPTEDSEQUENCE.
        /// </summary>
        public LoadScreenDef LoadScreen(int from, int to)
        {
            var ls = Orbit?.Sec("loadscreen");
            string k1 = from.ToString(CultureInfo.InvariantCulture) + "to" + to.ToString(CultureInfo.InvariantCulture);
            string k2 = to.ToString(CultureInfo.InvariantCulture);
            CfgSection sec = ls?.Sec(k1);
            string key = k1;
            if (sec == null) { sec = ls?.Sec(k2); key = k2; }
            if (sec == null) { sec = ls?.Sec("default"); key = "default"; }
            var def = new LoadScreenDef { Key = key };
            if (sec == null) return def;
            string pic = sec.Str("pic", "art/load/1to1.wjp");
            def.Pic = System.IO.Path.ChangeExtension(pic.Replace('\\', '/'), null);
            var texts = sec.Sec("TXTS");
            if (texts != null)
            {
                foreach (var k in texts.Keys)
                {
                    string raw = texts.Raw(k) as string;
                    if (string.IsNullOrEmpty(raw)) continue;
                    var parts = k.Split('.');
                    if (parts.Length != 3) continue;
                    if (!int.TryParse(parts[0], out int x) || !int.TryParse(parts[1], out int y) || !int.TryParse(parts[2], out int w)) continue;
                    if (x < 0) x += 640;
                    if (y < 0) y += 480;
                    if (w < 0) w += 640;
                    string msg = Text(raw, "");
                    if (!string.IsNullOrEmpty(msg))
                        def.Texts.Add(new LoadTextDef { X = x, Y = y, Width = w, Text = msg });
                }
            }
            var dot = sec.Sec("dot");
            if (dot != null)
            {
                def.HasDot = true;
                def.X1 = dot.Num("x1", 0f); def.Y1 = dot.Num("y1", 0f);
                def.X2 = dot.Num("x2", 0f); def.Y2 = dot.Num("y2", 0f);
                if (def.X1 < 0) def.X1 += 640; if (def.Y1 < 0) def.Y1 += 480;
                if (def.X2 < 0) def.X2 += 640; if (def.Y2 < 0) def.Y2 += 480;
            }
            return def;
        }

        /// <summary>Sound path from orbit.cfg /Sounds, e.g. Sound("/Sounds/Effects/teleport").</summary>
        public string Sound(string path, string def = null)
        {
            var sounds = Orbit?.Sec("Sounds");
            if (sounds == null || string.IsNullOrEmpty(path)) return def ?? "";
            string p = path.Replace('\\', '/').TrimStart('/');
            if (p.StartsWith("Sounds/", StringComparison.OrdinalIgnoreCase)) p = p.Substring(7);
            string v = sounds.PathStr(p, "");
            return string.IsNullOrEmpty(v) ? (def ?? "") : v;
        }

        /// <summary>Original quit confirmation line set from messages.cfg menus/quit (idx 0..4, else def).</summary>
        public (string Q, string A0, string A1) QuitDialog(int idx)
        {
            var q = Messages.Path("menus/quit/" + (idx >= 0 && idx <= 4 ? idx.ToString(CultureInfo.InvariantCulture) : "def"));
            if (q == null) return ("Quit Dark Orbit?", "Yes", "No");
            return (q.Str("q", "Quit Dark Orbit?"), q.Str("a0", "Yes"), q.Str("a1", "No"));
        }
    }
}
