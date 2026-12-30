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

        public bool IsRootPause => Screen == MenuScreen.Pause;

        public void Open(MenuScreen s)
        {
            Screen = s;
            _toast = "";
            _toastTimer = 0f;
            _deleteArmed = false;
            _fromPause = false;
            _hoverId = "";
            _frameHover = "";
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

        public void UpdateMenu(float dt)
        {
            if (_toastTimer > 0f) _toastTimer -= dt;
            if (Screen == MenuScreen.None) return;
            Vector2 s = Size;
            Vector2 m = GetGlobalMousePosition();
            bool click = Gm.Controls.UiLeftClicked;
            _frameHover = "";

            switch (Screen)
            {
                case MenuScreen.Title:
                    for (int i = 0; i < 4; i++)
                    {
                        bool over = Rect(s, i).HasPoint(m);
                        Note("title" + i, over);
                        if (!over || !click) continue;
                        Click();
                        if (i == 0) Open(MenuScreen.Difficulty);
                        else if (i == 1) { if (SaveSystem.Exists()) Open(MenuScreen.Load); else Say("No saved game found."); }
                        else if (i == 2) { _fromPause = false; Open(MenuScreen.Controls); }
                        else OpenQuit();
                    }
                    break;
                case MenuScreen.Difficulty:
                    for (int i = 0; i < 4; i++)
                    {
                        bool over = CardRect(s, i).HasPoint(m);
                        Note("diff" + i, over);
                        if (over && click)
                        {
                            Click();
                            Gm.StartNewGame(i);
                            return;
                        }
                    }
                    Note("diffback", BackRect(s).HasPoint(m));
                    if (BackRect(s).HasPoint(m) && click) { Click(); Gm.Audio.Play("sounds/bay/menudown", 0.4f); Open(MenuScreen.Title); }
                    break;
                case MenuScreen.Load:
                    for (int i = 0; i < 3; i++) Note("load" + i, Btn(s, i, 3).HasPoint(m));
                    if (Btn(s, 0, 3).HasPoint(m) && click)
                    {
                        Click();
                        if (SaveSystem.Exists() && !Gm.LoadGame()) Say("Load failed.");
                    }
                    else if (Btn(s, 1, 3).HasPoint(m) && click)
                    {
                        Click();
                        if (!_deleteArmed) { _deleteArmed = true; Say("Click again to delete the save file."); }
                        else { SaveSystem.Delete(); _deleteArmed = false; Say("Save file deleted."); }
                    }
                    else if (Btn(s, 2, 3).HasPoint(m) && click) { Click(); Gm.Audio.Play("sounds/bay/menudown", 0.4f); Open(MenuScreen.Title); }
                    break;
                case MenuScreen.Pause:
                    for (int i = 0; i < 6; i++)
                    {
                        bool over = PauseBtn(s, i).HasPoint(m);
                        Note("pause" + i, over);
                        if (!over || !click) continue;
                        Click();
                        if (i == 0) { Gm.ResumeFromPause(); return; }
                        else if (i == 1) Say(Gm.SaveFromPause() ? "Game saved." : "Save failed.");
                        else if (i == 2) { if (SaveSystem.Exists()) Gm.LoadGame(); else Say("No saved game found."); }
                        else if (i == 3) { Open(MenuScreen.Controls); _fromPause = true; }
                        else if (i == 4) { Gm.RestartLevel(); return; }
                        else if (i == 5) { Gm.QuitToTitle(); return; }
                    }
                    break;
                case MenuScreen.Controls:
                    Note("ctlback", BackRect(s).HasPoint(m));
                    if (BackRect(s).HasPoint(m) && click)
                    {
                        Click();
                        Gm.Audio.Play("sounds/bay/menudown", 0.4f);
                        bool fromPause = _fromPause;
                        _fromPause = false;
                        Open(fromPause ? MenuScreen.Pause : MenuScreen.Title);
                    }
                    break;
                case MenuScreen.Victory:
                    for (int i = 0; i < 2; i++)
                    {
                        bool over = Btn(s, i, 2, 0.78f).HasPoint(m);
                        Note("vic" + i, over);
                        if (!over || !click) continue;
                        Click();
                        if (i == 0) Gm.QuitToTitle();
                        else Gm.QuitGame();
                    }
                    break;
                case MenuScreen.QuitConfirm:
                    Note("quityes", QuitYesRect(s).HasPoint(m));
                    Note("quitno", QuitNoRect(s).HasPoint(m));
                    if (QuitYesRect(s).HasPoint(m) && click)
                    {
                        Click();
                        Gm.QuitGame();
                    }
                    else if (QuitNoRect(s).HasPoint(m) && click)
                    {
                        Click();
                        Open(MenuScreen.Title);
                    }
                    break;
            }
            // Original cMenu.checkMouseOver: beep6 when the mouse moves onto a button.
            if (_frameHover != _hoverId)
            {
                _hoverId = _frameHover;
                if (_hoverId != "") Gm.Audio.Play("sounds/bay/beep6", 0.32f, 0.02f);
            }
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
            float h = 470f;
            float y0 = s.Y * 0.5f - h * 0.5f + 92f;
            return new Rect2(s.X * 0.5f - 175f, y0 + i * 58f, 350f, 46f);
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
                Ui.Button(this, r, labels[i], Hover(m, r), enabled, i == 0, 22);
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
                bool hov = Hover(m, r);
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
                Ui.Button(this, r, labels[i], Hover(m, r), i == 0 ? has : true, i == 0, 20);
            }
        }

        private void DrawPause(Vector2 s, Vector2 m)
        {
            DrawRect(new Rect2(Vector2.Zero, s), new Color(0f, 0.01f, 0.04f, 0.62f), true);
            float w = 450f, h = 470f;
            Rect2 panel = new Rect2(s.X * 0.5f - w * 0.5f, s.Y * 0.5f - h * 0.5f, w, h);
            Ui.Panel(this, panel, new Color(0.03f, 0.06f, 0.13f, 0.96f), new Color(0.5f, 0.72f, 0.98f, 0.9f), 2f);
            Ui.TextShadow(this, new Vector2(panel.Position.X, panel.Position.Y + 52f), "PAUSED", 38, new Color(1f, 0.86f, 0.45f), HorizontalAlignment.Center, w);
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
                Ui.Button(this, r, labels[i], Hover(m, r), enabled, i == 0, 19);
            }
            // Original hud.setPausedMessage: paused1 + pause key + paused2 (messages.cfg /hud).
            string p1 = Gm.Scripts.HudText("paused1"); if (string.IsNullOrEmpty(p1)) p1 = "-PAUSED- Press ";
            string p2 = Gm.Scripts.HudText("paused2"); if (string.IsNullOrEmpty(p2)) p2 = " to resume";
            Ui.Text(this, new Vector2(panel.Position.X, panel.Position.Y + h - 14f), p1 + Gm.Controls.Label(Controls.Pause) + p2, 14, new Color(0.75f, 0.84f, 0.96f), HorizontalAlignment.Center, w);
        }

        private void DrawControls(Vector2 s, Vector2 m)
        {
            DrawBackdrop(s, 0.78f);
            Ui.TextShadow(this, new Vector2(0f, s.Y * 0.11f), "CONTROLS", 46, new Color(1f, 0.86f, 0.45f), HorizontalAlignment.Center, s.X);
            float w = 880f;
            Rect2 panel = new Rect2(s.X * 0.5f - w * 0.5f, s.Y * 0.15f, w, s.Y * 0.72f);
            Ui.Panel(this, panel, new Color(0.04f, 0.08f, 0.16f, 0.9f), new Color(0.4f, 0.6f, 0.85f, 0.8f), 2f);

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
            float y = panel.Position.Y + 40f;
            float colW = w * 0.5f;
            for (int i = 0; i < rows.Length; i++)
            {
                int col = i % 2;
                int row = i / 2;
                Vector2 p = new Vector2(panel.Position.X + 30f + col * colW, panel.Position.Y + 40f + row * 36f);
                Ui.Text(this, p, rows[i].Name, 17, new Color(0.8f, 0.88f, 0.98f));
                string bind = BindingText(rows[i].Action);
                Ui.Text(this, p, bind, 17, new Color(1f, 0.88f, 0.5f), HorizontalAlignment.Right, colW - 50f);
            }
            float by = panel.Position.Y + panel.Size.Y - 128f;
            Ui.Panel(this, new Rect2(panel.Position.X + 24f, by - 12f, w - 48f, 1.5f), new Color(0.4f, 0.55f, 0.75f, 0.5f), Colors.Transparent, 0f);
            string tips = "Tip: the ship always turns toward the mouse cursor. Use thrust to fly, strafe to dodge, and energy regenerates over time.\n" +
                          "Dock at a REPAIR BAY (cyan pad) to repair, bank your cargo and buy or equip weapons, shields, engines and hulls.\n" +
                          "Keys are read from the original dark.cfg file, so your classic bindings stay the same.";
            Ui.Wrapped(this, new Vector2(panel.Position.X + 30f, by + 18f), w - 60f, tips, 14, new Color(0.76f, 0.84f, 0.95f));
            Ui.Button(this, BackRect(s), "BACK", Hover(m, BackRect(s)), true, false, 20);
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
            Ui.Button(this, yes, _quitA0, Hover(m, yes), true, false, 18);
            Ui.Button(this, no, _quitA1, Hover(m, no), true, true, 18);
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
                Ui.Button(this, r, labels[i], Hover(m, r), true, i == 0, 21);
            }
        }
    }
}
