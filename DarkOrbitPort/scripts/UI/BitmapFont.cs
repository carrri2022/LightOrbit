using System;
using System.Collections.Generic;
using Godot;
using DarkOrbitPort.Core;

namespace DarkOrbitPort.UI
{
    /// <summary>
    /// Original Dark Orbit bitmap fonts. Each font has an atlas texture in
    /// assets/textures and a glyph table in assets/data/cfg/&lt;name&gt;.cfg
    /// (decoded from the original .wcfg files; "medium" comes from TFONT.java).
    /// Glyphs are drawn directly as atlas regions, exactly like TFONT.RenderText.
    /// </summary>
    public sealed class BitmapFont
    {
        public readonly string Name;
        public readonly int Leading;
        public readonly Texture2D Atlas;

        private struct Glyph
        {
            public int X, Y, W, H;
        }

        private readonly Dictionary<char, Glyph> _glyphs = new Dictionary<char, Glyph>();
        private Glyph _space;

        private BitmapFont(string name, int leading, Texture2D atlas, Glyph space, Dictionary<char, Glyph> glyphs)
        {
            Name = name;
            Leading = leading;
            Atlas = atlas;
            _space = space;
            _glyphs = glyphs;
        }

        public static BitmapFont Load(string name)
        {
            string res = "res://assets/data/cfg/" + name + ".cfg";
            if (!FileAccess.FileExists(res)) return null;
            string[] lines = FileAccess.GetFileAsString(res).Replace("\r", "").Split('\n');
            string image = null;
            int leading = 11;
            Glyph space = new Glyph { X = 0, Y = 0, W = 5, H = 11 };
            var glyphs = new Dictionary<char, Glyph>();
            int mode = 0; // 0 none, 1 space, 2 cut
            int curX = 0, curY = 0, curW = 0, curH = 0, curX2 = 0, curY2 = 0;
            string curName = null;

            void Commit()
            {
                if (mode == 1)
                {
                    space = new Glyph { X = curX, Y = curY, W = Math.Max(0, curX2 - curX), H = Math.Max(0, curY2 - curY) };
                }
                else if (mode == 2 && curName != null)
                {
                    char ch = '\0';
                    if (curName.Length == 1) ch = curName[0];
                    else if (curName == "singlequote") ch = '\'';
                    else if (curName == "doublequote") ch = '"';
                    if (ch != '\0') glyphs[ch] = new Glyph { X = curX, Y = curY, W = curW, H = curH };
                }
                curName = null;
                curX = curY = curW = curH = curX2 = curY2 = 0;
                mode = 0;
            }

            foreach (var raw in lines)
            {
                string l = raw.Trim();
                if (l.Length == 0) continue;
                if (l.StartsWith("leading"))
                {
                    leading = ParseInt(l.Substring(l.IndexOf('=') + 1));
                }
                else if (l.StartsWith("image"))
                {
                    int a = l.IndexOf('"'), b = l.LastIndexOf('"');
                    if (a >= 0 && b > a) image = l.Substring(a + 1, b - a - 1);
                }
                else if (l == "space")
                {
                    mode = 1;
                }
                else if (l.StartsWith("cut"))
                {
                    mode = 2;
                }
                else if (l == "{" || l == "}")
                {
                    if (l == "}" && mode != 0) Commit();
                }
                else if (l.IndexOf('=') > 0 && mode != 0)
                {
                    string k = l.Substring(0, l.IndexOf('=')).Trim();
                    string v = l.Substring(l.IndexOf('=') + 1).Trim().TrimEnd(';').Trim();
                    bool numeric = int.TryParse(v, out int iv);
                    switch (k)
                    {
                        case "x1": curX = iv; break;
                        case "x2": curX2 = iv; break;
                        case "y1": curY = iv; break;
                        case "y2": curY2 = iv; break;
                        case "width": curW = iv; break;
                        case "height": curH = iv; break;
                        case "name":
                            if (!numeric)
                            {
                                int qa = v.IndexOf('"'), qb = v.LastIndexOf('"');
                                curName = qa >= 0 && qb > qa ? v.Substring(qa + 1, qb - qa - 1) : v;
                            }
                            break;
                    }
                }
            }
            Texture2D atlas = image != null ? Assets.Texture(Assets.StripExt(Assets.StripModelPrefix(image))) : null;
            return new BitmapFont(name, leading, atlas, space, glyphs);
        }

        private static int ParseInt(string s)
        {
            int i = 0;
            while (i < s.Length && !char.IsDigit(s[i]) && s[i] != '-') i++;
            int start = i;
            while (i < s.Length && char.IsDigit(s[i])) i++;
            return int.TryParse(s.Substring(start, i - start), out int v) ? v : 0;
        }

        private Glyph Get(char c)
        {
            if (c == ' ' || !_glyphs.TryGetValue(c, out var g)) return _space;
            return g;
        }

        public float LineAdvance(float scale = 1f) => Leading * scale;

        /// <summary>Width of one line in pixels at the given scale.</summary>
        public float Measure(string text, float scale = 1f)
        {
            if (string.IsNullOrEmpty(text)) return 0f;
            float w = 0f, best = 0f;
            foreach (char c in text)
            {
                if (c == '\n') { if (w > best) best = w; w = 0f; continue; }
                w += (Get(c).W + 1) * scale;
            }
            return Math.Max(w, best);
        }

        /// <summary>Draws text at pos (top-left of the first line). Returns the width of the widest line.</summary>
        public float Draw(CanvasItem c, Vector2 pos, string text, Color color, float scale = 1f)
        {
            if (c == null || string.IsNullOrEmpty(text)) return 0f;
            float x0 = pos.X, x = pos.X, y = pos.Y, best = 0f;
            foreach (char ch in text)
            {
                if (ch == '\n')
                {
                    if (x - x0 > best) best = x - x0;
                    x = x0;
                    y += LineAdvance(scale);
                    continue;
                }
                Glyph g = Get(ch);
                if (ch != ' ' && Atlas != null && g.W > 0 && g.H > 0)
                {
                    c.DrawTextureRectRegion(Atlas,
                        new Rect2(x, y, g.W * scale, g.H * scale),
                        new Rect2(g.X, g.Y, g.W, g.H),
                        color);
                }
                x += (g.W + 1) * scale;
            }
            return Math.Max(best, x - x0);
        }

        public void DrawRight(CanvasItem c, Vector2 pos, string text, Color color, float scale = 1f)
        {
            float w = Measure(text, scale);
            Draw(c, new Vector2(pos.X - w, pos.Y), text, color, scale);
        }

        public void DrawCentered(CanvasItem c, Vector2 pos, string text, Color color, float scale = 1f)
        {
            float w = Measure(text, scale);
            Draw(c, new Vector2(pos.X - w * 0.5f, pos.Y), text, color, scale);
        }

        public List<string> Wrap(string text, float maxWidth, float scale, int maxLines = 0)
        {
            var result = new List<string>();
            if (string.IsNullOrEmpty(text)) return result;
            float spaceW = (_space.W + 1) * scale;
            foreach (var para in text.Replace("\r", "").Split('\n'))
            {
                string cur = "";
                float curW = 0f;
                foreach (var word in para.Split(' '))
                {
                    float ww = Measure(word, scale);
                    if (cur.Length > 0 && curW + spaceW + ww > maxWidth)
                    {
                        result.Add(cur);
                        if (maxLines > 0 && result.Count >= maxLines) return result;
                        cur = word;
                        curW = ww;
                    }
                    else
                    {
                        if (cur.Length > 0) { cur += " "; curW += spaceW; }
                        cur += word;
                        curW += ww;
                    }
                }
                result.Add(cur);
                if (maxLines > 0 && result.Count >= maxLines) return result;
            }
            return result;
        }
    }

    /// <summary>Cache of the original bitmap fonts.</summary>
    public static class Fonts
    {
        private static readonly Dictionary<string, BitmapFont> _cache = new Dictionary<string, BitmapFont>();
        private static readonly HashSet<string> _missing = new HashSet<string>();

        public static BitmapFont Get(string name)
        {
            if (string.IsNullOrEmpty(name)) return null;
            if (_cache.TryGetValue(name, out var f)) return f;
            if (_missing.Contains(name)) return null;
            f = BitmapFont.Load(name);
            if (f == null) { _missing.Add(name); return null; }
            _cache[name] = f;
            return f;
        }

        public static BitmapFont Small => Get("10pt");
        public static BitmapFont Medium => Get("medium");
        public static BitmapFont Grey => Get("12ptgrey");
        public static BitmapFont Blue => Get("12ptblue");
        public static BitmapFont BigBlue => Get("18ptblue");
        public static BitmapFont BigGrey => Get("18ptgrey");
    }
}
