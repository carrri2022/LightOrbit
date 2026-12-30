using System;
using System.Collections.Generic;
using System.Globalization;
using System.Text;

namespace DarkOrbitPort.Data
{
    /// <summary>
    /// A node of a Dark Orbit .cfg script (orbit.cfg, objects.cfg, messages.cfg, dark.cfg).
    /// Each node maps keys to either a string value or a child section.
    /// Mirrors the original darkorbit.pStats Script class.
    /// </summary>
    public sealed class CfgSection
    {
        private readonly Dictionary<string, object> _map = new Dictionary<string, object>();
        private readonly List<string> _order = new List<string>();

        public IReadOnlyList<string> Keys => _order;

        public void Set(string key, object value)
        {
            if (!_map.ContainsKey(key)) _order.Add(key);
            _map[key] = value;
        }

        public bool Has(string key) => _map.ContainsKey(key);

        public object Raw(string key) => _map.TryGetValue(key, out var v) ? v : null;

        public CfgSection Sec(string key) => Raw(key) as CfgSection;

        public bool IsSection(string key) => Raw(key) is CfgSection;

        public string Str(string key, string def = null)
        {
            var v = Raw(key);
            return v is string s ? s : def;
        }

        public float Num(string key, float def = 0f) => ParseValue(Str(key), def);

        public int Int(string key, int def = 0) => (int)MathF.Round(ParseValue(Str(key), def));

        public List<float> NumList(string key) => ParseNumList(Str(key));

        /// <summary>Returns the numeric-keyed children (0, 1, 2, ...) in order.</summary>
        public List<CfgSection> SectionList()
        {
            var list = new List<CfgSection>();
            for (int i = 0; i < 512; i++)
            {
                var s = Sec(i.ToString(CultureInfo.InvariantCulture));
                if (s == null) break;
                list.Add(s);
            }
            return list;
        }

        /// <summary>Returns the string-keyed children in file order.</summary>
        public List<KeyValuePair<string, CfgSection>> ChildSections()
        {
            var list = new List<KeyValuePair<string, CfgSection>>();
            foreach (var k in _order)
            {
                if (_map[k] is CfgSection s) list.Add(new KeyValuePair<string, CfgSection>(k, s));
            }
            return list;
        }

        public CfgSection Path(string path)
        {
            if (string.IsNullOrEmpty(path)) return this;
            var cur = this;
            foreach (var part in path.Split('/'))
            {
                if (part.Length == 0) continue;
                cur = cur.Sec(part);
                if (cur == null) return null;
            }
            return cur;
        }

        public object PathRaw(string path)
        {
            if (string.IsNullOrEmpty(path)) return null;
            int idx = path.LastIndexOf('/');
            if (idx < 0) return Raw(path);
            var parent = Path(path.Substring(0, idx));
            return parent?.Raw(path.Substring(idx + 1));
        }

        public string PathStr(string path, string def = null) => PathRaw(path) as string ?? def;

        public float PathNum(string path, float def = 0f) => ParseValue(PathRaw(path) as string, def);

        public static float ParseValue(string s, float def = 0f)
        {
            if (string.IsNullOrEmpty(s)) return def;
            int idx = s.LastIndexOf(',');
            if (idx >= 0) s = s.Substring(idx + 1);
            s = s.Trim().Trim('"');
            if (float.TryParse(s, NumberStyles.Float, CultureInfo.InvariantCulture, out var v)) return v;
            // fall back to the first numeric token (e.g. "3, 70" read as a whole)
            var tok = s.Split(new[] { ' ', ',' }, StringSplitOptions.RemoveEmptyEntries);
            if (tok.Length > 0 && float.TryParse(tok[0], NumberStyles.Float, CultureInfo.InvariantCulture, out v)) return v;
            return def;
        }

        public static List<float> ParseNumList(string s)
        {
            var list = new List<float>();
            if (string.IsNullOrEmpty(s)) return list;
            foreach (var part in s.Split(','))
            {
                if (float.TryParse(part.Trim(), NumberStyles.Float, CultureInfo.InvariantCulture, out var v)) list.Add(v);
            }
            return list;
        }
    }

    public static class ConfigScript
    {
        public static CfgSection Parse(string text)
        {
            var root = new CfgSection();
            if (text == null) return root;
            var stack = new List<CfgSection> { root };
            int i = 0;
            int n = text.Length;

            void SkipWs()
            {
                while (i < n)
                {
                    char c = text[i];
                    if (c == ' ' || c == '\t' || c == '\r' || c == '\n') { i++; continue; }
                    if (c == '#')
                    {
                        while (i < n && text[i] != '\n') i++;
                        continue;
                    }
                    break;
                }
            }

            string ReadQuoted()
            {
                i++; // opening quote
                var sb = new StringBuilder();
                while (i < n && text[i] != '"')
                {
                    char c = text[i];
                    if (c == '\\' && i + 1 < n)
                    {
                        char nx = text[i + 1];
                        if (nx == 'n') { sb.Append('\n'); i += 2; continue; }
                        // Original message scripts use \p / \P for a paragraph break.
                        if (nx == 'p' || nx == 'P') { sb.Append("\n\n"); i += 2; continue; }
                        if (nx == 'r') { sb.Append('\r'); i += 2; continue; }
                        if (nx == 't') { sb.Append('\t'); i += 2; continue; }
                        sb.Append(nx);
                        i += 2;
                        continue;
                    }
                    sb.Append(c);
                    i++;
                }
                if (i < n) i++; // closing quote
                return sb.ToString();
            }

            string ReadBareKey()
            {
                int start = i;
                while (i < n)
                {
                    char c = text[i];
                    if (c == ' ' || c == '\t' || c == '\r' || c == '\n' || c == '{' || c == '}' || c == ';' || c == '=' || c == '#' || c == '"') break;
                    i++;
                }
                return text.Substring(start, i - start);
            }

            while (true)
            {
                SkipWs();
                if (i >= n) break;
                char c = text[i];
                if (c == '}')
                {
                    i++;
                    if (stack.Count > 1) stack.RemoveAt(stack.Count - 1);
                    continue;
                }
                if (c == '{')
                {
                    i++;
                    var sec = new CfgSection();
                    stack.Add(sec);
                    continue;
                }
                if (c == ';') { i++; continue; }

                string key = c == '"' ? ReadQuoted() : ReadBareKey();
                if (key.Length == 0) { i++; continue; }
                SkipWs();
                if (i < n && text[i] == '{')
                {
                    i++;
                    var sec = new CfgSection();
                    stack[stack.Count - 1].Set(key, sec);
                    stack.Add(sec);
                    continue;
                }
                if (i < n && text[i] == '=')
                {
                    i++;
                    SkipWs();
                    string val;
                    if (i < n && text[i] == '"')
                    {
                        val = ReadQuoted();
                        SkipWs();
                        if (i < n && text[i] == ';') i++;
                    }
                    else
                    {
                        int start = i;
                        while (i < n && text[i] != ';' && text[i] != '\n' && text[i] != '\r') i++;
                        val = text.Substring(start, i - start).Trim();
                        if (i < n && text[i] == ';') i++;
                    }
                    stack[stack.Count - 1].Set(key, val);
                    continue;
                }
                // bare token without '=' or '{' (a flag entry)
                stack[stack.Count - 1].Set(key, null);
            }
            return root;
        }
    }
}
