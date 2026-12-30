using System;
using System.Collections.Generic;
using Godot;
using DarkOrbitPort.Core;
using DarkOrbitPort.Data;
using DarkOrbitPort.Entities;
using DarkOrbitPort.Terrain;

namespace DarkOrbitPort.UI
{
    /// <summary>In-flight HUD: minimap, vitals, weapon slots, reticle, target info, briefings, death overlay and loading screens.</summary>
    public sealed partial class HudLayer : Control
    {
        public GameManager Gm;
        public int DrawCount;

        public override void _Process(double delta)
        {
            if (Gm == null || Gm.Controls == null) return;
            if (Gm.State != GameState.Playing) return;
            if (Gm.BriefingTimer > 0.2f && Gm.Controls.JustPressed(Controls.AdvanceText))
            {
                Gm.BriefingTimer = 0.01f;
            }
            if (Gm.Controls.UiLeftClicked && Gm.Player != null)
            {
                Vector2 m = GetGlobalMousePosition();
                float py = Size.Y - 138f - 16f + 26f;
                for (int i = 0; i < 4; i++)
                {
                    Rect2 box = new Rect2(16f + 10f + i * 60f, py, 54f, 54f);
                    if (box.HasPoint(m))
                    {
                        Gm.Player.TogglePrimary(i, Gm);
                        break;
                    }
                }
            }
        }

        public override void _Draw()
        {
            DrawCount++;
            if (Gm == null || Gm.Map == null || Gm.Player == null) return;
            Vector2 s = Size;
            Vector2 mouse = GetGlobalMousePosition();
            if (Gm.State == GameState.Transition)
            {
                DrawTransition(s);
                Ui.Cursor(this, mouse);
                return;
            }
            if (Gm.State == GameState.Menu || Gm.State == GameState.Victory || Gm.State == GameState.RepairBay) return;
            DrawWorldHud(s, mouse);
        }

        private static Color VitalCyan => new Color(0.35f, 0.8f, 1f);
        private static Color VitalRed => new Color(1f, 0.42f, 0.28f);
        private static Color VitalAmber => new Color(1f, 0.82f, 0.3f);

        private Vector2 MapPoint(Rect2 mapR, Vector3 w)
        {
            float nx = Mathf.Clamp(w.X / Gm.Map.WorldWidth, 0f, 1f);
            float nz = Mathf.Clamp(w.Z / Gm.Map.WorldHeight, 0f, 1f);
            return new Vector2(mapR.Position.X + nx * mapR.Size.X, mapR.Position.Y + nz * mapR.Size.Y);
        }

        private void DrawWorldHud(Vector2 s, Vector2 mouse)
        {
            var p = Gm.Player;
            DrawMinimap(s);
            DrawTitleBlock(s);
            DrawVitals(s);
            DrawWeapons(s);
            DrawSpeed(s);
            DrawTargetInfo(s);
            DrawNotifications(s);
            DrawBriefing(s);
            if (p.IsDead) DrawDeathOverlay(s);
            DrawHints(s);
            DrawReticle(mouse);
            Ui.Cursor(this, mouse);
        }

        private void DrawMinimap(Vector2 s)
        {
            float mw = 200f, mh = 142f;
            Vector2 mp = new Vector2(s.X * 0.5f - mw * 0.5f, 6f);
            var frame = Assets.Texture("art/hud/map_frame");
            if (frame != null) Ui.TextureFit(this, frame, new Rect2(mp, new Vector2(mw, mh)), new Color(0.8f, 0.88f, 1f, 0.95f));
            Rect2 mapR = new Rect2(mp.X + 16f, mp.Y + 13f, mw - 32f, mh - 27f);
            var mm = Assets.MinimapTexture(Gm.Level.MapName);
            if (mm != null) DrawTextureRect(mm, mapR, false, new Color(0.88f, 0.93f, 1f, 0.92f));
            else DrawRect(mapR, new Color(0.04f, 0.08f, 0.16f, 0.92f));
            DrawRect(mapR, new Color(0.45f, 0.65f, 0.95f, 0.4f), false, 1f);

            foreach (var res in Gm.Resources)
            {
                if (res.Amount <= 0f) continue;
                DrawCircle(MapPoint(mapR, res.Pos), 1.7f, new Color(0.3f, 0.95f, 0.65f, 0.85f));
            }
            foreach (var pk in Gm.Pickups)
            {
                if (pk.Collected) continue;
                Vector2 q = MapPoint(mapR, pk.Pos);
                DrawCircle(q, 2.4f, new Color(1f, 0.88f, 0.3f));
                DrawArc(q, 4.2f, 0f, Mathf.Tau, 10, new Color(1f, 0.88f, 0.3f, 0.45f), 1f);
            }
            foreach (var bay in Gm.Bays)
            {
                Vector2 q = MapPoint(mapR, bay.Pos);
                DrawRect(new Rect2(q - new Vector2(3.5f, 3.5f), new Vector2(7f, 7f)), new Color(0.2f, 0.95f, 1f));
                DrawRect(new Rect2(q - new Vector2(5f, 5f), new Vector2(10f, 10f)), new Color(0.2f, 0.95f, 1f, 0.65f), false, 1.2f);
            }
            foreach (var e in Gm.Enemies)
            {
                if (!e.Alive || e.Hidden) continue;
                Vector2 q = MapPoint(mapR, e.Pos);
                float r = e.Radius >= 8f ? 3.6f : (e.Awake ? 2.3f : 1.7f);
                Color c = e.Awake ? new Color(1f, 0.25f, 0.2f, 0.95f) : new Color(1f, 0.35f, 0.3f, 0.6f);
                DrawCircle(q, r, c);
            }
            if (Gm.Boss != null && !Gm.Boss.Defeated)
            {
                Vector2 q = MapPoint(mapR, Gm.Boss.Pos);
                DrawCircle(q, 5f, new Color(0.8f, 0.35f, 1f, 0.95f));
                DrawArc(q, 8f, 0f, Mathf.Tau, 16, new Color(0.9f, 0.6f, 1f, 0.7f), 1.5f);
            }

            // player arrow
            var p = Gm.Player;
            Vector2 pc = MapPoint(mapR, p.Pos);
            float hr = Mathf.DegToRad(p.Heading);
            Vector2 fwd = new Vector2(Mathf.Sin(hr), Mathf.Cos(hr));
            Vector2 right = new Vector2(Mathf.Cos(hr), -Mathf.Sin(hr));
            var pts = new[]
            {
                pc + fwd * 8f,
                pc - fwd * 4.5f + right * 4.6f,
                pc - fwd * 2.2f,
                pc - fwd * 4.5f - right * 4.6f,
            };
            DrawColoredPolygon(pts, Colors.White);
            DrawPolyline(new[] { pts[0], pts[1], pts[2], pts[3], pts[0] }, new Color(0f, 0f, 0f, 0.85f), 1.2f);
        }

        private void DrawTitleBlock(Vector2 s)
        {
            Ui.TextShadow(this, new Vector2(18f, 34f), "LEVEL " + Gm.LevelIndex + "  -  " + (Gm.Level?.Name ?? ""), 22, new Color(0.95f, 0.97f, 1f));
            Ui.Text(this, new Vector2(18f, 56f), "Difficulty: " + Gm.Difficulty.Name + "     Sector: " + (Gm.Level?.MapName ?? ""), 14, new Color(0.65f, 0.75f, 0.9f));
            Ui.Text(this, new Vector2(18f, 76f), "Kills: " + Gm.TotalKills + "     Deaths: " + Gm.Deaths + "     Time: " + Ui.FormatTime(Gm.TimePlayed), 13, new Color(0.55f, 0.65f, 0.8f));
        }

        private void DrawVitals(Vector2 s)
        {
            var p = Gm.Player;
            float w = 290f, h = 122f;
            Vector2 pos = new Vector2(s.X - w - 14f, 12f);
            Ui.Panel(this, new Rect2(pos, new Vector2(w, h)), new Color(0.02f, 0.05f, 0.1f, 0.72f), new Color(0.3f, 0.45f, 0.65f, 0.7f), 1.5f);

            float x = pos.X + 12f, y = pos.Y + 20f;
            Ui.Text(this, new Vector2(x, y), "HULL", 12, new Color(0.8f, 0.85f, 0.95f));
            Ui.Text(this, new Vector2(x, y), $"{Mathf.CeilToInt(p.Hull)} / {Mathf.RoundToInt(p.MaxHull)}", 13, Colors.White, HorizontalAlignment.Right, w - 24f);
            Ui.Bar(this, new Rect2(x, y + 4f, w - 24f, 12f), p.MaxHull > 0f ? p.Hull / p.MaxHull : 0f, VitalRed, new Color(0.2f, 0.06f, 0.05f, 0.9f));

            y += 30f;
            Ui.Text(this, new Vector2(x, y), "SHIELD", 12, new Color(0.8f, 0.85f, 0.95f));
            if (p.MaxShield > 0f) Ui.Text(this, new Vector2(x, y), $"{Mathf.CeilToInt(p.Shield)} / {Mathf.RoundToInt(p.MaxShield)}", 13, Colors.White, HorizontalAlignment.Right, w - 24f);
            Ui.Bar(this, new Rect2(x, y + 4f, w - 24f, 10f), p.MaxShield > 0f ? p.Shield / p.MaxShield : 0f, VitalCyan, new Color(0.04f, 0.12f, 0.2f, 0.9f));

            y += 26f;
            Ui.Text(this, new Vector2(x, y), "ENERGY", 12, new Color(0.8f, 0.85f, 0.95f));
            Ui.Text(this, new Vector2(x, y), $"{Mathf.FloorToInt(p.Mana)} / {Mathf.RoundToInt(p.MaxMana)}", 13, Colors.White, HorizontalAlignment.Right, w - 24f);
            Ui.Bar(this, new Rect2(x, y + 4f, w - 24f, 10f), p.MaxMana > 0f ? p.Mana / p.MaxMana : 0f, VitalAmber, new Color(0.18f, 0.13f, 0.03f, 0.9f));

            y += 27f;
            Ui.Text(this, new Vector2(x, y), $"CARGO {Mathf.FloorToInt(p.Cargo)} / {Mathf.RoundToInt(p.CargoCapacity)}", 13, new Color(0.6f, 0.95f, 0.8f));
            Ui.Text(this, new Vector2(x, y), $"BANK {Gm.Stash}", 14, new Color(1f, 0.9f, 0.55f), HorizontalAlignment.Right, w - 24f);
            float flash = Gm.CollectFlash;
            if (flash > 0.01f) DrawRect(new Rect2(pos, new Vector2(w, h)), new Color(1f, 0.9f, 0.4f, 0.25f * flash), false, 3f);
        }

        private void DrawWeapons(Vector2 s)
        {
            var p = Gm.Player;
            float w = 372f, h = 138f;
            Vector2 pos = new Vector2(16f, s.Y - h - 16f);
            Ui.Panel(this, new Rect2(pos, new Vector2(w, h)), new Color(0.02f, 0.05f, 0.1f, 0.72f), new Color(0.3f, 0.45f, 0.65f, 0.7f), 1.5f);
            Ui.Text(this, new Vector2(pos.X + 10f, pos.Y + 18f), "PRIMARY WEAPONS", 12, new Color(0.7f, 0.8f, 0.95f));

            for (int i = 0; i < 4; i++)
            {
                Vector2 bp = new Vector2(pos.X + 10f + i * 60f, pos.Y + 26f);
                Rect2 box = new Rect2(bp, new Vector2(54f, 54f));
                int id = p.Primary[i];
                var item = Gm.Items.Get(id);
                bool allowed = p.SlotAllowed(i);
                bool on = item != null && allowed && p.PrimaryEnabled[i];
                Color border = item == null || !allowed ? new Color(0.25f, 0.3f, 0.4f) : (on ? new Color(0.98f, 0.82f, 0.32f) : new Color(0.4f, 0.42f, 0.48f));
                DrawRect(box, new Color(0.05f, 0.08f, 0.14f, 0.92f), true);
                if (item != null && allowed)
                {
                    var icon = Assets.TextureFromDataPath(item.Icon);
                    if (icon != null) DrawTextureRect(icon, new Rect2(bp + new Vector2(5f, 5f), new Vector2(44f, 44f)), false, on ? Colors.White : new Color(0.45f, 0.45f, 0.5f));
                    else Ui.Text(this, new Vector2(bp.X, bp.Y + 34f), item.Name, 9, on ? Colors.White : new Color(0.5f, 0.5f, 0.55f), HorizontalAlignment.Center, 54f);
                }
                DrawRect(box, border, false, 2f);
                Ui.Text(this, new Vector2(box.Position.X + 4f, box.Position.Y + 13f), (i + 1).ToString(), 12, new Color(0.7f, 0.8f, 0.95f));
                if (item == null) Ui.Text(this, new Vector2(bp.X, bp.Y + 34f), "empty", 11, new Color(0.45f, 0.5f, 0.58f), HorizontalAlignment.Center, 54f);
                else if (!allowed) Ui.Text(this, new Vector2(bp.X, bp.Y + 34f), "locked", 11, new Color(0.45f, 0.5f, 0.58f), HorizontalAlignment.Center, 54f);
                else if (!p.PrimaryEnabled[i]) Ui.Text(this, new Vector2(bp.X, bp.Y + 34f), "off", 13, new Color(0.55f, 0.58f, 0.62f), HorizontalAlignment.Center, 54f);
                if (id == 106 && p.ChargeFraction(i) > 0f)
                {
                    Ui.Bar(this, new Rect2(bp.X, bp.Y + 58f, 54f, 5f), p.ChargeFraction(i), new Color(1f, 0.55f, 0.2f), new Color(0.15f, 0.08f, 0.03f));
                }
            }
            Ui.Text(this, new Vector2(pos.X + 266f, pos.Y + 40f), "click to toggle", 11, new Color(0.5f, 0.6f, 0.75f));
            Ui.Text(this, new Vector2(pos.X + 266f, pos.Y + 56f), "enabled", 11, new Color(0.5f, 0.6f, 0.75f));

            // secondary launcher
            Vector2 sp = new Vector2(pos.X + 10f, pos.Y + 86f);
            Rect2 sbox = new Rect2(sp, new Vector2(40f, 40f));
            var sec = p.Secondary[p.SecondaryIdx];
            var sitem = sec != null ? Gm.Items.Get(sec.ItemId) : null;
            DrawRect(sbox, new Color(0.05f, 0.08f, 0.14f, 0.92f), true);
            if (sitem != null)
            {
                var icon = Assets.TextureFromDataPath(sitem.Icon);
                if (icon != null) DrawTextureRect(icon, new Rect2(sp + new Vector2(3f, 3f), new Vector2(34f, 34f)), false, Colors.White);
            }
            DrawRect(sbox, sitem != null ? new Color(0.45f, 0.9f, 1f) : new Color(0.25f, 0.3f, 0.4f), false, 1.8f);
            if (sitem != null)
            {
                Ui.Text(this, new Vector2(sp.X + 48f, sp.Y + 16f), sitem.Name + "  x" + sec.Ammo, 15, new Color(0.9f, 0.95f, 1f));
                Ui.Text(this, new Vector2(sp.X + 48f, sp.Y + 33f), Gm.Controls.Label(Controls.SecondaryFire) + " fire    " + Gm.Controls.Label(Controls.CycleWeapon) + " cycle", 12, new Color(0.6f, 0.7f, 0.85f));
            }
            else
            {
                Ui.Text(this, new Vector2(sp.X + 48f, sp.Y + 24f), "No secondary launcher", 13, new Color(0.55f, 0.62f, 0.72f));
            }
        }

        private void DrawSpeed(Vector2 s)
        {
            var p = Gm.Player;
            float w = 220f, h = 72f;
            Vector2 pos = new Vector2(s.X - w - 16f, s.Y - h - 16f);
            Ui.Panel(this, new Rect2(pos, new Vector2(w, h)), new Color(0.02f, 0.05f, 0.1f, 0.72f), new Color(0.3f, 0.45f, 0.65f, 0.7f), 1.5f);
            Ui.Text(this, new Vector2(pos.X + 12f, pos.Y + 26f), "SPEED", 12, new Color(0.7f, 0.8f, 0.95f));
            Ui.Text(this, new Vector2(pos.X + 12f, pos.Y + 26f), $"{p.CurSpeed:0} / {p.MaxVel:0}", 16, Colors.White, HorizontalAlignment.Right, w - 24f);
            Ui.Bar(this, new Rect2(pos.X + 12f, pos.Y + 34f, w - 24f, 12f), p.ThrottlePct, new Color(0.4f, 0.9f, 0.55f), new Color(0.04f, 0.14f, 0.08f, 0.9f));
            Ui.Text(this, new Vector2(pos.X + 12f, pos.Y + 62f), "Guns: " + p.GunSlots + "   Zoom: " + Gm.Controls.Label(Controls.ZoomIn) + "/" + Gm.Controls.Label(Controls.ZoomOut) + "  Recenter: " + Gm.Controls.Label(Controls.Recenter), 10, new Color(0.55f, 0.65f, 0.8f));
        }

        private void DrawTargetInfo(Vector2 s)
        {
            EnemyAI te = null;
            float best = float.MaxValue;
            Vector3 mw = Gm.MouseWorld;
            foreach (var e in Gm.Enemies)
            {
                if (!e.Targetable) continue;
                float dx = mw.X - e.Pos.X, dz = mw.Z - e.Pos.Z;
                float d = MathF.Sqrt(dx * dx + dz * dz);
                if (d < e.Radius + 10f && d < best) { best = d; te = e; }
            }
            BossController.Part tp = null;
            float bestP = float.MaxValue;
            if (Gm.Boss != null && !Gm.Boss.Defeated && !Gm.Player.IsDead)
            {
                foreach (var part in Gm.Boss.Parts)
                {
                    if (!part.Alive) continue;
                    Vector3 wp = part.WorldPos;
                    float dx = mw.X - wp.X, dz = mw.Z - wp.Z;
                    float d = MathF.Sqrt(dx * dx + dz * dz);
                    if (d < part.Radius + 8f && d < bestP) { bestP = d; tp = part; }
                }
            }
            if (te == null && tp == null) return;

            float w = 320f, h = 62f;
            Vector2 pos = new Vector2(s.X * 0.5f - w * 0.5f, 156f);
            Ui.Panel(this, new Rect2(pos, new Vector2(w, h)), new Color(0.06f, 0.02f, 0.02f, 0.78f), new Color(0.85f, 0.35f, 0.3f, 0.8f), 1.5f);
            if (te != null)
            {
                Ui.Text(this, new Vector2(pos.X + 12f, pos.Y + 20f), te.DisplayName + "  (Tier " + te.Tier + ")", 15, new Color(1f, 0.85f, 0.8f));
                string sh = te.MaxShield > 0f ? $"  Shield {Mathf.CeilToInt(te.Shield)}" : "";
                Ui.Text(this, new Vector2(pos.X + 12f, pos.Y + 20f), (te.Awake ? "ENGAGED" : "idle") + sh, 12, new Color(0.8f, 0.7f, 0.65f), HorizontalAlignment.Right, w - 24f);
                Ui.Bar(this, new Rect2(pos.X + 12f, pos.Y + 28f, w - 24f, 11f), te.MaxHp > 0f ? te.Hp / te.MaxHp : 0f, new Color(1f, 0.35f, 0.25f), new Color(0.2f, 0.05f, 0.05f, 0.9f));
                if (te.MaxShield > 0f) Ui.Bar(this, new Rect2(pos.X + 12f, pos.Y + 43f, w - 24f, 6f), te.MaxShield > 0f ? te.Shield / te.MaxShield : 0f, VitalCyan, new Color(0.04f, 0.1f, 0.18f, 0.9f));
                Ui.Text(this, new Vector2(pos.X + 12f, pos.Y + 59f), $"{Mathf.CeilToInt(te.Hp)} HP", 10, new Color(0.75f, 0.7f, 0.68f));
            }
            else
            {
                Ui.Text(this, new Vector2(pos.X + 12f, pos.Y + 20f), "ICEBUG  -  " + tp.Name, 15, new Color(0.9f, 0.75f, 1f));
                Ui.Bar(this, new Rect2(pos.X + 12f, pos.Y + 28f, w - 24f, 11f), tp.MaxHp > 0f ? tp.Hp / tp.MaxHp : 0f, new Color(0.75f, 0.35f, 1f), new Color(0.12f, 0.05f, 0.2f, 0.9f));
                Ui.Text(this, new Vector2(pos.X + 12f, pos.Y + 53f), $"{Mathf.CeilToInt(Mathf.Max(0f, tp.Hp))} / {Mathf.RoundToInt(tp.MaxHp)}", 11, new Color(0.8f, 0.72f, 0.9f));
            }
        }

        private void DrawNotifications(Vector2 s)
        {
            if (Gm.Notifications.Count == 0) return;
            float baseY = s.Y - 178f;
            for (int i = Gm.Notifications.Count - 1; i >= 0; i--)
            {
                var n = Gm.Notifications[i];
                float age = Gm.GameTime - n.Time;
                float a = Mathf.Clamp(1f - (age - 3.8f) / 1.2f, 0f, 1f);
                if (a <= 0.01f) continue;
                Vector2 size = Ui.Measure(n.Text, 16);
                float w = size.X + 24f;
                Vector2 pos = new Vector2(s.X * 0.5f - w * 0.5f, baseY);
                DrawRect(new Rect2(pos, new Vector2(w, 26f)), new Color(0.02f, 0.06f, 0.12f, 0.72f * a), true);
                Ui.Text(this, new Vector2(pos.X, pos.Y + 19f), n.Text, 16, new Color(1f, 0.92f, 0.65f, a), HorizontalAlignment.Center, w);
                baseY -= 30f;
            }
        }

        private void DrawBriefing(Vector2 s)
        {
            if (Gm.BriefingTimer <= 0f || string.IsNullOrEmpty(Gm.BriefingText)) return;
            float w = 760f;
            Vector2 pos = new Vector2(s.X * 0.5f - w * 0.5f, s.Y * 0.2f);
            string text = Gm.BriefingText;
            var lines = WrapText(text, w - 48f, 20);
            float h = 34f + lines.Count * 27f + 14f;
            Ui.Panel(this, new Rect2(pos, new Vector2(w, h)), new Color(0.03f, 0.06f, 0.14f, 0.88f), new Color(0.95f, 0.8f, 0.4f, 0.9f), 2f);
            float y = pos.Y + 32f;
            foreach (var line in lines)
            {
                Ui.Text(this, new Vector2(pos.X + 24f, y), line, 20, new Color(0.95f, 0.97f, 1f));
                y += 27f;
            }
            Ui.Text(this, new Vector2(pos.X + 24f, pos.Y + h - 8f), Gm.Controls.Label(Controls.AdvanceText) + " to continue", 11, new Color(0.6f, 0.7f, 0.82f, 0.8f), HorizontalAlignment.Right, w - 40f);
        }

        private List<string> WrapText(string text, float width, int size)
        {
            var result = new List<string>();
            foreach (var para in text.Split('\n'))
            {
                var words = para.Split(' ');
                string cur = "";
                foreach (var wd in words)
                {
                    string cand = cur.Length == 0 ? wd : cur + " " + wd;
                    if (Ui.Measure(cand, size).X > width && cur.Length > 0)
                    {
                        result.Add(cur);
                        cur = wd;
                    }
                    else cur = cand;
                }
                result.Add(cur);
            }
            return result;
        }

        private void DrawDeathOverlay(Vector2 s)
        {
            DrawRect(new Rect2(Vector2.Zero, s), new Color(0f, 0f, 0f, 0.48f), true);
            float cy = s.Y * 0.42f;
            Ui.TextShadow(this, new Vector2(0f, cy), "SHIP DESTROYED", 52, new Color(1f, 0.3f, 0.22f), HorizontalAlignment.Center, s.X);
            float cd = Gm.DeathCountdown;
            string sub = cd > 0f ? "Systems rebooting..." : "Press " + Gm.Controls.Label(Controls.Fire) + " to respawn";
            Ui.TextShadow(this, new Vector2(0f, cy + 48f), sub, 24, new Color(0.95f, 0.95f, 1f), HorizontalAlignment.Center, s.X);
            Ui.Text(this, new Vector2(0f, cy + 82f), "Deaths: " + Gm.Deaths + "   The respawn point is shown on the minimap.", 15, new Color(0.75f, 0.8f, 0.9f), HorizontalAlignment.Center, s.X);
        }

        private void DrawHints(Vector2 s)
        {
            var c = Gm.Controls;
            string hint = $"{c.Label(Controls.Forward)}/{c.Label(Controls.Backward)} thrust   {c.Label(Controls.StrafeLeft)}/{c.Label(Controls.StrafeRight)} strafe   Mouse aim   {c.Label(Controls.Fire)} fire   {c.Label(Controls.SecondaryFire)} secondary   {c.Label(Controls.CycleWeapon)} cycle   {c.Label(Controls.Pause)} pause";
            Ui.Text(this, new Vector2(0f, s.Y - 4f), hint, 11, new Color(0.6f, 0.68f, 0.8f, 0.7f), HorizontalAlignment.Center, s.X);
        }

        private void DrawReticle(Vector2 mouse)
        {
            var p = Gm.Player;
            bool onEnemy = false;
            foreach (var e in Gm.Enemies)
            {
                if (!e.Targetable) continue;
                float dx = Gm.MouseWorld.X - e.Pos.X, dz = Gm.MouseWorld.Z - e.Pos.Z;
                if (dx * dx + dz * dz < (e.Radius + 6f) * (e.Radius + 6f)) { onEnemy = true; break; }
            }
            var ret = Assets.Texture("art/hud/reticle");
            Color tint = onEnemy ? new Color(1f, 0.35f, 0.3f) : new Color(1f, 0.95f, 0.75f);
            if (ret != null) DrawTextureRect(ret, new Rect2(mouse - new Vector2(15f, 15f), new Vector2(30f, 30f)), false, tint);
            else
            {
                DrawArc(mouse, 12f, 0f, Mathf.Tau, 24, tint, 2f);
                DrawLine(mouse - new Vector2(20f, 0f), mouse - new Vector2(8f, 0f), tint, 2f);
                DrawLine(mouse + new Vector2(8f, 0f), mouse + new Vector2(20f, 0f), tint, 2f);
                DrawLine(mouse - new Vector2(0f, 20f), mouse - new Vector2(0f, 8f), tint, 2f);
                DrawLine(mouse + new Vector2(0f, 8f), mouse + new Vector2(0f, 20f), tint, 2f);
            }
            if (!p.IsDead) DrawArc(mouse, 17f, 0f, Mathf.Tau, 20, new Color(1f, 1f, 1f, 0.15f), 1f);
            if (p.IsDead) DrawRect(new Rect2(mouse - new Vector2(8f, 8f), new Vector2(16f, 16f)), new Color(0.5f, 0.5f, 0.5f, 0.6f), false, 2f);
        }

        private void DrawTransition(Vector2 s)
        {
            DrawRect(new Rect2(Vector2.Zero, s), Colors.Black, true);
            if (!string.IsNullOrEmpty(Gm.LoadImage))
            {
                var tex = Assets.Texture("art/load/" + Gm.LoadImage);
                if (tex != null) Ui.TextureKept(this, tex, new Rect2(0f, 0f, s.X, s.Y), Colors.White);
                else
                {
                    var alt = Assets.Texture("art/menu/dosplash");
                    if (alt != null) Ui.TextureKept(this, alt, new Rect2(0f, 0f, s.X, s.Y), new Color(0.5f, 0.55f, 0.7f));
                }
            }
            float barW = 420f;
            Rect2 bar = new Rect2(s.X * 0.5f - barW * 0.5f, s.Y - 74f, barW, 14f);
            float t = 1f - Mathf.Clamp(Gm.TransitionTimer / 2.4f, 0f, 1f);
            Ui.Bar(this, bar, t, new Color(0.35f, 0.8f, 1f), new Color(0.05f, 0.08f, 0.15f, 0.9f));
            Ui.TextShadow(this, new Vector2(0f, bar.Position.Y - 12f), "LOADING...", 20, new Color(0.9f, 0.95f, 1f), HorizontalAlignment.Center, s.X);
        }
    }
}
