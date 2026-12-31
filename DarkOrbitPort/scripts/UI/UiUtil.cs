using Godot;
using DarkOrbitPort.Core;

namespace DarkOrbitPort.UI
{
    /// <summary>Small immediate-mode drawing helpers shared by all custom-drawn UI canvases.</summary>
    public static class Ui
    {
        public static Font Font => ThemeDB.FallbackFont;

        public static void Text(CanvasItem c, Vector2 pos, string text, int size, Color color, HorizontalAlignment align = HorizontalAlignment.Left, float width = -1f)
        {
            if (string.IsNullOrEmpty(text)) return;
            c.DrawString(Font, pos, text, align, width, size, color);
        }

        public static void TextShadow(CanvasItem c, Vector2 pos, string text, int size, Color color, HorizontalAlignment align = HorizontalAlignment.Left, float width = -1f)
        {
            if (string.IsNullOrEmpty(text)) return;
            c.DrawString(Font, pos + new Vector2(1.5f, 1.5f), text, align, width, size, new Color(0f, 0f, 0f, 0.8f));
            c.DrawString(Font, pos, text, align, width, size, color);
        }

        public static Vector2 Measure(string text, int size)
        {
            return Font.GetStringSize(text ?? "", HorizontalAlignment.Left, -1f, size);
        }

        public static float LineHeight(int size)
        {
            return Font.GetHeight(size) + 2f;
        }

        public static void Wrapped(CanvasItem c, Vector2 pos, float width, string text, int size, Color color)
        {
            if (string.IsNullOrEmpty(text)) return;
            c.DrawMultilineString(Font, pos, text, HorizontalAlignment.Left, width, size, -1, color);
        }

        public static void Panel(CanvasItem c, Rect2 r, Color fill, Color border, float bw = 2f)
        {
            c.DrawRect(r, fill, true);
            if (bw > 0f && border.A > 0.001f) c.DrawRect(r, border, false, bw);
        }

        public static void Bar(CanvasItem c, Rect2 r, float frac, Color fill, Color bg)
        {
            c.DrawRect(r, bg, true);
            frac = Mathf.Clamp(frac, 0f, 1f);
            if (frac > 0.001f) c.DrawRect(new Rect2(r.Position, new Vector2(r.Size.X * frac, r.Size.Y)), fill, true);
            c.DrawRect(r, new Color(1f, 1f, 1f, 0.28f), false, 1f);
        }

        public static void TextureFit(CanvasItem c, Texture2D tex, Rect2 dst, Color? mod = null)
        {
            if (tex != null) c.DrawTextureRect(tex, dst, false, mod ?? Colors.White);
        }

        public static Rect2 FitRect(Texture2D tex, Rect2 box)
        {
            if (tex == null) return box;
            float tw = tex.GetWidth(), th = tex.GetHeight();
            if (tw <= 0f || th <= 0f) return box;
            float ia = tw / th, ba = box.Size.X / Mathf.Max(0.001f, box.Size.Y);
            if (ia > ba)
            {
                float h = box.Size.X / ia;
                return new Rect2(box.Position.X, box.Position.Y + (box.Size.Y - h) * 0.5f, box.Size.X, h);
            }
            float w = box.Size.Y * ia;
            return new Rect2(box.Position.X + (box.Size.X - w) * 0.5f, box.Position.Y, w, box.Size.Y);
        }

        public static void TextureKept(CanvasItem c, Texture2D tex, Rect2 box, Color? mod = null)
        {
            if (tex == null) return;
            c.DrawTextureRect(tex, FitRect(tex, box), false, mod ?? Colors.White);
        }

        /// <summary>Draws a clickable button; returns the rectangle so callers can hit-test it.</summary>
        public static void Button(CanvasItem c, Rect2 r, string label, bool hover, bool enabled = true, bool primary = false, int fontSize = 20)
        {
            Color fill, border, text;
            if (!enabled)
            {
                fill = new Color(0.12f, 0.14f, 0.18f, 0.85f);
                border = new Color(0.3f, 0.33f, 0.4f);
                text = new Color(0.5f, 0.53f, 0.6f);
            }
            else if (primary)
            {
                fill = hover ? new Color(0.18f, 0.55f, 0.85f, 0.98f) : new Color(0.1f, 0.38f, 0.65f, 0.95f);
                border = hover ? new Color(0.75f, 0.95f, 1f) : new Color(0.45f, 0.8f, 1f);
                text = Colors.White;
            }
            else
            {
                fill = hover ? new Color(0.2f, 0.32f, 0.48f, 0.97f) : new Color(0.08f, 0.13f, 0.22f, 0.92f);
                border = hover ? new Color(0.65f, 0.88f, 1f) : new Color(0.3f, 0.45f, 0.62f);
                text = hover ? Colors.White : new Color(0.86f, 0.92f, 1f);
            }
            c.DrawRect(r, fill, true);
            c.DrawRect(r, border, false, hover && enabled ? 2f : 1.5f);
            // Classic gold top trim shared with the HUD/bay panels.
            if (enabled && r.Size.Y > 8f)
                c.DrawRect(new Rect2(r.Position.X + 2f, r.Position.Y + 2f, Mathf.Max(0f, r.Size.X - 4f), 1.8f),
                    new Color(1f, 0.82f, 0.42f, primary ? 0.85f : hover ? 0.75f : 0.32f), true);
            float ty = r.Position.Y + r.Size.Y * 0.5f + fontSize * 0.36f;
            c.DrawString(Font, new Vector2(r.Position.X, ty), label, HorizontalAlignment.Center, r.Size.X, fontSize, text);
        }

        // ------------------------------------------------------------------ modern-classic theme
        // Shared dark-translucent panels with crisp borders, sharp vector type and
        // the classic Dark Orbit gold top trim + green accent brackets (used by the
        // HUD briefing, status notifications, death banner and RepairBayUI panels).
        public static readonly Color ThemeGold = new Color(1f, 0.82f, 0.42f);
        public static readonly Color ThemeGreen = new Color(0.42f, 0.9f, 0.6f);
        public static readonly Color ThemeBorder = new Color(0.4f, 0.6f, 0.85f, 0.85f);

        public static void ModernPanel(CanvasItem c, Rect2 r, float alpha = 1f, Color? border = null, Color? trim = null, bool brackets = true)
        {
            Color bd = border ?? ThemeBorder;
            Color tm = trim ?? ThemeGold;
            bd.A *= alpha;
            tm.A *= alpha;
            // soft drop shadow
            c.DrawRect(new Rect2(r.Position + new Vector2(3f, 4f), r.Size), new Color(0f, 0f, 0f, 0.32f * alpha), true);
            // dark translucent body with a subtle top sheen
            c.DrawRect(r, new Color(0.04f, 0.08f, 0.16f, 0.90f * alpha), true);
            float sheenH = Mathf.Min(16f, r.Size.Y * 0.28f);
            if (sheenH > 0.5f)
                c.DrawRect(new Rect2(r.Position + new Vector2(2f, 2f), new Vector2(Mathf.Max(0f, r.Size.X - 4f), sheenH)),
                    new Color(0.24f, 0.42f, 0.68f, 0.16f * alpha), true);
            // crisp double border
            c.DrawRect(r, bd, false, 2f);
            if (r.Size.X > 8f && r.Size.Y > 8f)
                c.DrawRect(r.Grow(-2.5f), new Color(0.7f, 0.88f, 1f, 0.13f * alpha), false, 1f);
            // classic gold trim along the top edge
            if (r.Size.X > 8f)
                c.DrawRect(new Rect2(r.Position.X + 2f, r.Position.Y + 2f, r.Size.X - 4f, 2.5f), tm, true);
            // classic green corner brackets (bottom-left and top-right)
            if (brackets && r.Size.X > 20f && r.Size.Y > 16f)
            {
                Color g = ThemeGreen; g.A *= alpha * 0.95f;
                float len = Mathf.Min(12f, Mathf.Min(r.Size.X, r.Size.Y) * 0.22f);
                float wid = 2f;
                c.DrawLine(new Vector2(r.Position.X + 3f, r.End.Y - 3f), new Vector2(r.Position.X + 3f + len, r.End.Y - 3f), g, wid);
                c.DrawLine(new Vector2(r.Position.X + 3f, r.End.Y - 3f), new Vector2(r.Position.X + 3f, r.End.Y - 3f - len), g, wid);
                c.DrawLine(new Vector2(r.End.X - 3f, r.Position.Y + 3f), new Vector2(r.End.X - 3f - len, r.Position.Y + 3f), g, wid);
                c.DrawLine(new Vector2(r.End.X - 3f, r.Position.Y + 3f), new Vector2(r.End.X - 3f, r.Position.Y + 3f + len), g, wid);
            }
        }

        /// <summary>Modern header band inside a panel: crisp vector title, divider line and green accent tick.</summary>
        public static void ModernHeader(CanvasItem c, Rect2 r, string title, int fontSize, Color textColor, float alpha = 1f)
        {
            c.DrawRect(r, new Color(0.06f, 0.11f, 0.2f, 0.82f * alpha), true);
            c.DrawRect(new Rect2(r.Position.X + r.Size.X * 0.18f, r.End.Y - 1.5f, r.Size.X * 0.64f, 1.5f), new Color(0.45f, 0.68f, 0.95f, 0.55f * alpha), true);
            c.DrawRect(new Rect2(r.Position.X + 4f, r.Position.Y + r.Size.Y * 0.5f - 5f, 2.5f, 10f), new Color(ThemeGreen.R, ThemeGreen.G, ThemeGreen.B, 0.9f * alpha), true);
            if (string.IsNullOrEmpty(title)) return;
            float th = Font.GetHeight(fontSize);
            float by = r.Position.Y + (r.Size.Y - th) * 0.5f + Font.GetAscent(fontSize);
            c.DrawString(Font, new Vector2(r.Position.X, by + 1f), title, HorizontalAlignment.Center, r.Size.X, fontSize, new Color(0f, 0f, 0f, 0.75f * alpha));
            Color tc = textColor; tc.A *= alpha;
            c.DrawString(Font, new Vector2(r.Position.X, by), title, HorizontalAlignment.Center, r.Size.X, fontSize, tc);
        }

        /// <summary>Modern button used by HUD/RepairBay panels; same palette as Ui.Button plus gold/green trim.</summary>
        public static void ModernButton(CanvasItem c, Rect2 r, string label, bool hover, bool enabled = true, bool active = false, bool primary = false, int fontSize = 12)
        {
            Color fill, border, text, trim;
            if (!enabled)
            {
                fill = new Color(0.12f, 0.14f, 0.18f, 0.85f);
                border = new Color(0.3f, 0.33f, 0.4f);
                text = new Color(0.5f, 0.53f, 0.6f);
                trim = new Color(0.3f, 0.34f, 0.4f, 0.5f);
            }
            else if (active || primary)
            {
                fill = hover || active ? new Color(0.18f, 0.55f, 0.85f, 0.98f) : new Color(0.1f, 0.38f, 0.65f, 0.95f);
                border = hover || active ? new Color(0.75f, 0.95f, 1f) : new Color(0.45f, 0.8f, 1f);
                text = Colors.White;
                trim = ThemeGold;
            }
            else if (hover)
            {
                fill = new Color(0.2f, 0.32f, 0.48f, 0.97f);
                border = new Color(0.65f, 0.88f, 1f);
                text = Colors.White;
                trim = ThemeGold;
            }
            else
            {
                fill = new Color(0.08f, 0.13f, 0.22f, 0.92f);
                border = new Color(0.3f, 0.45f, 0.62f);
                text = new Color(0.86f, 0.92f, 1f);
                trim = new Color(0.45f, 0.68f, 0.95f, 0.55f);
            }
            c.DrawRect(r, fill, true);
            c.DrawRect(r, border, false, hover || active ? 2f : 1.5f);
            if (r.Size.Y > 8f)
                c.DrawRect(new Rect2(r.Position.X + 2f, r.Position.Y + 2f, Mathf.Max(0f, r.Size.X - 4f), 1.8f), trim, true);
            if (active)
                c.DrawRect(new Rect2(r.Position.X + 2f, r.End.Y - 3.5f, Mathf.Max(0f, r.Size.X - 4f), 2f), ThemeGreen, true);
            if (!string.IsNullOrEmpty(label))
            {
                float th = Font.GetHeight(fontSize);
                float by = r.Position.Y + (r.Size.Y - th) * 0.5f + Font.GetAscent(fontSize);
                c.DrawString(Font, new Vector2(r.Position.X, by + 1f), label, HorizontalAlignment.Center, r.Size.X, fontSize, new Color(0f, 0f, 0f, 0.7f));
                c.DrawString(Font, new Vector2(r.Position.X, by), label, HorizontalAlignment.Center, r.Size.X, fontSize, text);
            }
        }

        /// <summary>Modern slim scroll button with a crisp vector triangle.</summary>
        public static void ModernArrow(CanvasItem c, Rect2 r, bool up, bool hover, bool enabled)
        {
            Color fill = !enabled ? new Color(0.03f, 0.045f, 0.075f, 0.6f)
                : hover ? new Color(0.12f, 0.26f, 0.44f, 0.95f) : new Color(0.05f, 0.09f, 0.16f, 0.88f);
            Color bd = !enabled ? new Color(0.26f, 0.3f, 0.38f, 0.45f)
                : hover ? new Color(0.72f, 0.92f, 1f, 0.95f) : new Color(0.36f, 0.52f, 0.72f, 0.8f);
            Color ic = !enabled ? new Color(0.38f, 0.42f, 0.5f, 0.65f)
                : hover ? new Color(1f, 0.9f, 0.55f) : new Color(0.75f, 0.9f, 1f, 0.92f);
            c.DrawRect(r, fill, true);
            c.DrawRect(r, bd, false, 1.5f);
            Vector2 ctr = r.Position + r.Size * 0.5f;
            float hw = Mathf.Min(r.Size.X * 0.26f, 6f);
            float hh = Mathf.Min(r.Size.Y * 0.28f, 5f);
            Vector2[] tri = up
                ? new[] { new Vector2(ctr.X - hw, ctr.Y + hh * 0.6f), new Vector2(ctr.X + hw, ctr.Y + hh * 0.6f), new Vector2(ctr.X, ctr.Y - hh * 0.7f) }
                : new[] { new Vector2(ctr.X - hw, ctr.Y - hh * 0.6f), new Vector2(ctr.X + hw, ctr.Y - hh * 0.6f), new Vector2(ctr.X, ctr.Y + hh * 0.7f) };
            c.DrawColoredPolygon(tri, ic);
        }

        public static void Cursor(CanvasItem c, Vector2 mouse)
        {
            var tex = Assets.Texture("art/hud/mousecursor");
            if (tex != null)
            {
                c.DrawTextureRect(tex, new Rect2(mouse - new Vector2(3f, 3f), new Vector2(26f, 26f)), false, Colors.White);
            }
            else
            {
                c.DrawCircle(mouse, 4f, Colors.White);
            }
        }

        /// <summary>Draws the original mouse cursor at the given UI scale (hot spot = top-left).</summary>
        public static void CursorAt(CanvasItem c, Vector2 mouse, float scale)
        {
            var tex = Assets.Texture("art/hud/mousecursor");
            if (tex != null)
            {
                float s = 16f * Mathf.Max(0.5f, scale);
                c.DrawTextureRect(tex, new Rect2(mouse, new Vector2(s, s)), false, Colors.White);
            }
            else
            {
                c.DrawCircle(mouse, 4f, Colors.White);
            }
        }

        public static Color Alpha(Color c, float a)
        {
            return new Color(c.R, c.G, c.B, c.A * a);
        }

        public static string FormatTime(double seconds)
        {
            int s = (int)System.Math.Max(0, seconds);
            int h = s / 3600, m = (s % 3600) / 60, sec = s % 60;
            return h > 0 ? $"{h}h {m:00}m {sec:00}s" : $"{m}m {sec:00}s";
        }
    }
}
