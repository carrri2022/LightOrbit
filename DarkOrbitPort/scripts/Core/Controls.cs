using System;
using System.Collections.Generic;
using Godot;
using DarkOrbitPort.Data;

namespace DarkOrbitPort.Core
{
    /// <summary>
    /// Key bindings loaded from dark.cfg (keys section). Supports keyboard keys and
    /// mouse buttons as binding tokens and exposes polled down/just-pressed states.
    /// </summary>
    public sealed class Controls
    {
        private readonly Dictionary<string, List<string>> _tokens = new Dictionary<string, List<string>>(StringComparer.OrdinalIgnoreCase);
        private readonly Dictionary<string, bool> _cur = new Dictionary<string, bool>(StringComparer.OrdinalIgnoreCase);
        private readonly Dictionary<string, bool> _prev = new Dictionary<string, bool>(StringComparer.OrdinalIgnoreCase);

        public const string Forward = "forward";
        public const string Backward = "backward";
        public const string StrafeLeft = "strafeleft";
        public const string StrafeRight = "straferight";
        public const string Fire = "fire";
        public const string SecondaryFire = "secondaryfire";
        public const string CycleWeapon = "cycleweap";
        public const string Toggle1 = "weaptoggle1";
        public const string Toggle2 = "weaptoggle2";
        public const string Toggle3 = "weaptoggle3";
        public const string Toggle4 = "weaptoggle4";
        public const string Pause = "pause";
        public const string ZoomIn = "camzoomin";
        public const string ZoomOut = "camzoomout";
        public const string Recenter = "camrecenter";
        public const string Menu = "menu";
        public const string AdvanceText = "advancetext";
        public const string FullScreen = "fullscreen";

        public static Controls Load(CfgSection dark)
        {
            var c = new Controls();
            var keys = dark?.Sec("keys");
            if (keys != null)
            {
                foreach (var token in keys.Keys)
                {
                    string action = keys.Str(token);
                    if (string.IsNullOrEmpty(action)) continue;
                    if (!c._tokens.TryGetValue(action, out var list))
                    {
                        list = new List<string>();
                        c._tokens[action] = list;
                    }
                    list.Add(token.ToLowerInvariant());
                }
            }
            // The 2001 config has "menu" commented out; keep a working default.
            if (!c._tokens.ContainsKey(Menu)) c._tokens[Menu] = new List<string> { "h", "escape" };
            if (!c._tokens.ContainsKey(FullScreen)) c._tokens[FullScreen] = new List<string> { "backslash", "f11" };
            return c;
        }

        public List<string> Tokens(string action)
        {
            return _tokens.TryGetValue(action, out var list) ? list : new List<string>();
        }

        private static Key? TokenToKey(string token)
        {
            switch (token)
            {
                case "space": return Key.Space;
                case "enter": return Key.Enter;
                case "up": return Key.Up;
                case "down": return Key.Down;
                case "left": return Key.Left;
                case "right": return Key.Right;
                case "backslash": return Key.Backslash;
                case "escape": return Key.Escape;
                case "f11": return Key.F11;
                case "`":
                case "~": return Key.Quoteleft;
                case "semicolon": return Key.Semicolon;
                case "equals": return Key.Equal;
                case "comma": return Key.Comma;
                case "period": return Key.Period;
                case "tab": return Key.Tab;
                default:
                    if (token.Length == 1)
                    {
                        char c = char.ToUpperInvariant(token[0]);
                        if ((c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9')) return (Key)(int)c;
                        if (c == ';') return Key.Semicolon;
                        if (c == '=') return Key.Equal;
                        if (c == ',') return Key.Comma;
                        if (c == '.') return Key.Period;
                    }
                    return null;
            }
        }

        private static MouseButton? TokenToMouse(string token)
        {
            switch (token)
            {
                case "mouse1": return MouseButton.Left;
                case "mouse2": return MouseButton.Right;
                case "mouse3": return MouseButton.Middle;
                default: return null;
            }
        }

        public bool Down(string action)
        {
            if (!_tokens.TryGetValue(action, out var list)) return false;
            foreach (var tok in list)
            {
                var key = TokenToKey(tok);
                if (key.HasValue && Input.IsKeyPressed(key.Value)) return true;
                var mb = TokenToMouse(tok);
                if (mb.HasValue && Input.IsMouseButtonPressed(mb.Value)) return true;
            }
            return false;
        }

        /// <summary>Sample all bound actions; call once per frame before reading JustPressed.</summary>
        public void Update()
        {
            foreach (var kv in _tokens)
            {
                bool now = Down(kv.Key);
                _prev[kv.Key] = _cur.TryGetValue(kv.Key, out var was) && was;
                _cur[kv.Key] = now;
            }
            // UI helper action that is not in dark.cfg
            bool uiNow = Input.IsMouseButtonPressed(MouseButton.Left);
            _prev["_ui_left"] = _cur.TryGetValue("_ui_left", out var uiWas) && uiWas;
            _cur["_ui_left"] = uiNow;
        }

        public bool IsDown(string action) => _cur.TryGetValue(action, out var v) && v;

        public bool JustPressed(string action)
        {
            bool now = _cur.TryGetValue(action, out var v) && v;
            bool was = _prev.TryGetValue(action, out var p) && p;
            return now && !was;
        }

        public bool UiLeftClicked => JustPressed("_ui_left");

        /// <summary>Short human readable label of the first binding of an action.</summary>
        public string Label(string action)
        {
            var list = Tokens(action);
            if (list.Count == 0) return "?";
            return list[0].ToUpperInvariant();
        }
    }
}
