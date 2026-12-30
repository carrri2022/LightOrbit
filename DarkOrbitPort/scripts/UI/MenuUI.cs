using System;
using System.Collections.Generic;
using Godot;
using DarkOrbitPort.Core;
using DarkOrbitPort.Data;

namespace DarkOrbitPort.UI
{
    public enum MenuScreen { None, Title, Difficulty, Load, Pause, Controls, Victory, QuitConfirm }

    /// <summary>Title screen, difficulty select, load game, pause overlay, controls reference and victory screen.</summary>
    public sealed partial class MenuUI : Control
    {
        public GameManager Gm;
        public int DrawCount;
        public MenuScreen Screen = MenuScreen.None;
        private bool _fromPause;
        private string _toast = "";
        private float _toastTimer;
        private bool _deleteArmed;
        private string _hoverId = "";
        private string _frameHover = "";
        private string _quitQ = "Quit Dark Orbit?";
        private string _quitA0 = "Yes";
        private string _quitA1 = "No";
        private int _focus;
        private readonly List<(string Name, string Action)> _ctlActions = new List<(string, string)>();

        public bool IsRootPause => Screen == MenuScreen.Pause;

        public void Open(MenuScreen s)
        {
            Screen = s;
            _focus = 0;
            _toast = "";
            _toastTimer = 0f;
            _deleteArmed = false;
            _fromPause = false;
            _hoverId = "";
            _frameHover = "";
            if (s == MenuScreen.Controls && Gm != null && Gm.Controls != null) Gm.Controls.CancelRebind();
        }

        public void Close()
        {
            Screen = MenuScreen.None;
            _fromPause = false;
        }

        private void Say(string text, float sec = 2.5f)
        {
            _toast = text;
            _toastTimer = sec;
        }

        private string KeyLabel(string token)
        {
            if (string.IsNullOrEmpty(token)) return "?";
            return token.ToLowerInvariant() switch
            {
                "mouse1" => "LEFT MOUSE",
                "mouse2" => "RIGHT MOUSE",
                "mouse3" => "MIDDLE MOUSE",
                "space" => "SPACE",
                "enter" => "ENTER",
                "up" => "UP ARROW",
                "down" => "DOWN ARROW",
                "left" => "LEFT ARROW",
                "right" => "RIGHT ARROW",
                "backslash" => "BACKSLASH",
                "escape" => "ESC",
                _ => token.ToUpperInvariant(),
            };
        }

        private string BindingText(string action)
        {
            var list = Gm.Controls.Tokens(action);
            if (list.Count == 0) return "-";
            var parts = new List<string>();
            foreach (var t in list) parts.Add(KeyLabel(t));
            return string.Join("  /  ", parts);
        }

        private void FocusSound() => Gm.Audio.Play("sounds/bay/beep6", 0.32f, 0.02f);

        private void MoveFocus(int delta, int count)
        {
            if (count <= 0) return;
            _focus = ((_focus + delta) % count + count) % count;
            FocusSound();
        }

        private void EnsureCtlActions()
        {
            if (_ctlActions.Count > 0) return;
            var cn = Gm.Scripts;
            (string Name, string Action)[] rows =
            {
                (cn.ControlName(Controls.Forward), Controls.Forward),
                (cn.ControlName(Controls.Backward), Controls.Backward),
                (cn.ControlName(Controls.StrafeLeft), Controls.StrafeLeft),
                (cn.ControlName(Controls.StrafeRight), Controls.StrafeRight),
                (cn.ControlName(Controls.Fire), Controls.Fire),
                (cn.ControlName(Controls.SecondaryFire), Controls.SecondaryFire),
                (cn.ControlName(Controls.CycleWeapon), Controls.CycleWeapon),
                (cn.ControlName(Controls.Toggle1), Controls.Toggle1),
                (cn.ControlName(Controls.Toggle2), Controls.Toggle2),
                (cn.ControlName(Controls.Toggle3), Controls.Toggle3),
                (cn.ControlName(Controls.Toggle4), Controls.Toggle4),
                (cn.ControlName(Controls.ZoomIn), Controls.ZoomIn),
                (cn.ControlName(Controls.ZoomOut), Controls.ZoomOut),
                (cn.ControlName(Controls.Recenter), Controls.Recenter),
                (cn.ControlName(Controls.Pause), Controls.Pause),
                (cn.ControlName(Controls.AdvanceText), Controls.AdvanceText),
                (cn.ControlName(Controls.FullScreen), Controls.FullScreen),
            };
            foreach (var r in rows) _ctlActions.Add(r);
        }

        private int CtlRowCount { get { EnsureCtlActions(); return _ctlActions.Count + 3; } }

        private void UpdateControlsScreen(Vector2 s, Vector2 m, bool click, bool up, bool down, bool left, bool right, bool confirm, bool back)
        {
            var c = Gm.Controls;
            EnsureCtlActions();
            int n = _ctlActions.Count;
            int total = n + 4; // profile, sensitivity, vibration, actions..., back
            _focus = Mathf.Clamp(_focus, 0, total - 1);
            Rect2 panel = CtlPanel(s);
            float rowStart = panel.Position.Y + 176f;
            float rowH = Mathf.Clamp((panel.Size.Y - 188f) / Mathf.Max(1, n + 1), 20f, 26f);
            Rect2 sensRect = new Rect2(panel.Position.X + 18f, panel.Position.Y + 88f, panel.Size.X - 36f, 18f);

            int hitRow = -1;
            if (new Rect2(panel.Position.X + 16f, panel.Position.Y + 42f, panel.Size.X - 32f, 30f).HasPoint(m)) hitRow = 0;
            else if (sensRect.Grow(6f).HasPoint(m)) hitRow = 1;
            else if (new Rect2(panel.Position.X + 16f, panel.Position.Y + 112f, panel.Size.X - 32f, 30f).HasPoint(m)) hitRow = 2;
            else if (new Rect2(panel.Position.X + 16f, rowStart, panel.Size.X - 32f, rowH * n).HasPoint(m))
                hitRow = 3 + Mathf.Clamp((int)((m.Y - rowStart) / rowH), 0, n - 1);
            else if (BackRect(s).HasPoint(m)) hitRow = total - 1;
            if (hitRow >= 0 && hitRow != _focus) { _focus = hitRow; FocusSound(); }
            if (BackRect(s).HasPoint(m) && click) { click = false; back = true; }
            if (sensRect.Grow(6f).HasPoint(m) && click)
            {
                float t = Mathf.Clamp((m.X - sensRect.Position.X) / sensRect.Size.X, 0f, 1f);
                c.SetSensitivity(Mathf.Round((0.25f + t * 1.25f) * 100f) / 100f);
                click = false;
                return;
            }
            if (hitRow >= 0 && click && hitRow != 1) { click = false; confirm = true; }

            if (up) MoveFocus(-1, total);
            if (down) MoveFocus(1, total);
            bool cycle = left || right;
            if (_focus == 0)
            {
                if (cycle || confirm)
                {
                    // Auto -> Gamepad -> Flight Joystick -> Auto
                    if (!c.ProfileLocked) c.SetProfile(ControllerProfile.Gamepad, true);
                    else if (c.Profile == ControllerProfile.Gamepad) c.SetProfile(ControllerProfile.FlightJoystick, true);
                    else c.SetAutoProfile();
                    FocusSound();
                }
            }
            else if (_focus == 1)
            {
                if (cycle)
                {
                    c.SetSensitivity(Mathf.Clamp(Mathf.Round((c.Sensitivity + (right ? 0.05f : -0.05f)) * 100f) / 100f, 0.25f, 1.5f));
                    FocusSound();
                }
                confirm = false;
            }
            else if (_focus == 2)
            {
                if (cycle || confirm)
                {
                    c.SetVibration(!c.VibrationEnabled);
                    FocusSound();
                }
                confirm = false;
            }
            else if (_focus == total - 1)
            {
                if (confirm || back) { BackFromControls(); return; }
            }
            else if (_focus >= 3)
            {
                if (confirm)
                {
                    c.BeginRebind(_ctlActions[_focus - 3].Action);
                    Click();
                    return;
                }
            }
            if (back) BackFromControls();
        }

        private static Rect2 CtlPanel(Vector2 s)
        {
            float w = Mathf.Min(980f, s.X - 48f);
            float h = s.Y * 0.76f;
            return new Rect2(s.X * 0.5f - w * 0.5f, s.Y * 0.12f, w, h);
        }

        private void BackFromControls()
        {
            Click();
            Gm.Audio.Play("sounds/bay/menudown", 0.4f);
            bool fromPause = _fromPause;
            _fromPause = false;
            Open(fromPause ? MenuScreen.Pause : MenuScreen.Title);
        }

        public void UpdateMenu(float dt)
        {
            if (_toastTimer > 0f) _toastTimer -= dt;
            if (Screen == MenuScreen.None) return;
            Vector2 s = Size;
            Vector2 m = GetGlobalMousePosition();
            var ctl = Gm.Controls;
            bool click = ctl.UiLeftClicked;
            bool up = ctl.UiUpPressed, down = ctl.UiDownPressed, left = ctl.UiLeftPressed, right = ctl.UiRightPressed;
            bool confirm = ctl.UiConfirmPressed, back = ctl.UiBackPressed;
            _frameHover = "";

            if (ctl.IsRebinding)
            {
                if (click) ctl.CancelRebind();
                return;
            }

            switch (Screen)
            {
                case MenuScreen.Title:
                    for (int i = 0; i < 4; i++)
                    {
                        bool over = Rect(s, i).HasPoint(m);
                        Note("title" + i, over);
                        if (over) _focus = i;
                        if (over && click) { Click(); ActivateTitle(i); return; }
                    }
                    if (up) MoveFocus(-1, 4);
                    if (down) MoveFocus(1, 4);
                    if (confirm) { Click(); ActivateTitle(_focus); }
                    break;
                case MenuScreen.Difficulty:
                    for (int i = 0; i < 4; i++)
                    {
                        bool over = CardRect(s, i).HasPoint(m);
                        Note("diff" + i, over);
                        if (over) _focus = i;
                        if (over && click) { Click(); Gm.StartNewGame(i); return; }
                    }
                    if (left) MoveFocus(-1, 4);
                    if (right) MoveFocus(1, 4);
                    if (confirm) { Click(); Gm.StartNewGame(_focus); return; }
                    Note("diffback", BackRect(s).HasPoint(m));
                    if ((BackRect(s).HasPoint(m) && click) || back)
                    { Click(); Gm.Audio.Play("sounds/bay/menudown", 0.4f); Open(MenuScreen.Title); }
                    break;
                case MenuScreen.Load:
                    for (int i = 0; i < 3; i++)
                    {
                        bool over = Btn(s, i, 3).HasPoint(m);
                        Note("load" + i, over);
                        if (over) _focus = i;
                        if (over && click) { Click(); ActivateLoad(i); return; }
                    }
                    if (up) MoveFocus(-1, 3);
                    if (down) MoveFocus(1, 3);
                    if (confirm) { Click(); ActivateLoad(_focus); return; }
                    if (back) { Click(); Gm.Audio.Play("sounds/bay/menudown", 0.4f); Open(MenuScreen.Title); }
                    break;
                case MenuScreen.Pause:
                    for (int i = 0; i < 6; i++)
                    {
                        bool over = PauseBtn(s, i).HasPoint(m);
                        Note("pause" + i, over);
                        if (over) _focus = i;
                        if (over && click) { Click(); ActivatePause(i); return; }
                    }
                    for (int si = 0; si < 2; si++)
                    {
                        Rect2 sr = PauseSliderRect(s, si);
                        bool over = sr.HasPoint(m);
                        Note("pauseslider" + si, over);
                        if (over) _focus = 6 + si;
                        if (over && click)
                        {
                            float v = Mathf.Clamp((m.X - sr.Position.X) / sr.Size.X, 0f, 1f);
                            SetPauseSlider(si, v);
                            return;
                        }
                    }
                    if (up) MoveFocus(-1, 8);
                    if (down) MoveFocus(1, 8);
                    if ((left || right) && _focus >= 6)
                    {
                        float cur = _focus == 6 ? Gm.Audio.MusicVolume : Gm.Audio.SfxVolume;
                        SetPauseSlider(_focus - 6, Mathf.Clamp(Mathf.Round((cur + (right ? 0.1f : -0.1f)) * 10f) / 10f, 0f, 1f));
                        return;
                    }
                    if (confirm && _focus < 6) { Click(); ActivatePause(_focus); break; }
                    if (back) { Click(); Gm.ResumeFromPause(); return; }
                    break;
                case MenuScreen.Controls:
                    UpdateControlsScreen(s, m, click, up, down, left, right, confirm, back);
                    break;
                case MenuScreen.Victory:
                    for (int i = 0; i < 2; i++)
                    {
                        bool over = Btn(s, i, 2, 0.78f).HasPoint(m);
                        Note("vic" + i, over);
                        if (over) _focus = i;
                        if (over && click) { Click(); ActivateVictory(i); return; }
                    }
                    if (up) MoveFocus(-1, 2);
                    if (down) MoveFocus(1, 2);
                    if (confirm) { Click(); ActivateVictory(_focus); }
                    break;
                case MenuScreen.QuitConfirm:
                    Note("quityes", QuitYesRect(s).HasPoint(m));
                    Note("quitno", QuitNoRect(s).HasPoint(m));
                    if (QuitYesRect(s).HasPoint(m)) _focus = 0;
                    if (QuitNoRect(s).HasPoint(m)) _focus = 1;
                    if (QuitYesRect(s).HasPoint(m) && click) { Click(); Gm.QuitGame(); }
                    else if (QuitNoRect(s).HasPoint(m) && click) { Click(); Open(MenuScreen.Title); }
                    else if (left || right) MoveFocus(left ? -1 : 1, 2);
                    else if (confirm) { Click(); if (_focus == 0) Gm.QuitGame(); else Open(MenuScreen.Title); }
                    else if (back) { Click(); Open(MenuScreen.Title); }
                    break;
            }
            // Original cMenu.checkMouseOver: beep6 when the mouse moves onto a button.
            if (_frameHover != _hoverId)
            {
                _hoverId = _frameHover;
                if (_hoverId != "") FocusSound();
            }
        }

        private void ActivateTitle(int i)
        {
            if (i == 0) Open(MenuScreen.Difficulty);
            else if (i == 1) { if (SaveSystem.Exists()) Open(MenuScreen.Load); else Say("No saved game found."); }
            else if (i == 2) { _fromPause = false; Open(MenuScreen.Controls); }
            else OpenQuit();
        }

        private void ActivateLoad(int i)
        {
            if (i == 0)
            {
                if (SaveSystem.Exists() && !Gm.LoadGame()) Say("Load failed.");
            }
            else if (i == 1)
            {
                if (!_deleteArmed) { _deleteArmed = true; Say("Press again to delete the save file."); }
                else { SaveSystem.Delete(); _deleteArmed = false; Say("Save file deleted."); }
            }
            else { Gm.Audio.Play("sounds/bay/menudown", 0.4f); Open(MenuScreen.Title); }
        }

        private void ActivatePause(int i)
        {
            if (i == 0) { Gm.ResumeFromPause(); }
            else if (i == 1) Say(Gm.SaveFromPause() ? "Game saved." : "Save failed.");
            else if (i == 2) { if (SaveSystem.Exists()) Gm.LoadGame(); else Say("No saved game found."); }
            else if (i == 3) { Open(MenuScreen.Controls); _fromPause = true; }
            else if (i == 4) { Gm.RestartLevel(); }
            else if (i == 5) { Gm.QuitToTitle(); }
        }

        private void ActivateVictory(int i)
        {
            if (i == 0) Gm.QuitToTitle();
            else Gm.QuitGame();
        }

        private void Click()
        {
            // Original cMenu.LeftClick: sounds/bay/beep4.
            Gm.Audio.Play("sounds/bay/beep4", 0.45f, 0.03f);
        }

        private void Note(string id, bool over)
        {
            if (over) _frameHover = id;
        }

        private string T(string path, string def) => Gm.Scripts != null ? Gm.Scripts.Text(path, def) : def;

        private void OpenQuit()
        {
            int idx = (int)(GD.Randf() * 6f);
            var q = Gm.Scripts.QuitDialog(idx);
            _quitQ = q.Q;
            _quitA0 = q.A0;
            _quitA1 = q.A1;
            Screen = MenuScreen.QuitConfirm;
        }

        private static Rect2 QuitYesRect(Vector2 s) => new Rect2(s.X * 0.5f - 310f, s.Y * 0.56f, 300f, 78f);
        private static Rect2 QuitNoRect(Vector2 s) => new Rect2(s.X * 0.5f + 10f, s.Y * 0.56f, 300f, 78f);

        private static bool Hover(Vector2 m, Rect2 r) => r.HasPoint(m);

        private static Rect2 Rect(Vector2 s, int i) => new Rect2(s.X * 0.5f - 175f, s.Y * 0.46f + i * 62f, 350f, 50f);
        private static Rect2 CardRect(Vector2 s, int i)
        {
            float w = 262f, gap = 18f;
            float x0 = s.X * 0.5f - (4f * w + 3f * gap) * 0.5f;
            return new Rect2(x0 + i * (w + gap), s.Y * 0.3f, w, 286f);
        }
        private static Rect2 BackRect(Vector2 s) => new Rect2(s.X * 0.5f - 130f, s.Y - 76f, 260f, 46f);
        private static Rect2 Btn(Vector2 s, int i, int count, float yFrac = 0.66f)
        {
            float total = count * 54f + (count - 1) * 14f;
            float y0 = s.Y * yFrac - total * 0.5f + 60f;
            return new Rect2(s.X * 0.5f - 170f, y0 + i * 68f, 340f, 54f);
        }
        private static Rect2 PauseBtn(Vector2 s, int i)
        {
            float h = 590f;
            float y0 = s.Y * 0.5f - h * 0.5f + 78f;
            return new Rect2(s.X * 0.5f - 175f, y0 + i * 52f, 350f, 42f);
        }

        private static Rect2 PauseSliderRect(Vector2 s, int i)
        {
            float h = 590f;
            float y0 = s.Y * 0.5f - h * 0.5f + 408f + i * 62f;
            return new Rect2(s.X * 0.5f - 175f, y0 + 22f, 350f, 16f);
        }

        private void SetPauseSlider(int index, float value)
        {
            float music = Gm.Audio.MusicVolume, sfx = Gm.Audio.SfxVolume;
            if (index == 0) music = value; else sfx = value;
            Gm.SetAudioVolumes(music, sfx);
            Gm.Audio.Play("sounds/bay/beep6", 0.35f, 0.02f);
        }

        private void DrawBackdrop(Vector2 s, float tint = 0.55f)
        {
            DrawRect(new Rect2(Vector2.Zero, s), new Color(0.02f, 0.035f, 0.08f), true);
            var splash = Assets.Texture("art/menu/dosplash");
            if (splash != null)
            {
                Rect2 fit = Ui.FitRect(splash, new Rect2(0f, 0f, s.X, s.Y));
                // cover the screen by scaling the fitted rect up to fill width or height
                float scale = Mathf.Max(s.X / fit.Size.X, s.Y / fit.Size.Y);
                Rect2 cover = new Rect2(s.X * 0.5f - fit.Size.X * scale * 0.5f, s.Y * 0.5f - fit.Size.Y * scale * 0.5f, fit.Size.X * scale, fit.Size.Y * scale);
                DrawTextureRect(splash, cover, false, new Color(1f, 1f, 1f, 1f));
            }
            DrawRect(new Rect2(Vector2.Zero, s), new Color(0.01f, 0.02f, 0.06f, tint), true);
        }

        public override void _Draw()
        {
            DrawCount++;
            if (Gm == null || Screen == MenuScreen.None) return;
            Vector2 s = Size;
            Vector2 m = GetGlobalMousePosition();
            switch (Screen)
            {
                case MenuScreen.Title: DrawTitle(s, m); break;
                case MenuScreen.Difficulty: DrawDifficulty(s, m); break;
                case MenuScreen.Load: DrawLoad(s, m); break;
                case MenuScreen.Pause: DrawPause(s, m); break;
                case MenuScreen.Controls: DrawControls(s, m); break;
                case MenuScreen.Victory: DrawVictory(s, m); break;
                case MenuScreen.QuitConfirm: DrawQuitConfirm(s, m); break;
            }
            if (_toastTimer > 0f && !string.IsNullOrEmpty(_toast))
            {
                float a = Mathf.Clamp(_toastTimer * 2f, 0f, 1f);
                Vector2 size = Ui.Measure(_toast, 18);
                float w = size.X + 40f;
                Rect2 tr = new Rect2(s.X * 0.5f - w * 0.5f, s.Y - 132f, w, 36f);
                Ui.Panel(this, tr, new Color(0.03f, 0.06f, 0.12f, 0.9f * a), new Color(0.5f, 0.8f, 1f, 0.8f * a), 1.5f);
                Ui.Text(this, new Vector2(tr.Position.X, tr.Position.Y + 25f), _toast, 18, new Color(1f, 0.95f, 0.7f, a), HorizontalAlignment.Center, tr.Size.X);
            }
            Ui.Cursor(this, m);
        }

        private void DrawTitle(Vector2 s, Vector2 m)
        {
            DrawBackdrop(s, 0.45f);
            // title
            Ui.TextShadow(this, new Vector2(0f, s.Y * 0.21f), "DARK ORBIT", 92, new Color(1f, 0.86f, 0.45f), HorizontalAlignment.Center, s.X);
            Ui.TextShadow(this, new Vector2(0f, s.Y * 0.21f + 38f), "REMASTERED  -  GODOT 4 EDITION", 20, new Color(0.7f, 0.86f, 1f), HorizontalAlignment.Center, s.X);
            Ui.TextShadow(this, new Vector2(0f, s.Y * 0.21f + 68f), "Malidium is waiting, pilot.", 16, new Color(0.85f, 0.9f, 0.98f, 0.85f), HorizontalAlignment.Center, s.X);

            string[] labels =
            {
                T("menus/main/new", "New"), T("menus/main/load", "Load"),
                T("menus/main/controls", "Controls"), T("menus/main/quit", "Quit"),
            };
            bool hasSave = SaveSystem.Exists();
            for (int i = 0; i < 4; i++)
            {
                Rect2 r = Rect(s, i);
                bool enabled = i != 1 || hasSave;
                Ui.Button(this, r, labels[i], Hover(m, r) || _focus == i, enabled, i == 0, 22);
            }
            string info = hasSave ? "A save file exists on this computer." : "No saved game yet. New Game starts at Level 1: Awakenings.";
            Ui.Text(this, new Vector2(0f, s.Y - 74f), info, 15, new Color(0.75f, 0.82f, 0.94f), HorizontalAlignment.Center, s.X);
            Ui.Text(this, new Vector2(0f, s.Y - 46f), "A standalone fan preservation port of WildTangent's Dark Orbit (2001).  Original assets are read from the localver extraction.", 12, new Color(0.6f, 0.68f, 0.8f, 0.8f), HorizontalAlignment.Center, s.X);
            Ui.Text(this, new Vector2(0f, s.Y - 26f), "Click with the mouse to select.", 12, new Color(0.55f, 0.62f, 0.75f, 0.75f), HorizontalAlignment.Center, s.X);
        }

        private void DrawDifficulty(Vector2 s, Vector2 m)
        {
            DrawBackdrop(s, 0.7f);
            Ui.TextShadow(this, new Vector2(0f, s.Y * 0.16f), T("menus/main/diff", "Select a difficulty level:"), 48, new Color(1f, 0.86f, 0.45f), HorizontalAlignment.Center, s.X);
            Ui.Text(this, new Vector2(0f, s.Y * 0.16f + 36f), "Difficulty scales enemy hull, enemy damage and Malidium resources. You can change it only by starting a new game.", 16, new Color(0.75f, 0.85f, 0.98f), HorizontalAlignment.Center, s.X);
            string[] blurb =
            {
                "A relaxed tour of the sector. Recommended for the first flight.",
                "The intended Dark Orbit experience from 2001.",
                "Tough enemies with better resource drops. Stay alert.",
                "Very dangerous. Enemies hit three times harder. Experts only.",
            };
            for (int i = 0; i < 4; i++)
            {
                var d = Gm.Scripts.Difficulty(i);
                Rect2 r = CardRect(s, i);
                bool hov = Hover(m, r) || _focus == i;
                Color fill = hov ? new Color(0.1f, 0.24f, 0.4f, 0.96f) : new Color(0.04f, 0.09f, 0.17f, 0.9f);
                Ui.Panel(this, r, fill, hov ? new Color(0.7f, 0.92f, 1f) : new Color(0.3f, 0.48f, 0.68f), hov ? 2.5f : 1.5f);
                Ui.Text(this, new Vector2(r.Position.X, r.Position.Y + 44f), d.Name.ToUpperInvariant(), 30, i == 1 ? new Color(1f, 0.86f, 0.45f) : Colors.White, HorizontalAlignment.Center, r.Size.X);
                Ui.Text(this, new Vector2(r.Position.X, r.Position.Y + 70f), i == 1 ? "STANDARD" : "SCALED", 12, new Color(0.6f, 0.75f, 0.9f), HorizontalAlignment.Center, r.Size.X);
                float y = r.Position.Y + 108f;
                Ui.Text(this, new Vector2(r.Position.X + 18f, y), "Enemy hull", 15, new Color(0.75f, 0.82f, 0.94f)); Ui.Text(this, new Vector2(r.Position.X, y), "x" + d.HpScaler.ToString("0.##"), 15, Colors.White, HorizontalAlignment.Right, r.Size.X - 18f);
                y += 26f;
                Ui.Text(this, new Vector2(r.Position.X + 18f, y), "Enemy damage", 15, new Color(0.75f, 0.82f, 0.94f)); Ui.Text(this, new Vector2(r.Position.X, y), "x" + d.DmgScaler.ToString("0.##"), 15, Colors.White, HorizontalAlignment.Right, r.Size.X - 18f);
                y += 26f;
                Ui.Text(this, new Vector2(r.Position.X + 18f, y), "Resources", 15, new Color(0.75f, 0.82f, 0.94f)); Ui.Text(this, new Vector2(r.Position.X, y), "x" + d.ResScaler.ToString("0.##"), 15, Colors.White, HorizontalAlignment.Right, r.Size.X - 18f);
                y += 40f;
                Ui.Panel(this, new Rect2(r.Position.X + 16f, y - 18f, r.Size.X - 32f, 1.5f), new Color(0.4f, 0.55f, 0.75f, 0.5f), Colors.Transparent, 0f);
                Ui.Wrapped(this, new Vector2(r.Position.X + 18f, y + 10f), r.Size.X - 36f, blurb[i], 14, new Color(0.78f, 0.84f, 0.94f));
                Ui.Text(this, new Vector2(r.Position.X, r.Position.Y + r.Size.Y - 18f), "CLICK TO START", 14, hov ? new Color(1f, 0.9f, 0.5f) : new Color(0.55f, 0.7f, 0.88f), HorizontalAlignment.Center, r.Size.X);
            }
            Ui.Button(this, BackRect(s), "BACK", Hover(m, BackRect(s)), true, false, 20);
        }

        private void DrawLoad(Vector2 s, Vector2 m)
        {
            DrawBackdrop(s, 0.72f);
            Ui.TextShadow(this, new Vector2(0f, s.Y * 0.17f), "LOAD GAME", 54, new Color(1f, 0.86f, 0.45f), HorizontalAlignment.Center, s.X);
            var d = SaveSystem.Load();
            if (d == null)
            {
                Ui.Text(this, new Vector2(0f, s.Y * 0.42f), "No saved game found in user://savegame.json.", 24, new Color(0.85f, 0.9f, 1f), HorizontalAlignment.Center, s.X);
            }
            else
            {
                float w = 640f;
                Rect2 panel = new Rect2(s.X * 0.5f - w * 0.5f, s.Y * 0.25f, w, 250f);
                Ui.Panel(this, panel, new Color(0.04f, 0.08f, 0.16f, 0.92f), new Color(0.45f, 0.65f, 0.9f, 0.85f), 2f);
                var lvl = Gm.Scripts.Level(d.LevelIndex);
                var diff = Gm.Scripts.Difficulty(d.Difficulty);
                string hull = Gm.Items.Get(d.HullId)?.Name ?? "Unknown hull";
                float y = panel.Position.Y + 38f;
                void Row(string k, string v)
                {
                    Ui.Text(this, new Vector2(panel.Position.X + 28f, y), k, 17, new Color(0.7f, 0.8f, 0.94f));
                    Ui.Text(this, new Vector2(panel.Position.X + 28f, y), v, 18, Colors.White, HorizontalAlignment.Right, w - 56f);
                    y += 30f;
                }
                Row("Level", d.LevelIndex + "  -  " + lvl.Name);
                Row("Difficulty", diff.Name);
                Row("Ship", hull);
                Row("Malidium bank", d.Stash.ToString());
                Row("Kills / Deaths", d.TotalKills + " / " + d.Deaths);
                Row("Time played", Ui.FormatTime(d.TimePlayed));
                Row("Saved at", string.IsNullOrEmpty(d.SavedAt) ? "unknown" : d.SavedAt);
            }
            string[] labels = { "LOAD", _deleteArmed ? "CONFIRM DELETE" : "DELETE SAVE", "BACK" };
            bool has = d != null;
            for (int i = 0; i < 3; i++)
            {
                Rect2 r = Btn(s, i, 3, 0.66f);
                Ui.Button(this, r, labels[i], Hover(m, r) || _focus == i, i == 0 ? has : true, i == 0, 20);
            }
        }

        private void DrawPause(Vector2 s, Vector2 m)
        {
            DrawRect(new Rect2(Vector2.Zero, s), new Color(0f, 0.01f, 0.04f, 0.62f), true);
            float w = 450f, h = 590f;
            Rect2 panel = new Rect2(s.X * 0.5f - w * 0.5f, s.Y * 0.5f - h * 0.5f, w, h);
            Ui.Panel(this, panel, new Color(0.03f, 0.06f, 0.13f, 0.96f), new Color(0.5f, 0.72f, 0.98f, 0.9f), 2f);
            Ui.TextShadow(this, new Vector2(panel.Position.X, panel.Position.Y + 48f), "PAUSED", 36, new Color(1f, 0.86f, 0.45f), HorizontalAlignment.Center, w);
            string[] labels =
            {
                T("menus/main/resume", "Resume"), T("menus/main/save", "Save"), T("menus/main/load", "Load"),
                T("menus/main/controls", "Controls"), "Restart Level", "Quit to Title",
            };
            bool hasSave = SaveSystem.Exists();
            for (int i = 0; i < 6; i++)
            {
                Rect2 r = PauseBtn(s, i);
                bool enabled = i != 2 || hasSave;
                Ui.Button(this, r, labels[i], Hover(m, r) || _focus == i, enabled, i == 0, 19);
            }
            string[] sliders = { "MUSIC VOLUME", "SFX VOLUME" };
            float[] vals = { Gm.Audio.MusicVolume, Gm.Audio.SfxVolume };
            for (int si = 0; si < 2; si++)
            {
                Rect2 sr = PauseSliderRect(s, si);
                bool hov = sr.Grow(6f).HasPoint(m) || _focus == 6 + si;
                Ui.Text(this, new Vector2(panel.Position.X + 55f, sr.Position.Y - 9f), sliders[si], 15, hov ? new Color(1f, 0.88f, 0.5f) : new Color(0.78f, 0.86f, 0.98f));
                Ui.Text(this, new Vector2(panel.Position.X + 50f, sr.Position.Y - 9f), Mathf.RoundToInt(vals[si] * 100f) + "%", 15, hov ? new Color(1f, 0.88f, 0.5f) : new Color(0.78f, 0.86f, 0.98f), HorizontalAlignment.Right, w - 100f);
                Ui.Panel(this, sr, new Color(0.1f, 0.15f, 0.24f, 0.95f), hov ? new Color(0.7f, 0.9f, 1f) : new Color(0.35f, 0.5f, 0.7f, 0.8f), 1.5f);
                float fill = Mathf.Clamp(vals[si], 0f, 1f) * sr.Size.X;
                if (fill > 1f) DrawRect(new Rect2(sr.Position.X, sr.Position.Y, fill, sr.Size.Y), new Color(0.42f, 0.72f, 1f, 0.9f), true);
                float kx = sr.Position.X + fill;
                DrawRect(new Rect2(kx - 4f, sr.Position.Y - 5f, 8f, sr.Size.Y + 10f), hov ? Colors.White : new Color(0.8f, 0.9f, 1f), true);
            }
            // Original hud.setPausedMessage: paused1 + pause key + paused2 (messages.cfg /hud).
            string p1 = Gm.Scripts.HudText("paused1"); if (string.IsNullOrEmpty(p1)) p1 = "-PAUSED- Press ";
            string p2 = Gm.Scripts.HudText("paused2"); if (string.IsNullOrEmpty(p2)) p2 = " to resume";
            Ui.Text(this, new Vector2(panel.Position.X, panel.Position.Y + h - 14f), p1 + Gm.Controls.Label(Controls.Pause) + p2, 14, new Color(0.75f, 0.84f, 0.96f), HorizontalAlignment.Center, w);
        }

        private string KeyShort(string action)
        {
            var list = Gm.Controls.Tokens(action);
            if (list.Count == 0) return "-";
            string s = KeyLabel(list[0]);
            if (list.Count > 1) s += " +" + (list.Count - 1);
            return s;
        }

        private void DrawControls(Vector2 s, Vector2 m)
        {
            DrawBackdrop(s, 0.82f);
            Ui.TextShadow(this, new Vector2(0f, s.Y * 0.095f), "CONTROLS", 42, new Color(1f, 0.86f, 0.45f), HorizontalAlignment.Center, s.X);
            var c = Gm.Controls;
            EnsureCtlActions();
            int n = _ctlActions.Count;
            int total = n + 3;
            float w = Mathf.Min(980f, s.X - 48f);
            Rect2 panel = CtlPanel(s);
            Ui.Panel(this, panel, new Color(0.04f, 0.08f, 0.16f, 0.94f), new Color(0.4f, 0.6f, 0.85f, 0.85f), 2f);

            float x0 = panel.Position.X + 18f;
            float rw = panel.Size.X - 36f;
            Ui.Text(this, new Vector2(x0, panel.Position.Y + 26f), "INPUT SETTINGS", 16, new Color(0.6f, 0.8f, 1f));
            string devText = (c.IsJoypadActive ? "Joypad: " : "Keyboard / Mouse") + (string.IsNullOrEmpty(c.DeviceName) ? "" : " - " + c.DeviceName);
            Ui.Text(this, new Vector2(x0, panel.Position.Y + 26f), $"Device: {devText}", 13, new Color(0.65f, 0.78f, 0.9f), HorizontalAlignment.Right, rw);

            // Row 0: controller profile (Auto -> Gamepad -> Flight Joystick).
            bool f0 = _focus == 0;
            Ui.Panel(this, new Rect2(x0 - 6f, panel.Position.Y + 42f, rw + 12f, 28f), f0 ? new Color(0.12f, 0.25f, 0.42f, 0.95f) : Colors.Transparent, f0 ? new Color(0.65f, 0.88f, 1f) : Colors.Transparent, 1.5f);
            Ui.Text(this, new Vector2(x0, panel.Position.Y + 61f), "CONTROLLER PROFILE", 15, new Color(0.82f, 0.9f, 1f));
            Ui.Text(this, new Vector2(x0, panel.Position.Y + 61f), c.ProfileModeLabel + "   [LEFT / RIGHT]", 15, new Color(1f, 0.88f, 0.5f), HorizontalAlignment.Right, rw);

            // Row 1: controller sensitivity slider (0.25 - 1.50, default 0.75).
            bool fs = _focus == 1;
            Ui.Panel(this, new Rect2(x0 - 6f, panel.Position.Y + 74f, rw + 12f, 34f), fs ? new Color(0.12f, 0.25f, 0.42f, 0.95f) : Colors.Transparent, fs ? new Color(0.65f, 0.88f, 1f) : Colors.Transparent, 1.5f);
            Ui.Text(this, new Vector2(x0, panel.Position.Y + 88f), "CONTROLLER SENSITIVITY", 15, new Color(0.82f, 0.9f, 1f));
            Ui.Text(this, new Vector2(x0, panel.Position.Y + 88f), c.Sensitivity.ToString("0.00") + "   [LEFT / RIGHT]", 15, new Color(1f, 0.88f, 0.5f), HorizontalAlignment.Right, rw);
            var sr = new Rect2(x0, panel.Position.Y + 94f, rw, 8f);
            Ui.Panel(this, sr, new Color(0.1f, 0.15f, 0.24f, 0.95f), new Color(0.35f, 0.5f, 0.7f, 0.8f), 1f);
            float sfill = Mathf.Clamp((c.Sensitivity - 0.25f) / 1.25f, 0f, 1f) * sr.Size.X;
            if (sfill > 1f) DrawRect(new Rect2(sr.Position.X, sr.Position.Y, sfill, sr.Size.Y), new Color(0.42f, 0.72f, 1f, 0.9f), true);

            // Row 2: vibration toggle.
            bool f1 = _focus == 2;
            Ui.Panel(this, new Rect2(x0 - 6f, panel.Position.Y + 112f, rw + 12f, 28f), f1 ? new Color(0.12f, 0.25f, 0.42f, 0.95f) : Colors.Transparent, f1 ? new Color(0.65f, 0.88f, 1f) : Colors.Transparent, 1.5f);
            Ui.Text(this, new Vector2(x0, panel.Position.Y + 131f), "VIBRATION / RUMBLE", 15, new Color(0.82f, 0.9f, 1f));
            Ui.Text(this, new Vector2(x0, panel.Position.Y + 131f), (c.VibrationEnabled ? "ON" : "OFF") + "   [LEFT / RIGHT / A]", 15, new Color(1f, 0.88f, 0.5f), HorizontalAlignment.Right, rw);

            // Divider and column headers sit clearly below the selector rows (no overlap).
            float rowStart = panel.Position.Y + 176f;
            float rowH = Mathf.Clamp((panel.Size.Y - 188f) / Mathf.Max(1, n + 1), 20f, 26f);
            Ui.Panel(this, new Rect2(x0, rowStart - 22f, rw, 1.5f), new Color(0.4f, 0.55f, 0.75f, 0.55f), Colors.Transparent, 0f);
            // Fixed columns with short labels prevent text overrun.
            float colAction = x0;
            float colKey = panel.Position.X + panel.Size.X * 0.43f;
            float colJoy = panel.Position.X + panel.Size.X * 0.64f;
            float colWJoy = panel.Position.X + panel.Size.X - 16f - colJoy;
            Ui.Text(this, new Vector2(colKey, rowStart - 10f), "KEYBOARD / MOUSE", 12, new Color(0.55f, 0.68f, 0.82f));
            Ui.Text(this, new Vector2(colJoy, rowStart - 10f), "GAMEPAD / JOYSTICK  (A = REBIND)", 12, new Color(0.55f, 0.68f, 0.82f));
            for (int i = 0; i < n; i++)
            {
                string action = _ctlActions[i].Action;
                bool f = _focus == 3 + i;
                float ry = rowStart + i * rowH;
                if (f)
                    Ui.Panel(this, new Rect2(x0 - 6f, ry, rw + 12f, rowH), new Color(0.12f, 0.25f, 0.42f, 0.9f), new Color(0.65f, 0.88f, 1f), 1.2f);
                Ui.Text(this, new Vector2(colAction, ry + rowH - 7f), _ctlActions[i].Name, 14, new Color(0.84f, 0.9f, 1f));
                Ui.Text(this, new Vector2(colKey, ry + rowH - 7f), KeyShort(action), 13, new Color(1f, 0.88f, 0.5f), HorizontalAlignment.Left, panel.Position.X + panel.Size.X * 0.61f - colKey);
                bool rebinding = c.IsRebinding && c.RebindAction == action;
                string jl = rebinding ? "PRESS BUTTON / AXIS..." : c.JoyLabel(action);
                Ui.Text(this, new Vector2(colJoy, ry + rowH - 7f), jl, 13, rebinding ? new Color(1f, 0.55f, 0.45f) : new Color(0.55f, 0.88f, 1f), HorizontalAlignment.Left, colWJoy);
            }
            if (c.IsRebinding)
            {
                Ui.Text(this, new Vector2(x0, panel.Position.Y + panel.Size.Y - 8f), "Press any joystick button or move an axis to bind it. Press ESC (keyboard) to cancel.", 13, new Color(1f, 0.65f, 0.45f), HorizontalAlignment.Left, rw);
            }
            else
            {
                Ui.Text(this, new Vector2(x0, panel.Position.Y + panel.Size.Y - 8f), "D-Pad / left stick: move   A: confirm / rebind   B: back   Mouse: click rows", 13, new Color(0.68f, 0.78f, 0.9f), HorizontalAlignment.Left, rw);
            }
            Ui.Button(this, BackRect(s), "BACK", Hover(m, BackRect(s)) || _focus == total - 1, true, false, 20);
        }

        private void DrawQuitConfirm(Vector2 s, Vector2 m)
        {
            DrawBackdrop(s, 0.78f);
            float w = 680f, h = 300f;
            Rect2 panel = new Rect2(s.X * 0.5f - w * 0.5f, s.Y * 0.5f - h * 0.5f - 40f, w, h);
            Ui.Panel(this, panel, new Color(0.03f, 0.06f, 0.13f, 0.97f), new Color(0.5f, 0.72f, 0.98f, 0.9f), 2f);
            Ui.TextShadow(this, new Vector2(panel.Position.X, panel.Position.Y + 34f), "DARK ORBIT", 28, new Color(1f, 0.86f, 0.45f), HorizontalAlignment.Center, w);
            // Original random quit question from messages.cfg menus/quit.
            Ui.Wrapped(this, new Vector2(panel.Position.X + 30f, panel.Position.Y + 90f), w - 60f, _quitQ, 24, new Color(0.92f, 0.96f, 1f));
            Rect2 yes = QuitYesRect(s), no = QuitNoRect(s);
            Ui.Button(this, yes, _quitA0, Hover(m, yes) || _focus == 0, true, false, 18);
            Ui.Button(this, no, _quitA1, Hover(m, no) || _focus == 1, true, true, 18);
        }

        private void DrawVictory(Vector2 s, Vector2 m)
        {
            DrawBackdrop(s, 0.62f);
            Ui.TextShadow(this, new Vector2(0f, s.Y * 0.2f), "VICTORY", 92, new Color(1f, 0.86f, 0.4f), HorizontalAlignment.Center, s.X);
            Ui.TextShadow(this, new Vector2(0f, s.Y * 0.2f + 44f), "The IceBug is destroyed. The polar launch pads are yours. You escape the collapsing sector with the Malidium.", 19, new Color(0.9f, 0.95f, 1f), HorizontalAlignment.Center, s.X);
            float w = 520f;
            Rect2 panel = new Rect2(s.X * 0.5f - w * 0.5f, s.Y * 0.36f, w, 218f);
            Ui.Panel(this, panel, new Color(0.04f, 0.08f, 0.16f, 0.92f), new Color(0.95f, 0.8f, 0.4f, 0.85f), 2f);
            float y = panel.Position.Y + 38f;
            void Row(string k, string v)
            {
                Ui.Text(this, new Vector2(panel.Position.X + 28f, y), k, 18, new Color(0.75f, 0.84f, 0.96f));
                Ui.Text(this, new Vector2(panel.Position.X + 28f, y), v, 19, Colors.White, HorizontalAlignment.Right, w - 56f);
                y += 31f;
            }
            Row("Difficulty", Gm.Difficulty.Name);
            Row("Time played", Ui.FormatTime(Gm.TimePlayed));
            Row("Total kills", Gm.TotalKills.ToString());
            Row("Deaths", Gm.Deaths.ToString());
            Row("Malidium banked", Gm.Stash.ToString());
            Ui.Text(this, new Vector2(0f, panel.Position.Y + panel.Size.Y + 30f), "The victory save is stored in user://savegame.json.", 14, new Color(0.7f, 0.8f, 0.92f), HorizontalAlignment.Center, s.X);
            string[] labels = { "QUIT TO TITLE", "QUIT TO DESKTOP" };
            for (int i = 0; i < 2; i++)
            {
                Rect2 r = Btn(s, i, 2, 0.78f);
                Ui.Button(this, r, labels[i], Hover(m, r) || _focus == i, true, i == 0, 21);
            }
        }
    }
}
