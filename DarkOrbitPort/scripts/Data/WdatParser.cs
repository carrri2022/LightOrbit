using System;
using System.Collections.Generic;
using System.Globalization;
using System.Text;

namespace DarkOrbitPort.Data
{
    /// <summary>
    /// Parser for the CSV style data files that ship inside the .wdat containers
    /// (items.dat, bayconfig.dat, baybmps.dat). Mirrors pStats.config_t CSV mode.
    /// </summary>
    public static class WdatParser
    {
        public static List<string> ParseCsvLine(string line)
        {
            var fields = new List<string>();
            var sb = new StringBuilder();
            bool inQuotes = false;
            for (int i = 0; i < line.Length; i++)
            {
                char c = line[i];
                if (inQuotes)
                {
                    if (c == '"')
                    {
                        if (i + 1 < line.Length && line[i + 1] == '"') { sb.Append('"'); i++; }
                        else inQuotes = false;
                    }
                    else sb.Append(c);
                }
                else if (c == '"') inQuotes = true;
                else if (c == ',') { fields.Add(sb.ToString()); sb.Clear(); }
                else if (c != '\r') sb.Append(c);
            }
            fields.Add(sb.ToString());
            return fields;
        }

        public static List<string[]> ParseCsv(string text)
        {
            var rows = new List<string[]>();
            if (text == null) return rows;
            foreach (var raw in text.Split('\n'))
            {
                var line = raw.TrimEnd('\r');
                if (line.Trim().Length == 0) continue;
                rows.Add(ParseCsvLine(line).ToArray());
            }
            return rows;
        }

        public static float F(string s, float def = 0f)
        {
            if (string.IsNullOrEmpty(s)) return def;
            return float.TryParse(s.Trim(), NumberStyles.Float, CultureInfo.InvariantCulture, out var v) ? v : def;
        }

        public static int I(string s, int def = 0)
        {
            if (string.IsNullOrEmpty(s)) return def;
            return int.TryParse(s.Trim(), NumberStyles.Integer, CultureInfo.InvariantCulture, out var v) ? v : def;
        }

        public static string S(string s)
        {
            if (string.IsNullOrEmpty(s)) return null;
            s = s.Trim();
            if (s.Length == 0 || s == "0") return null;
            return s;
        }
    }
}
