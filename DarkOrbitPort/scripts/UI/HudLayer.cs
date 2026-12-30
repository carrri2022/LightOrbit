using System;
using System.Collections.Generic;
using Godot;
using DarkOrbitPort.Core;
using DarkOrbitPort.Data;
using DarkOrbitPort.Entities;

namespace DarkOrbitPort.UI
{
    /// <summary>
    /// In-flight HUD rebuilt from the original hud.java layout (640x480 design, bottom
    /// 128 px strip, right-hand cluster anchored to the screen width). All artwork is
    /// the original art/hud bitmaps and the original 10pt/medium bitmap fonts.
    /// </summary>
    public sealed partial class HudLayer : Control
    {
        public GameManager Gm;
        public int DrawCount;

        // Original design space: 640x480, HUD strip is the bottom 128 px.
        private const float DesignH = 480f;
        private const float StripTop = 352f;
        private const int MapW = 149;
        private const int MapH = 106;

        private float K => Size.Y / DesignH;
        private float DW => Size.X / K;

        // Original hud_a_0..11 offsets relative to (0, height-128)
        private static readonly (float X, float Y)[] HudA =
        {
            (0, 0), (32, 0), (32, 79), (96, 21), (32, 117), (156, 21),
            (155, 79), (233, 0), (177, 79), (177, 98), (197, 118), (301, 98),
        };

        // Original hud_b_0..16 offsets relative to (width-260, height-128)
        private static readonly (float X, float Y)[] HudB =
        {
            (0, 105), (11, 100), (11, 121), (26, 75), (26, 96), (32, 106),
            (62, 0), (69, 0), (69, 66), (61, 78), (61, 106), (61, 122),
            (81, 0), (86, 0), (107, 0), (107, 117), (234, 0),
        };

        // Original primary gun icon hot rects per hull (1..4), x/y relative to the strip.
        private static readonly (float X, float Y)[][] SlotPos =
        {
            new[] { (196f, 36f) },
            new[] { (181f, 23f), (209f, 23f), (181f, 51f), (209f, 51f) },
            new[] { (181f, 51f), (195f, 23f), (209f, 51f) },
            new[] { (181f, 23f), (209f, 23f), (181f, 51f), (209f, 51f) },
        };

        private static readonly float[] SecondaryX = { 193f, 232f, 271f };

        // Minimap fog-of-war state (original exposeMapArea / setMapBits behaviour).
        private string _mmName;
        private Image _mmSrc;
        private Image _mmImg;
        private ImageTexture _mmTex;
        private int _mmPx = -999, _mmPy = -999;
        private bool _mmDirty;

        // Briefing banner paging.
        private string _briefText;
        private float _briefScale = -1f;
        private List<string> _briefLines;
        private int _briefPage;

        private int HullNumber => Mathf.Clamp((Gm?.Player?.HullId ?? 601) - 600, 1, 4);
        private int ShieldTier => Mathf.Clamp((Gm?.Player?.ShieldId ?? 401) - 400, 1, 4);
        private int EngineTier => Mathf.Clamp((Gm?.Player?.EngineId ?? 501) - 500, 1, 4);

        public void ResetMinimap()
        {
            _mmName = null;
            _mmPx = _mmPy = -999;
        }

        public override void _Process(double delta)
        {
            if (Gm == null || Gm.Controls == null) return;
            if (Gm.State != GameState.Playing) return;

            float k = Mathf.Max(0.1f, K);
            // Original hud.advanceText(): every press shows the next page or the next queued
            // message; the pane stays open until the queue is empty and the player advances.
            if (Gm.BriefingTimer > 0f && Gm.BriefingAge > 0.3f && Gm.Controls.JustPressed(Controls.AdvanceText))
            {
                EnsureBriefText(k);
                int pages = _briefLines != null ? Mathf.Max(1, (_briefLines.Count + 2) / 3) : 1;
                if (_briefPage + 1 < pages) _briefPage++;
                else Gm.AdvanceBriefing();
            }

            if (Gm.Controls.UiLeftClicked && Gm.Player != null)
            {
                Vector2 m = GetGlobalMousePosition();
                float dx = m.X / k, dy = m.Y / k - StripTop;
                var p = Gm.Player;
                int hull = HullNumber;
                var slots = SlotPos[hull - 1];
                for (int i = 0; i < slots.Length; i++)
                {
                    if (!p.SlotAllowed(i)) continue;
                    var r = new Rect2(slots[i].X, slots[i].Y, 20f, 20f);
                    if (r.HasPoint(new Vector2(dx, dy)))
                    {
                        p.TogglePrimary(i, Gm);
                        return;
                    }
                }
                for (int i = 0; i < 3; i++)
                {
                    var r = new Rect2(SecondaryX[i], 98f, 38f, 20f);
                    if (r.HasPoint(new Vector2(dx, dy)))
                    {
                        var sec = p.Secondary[i];
                        if (sec != null && sec.ItemId != 0 && sec.Ammo > 0) p.SecondaryIdx = i;
                        return;
                    }
                }
            }
        }

        public override void _Draw()
        {
            DrawCount++;
            Vector2 s = Size;
            Vector2 mouse = GetGlobalMousePosition();
            // The intro load screen (-1to1) draws before a level exists, so handle
            // Transition before the map/player null check.
            if (Gm != null && Gm.State == GameState.Transition)
            {
                DrawTransition(s);
                Ui.Cursor(this, mouse);
                return;
            }
            if (Gm == null || Gm.Map == null || Gm.Player == null) return;
            if (Gm.State == GameState.Menu || Gm.State == GameState.Victory) return;
            if (Gm.State == GameState.RepairBay)
            {
                // Original rbay overlays the bay controls on the live HUD; only messages are off.
                DrawWorldHud(s, mouse, false, false);
                return;
            }
            DrawWorldHud(s, mouse, true, true);
            if (Gm.State == GameState.Warp)
            {
                // Teleporter warp fades to black before the load screen (fx_TSCREENFADE).
                DrawRect(new Rect2(Vector2.Zero, s), new Color(0f, 0f, 0f, Gm.WarpFade), true);
            }
        }

        // ------------------------------------------------------------------ helpers

        private void Art(string name, float x, float y, Color? tint = null)
        {
            var t = Assets.Texture(name);
            if (t == null) return;
            float k = K;
            DrawTextureRect(t, new Rect2(x * k, y * k, t.GetWidth() * k, t.GetHeight() * k), false, tint ?? Colors.White);
        }

        /// <summary>Draws the left part (maxW design px wide) of a texture, like the original copyRect fill.</summary>
        private void ArtFill(string name, float x, float y, float maxWDesign, float texW, float texH, Color? tint = null)
        {
            if (maxWDesign <= 0.01f) return;
            var t = Assets.Texture(name);
            if (t == null) return;
            float k = K;
            float w = Mathf.Min(maxWDesign, texW);
            DrawTextureRectRegion(t,
                new Rect2(x * k, y * k, w * k, texH * k),
                new Rect2(0f, 0f, w, texH),
                tint ?? Colors.White);
        }

        private static Color VitalCyan => new Color(0.35f, 0.8f, 1f);
        private static Color VitalRed => new Color(1f, 0.42f, 0.28f);

        // ------------------------------------------------------------------ world HUD

        private void DrawWorldHud(Vector2 s, Vector2 mouse, bool flightHud, bool drawCursor)
        {
            var p = Gm.Player;
            float k = K;
            DrawHudStrip();
            DrawHullShieldEnergy();
            DrawWeaponIcons();
            DrawCargo();
            UpdateMinimap(p.Pos);
            DrawMinimap();
            DrawCompass();
            if (flightHud)
            {
                DrawBriefing();
                DrawNotifications(s);
                if (p.IsDead) DrawDeathOverlay(s);
                DrawReticle(mouse);
            }
            if (drawCursor) Ui.CursorAt(this, mouse, k);
        }

        private void DrawHudStrip()
        {
            float k = K;
            float dw = DW;
            for (int i = 0; i < HudA.Length; i++)
            {
                var t = Assets.Texture("art/hud/hud_a_" + i);
                if (t != null) DrawTextureRect(t, new Rect2(HudA[i].X * k, (StripTop + HudA[i].Y) * k, t.GetWidth() * k, t.GetHeight() * k), false, Colors.White);
            }
            float bx = dw - 260f;
            for (int i = 0; i < HudB.Length; i++)
            {
                var t = Assets.Texture("art/hud/hud_b_" + i);
                if (t != null) DrawTextureRect(t, new Rect2((bx + HudB[i].X) * k, (StripTop + HudB[i].Y) * k, t.GetWidth() * k, t.GetHeight() * k), false, Colors.White);
            }
        }

        private void DrawHullShieldEnergy()
        {
            var p = Gm.Player;
            float k = K;
            int hull = HullNumber;
            // hull silhouette: 65x70 at (32, 17), fill clipped to 54 px by hull percent
            Art("art/hud/ship_" + hull + "_e", 32f, StripTop + 17f);
            float hp = p.MaxHull > 0f ? Mathf.Clamp(p.Hull / p.MaxHull, 0f, 1f) : 0f;
            ArtFill("art/hud/ship_" + hull + "_f", 32f, StripTop + 17f, 54f * hp, 65f, 70f);

            // shield: 66x74 at (102, 13), fill width depends on shield tier (18/34/50/66)
            Art("art/hud/shield_e", 102f, StripTop + 13f);
            int sMax = ShieldTier switch { 1 => 18, 2 => 34, 3 => 50, _ => 66 };
            float sp = p.MaxShield > 0f ? Mathf.Clamp(p.Shield / p.MaxShield, 0f, 1f) : 0f;
            ArtFill("art/hud/shield_f", 102f, StripTop + 13f, sMax * sp, 66f, 74f);

            // energy: 141x28 at (24, 92), fill width depends on engine tier (35/73/110/141)
            Art("art/hud/engine_e", 24f, StripTop + 92f);
            int eMax = EngineTier switch { 1 => 35, 2 => 73, 3 => 110, _ => 141 };
            float ep = p.MaxMana > 0f ? Mathf.Clamp(p.Mana / p.MaxMana, 0f, 1f) : 0f;
            ArtFill("art/hud/engine_f", 24f, StripTop + 92f, eMax * ep, 141f, 28f);

            // small readouts (original hudText=10pt): energy percent / hull & shield values are not
            // shown by the original HUD, only the bars above.
        }

        private void DrawWeaponIcons()
        {
            var p = Gm.Player;
            float k = K;
            int hull = HullNumber;
            var slots = SlotPos[hull - 1];
            for (int i = 0; i < slots.Length; i++)
            {
                if (!p.SlotAllowed(i)) continue;
                int id = p.Primary[i];
                var item = id != 0 ? Gm.Items.Get(id) : null;
                if (item == null) continue;
                float x = slots[i].X, y = StripTop + slots[i].Y;
                bool on = p.PrimaryEnabled[i];
                if (on)
                {
                    DrawRect(new Rect2(x * k, y * k, 20f * k, 20f * k), new Color(168f / 255f, 0f, 0f, 0.72f), true);
                }
                var icon = Assets.TextureFromDataPath(item.Icon);
                if (icon != null)
                {
                    DrawTextureRect(icon, new Rect2(x * k, y * k, 20f * k, 20f * k), false,
                        on ? Colors.White : new Color(0.45f, 0.45f, 0.5f));
                }
            }

            // secondary launcher slots: 3 icons at (193/232/271, 98), 20x20 + 10pt count
            var small = Fonts.Small;
            for (int i = 0; i < 3; i++)
            {
                var sec = p.Secondary[i];
                if (sec == null || sec.ItemId == 0 || sec.Ammo <= 0) continue;
                var item = Gm.Items.Get(sec.ItemId);
                if (item == null) continue;
                float x = SecondaryX[i], y = StripTop + 98f;
                if (p.SecondaryIdx == i)
                {
                    DrawRect(new Rect2(x * k, y * k, 20f * k, 20f * k), new Color(168f / 255f, 0f, 0f, 0.72f), true);
                }
                var icon = Assets.TextureFromDataPath(item.Icon);
                if (icon != null) DrawTextureRect(icon, new Rect2(x * k, y * k, 20f * k, 20f * k), false, Colors.White);
                if (small != null)
                {
                    small.Draw(this, new Vector2((x + 22f) * k, (StripTop + 102f) * k), sec.Ammo.ToString(), Colors.White, k);
                }
            }
        }

        private void DrawCargo()
        {
            var p = Gm.Player;
            float k = K;
            float dw = DW;
            float frac = p.CargoCapacity > 0f ? Mathf.Clamp(p.Cargo / p.CargoCapacity, 0f, 1f) : 0f;
            int hgt = Mathf.RoundToInt(58f * frac);
            if (hgt > 0)
            {
                var blue = Assets.Texture("art/hud/blue_grad");
                if (blue != null)
                {
                    DrawTextureRectRegion(blue,
                        new Rect2((dw - 192f) * k, (StripTop + 10f + (58 - hgt)) * k, 14f * k, hgt * k),
                        new Rect2(0f, 58 - hgt, 14f, hgt));
                }
            }
            var small = Fonts.Small;
            if (small != null)
            {
                small.DrawRight(this, new Vector2((dw - 228f + 54f) * k, (StripTop + 96f) * k),
                    Mathf.FloorToInt(p.Cargo).ToString(), Colors.White, k);
                small.DrawRight(this, new Vector2((dw - 228f + 54f) * k, (StripTop + 112f) * k),
                    Gm.Stash.ToString(), Colors.White, k);
            }
        }

        // ------------------------------------------------------------------ minimap

        private void UpdateMinimap(Vector3 pos)
        {
            if (Gm.Level == null || Gm.Map == null) return;
            string name = Gm.Level.MapName;
            if (string.IsNullOrEmpty(name)) return;
            if (name != _mmName)
            {
                _mmName = name;
                _mmSrc = null;
                _mmImg = null;
                _mmTex = null;
                _mmPx = _mmPy = -999;
                string res = "res://assets/textures/maps/" + name + "_mm.png";
                if (FileAccess.FileExists(res))
                {
                    byte[] bytes = FileAccess.GetFileAsBytes(res);
                    var img = new Image();
                    if (img.LoadPngFromBuffer(bytes) == Error.Ok)
                    {
                        if (img.IsCompressed()) img.Decompress();
                        img.Convert(Image.Format.Rgba8);
                        _mmSrc = img;
                    }
                }
                if (_mmSrc != null)
                {
                    _mmImg = Image.CreateEmpty(MapW, MapH, false, Image.Format.Rgba8);
                    _mmImg.Fill(new Color(0f, 0f, 0f, 1f));
                    if (Gm.LevelIndex == 2)
                    {
                        // The station map (level 2) is shown fully, like the original changeMap(str, 2).
                        var sz = _mmSrc.GetSize();
                        int w = Mathf.Min(MapW, sz.X), h = Mathf.Min(MapH, sz.Y);
                        _mmImg.BlitRect(_mmSrc, new Rect2I(0, 0, w, h), new Vector2I(0, 0));
                    }
                    _mmTex = ImageTexture.CreateFromImage(_mmImg);
                }
            }
            if (_mmSrc == null || _mmImg == null) return;
            if (Gm.LevelIndex == 2) return;
            // Original hud.exposeMapArea uses MAPWIDTH * TILESIZE for both axes.
            float mapSize = Mathf.Max(1f, Gm.Map.MapWidth * Gm.Map.TileSize);
            int px = Mathf.Clamp((int)(pos.X / mapSize * MapW), 0, MapW - 1);
            int py = Mathf.Clamp((int)((1f - pos.Z / mapSize) * MapH), 0, MapH - 1);
            if (px == _mmPx && py == _mmPy) return;
            _mmPx = px;
            _mmPy = py;
            var ssz = _mmSrc.GetSize();
            int sx = Mathf.Clamp(px - 3, 0, Mathf.Min(MapW, ssz.X) - 1);
            int sy = Mathf.Clamp(py - 3, 0, Mathf.Min(MapH, ssz.Y) - 1);
            int sw = Mathf.Min(8, Mathf.Min(MapW, ssz.X) - sx);
            int sh = Mathf.Min(8, Mathf.Min(MapH, ssz.Y) - sy);
            if (sw > 0 && sh > 0)
            {
                _mmImg.BlitRect(_mmSrc, new Rect2I(sx, sy, sw, sh), new Vector2I(sx, sy));
                _mmDirty = true;
            }
        }

        private void DrawMinimap()
        {
            float k = K;
            float dw = DW;
            float mx = dw - 164f, my = StripTop + 13f;
            Art("art/hud/map_frame", mx, my);
            if (_mmDirty && _mmTex != null && _mmImg != null)
            {
                _mmTex.Update(_mmImg);
                _mmDirty = false;
            }
            if (_mmTex != null)
            {
                DrawTextureRect(_mmTex, new Rect2(mx * k, my * k, MapW * k, MapH * k), false, Colors.White);
            }
            else
            {
                DrawRect(new Rect2(mx * k, my * k, MapW * k, MapH * k), new Color(0f, 0f, 0f, 1f), true);
            }

            // pulsing green player marker (original 4x4 player_bmp drawn at 1,1 with
            // a 2x2 fill, placed at i-1/i2-1 => covers px..px+1, matching hud.java)
            if (Gm.Player != null && Gm.Map != null)
            {
                float mapSize = Mathf.Max(1f, Gm.Map.MapWidth * Gm.Map.TileSize);
                float px = Mathf.Clamp(Gm.Player.Pos.X / mapSize * MapW, 0f, MapW - 1f);
                float py = Mathf.Clamp((1f - Gm.Player.Pos.Z / mapSize) * MapH, 0f, MapH - 1f);
                int pulse = 100 + (int)(Mathf.Abs(Mathf.Sin(Gm.GameTime * 4f)) * 155f);
                DrawRect(new Rect2((mx + px) * k, (my + py) * k, 2f * k, 2f * k), new Color(0f, pulse / 255f, 0f, 1f), true);
            }
        }

        private void DrawCompass()
        {
            float k = K;
            float dw = DW;
            // original compass is centred at (screenX-240, screenY-93); 64x64 plane
            Vector2 center = new Vector2((dw - 240f) * k, (480f - 93f) * k);
            var rose = Assets.Texture("art/hud/compassrose");
            if (rose != null)
            {
                DrawTextureRect(rose, new Rect2(center.X - 32f * k, center.Y - 32f * k, 64f * k, 64f * k), false,
                    new Color(0f, 100f / 255f, 127f / 255f, 0.9f));
            }
            var arrow = Assets.Texture("art/hud/compassarrow");
            if (arrow != null)
            {
                float rot = Mathf.DegToRad(Gm.Player != null ? Gm.Player.Heading : 0f);
                DrawSetTransform(center, rot, Vector2.One);
                DrawTextureRect(arrow, new Rect2(-32f * k, -32f * k, 64f * k, 64f * k), false,
                    new Color(0f, 200f / 255f, 255f / 255f, 1f));
                DrawSetTransform(Vector2.Zero, 0f, Vector2.One);
            }
        }

        // ------------------------------------------------------------------ briefing banner

        private void EnsureBriefText(float k)
        {
            if (_briefText == Gm.BriefingText && Mathf.IsEqualApprox(_briefScale, k)) return;
            _briefText = Gm.BriefingText;
            _briefScale = k;
            _briefPage = 0;
            var med = Fonts.Medium;
            if (med == null || string.IsNullOrEmpty(_briefText))
            {
                _briefLines = new List<string>();
                return;
            }
            _briefLines = med.Wrap(_briefText, 415f * k, k);
        }

        private void DrawBriefing()
        {
            if (Gm.BriefingTimer <= 0f || string.IsNullOrEmpty(Gm.BriefingText)) return;
            float k = K;
            float dw = DW;
            EnsureBriefText(k);
            float bx = (dw - 450f) * 0.5f;
            Art("art/hud/messagebox", bx, 0f);

            var med = Fonts.Medium;
            if (med != null && _briefLines != null)
            {
                int start = _briefPage * 3;
                for (int line = 0; line < 3 && start + line < _briefLines.Count; line++)
                {
                    med.Draw(this, new Vector2((bx + 15f) * k, (4f + line * 17f) * k), _briefLines[start + line], Colors.White, k);
                }
                int pages = Mathf.Max(1, (_briefLines.Count + 2) / 3);
                int left = pages - _briefPage - 1 + Gm.BriefingQueued;
                string key = Gm.Controls.Label(Controls.AdvanceText);
                string adv1 = Gm.Scripts.HudText("advtext1"); if (string.IsNullOrEmpty(adv1)) adv1 = "-Press <";
                string adv2 = Gm.Scripts.HudText("advtext2"); if (string.IsNullOrEmpty(adv2)) adv2 = "> to continue-";
                string adv3 = Gm.Scripts.HudText("advtext3"); if (string.IsNullOrEmpty(adv3)) adv3 = "> to continue- Queued: ";
                string prompt = left > 0 ? adv1 + key + adv3 + left : adv1 + key + adv2;
                var small = Fonts.Small;
                if (small != null)
                {
                    small.Draw(this, new Vector2((bx + 15f) * k, (4f + 54f) * k), prompt, new Color(0.72f, 0.82f, 1f), k);
                }
            }
        }

        private void DrawNotifications(Vector2 s)
        {
            if (Gm.Notifications.Count == 0) return;
            var small = Fonts.Small;
            if (small == null) return;
            float k = K;
            float y = (StripTop - 14f) * k;
            for (int i = Gm.Notifications.Count - 1; i >= 0; i--)
            {
                var n = Gm.Notifications[i];
                float age = Gm.GameTime - n.Time;
                float a = Mathf.Clamp(1f - (age - 3.8f) / 1.2f, 0f, 1f);
                if (a <= 0.01f) { y -= 14f * k; continue; }
                small.DrawCentered(this, new Vector2(s.X * 0.5f, y), n.Text, new Color(1f, 0.92f, 0.65f, a), k);
                y -= 14f * k;
            }
        }

        private void DrawDeathOverlay(Vector2 s)
        {
            var p = Gm.Player;
            float k = K;
            var med = Fonts.Medium;
            // Original hud.setRespawnMessage: destroyed1 + fire key + destroyed2 (messages.cfg /hud).
            string d1 = Gm.Scripts.HudText("destroyed1"); if (string.IsNullOrEmpty(d1)) d1 = "-Ship Destroyed- Press ";
            string d2 = Gm.Scripts.HudText("destroyed2"); if (string.IsNullOrEmpty(d2)) d2 = " to re-construct";
            string msg = d1 + Gm.Controls.Label(Controls.Fire) + d2;
            if (med != null)
            {
                med.DrawCentered(this, new Vector2(s.X * 0.5f, s.Y * 0.46f), msg, new Color(1f, 0.88f, 0.84f), k);
            }
            else
            {
                Ui.TextShadow(this, new Vector2(0f, s.Y * 0.46f), msg, 36, new Color(1f, 0.35f, 0.25f), HorizontalAlignment.Center, s.X);
            }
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
            float k = K;
            var ret = Assets.Texture("art/hud/reticle");
            Color tint = onEnemy ? new Color(1f, 0.35f, 0.3f) : new Color(1f, 1f, 1f, 0.92f);
            if (ret != null)
            {
                float size = 15f * k;
                DrawTextureRect(ret, new Rect2(mouse.X - size * 0.5f, mouse.Y - size * 0.5f, size, size), false, tint);
            }
            else
            {
                DrawArc(mouse, 12f, 0f, Mathf.Tau, 24, tint, 2f);
            }
        }

        /// <summary>
        /// Original TLOADMETER/TSCRIPTEDSEQUENCE load screen: black surround, the 640x480
        /// art/load picture centered, white fntMedium story/location text from orbit.cfg
        /// TXTS at its pixel coordinates, the optional red tracking dot and the pure-blue
        /// 640x14 progress bar at the bottom (y=466).
        /// </summary>
        private void DrawTransition(Vector2 s)
        {
            DrawRect(new Rect2(Vector2.Zero, s), Colors.Black, true);
            float k = Mathf.Max(0.1f, K);
            Vector2 origin = new Vector2(s.X * 0.5f - 320f * k, s.Y * 0.5f - 240f * k);
            var def = Gm.LoadScreen;
            string pic = def != null && !string.IsNullOrEmpty(def.Pic) ? def.Pic : "art/load/1to1";
            var tex = Assets.Texture(pic);
            if (tex != null)
                Ui.TextureKept(this, tex, new Rect2(origin.X, origin.Y, 640f * k, 480f * k), Colors.White);
            else
            {
                var alt = Assets.Texture("art/menu/dosplash");
                if (alt != null) Ui.TextureKept(this, alt, new Rect2(origin.X, origin.Y, 640f * k, 480f * k), new Color(0.5f, 0.55f, 0.7f));
            }

            float t = Gm.TransitionWaiting ? 1f : 1f - Mathf.Clamp(Gm.TransitionTimer / 4.6f, 0f, 1f);
            float progress = 0.26f + 0.74f * t;

            // Red 8x8 progress dot moving linearly between the orbit.cfg dot endpoints.
            if (def != null && def.HasDot)
            {
                float dx = Mathf.Lerp(def.X1, def.X2, t);
                float dy = Mathf.Lerp(def.Y1, def.Y2, t);
                DrawRect(new Rect2(origin.X + (dx - 4f) * k, origin.Y + (dy - 4f) * k, 8f * k, 8f * k),
                    new Color(250f / 255f, 20f / 255f, 75f / 255f, 1f), true);
            }

            // White bitmap-font story and location messages (TXTS from orbit.cfg).
            var med = Fonts.Medium;
            if (def != null && med != null)
            {
                float lineH = med.LineAdvance(k);
                foreach (var td in def.Texts)
                {
                    string msg = (td.Text ?? "")
                        .Replace("\\P", "\n\n").Replace("\\p", "\n\n")
                        .Replace("\\N", "\n").Replace("\\n", "\n").Replace("\r", "");
                    var lines = med.Wrap(msg, td.Width * k, k);
                    for (int i = 0; i < lines.Count; i++)
                    {
                        med.Draw(this, new Vector2(origin.X + td.X * k, origin.Y + td.Y * k + i * lineH),
                            lines[i], Colors.White, k);
                    }
                }
            }

            // Original prompt (blue font) once the level is loaded and ready.
            if (Gm.TransitionWaiting && Gm.Scripts != null)
            {
                string prompt = Gm.Scripts.Orbit?.PathStr("general/prompt", "Press <ENTER> to continue") ?? "Press <ENTER> to continue";
                var blue = Fonts.Blue ?? med;
                if (blue != null && !string.IsNullOrEmpty(prompt))
                {
                    float x = origin.X + (640f - blue.Measure(prompt, k)) * 0.5f;
                    blue.Draw(this, new Vector2(x, origin.Y + 448f * k), prompt,
                        new Color(0.55f, 0.72f, 1f, 1f), k);
                }
            }

            // Pure-blue load bar 640x14 at y=466, growing from left to right.
            float bw = 640f * Mathf.Clamp(progress, 0f, 1f);
            DrawRect(new Rect2(origin.X, origin.Y + 466f * k, bw * k, 14f * k), new Color(0f, 0f, 1f, 1f), true);
        }
    }
}
