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
    /// the original art/hud bitmaps; every word and number is drawn with the crisp
    /// native Godot vector font from the modernized briefing screen, with the exact
    /// original 2001 strings.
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

        // Briefing banner paging.  Only ONE message - the queue head held in
        // Gm.BriefingText - is ever laid out or drawn; later messages stay in
        // Gm's queue and are reported only as "Queued: N" until advanced.
        private string _briefText;
        private float _briefScale = -1f;
        private List<string> _briefLines = new List<string>();
        private int _briefPage;
        private int _briefPx = 18;
        /// <summary>Rebuilds the single-head briefing layout snapshot (used by smoke).</summary>
        public void RefreshBriefingLayout() { EnsureBriefText(Mathf.Max(0.1f, K)); }
        public string ActiveBriefingText => _briefText ?? "";
        public int ActiveBriefingLines => _briefLines != null ? _briefLines.Count : 0;

        private int HullNumber => Mathf.Clamp((Gm?.Player?.HullId ?? 601) - 600, 1, 4);
        private int ShieldTier => Mathf.Clamp((Gm?.Player?.ShieldId ?? 401) - 400, 1, 4);
        private int EngineTier => Mathf.Clamp((Gm?.Player?.EngineId ?? 501) - 500, 1, 4);

        private bool _enterWasDown;

        /// <summary>Exact briefing advance prompt text (Enter label instead of the raw key token).</summary>
        public static string BriefingPrompt(int queued)
            => "Press ENTER to continue";

        /// <summary>
        /// Advances one briefing page or dequeues the next queued message. Enter, left
        /// click, and gamepad A all reach this through _Process. Returns true when the
        /// briefing pane is open (so the click is consumed and does not toggle a gun).
        /// </summary>
        public bool TryAdvanceBriefing(float k, bool pressed)
        {
            if (Gm == null || Gm.BriefingTimer <= 0f || !pressed) return false;
            if (Gm.BriefingAge <= 0.3f) return true;
            EnsureBriefText(k);
            int pages = _briefLines != null ? Mathf.Max(1, (_briefLines.Count + 2) / 3) : 1;
            if (_briefPage + 1 < pages) _briefPage++;
            else Gm.AdvanceBriefing();
            return true;
        }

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
            // Physical Enter is always accepted in addition to the rebindable advance
            // action (which also carries gamepad A / flight button 3).
            bool enterNow = Input.IsKeyPressed(Key.Enter) || Input.IsKeyPressed(Key.KpEnter);
            bool enterPressed = enterNow && !_enterWasDown;
            _enterWasDown = enterNow;
            // Original hud.advanceText(): every press shows the next page or the next queued
            // message; the pane stays open until the queue is empty and the player advances.
            bool advPressed = Gm.Controls.JustPressed(Controls.AdvanceText) || enterPressed || Gm.Controls.UiLeftClicked;
            if (TryAdvanceBriefing(k, advPressed)) return;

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

        private int SmallPx => Mathf.Max(10, Mathf.RoundToInt(11.5f * K));

        /// <summary>Crisp vector HUD text with a dark shadow for high contrast over the 3D view.</summary>
        private void HudText(Vector2 baseline, string text, int px, Color col, HorizontalAlignment align = HorizontalAlignment.Left, float width = -1f)
        {
            if (string.IsNullOrEmpty(text)) return;
            Ui.TextShadow(this, baseline, text, px, col, align, width);
        }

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
                DrawEnemyHealthBars();
                DrawBriefing();
                DrawNotifications(s);
                if (p.IsDead) DrawDeathOverlay(s);
                DrawReticle(mouse);
            }
            if (drawCursor) Ui.CursorAt(this, mouse, k);
        }

        /// <summary>
        /// Screen-projected enemy health bars (original fx_hpBar): screenX/10 wide,
        /// screenY/64 high, black backing with a blue frame, fill width = Hp/MaxHp and
        /// green -> yellow -> red colour from EnemyAI.HpColor. Drawn above awake or
        /// damaged enemies that are on screen.
        /// </summary>
        private void DrawEnemyHealthBars()
        {
            if (Gm?.Camera == null || Gm.Enemies == null || Gm.Player == null || Gm.Player.IsDead) return;
            var cam = Gm.Camera;
            float w = Mathf.Clamp(Mathf.Round(Size.X / 12f), 64f, 132f);
            float h = Mathf.Max(8f, Mathf.Round(Size.Y / 64f));
            foreach (var e in Gm.Enemies)
            {
                if (e == null || !e.ShowHealthBar) continue;
                Vector3 wp = e.Pos + Vector3.Up * (e.Radius + 2.8f);
                if (cam.IsPositionBehind(wp)) continue;
                Vector2 sp = cam.UnprojectPosition(wp);
                if (sp.X < -w || sp.Y < -h || sp.X > Size.X + w || sp.Y > Size.Y + h) continue;
                if (Gm.Player.Pos.DistanceTo(e.Pos) > 230f) continue;
                float frac = Mathf.Clamp(e.HealthFrac, 0f, 1f);
                float x = Mathf.Clamp(Mathf.Round(sp.X - w * 0.5f), 4f, Mathf.Max(4f, Size.X - w - 4f));
                float y = Mathf.Clamp(Mathf.Round(sp.Y - h), 4f, Mathf.Max(4f, Size.Y - h - 4f));
                DrawRect(new Rect2(x, y, w, h), new Color(0f, 0f, 0f, 0.82f), true);
                float fw = (w - 4f) * frac;
                if (fw > 0.5f)
                {
                    DrawRect(new Rect2(x + 2f, y + 2f, fw, h - 4f), EnemyAI.HpColor(frac), true);
                    DrawRect(new Rect2(x + 2f, y + 2f, fw, Mathf.Max(1f, (h - 4f) * 0.28f)), new Color(1f, 1f, 1f, 0.25f), true);
                }
                DrawRect(new Rect2(x + 0.75f, y + 0.75f, w - 1.5f, h - 1.5f), new Color(50f / 255f, 100f / 255f, 1f, 0.95f), false, 1.5f);
            }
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

            // secondary launcher slots: 3 icons at (193/232/271, 98), 20x20 + crisp count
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
                // Exact ammo number next to the launcher icon, in the crisp HUD font.
                HudText(new Vector2((x + 22f) * k, (StripTop + 102f) * k + SmallPx * 0.82f),
                    sec.Ammo.ToString(), SmallPx, new Color(0.97f, 0.99f, 1f));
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
            // Cargo hold and Malidium (credits) counters, exact numbers in crisp vector
            // text right-aligned inside the 54 px gauge field (old Fonts.Small.DrawRight).
            float rx = (dw - 228f) * k;
            float rw = 54f * k;
            HudText(new Vector2(rx, (StripTop + 96f) * k + SmallPx * 0.82f),
                Mathf.FloorToInt(p.Cargo).ToString(), SmallPx, new Color(0.97f, 0.99f, 1f), HorizontalAlignment.Right, rw);
            HudText(new Vector2(rx, (StripTop + 112f) * k + SmallPx * 0.82f),
                Gm.Stash.ToString(), SmallPx, new Color(1f, 0.9f, 0.55f), HorizontalAlignment.Right, rw);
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
            if (Gm == null) { _briefText = ""; _briefLines.Clear(); return; }
            // Snapshot only the single active queue-head message; never join
            // queued strings into the layout.
            string head = Gm.BriefingText ?? "";
            if (_briefText == head && Mathf.IsEqualApprox(_briefScale, k)) return;
            _briefText = head;
            _briefScale = k;
            _briefPage = 0;
            _briefLines = new List<string>();
            if (string.IsNullOrEmpty(_briefText)) return;
            _briefPx = Mathf.Max(13, Mathf.RoundToInt(13.5f * k));
            float maxW = 410f * k;
            foreach (var para in _briefText.Replace("\r", "").Split('\n'))
            {
                if (para.Length == 0) { _briefLines.Add(""); continue; }
                string cur = "";
                foreach (var word in para.Split(' '))
                {
                    string trial = cur.Length == 0 ? word : cur + " " + word;
                    if (cur.Length > 0 && Ui.Measure(trial, _briefPx).X > maxW)
                    {
                        _briefLines.Add(cur);
                        cur = word;
                    }
                    else cur = trial;
                }
                _briefLines.Add(cur);
            }
        }

        private void DrawBriefing()
        {
            if (Gm == null || Gm.BriefingTimer <= 0f || string.IsNullOrEmpty(Gm.BriefingText)) return;
            float k = K;
            float dw = DW;
            EnsureBriefText(k);
            if (_briefLines.Count == 0) return;
            float bx = (dw - 458f) * 0.5f;
            float boxX = Mathf.Round(bx * k), boxY = Mathf.Round(8f * k);
            float boxW = Mathf.Round(458f * k);
            int px = _briefPx;
            int lineH = Mathf.RoundToInt(px * 1.16f);
            int start = _briefPage * 3;
            int shownLines = Mathf.Clamp(_briefLines.Count - start, 0, 3);
            float padX = 16f * k;
            float firstBase = boxY + 12f * k + px * 0.86f;
            float lastBase = firstBase + Mathf.Max(0, shownLines - 1) * lineH;
            int spx = SmallPx;
            float pillH = spx + 12f;
            // Keep the prompt pill below the last text line on every resolution.
            float minBoxH = (lastBase + px * 0.34f - boxY) + pillH + 22f * k;
            float boxH = Mathf.Round(Mathf.Max(102f * k, minBoxH));
            // Shared modern-classic briefing banner: dark translucent panel, crisp border,
            // gold top trim and green corner brackets (same family as the menus).
            Ui.ModernPanel(this, new Rect2(boxX, boxY, boxW, boxH));
            for (int line = 0; line < shownLines; line++)
            {
                HudText(new Vector2(boxX + padX, firstBase + line * lineH), _briefLines[start + line], px,
                    new Color(0.97f, 0.99f, 1f));
            }

            int pages = Mathf.Max(1, (_briefLines.Count + 2) / 3);
            int left = pages - _briefPage - 1 + Gm.BriefingQueued;
            // Exact prompt: "Press ENTER to continue" (plus the original Queued count).
            const string adv1 = "Press ";
            const string key = "ENTER";
            const string suffix = " to continue";
            string prompt = BriefingPrompt(left);
            string queuedLabel = left > 0 ? "Queued: " + left : "";
            // Prompt bar: modern pill inside the banner with ENTER in classic gold
            // and the rest of the 2001 prompt string in pale green-white.  The pill
            // is wide enough for the queued counter so the labels never collide.
            float promptW = Mathf.Max(Ui.Measure(prompt, spx).X + 26f, 190f * k);
            if (queuedLabel.Length > 0) promptW += Ui.Measure(queuedLabel, spx).X + 12f;
            float px0 = Mathf.Round(boxX + 14f * k);
            float py0 = Mathf.Round(boxY + boxH - pillH - 9f * k);
            Rect2 pill = new Rect2(px0, py0, promptW, pillH);
            DrawRect(pill, new Color(0.045f, 0.085f, 0.16f, 0.92f), true);
            DrawRect(pill, new Color(0.45f, 0.68f, 0.95f, 0.72f), false, 1.5f);
            DrawRect(new Rect2(pill.Position.X + 1.5f, pill.Position.Y + 1.5f, 2.5f, pill.Size.Y - 3f), new Color(0.42f, 0.9f, 0.6f, 0.9f), true);
            float ty = py0 + (pillH - Ui.Font.GetHeight(spx)) * 0.5f + Ui.Font.GetAscent(spx);
            float tx = px0 + 11f;
            Color cPre = new Color(0.78f, 0.92f, 1f), cKey = new Color(1f, 0.86f, 0.46f);
            Ui.TextShadow(this, new Vector2(tx, ty), adv1, spx, cPre);
            tx += Ui.Measure(adv1, spx).X;
            Ui.TextShadow(this, new Vector2(tx, ty), key, spx, cKey);
            tx += Ui.Measure(key, spx).X;
            Ui.TextShadow(this, new Vector2(tx, ty), suffix, spx, cPre);
            // Queued count is a separate dim label so the prompt string itself stays exact.
            if (queuedLabel.Length > 0)
            {
                tx += Ui.Measure(suffix, spx).X + 12f;
                Ui.TextShadow(this, new Vector2(tx, ty), queuedLabel, spx, new Color(0.78f, 0.92f, 1f, 0.8f));
            }
        }

        private void DrawNotifications(Vector2 s)
        {
            if (Gm.Notifications.Count == 0) return;
            float k = K;
            int px = Mathf.Max(12, Mathf.RoundToInt(12.5f * k));
            float cx = s.X * 0.5f;
            float y = (StripTop - 8f) * k;
            int shown = 0;
            for (int i = Gm.Notifications.Count - 1; i >= 0 && shown < 4; i--)
            {
                var n = Gm.Notifications[i];
                if (string.IsNullOrEmpty(n.Text)) continue;
                float age = Gm.GameTime - n.Time;
                float a = Mathf.Clamp(1f - (age - 3.8f) / 1.2f, 0f, 1f);
                if (a <= 0.01f) continue;
                shown++;
                float tw = Ui.Measure(n.Text, px).X;
                float pw = tw + 42f, ph = px + 16f;
                Rect2 r = new Rect2(Mathf.Round(cx - pw * 0.5f), Mathf.Round(y - ph), pw, ph);
                // Modern translucent notification pill with crisp border, classic green
                // side accent and gold vector text.
                DrawRect(new Rect2(r.Position + new Vector2(2f, 3f), r.Size), new Color(0f, 0f, 0f, 0.28f * a), true);
                DrawRect(r, new Color(0.028f, 0.052f, 0.11f, 0.86f * a), true);
                DrawRect(r, new Color(0.45f, 0.68f, 0.95f, 0.72f * a), false, 1.5f);
                DrawRect(new Rect2(r.Position.X + 1.5f, r.Position.Y + 1.5f, 3f, r.Size.Y - 3f), new Color(0.42f, 0.9f, 0.6f, 0.92f * a), true);
                DrawRect(new Rect2(r.Position.X + 4.5f, r.Position.Y + 1.5f, r.Size.X - 6f, 1.8f), new Color(1f, 0.82f, 0.42f, 0.8f * a), true);
                HudText(new Vector2(r.Position.X, r.Position.Y + 8f + px * 0.82f), n.Text, px,
                    new Color(1f, 0.92f, 0.65f, a), HorizontalAlignment.Center, pw);
                y -= ph + 6f;
            }
        }

        private void DrawDeathOverlay(Vector2 s)
        {
            float k = K;
            // Original hud.setRespawnMessage: destroyed1 + fire key + destroyed2 (messages.cfg /hud).
            string d1 = Gm.Scripts.HudText("destroyed1"); if (string.IsNullOrEmpty(d1)) d1 = "-Ship Destroyed- Press ";
            string d2 = Gm.Scripts.HudText("destroyed2"); if (string.IsNullOrEmpty(d2)) d2 = " to re-construct";
            string msg = d1 + Gm.Controls.Label(Controls.Fire) + d2;
            int px = Mathf.Max(16, Mathf.RoundToInt(20f * k));
            while (px > 12 && Ui.Measure(msg, px).X > s.X - 48f) px--;
            float tw = Ui.Measure(msg, px).X;
            float pw = tw + 64f, ph = px + 38f;
            Rect2 r = new Rect2(Mathf.Round(s.X * 0.5f - pw * 0.5f), Mathf.Round(s.Y * 0.46f - ph * 0.5f), pw, ph);
            Ui.ModernPanel(this, r, 1f, new Color(1f, 0.4f, 0.32f, 0.95f), new Color(1f, 0.62f, 0.38f, 0.95f));
            DrawRect(new Rect2(r.Position.X + 4f, r.Position.Y + 6.5f, r.Size.X - 8f, 14f), new Color(0.55f, 0.08f, 0.06f, 0.30f), true);
            HudText(new Vector2(r.Position.X, r.Position.Y + ph * 0.5f + px * 0.36f), msg, px,
                new Color(1f, 0.92f, 0.88f), HorizontalAlignment.Center, pw);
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

        /// <summary>Clean modern prompt shown on the loading / sector briefing screen.</summary>
        public const string ContinuePrompt = "Press ENTER or Click to continue";

        private static string CleanLoadText(string msg)
        {
            return (msg ?? "")
                .Replace("\\P", "\n\n").Replace("\\p", "\n\n")
                .Replace("\\N", "\n").Replace("\\n", "\n").Replace("\r", "")
                .Trim();
        }

        private void DrawCornerBrackets(Rect2 r, Color c, float len, float wid)
        {
            DrawLine(new Vector2(r.Position.X, r.Position.Y), new Vector2(r.Position.X + len, r.Position.Y), c, wid);
            DrawLine(new Vector2(r.Position.X, r.Position.Y), new Vector2(r.Position.X, r.Position.Y + len), c, wid);
            DrawLine(new Vector2(r.End.X, r.Position.Y), new Vector2(r.End.X - len, r.Position.Y), c, wid);
            DrawLine(new Vector2(r.End.X, r.Position.Y), new Vector2(r.End.X, r.Position.Y + len), c, wid);
            DrawLine(new Vector2(r.Position.X, r.End.Y), new Vector2(r.Position.X + len, r.End.Y), c, wid);
            DrawLine(new Vector2(r.Position.X, r.End.Y), new Vector2(r.Position.X, r.End.Y - len), c, wid);
            DrawLine(new Vector2(r.End.X, r.End.Y), new Vector2(r.End.X - len, r.End.Y), c, wid);
            DrawLine(new Vector2(r.End.X, r.End.Y), new Vector2(r.End.X, r.End.Y - len), c, wid);
        }

        /// <summary>
        /// Modernized sector briefing / loading screen.  It keeps the original orbit.cfg
        /// story and sector words verbatim and the original sector art (planet grid plus
        /// sector minimap preview), but draws every word with the native Godot vector
        /// font in the same clean style as the Title / Difficulty / Controls menus:
        /// dark briefing panel, gold sector headline, crisp wrapped story, modern
        /// progress bar and a clean "Press ENTER or Click to continue" prompt.
        /// </summary>
        private void DrawTransition(Vector2 s)
        {
            float w = s.X, h = s.Y;
            DrawRect(new Rect2(Vector2.Zero, s), new Color(0.015f, 0.025f, 0.06f), true);
            var def = Gm.LoadScreen;
            string pic = def != null && !string.IsNullOrEmpty(def.Pic) ? def.Pic : "art/load/1to1";
            var tex = Assets.Texture(pic);
            bool hasArt = tex != null;
            Rect2 art = new Rect2(0f, 0f, w, h);
            if (hasArt)
            {
                // Full-bleed original 640x480 sector art: planet, grid and minimap preview.
                float tw = Mathf.Max(1f, tex.GetWidth()), th = Mathf.Max(1f, tex.GetHeight());
                float sc = Mathf.Max(w / tw, h / th);
                float aw = tw * sc, ah = th * sc;
                art = new Rect2((w - aw) * 0.5f, (h - ah) * 0.5f, aw, ah);
                DrawTextureRect(tex, art, false, new Color(0.84f, 0.88f, 0.98f, 1f));
            }
            else
            {
                var alt = Assets.Texture("art/menu/dosplash");
                if (alt != null) Ui.TextureKept(this, alt, new Rect2(0f, 0f, w, h), new Color(0.5f, 0.55f, 0.7f));
            }

            // Dark scrims: left briefing side and the bottom loading strip (the strip
            // also hides the old baked meter bars of the 640x480 art on 4:3 / 16:10).
            float panelX = Mathf.Round(w * 0.055f);
            float panelW = Mathf.Min(Mathf.Clamp(w * 0.46f, 440f, 800f), w - panelX * 2f);
            float panelY = Mathf.Round(h * 0.085f);
            float bottomZone = Mathf.Clamp(h * 0.22f, 126f, 170f);
            float panelH = Mathf.Max(160f, Mathf.Min(Mathf.Round(h * 0.77f), h - panelY - bottomZone));
            DrawRect(new Rect2(0f, 0f, panelX + panelW + 140f, h), new Color(0.01f, 0.02f, 0.05f, 0.34f), true);
            DrawRect(new Rect2(0f, 0f, panelX + panelW + 20f, h), new Color(0.01f, 0.02f, 0.05f, 0.44f), true);
            DrawRect(new Rect2(0f, h * 0.84f, w, h * 0.16f), new Color(0.01f, 0.02f, 0.05f, 0.90f), true);

            Rect2 panel = new Rect2(panelX, panelY, panelW, panelH);
            Ui.ModernPanel(this, panel, 1f, new Color(0.45f, 0.68f, 0.95f, 0.8f));

            float pad = Mathf.Clamp(h * 0.04f, 22f, 36f);
            float textX = panel.Position.X + pad;
            float textW = panel.Size.X - pad * 2f;
            float y = panel.Position.Y + pad;

            // Header tag + gold sector headline from the original load/Mineco-style labels.
            int tagSize = Mathf.RoundToInt(Mathf.Clamp(h * 0.020f, 12, 16));
            Ui.Text(this, new Vector2(textX, y + tagSize), "SECTOR BRIEFING", tagSize, new Color(0.62f, 0.82f, 1f, 0.95f));
            y += tagSize + 16f;

            string headline = MenuUI.TitleText;
            string subline = "";
            if (def != null && def.Texts.Count > 1)
            {
                headline = CleanLoadText(def.Texts[1].Text);
                var subs = new List<string>();
                for (int i = 2; i < def.Texts.Count; i++) subs.Add(CleanLoadText(def.Texts[i].Text));
                subline = string.Join("   /   ", subs);
            }
            // Shrink the headline until it fits the panel on every aspect ratio.
            int headSize = Mathf.RoundToInt(Mathf.Clamp(h * 0.046f, 24, 44));
            while (headSize > 20 && Ui.Measure(headline, headSize).X > textW) headSize--;
            Ui.TextShadow(this, new Vector2(textX, y + headSize), headline, headSize, new Color(1f, 0.86f, 0.45f));
            y += headSize + 14f;
            if (!string.IsNullOrEmpty(subline))
            {
                int subSize = Mathf.RoundToInt(Mathf.Clamp(h * 0.024f, 14, 21));
                Color subCol = new Color(0.74f, 0.86f, 1f);
                if (Ui.Measure(subline, subSize).X > textW)
                {
                    // Two-line wrap keeps the full sector wording readable on narrow panels.
                    float sh = Ui.Font.GetMultilineStringSize(subline, HorizontalAlignment.Left, textW, subSize).Y;
                    Ui.Wrapped(this, new Vector2(textX, y + subSize), textW, subline, subSize, subCol);
                    y += sh + 6f;
                }
                else
                {
                    Ui.Text(this, new Vector2(textX, y + subSize), subline, subSize, subCol);
                    y += subSize + 8f;
                }
            }
            y += 14f;
            DrawRect(new Rect2(textX, y, textW, 1.5f), new Color(0.4f, 0.55f, 0.75f, 0.5f), true);
            y += 22f;

            // Story body: exact original words from orbit.cfg TXTS, vector-wrapped to fit.
            string body = def != null && def.Texts.Count > 0 ? CleanLoadText(def.Texts[0].Text) : "";
            float bodyH = panel.Position.Y + panel.Size.Y - pad - y;
            if (!string.IsNullOrEmpty(body) && bodyH > 20f)
            {
                int bodySize = Mathf.RoundToInt(Mathf.Clamp(h * 0.0265f, 15, 24));
                int minSize = Mathf.RoundToInt(Mathf.Clamp(h * 0.018f, 12, 15));
                while (bodySize > minSize && Ui.Font.GetMultilineStringSize(body, HorizontalAlignment.Left, textW, bodySize).Y > bodyH)
                    bodySize--;
                Ui.Wrapped(this, new Vector2(textX, y + bodySize), textW, body, bodySize, new Color(0.89f, 0.93f, 0.99f));
            }

            // Crisp frame and caption around the original sector minimap preview in the art.
            if (hasArt)
            {
                float asc = art.Size.X / 640f;
                Rect2 mr = new Rect2(art.Position.X + 500f * asc, art.Position.Y + 322f * asc, 92f * asc, 66f * asc);
                if (mr.Position.Y > 0f && mr.End.Y < h && mr.Position.X < w)
                {
                    DrawCornerBrackets(mr, new Color(0.55f, 0.88f, 1f, 0.95f), Mathf.Max(8f, mr.Size.X * 0.16f), Mathf.Max(2f, asc * 1.3f));
                    int capSize = Mathf.RoundToInt(Mathf.Clamp(h * 0.019f, 11, 15));
                    Ui.Text(this, new Vector2(mr.Position.X, Mathf.Min(h - 4f, mr.End.Y + capSize + 10f)), "SECTOR MAP", capSize, new Color(0.72f, 0.87f, 1f, 0.92f));
                }
            }

            // Modern progress bar: status + percent above a thin cyan bar with a red marker.
            float t = Gm.TransitionWaiting ? 1f : 1f - Mathf.Clamp(Gm.TransitionTimer / 4.6f, 0f, 1f);
            float progress = Mathf.Clamp(0.26f + 0.74f * t, 0f, 1f);
            float barW = Mathf.Min(panelW, w * 0.46f);
            float barX = Mathf.Round((w - barW) * 0.5f);
            float barY = h - 24f;
            float barH = 8f;
            int stSize = Mathf.RoundToInt(Mathf.Clamp(h * 0.018f, 11, 14));
            Color stCol = new Color(0.68f, 0.82f, 0.98f, 0.95f);
            float statusY = barY - 8f;
            Ui.Text(this, new Vector2(barX, statusY), Gm.TransitionWaiting ? "SECTOR READY" : "LOADING SECTOR...", stSize, stCol);
            Ui.Text(this, new Vector2(barX, statusY), Mathf.RoundToInt(progress * 100f) + "%", stSize, stCol, HorizontalAlignment.Right, barW);
            DrawRect(new Rect2(barX, barY, barW, barH), new Color(0.08f, 0.13f, 0.22f, 0.95f), true);
            DrawRect(new Rect2(barX, barY, barW, barH), new Color(0.35f, 0.5f, 0.72f, 0.55f), false, 1f);
            float fillW = barW * progress;
            if (fillW > 0.5f)
            {
                DrawRect(new Rect2(barX, barY, fillW, barH), new Color(0.34f, 0.72f, 1f, 0.95f), true);
                if (fillW > 5f) DrawRect(new Rect2(barX + fillW - 5f, barY, 5f, barH), new Color(0.88f, 0.97f, 1f, 1f), true);
            }
            if (def != null && def.HasDot)
            {
                // Original red progress dot, now a crisp vector marker riding the bar.
                Vector2 dot = new Vector2(barX + fillW, barY + barH * 0.5f);
                DrawCircle(dot, 7f, new Color(1f, 0.16f, 0.32f, 0.30f));
                DrawCircle(dot, 4.5f, new Color(1f, 0.28f, 0.40f, 1f));
                DrawCircle(dot, 1.8f, new Color(1f, 0.86f, 0.88f, 1f));
            }

            // Clean modern continue prompt once the level is loaded and ready.  The
            // panel bottom reserve keeps this pill clear of the story at every size.
            if (Gm.TransitionWaiting)
            {
                int ps = Mathf.RoundToInt(Mathf.Clamp(h * 0.027f, 15, 23));
                Vector2 ts = Ui.Measure(ContinuePrompt, ps);
                float pw = ts.X + 72f, ph = ps + 26f;
                Vector2 m = GetGlobalMousePosition();
                Rect2 pr = new Rect2(Mathf.Round(w * 0.5f - pw * 0.5f), Mathf.Round(h - 44f - ph), pw, ph);
                bool hov = pr.HasPoint(m);
                float pulse = 0.5f + 0.5f * Mathf.Sin((float)Time.GetTicksMsec() * 0.0045f);
                Ui.ModernPanel(this, pr, 1f, new Color(0.55f, 0.85f, 1f, 0.65f + 0.35f * pulse), null, false);
                if (hov) DrawRect(new Rect2(pr.Position.X + 2f, pr.Position.Y + 2f, pr.Size.X - 4f, pr.Size.Y - 4f), new Color(0.16f, 0.46f, 0.78f, 0.35f), true);
                Ui.Text(this, new Vector2(pr.Position.X, pr.Position.Y + ph * 0.5f + ps * 0.36f), ContinuePrompt, ps,
                    new Color(1f, 0.94f, 0.72f), HorizontalAlignment.Center, pw);
            }
        }
    }
}
