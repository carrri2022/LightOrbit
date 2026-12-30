using System;
using System.Collections.Generic;
using System.Globalization;
using Godot;
using DarkOrbitPort.Data;

namespace DarkOrbitPort.Core
{
    public enum ControllerProfile { Gamepad = 0, FlightJoystick = 1 }

    public enum ActiveInputDevice { MouseAndKeyboard = 0, Joypad = 1 }

    /// <summary>One raw joystick binding: a button index or an axis index with a direction.</summary>
    public sealed class JoyBinding
    {
        public bool IsAxis;
        public int Index;
        public int Dir; // +1 or -1 for axis, 0 for button

        public JoyBinding() { }
        public JoyBinding(bool axis, int index, int dir) { IsAxis = axis; Index = index; Dir = dir; }

        public string Token => IsAxis
            ? "jaxis:" + Index.ToString(CultureInfo.InvariantCulture) + ":" + (Dir >= 0 ? "+" : "-")
            : "jbtn:" + Index.ToString(CultureInfo.InvariantCulture);

        public static JoyBinding Parse(string tok)
        {
            if (string.IsNullOrEmpty(tok)) return null;
            var p = tok.Split(':');
            if (p.Length >= 2 && p[0] == "jbtn" && int.TryParse(p[1], out int b))
                return new JoyBinding(false, b, 0);
            if (p.Length >= 3 && p[0] == "jaxis" && int.TryParse(p[1], out int a))
                return new JoyBinding(true, a, p[2] == "-" ? -1 : 1);
            return null;
        }
    }

    /// <summary>
    /// Key bindings loaded from dark.cfg (keys section) plus the standard gamepad and
    /// Logitech Extreme 3D Pro flight joystick profiles. Keyboard and mouse bindings are
    /// unchanged; joypad bindings and profile choices persist in user://savegame.json.
    /// </summary>
    public sealed partial class Controls : Node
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
        public const string CycleGun = "cyclegun";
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
        public const string UiUp = "uiup";
        public const string UiDown = "uidown";
        public const string UiLeft = "uileft";
        public const string UiRight = "uiright";
        public const string UiConfirm = "uiconfirm";
        public const string UiBack = "uiback";

        public ControllerProfile Profile { get; private set; } = ControllerProfile.Gamepad;
        public bool ProfileLocked { get; private set; }
        public bool VibrationEnabled { get; private set; } = true;
        // Controller stick sensitivity multiplier: default 0.75; range 0.25 - 1.50.
        public float Sensitivity { get; private set; } = 0.75f;
        public ActiveInputDevice ActiveDevice { get; private set; } = ActiveInputDevice.MouseAndKeyboard;
        public int DeviceIndex { get; private set; } = -1;
        public string DeviceName { get; private set; } = "";
        public bool IsJoypadActive => ActiveDevice == ActiveInputDevice.Joypad;
        public bool IsFlightProfile => Profile == ControllerProfile.FlightJoystick;
        public bool IsRebinding => !string.IsNullOrEmpty(_rebindAction);
        public string RebindAction => _rebindAction;
        private string _rebindAction = "";
        public event Action SettingsChanged;

        // Per profile joy bindings: [profile][action] -> list.
        private readonly Dictionary<string, List<JoyBinding>>[] _joyProfiles =
        {
            new Dictionary<string, List<JoyBinding>>(StringComparer.OrdinalIgnoreCase),
            new Dictionary<string, List<JoyBinding>>(StringComparer.OrdinalIgnoreCase),
        };

        private const int GamepadAxisCount = 8;
        private static JoyBinding Btn(int i) => new JoyBinding(false, i, 0);
        private static JoyBinding Ax(int i, int dir) => new JoyBinding(true, i, dir);

        public static Controls Load(CfgSection dark, SaveData settings = null)
        {
            var c = new Controls { Name = "Controls" };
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
            foreach (var a in new[] { UiUp, UiDown, UiLeft, UiRight, UiConfirm, UiBack, CycleGun })
                if (!c._tokens.ContainsKey(a)) c._tokens[a] = new List<string>();
            c.BuildDefaultJoyBindings();
            if (settings != null)
            {
                c.Profile = settings.ControllerProfile == (int)ControllerProfile.FlightJoystick
                    ? ControllerProfile.FlightJoystick : ControllerProfile.Gamepad;
                c.ProfileLocked = settings.ControllerProfileLocked;
                c.VibrationEnabled = settings.VibrationEnabled;
                c.Sensitivity = Mathf.Clamp(settings.ControllerSensitivity, 0.25f, 1.5f);
                c.ImportJoyBindings(settings.JoyBindings);
            }
            // Standard gamepad always fires with the analog triggers, even when an old
            // savegame.json contains the previous RB/LB bumper defaults.
            var gpDefaults = c._joyProfiles[(int)ControllerProfile.Gamepad];
            gpDefaults[Fire] = new List<JoyBinding> { Ax((int)JoyAxis.TriggerRight, 1) };
            gpDefaults[SecondaryFire] = new List<JoyBinding> { Ax((int)JoyAxis.TriggerLeft, 1) };
            // Ensure every action exists in _tokens so Update() samples joy-only actions
            // even when dark.cfg has no keyboard token for them (e.g. secondaryfire).
            foreach (var key in gpDefaults.Keys)
                if (!c._tokens.ContainsKey(key)) c._tokens[key] = new List<string>();
            foreach (var key in c._joyProfiles[(int)ControllerProfile.FlightJoystick].Keys)
                if (!c._tokens.ContainsKey(key)) c._tokens[key] = new List<string>();
            return c;
        }

        private void BuildDefaultJoyBindings()
        {
            // Profile 1: standard dual-stick gamepad (fallback for unknown pads).
            var gp = _joyProfiles[(int)ControllerProfile.Gamepad];
            gp[Fire] = new List<JoyBinding> { Ax((int)JoyAxis.TriggerRight, 1) };             // RT, threshold 0.20
            gp[SecondaryFire] = new List<JoyBinding> { Ax((int)JoyAxis.TriggerLeft, 1) };     // LT, threshold 0.20
            gp[CycleWeapon] = new List<JoyBinding> { Btn((int)JoyButton.Y) };                 // 3
            gp[CycleGun] = new List<JoyBinding> { Btn((int)JoyButton.X) };                    // 2
            gp[ZoomIn] = new List<JoyBinding> { Btn((int)JoyButton.DpadUp) };                 // 11
            gp[ZoomOut] = new List<JoyBinding> { Btn((int)JoyButton.DpadDown) };              // 12
            gp[Recenter] = new List<JoyBinding> { Btn((int)JoyButton.RightStick) };           // 8
            gp[Pause] = new List<JoyBinding> { Btn((int)JoyButton.Start) };                   // 6
            gp[AdvanceText] = new List<JoyBinding> { Btn((int)JoyButton.A) };                 // 0

            // Profile 2: Logitech Extreme 3D Pro flight stick (raw SDL indices).
            var fl = _joyProfiles[(int)ControllerProfile.FlightJoystick];
            fl[Fire] = new List<JoyBinding> { Btn(0) };                                       // trigger
            fl[SecondaryFire] = new List<JoyBinding> { Btn(1) };                              // thumb side
            fl[CycleWeapon] = new List<JoyBinding> { Btn(2) };                                // top button 2
            fl[AdvanceText] = new List<JoyBinding> { Btn(3) };                                // top button 3
            fl[CycleGun] = new List<JoyBinding> { Btn(4), Btn(5) };                            // top buttons 4/5
            fl[ZoomIn] = new List<JoyBinding> { Btn((int)JoyButton.DpadUp) };
            fl[ZoomOut] = new List<JoyBinding> { Btn((int)JoyButton.DpadDown) };
            fl[Pause] = new List<JoyBinding> { Btn(6), Btn(4) };                              // base buttons
            fl[Recenter] = new List<JoyBinding> { Btn(7) };                                   // base button 7

            // UI navigation: POV hat / D-pad plus stick directions for both profiles.
            foreach (var p in new[] { gp, fl })
            {
                p[UiUp] = new List<JoyBinding> { Btn((int)JoyButton.DpadUp), Ax((int)JoyAxis.LeftY, -1) };
                p[UiDown] = new List<JoyBinding> { Btn((int)JoyButton.DpadDown), Ax((int)JoyAxis.LeftY, 1) };
                p[UiLeft] = new List<JoyBinding> { Btn((int)JoyButton.DpadLeft), Ax((int)JoyAxis.LeftX, -1) };
                p[UiRight] = new List<JoyBinding> { Btn((int)JoyButton.DpadRight), Ax((int)JoyAxis.LeftX, 1) };
                p[UiConfirm] = new List<JoyBinding> { Btn(0) };
                p[UiBack] = new List<JoyBinding> { Btn(1) };
            }
        }

        public void ImportJoyBindings(Dictionary<string, string> saved)
        {
            if (saved == null) return;
            foreach (var kv in saved)
            {
                if (string.IsNullOrEmpty(kv.Key) || string.IsNullOrEmpty(kv.Value)) continue;
                int colon = kv.Key.IndexOf(':');
                if (colon <= 0 || !int.TryParse(kv.Key.Substring(0, colon), out int prof)) continue;
                if (prof < 0 || prof > 1) continue;
                string action = kv.Key.Substring(colon + 1);
                var list = new List<JoyBinding>();
                foreach (var part in kv.Value.Split(';', StringSplitOptions.RemoveEmptyEntries))
                {
                    var b = JoyBinding.Parse(part);
                    if (b != null) list.Add(b);
                }
                if (list.Count > 0) _joyProfiles[prof][action] = list;
            }
        }

        public Dictionary<string, string> ExportJoyBindings()
        {
            var d = new Dictionary<string, string>();
            for (int p = 0; p < 2; p++)
            {
                foreach (var kv in _joyProfiles[p])
                {
                    if (kv.Value == null || kv.Value.Count == 0) continue;
                    var parts = new List<string>();
                    foreach (var b in kv.Value) parts.Add(b.Token);
                    d[p + ":" + kv.Key] = string.Join(";", parts);
                }
            }
            return d;
        }

        public void SetProfile(ControllerProfile p, bool locked = true)
        {
            Profile = p;
            ProfileLocked = locked;
            SettingsChanged?.Invoke();
        }

        public void SetAutoProfile()
        {
            ProfileLocked = false;
            RefreshAutoProfile();
            SettingsChanged?.Invoke();
        }

        public string ProfileModeLabel => ProfileLocked
            ? (Profile == ControllerProfile.FlightJoystick ? "Flight Joystick" : "Gamepad")
            : "Auto (" + (Profile == ControllerProfile.FlightJoystick ? "Flight Joystick" : "Gamepad") + ")";

        public void SetVibration(bool on)
        {
            VibrationEnabled = on;
            SettingsChanged?.Invoke();
        }

        public void SetSensitivity(float value)
        {
            Sensitivity = Mathf.Clamp(value, 0.25f, 1.5f);
            SettingsChanged?.Invoke();
        }

        private void RefreshAutoProfile()
        {
            if (ProfileLocked) return;
            DetectDevice();
            if (DeviceIndex < 0) return;
            string low = (DeviceName ?? "").ToLowerInvariant();
            bool flight = low.Contains("extreme 3d") || low.Contains("logitech") || low.Contains("flight") || low.Contains("joystick");
            Profile = flight ? ControllerProfile.FlightJoystick : ControllerProfile.Gamepad;
        }

        private int _preferredDevice = -1;

        private void DetectDevice()
        {
            int found = -1;
            string nm = "";
            var pads = Input.GetConnectedJoypads();
            if (pads != null && pads.Count > 0)
            {
                found = pads[0];
                if (_preferredDevice >= 0)
                {
                    foreach (int p in pads)
                        if (p == _preferredDevice) { found = p; break; }
                }
                nm = Input.GetJoyName(found) ?? "";
            }
            DeviceIndex = found;
            DeviceName = nm;
        }

        /// <summary>All connected pad IDs, with the event device as fallback while polling.</summary>
        private int[] JoyPads()
        {
            var pads = Input.GetConnectedJoypads();
            if (pads != null && pads.Count > 0)
            {
                var arr = new int[pads.Count];
                for (int i = 0; i < pads.Count; i++) arr[i] = pads[i];
                return arr;
            }
            if (DeviceIndex >= 0) return new[] { DeviceIndex };
            return Array.Empty<int>();
        }

        private void PollJoypadActivity()
        {
            var pads = JoyPads();
            if (pads.Length == 0) return;
            foreach (int d in pads)
            {
                bool active = false;
                for (int b = 0; b < 24 && !active; b++)
                    if (Input.IsJoyButtonPressed(d, (JoyButton)b)) active = true;
                for (int a = 0; a < 12 && !active; a++)
                {
                    float v = Input.GetJoyAxis(d, (JoyAxis)a);
                    // Triggers rest at -1 on some pads; only a real pull (positive > deadzone) is activity.
                    if (a == (int)JoyAxis.TriggerLeft || a == (int)JoyAxis.TriggerRight)
                    {
                        if (v > 0.18f) active = true;
                    }
                    else if (MathF.Abs(v) > 0.18f) active = true;
                }
                if (active)
                {
                    ActiveDevice = ActiveInputDevice.Joypad;
                    DeviceIndex = d;
                    _preferredDevice = d;
                    DeviceName = Input.GetJoyName(d) ?? DeviceName;
                    break;
                }
            }
        }

        public override void _Input(InputEvent @event)
        {
            if (@event is InputEventJoypadButton jb)
            {
                ActiveDevice = ActiveInputDevice.Joypad;
                if (jb.Device >= 0) { _preferredDevice = jb.Device; DeviceIndex = jb.Device; }
                if (IsRebinding && jb.Pressed)
                {
                    CompleteRebind(new JoyBinding(false, (int)jb.ButtonIndex, 0));
                    GetViewport()?.SetInputAsHandled();
                }
            }
            else if (@event is InputEventJoypadMotion jm)
            {
                // Ignore tiny drift and triggers resting at -1: only a real push past the
                // deadzone activates the joypad, otherwise keyboard/mouse would be locked out.
                bool trigger = jm.Axis == JoyAxis.TriggerLeft || jm.Axis == JoyAxis.TriggerRight;
                bool pushed = trigger ? jm.AxisValue > 0.18f : MathF.Abs(jm.AxisValue) > 0.18f;
                if (pushed)
                {
                    ActiveDevice = ActiveInputDevice.Joypad;
                    if (jm.Device >= 0) { _preferredDevice = jm.Device; DeviceIndex = jm.Device; }
                    if (IsRebinding && MathF.Abs(jm.AxisValue) > 0.5f)
                    {
                        CompleteRebind(new JoyBinding(true, (int)jm.Axis, jm.AxisValue >= 0f ? 1 : -1));
                        GetViewport()?.SetInputAsHandled();
                    }
                }
            }
            else if (@event is InputEventKey || @event is InputEventMouseButton || @event is InputEventMouseMotion)
            {
                ActiveDevice = ActiveInputDevice.MouseAndKeyboard;
                if (IsRebinding && @event is InputEventKey k && k.Pressed && k.Keycode == Key.Escape)
                    CancelRebind();
            }
        }

        public void BeginRebind(string action)
        {
            _rebindAction = action ?? "";
        }

        public void CancelRebind()
        {
            _rebindAction = "";
        }

        private void CompleteRebind(JoyBinding b)
        {
            string a = _rebindAction;
            _rebindAction = "";
            if (string.IsNullOrEmpty(a)) return;
            _joyProfiles[(int)Profile][a] = new List<JoyBinding> { b };
            SettingsChanged?.Invoke();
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

        private bool JoyBindingDown(JoyBinding b)
        {
            if (b == null) return false;
            var pads = JoyPads();
            if (pads.Length == 0) return false;
            if (!b.IsAxis)
            {
                var btn = (JoyButton)b.Index;
                foreach (int d in pads)
                    if (Input.IsJoyButtonPressed(d, btn)) return true;
                return false;
            }
            var axis = (JoyAxis)b.Index;
            // Analog triggers use a light 0.20 threshold; sticks use 0.18 deadzone.
            float th = axis == JoyAxis.TriggerLeft || axis == JoyAxis.TriggerRight ? 0.20f : 0.40f;
            foreach (int d in pads)
            {
                float v = Input.GetJoyAxis(d, axis);
                if (b.Dir >= 0 ? v > th : v < -th) return true;
            }
            return false;
        }

        private bool JoyDown(string action)
        {
            if (!_joyProfiles[(int)Profile].TryGetValue(action, out var list)) return false;
            foreach (var b in list)
                if (JoyBindingDown(b)) return true;
            return false;
        }

        /// <summary>True only when a keyboard or mouse binding for the action is held (no joypad).</summary>
        public bool KeyDown(string action)
        {
            if (_tokens.TryGetValue(action, out var list))
            {
                foreach (var tok in list)
                {
                    var key = TokenToKey(tok);
                    if (key.HasValue && Input.IsKeyPressed(key.Value)) return true;
                    var mb = TokenToMouse(tok);
                    if (mb.HasValue && Input.IsMouseButtonPressed(mb.Value)) return true;
                }
            }
            return false;
        }

        public bool Down(string action) => KeyDown(action) || JoyDown(action);

        /// <summary>Sample all bound actions; call once per frame before reading JustPressed.</summary>
        public void Update()
        {
            DetectDevice();
            RefreshAutoProfile();
            PollJoypadActivity();
            var sampled = new HashSet<string>(_tokens.Keys, StringComparer.OrdinalIgnoreCase);
            foreach (var key in _joyProfiles[(int)Profile].Keys) sampled.Add(key);
            foreach (var key in sampled)
            {
                bool now = Down(key);
                _prev[key] = _cur.TryGetValue(key, out var was) && was;
                _cur[key] = now;
            }
            bool uiNow = Input.IsMouseButtonPressed(MouseButton.Left);
            _prev["_ui_left_mouse"] = _cur.TryGetValue("_ui_left_mouse", out var uiWas) && uiWas;
            _cur["_ui_left_mouse"] = uiNow;
        }

        public bool IsDown(string action) => _cur.TryGetValue(action, out var v) && v;

        public bool JustPressed(string action)
        {
            bool now = _cur.TryGetValue(action, out var v) && v;
            bool was = _prev.TryGetValue(action, out var p) && p;
            return now && !was;
        }

        public bool UiLeftClicked => JustPressed("_ui_left_mouse");
        public bool UiUpPressed => JustPressed(UiUp);
        public bool UiDownPressed => JustPressed(UiDown);
        public bool UiLeftPressed => JustPressed(UiLeft);
        public bool UiRightPressed => JustPressed(UiRight);
        public bool UiConfirmPressed => JustPressed(UiConfirm);
        public bool UiBackPressed => JustPressed(UiBack);

        // ------------------------------------------------------------------ analog axes

        public float RawAxis(JoyAxis axis)
        {
            var pads = JoyPads();
            if (pads.Length == 0) return 0f;
            // Prefer the active device, then fall back to any connected pad.
            int best = pads[0];
            float bestVal = 0f;
            foreach (int d in pads)
            {
                float v = Input.GetJoyAxis(d, axis);
                if (d == DeviceIndex || MathF.Abs(v) > MathF.Abs(bestVal)) { best = d; bestVal = v; }
            }
            if (best != DeviceIndex && bestVal != 0f) DeviceIndex = best;
            return bestVal;
        }

        public static float Dead(float v, float dz)
        {
            float a = MathF.Abs(v);
            if (a <= dz) return 0f;
            return MathF.Sign(v) * ((a - dz) / (1f - dz));
        }

        /// <summary>Responsive stick curve: 0.18 deadzone and a 1.4 power curve for fine aim.</summary>
        public static float StickCurve(float v)
        {
            float n = Dead(v, 0.18f);
            return Mathf.Sign(n) * Mathf.Pow(MathF.Abs(n), 1.4f);
        }

        /// <summary>Gamepad thrust/brake comes from Left Stick Y only; triggers are fire buttons.</summary>
        public float GamepadMoveAxis()
        {
            return Mathf.Clamp(-StickCurve(RawAxis(JoyAxis.LeftY)), -1f, 1f);
        }

        /// <summary>Gamepad left stick X strafe (used when the right stick is active).</summary>
        public float GamepadStrafeAxis()
        {
            return StickCurve(RawAxis(JoyAxis.LeftX));
        }

        public void GamepadTurnStick(out float x, out float y)
        {
            x = 0f; y = 0f;
            float rx = RawAxis(JoyAxis.RightX), ry = RawAxis(JoyAxis.RightY);
            float mag = MathF.Sqrt(rx * rx + ry * ry);
            if (mag <= 0.18f) return;
            float n = Mathf.Min(1f, (mag - 0.18f) / 0.82f);
            float curved = Mathf.Pow(n, 1.4f);
            x = rx / mag * curved;
            y = ry / mag * curved;
        }

        public float GamepadLeftX => StickCurve(RawAxis(JoyAxis.LeftX));
        public float GamepadLeftY => StickCurve(RawAxis(JoyAxis.LeftY));

        /// <summary>Flight stick main X axis: positive = stick right.</summary>
        public float FlightTurnAxis() => StickCurve(RawAxis(JoyAxis.LeftX));

        /// <summary>Flight stick main Y axis remapped so pushing forward (-Y) is +1 thrust.</summary>
        public float FlightMoveAxis() => -StickCurve(RawAxis(JoyAxis.LeftY));

        /// <summary>Flight stick twist rudder: positive = twist right = strafe right.</summary>
        public float FlightStrafeAxis() => StickCurve(RawAxis(JoyAxis.RightX));

        /// <summary>Base throttle slider remapped from [-1..1] to [1..0]; 0 when near centre.</summary>
        public float FlightThrottle()
        {
            if (DeviceIndex < 0) return -1f;
            float raw = RawAxis(JoyAxis.RightY);
            if (MathF.Abs(raw) < 0.15f) return -1f;
            return Mathf.Clamp((1f - raw) * 0.5f, 0f, 1f);
        }

        /// <summary>Short human readable label of the first binding of an action.</summary>
        public string Label(string action)
        {
            var list = Tokens(action);
            if (list.Count == 0) return "?";
            return list[0].ToUpperInvariant();
        }

        public List<string> Tokens(string action)
        {
            return _tokens.TryGetValue(action, out var list) ? list : new List<string>();
        }

        /// <summary>Human readable joypad binding for the active profile (for the Controls screen).</summary>
        public string JoyLabel(string action)
        {
            if (!_joyProfiles[(int)Profile].TryGetValue(action, out var list) || list.Count == 0) return "-";
            var parts = new List<string>();
            foreach (var b in list)
            {
                if (b.IsAxis)
                {
                    string axisName = (JoyAxis)b.Index switch
                    {
                        JoyAxis.LeftX => "LS X",
                        JoyAxis.LeftY => "LS Y",
                        JoyAxis.RightX => "RS X / TWIST",
                        JoyAxis.RightY => "RS Y / THROTTLE",
                        JoyAxis.TriggerLeft => "LT",
                        JoyAxis.TriggerRight => "RT",
                        _ => "AXIS " + b.Index,
                    };
                    parts.Add(axisName + (b.Dir >= 0 ? "+" : "-"));
                }
                else
                {
                    var jb = (JoyButton)b.Index;
                    string btnName = jb switch
                    {
                        JoyButton.A => "A/TRIG",
                        JoyButton.B => "B/SIDE",
                        JoyButton.X => "X",
                        JoyButton.Y => "Y",
                        JoyButton.Back => "BTN4",
                        JoyButton.Guide => "BTN5",
                        JoyButton.Start => "START",
                        JoyButton.LeftStick => "BTN7",
                        JoyButton.RightStick => "R3",
                        JoyButton.LeftShoulder => "LB",
                        JoyButton.RightShoulder => "RB",
                        JoyButton.DpadUp => "D-UP",
                        JoyButton.DpadDown => "D-DOWN",
                        JoyButton.DpadLeft => "D-LEFT",
                        JoyButton.DpadRight => "D-RIGHT",
                        _ => "BTN" + b.Index,
                    };
                    parts.Add(btnName);
                }
            }
            return string.Join(" / ", parts);
        }
    }
}
