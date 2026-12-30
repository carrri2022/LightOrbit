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
            float ty = r.Position.Y + r.Size.Y * 0.5f + fontSize * 0.36f;
            c.DrawString(Font, new Vector2(r.Position.X, ty), label, HorizontalAlignment.Center, r.Size.X, fontSize, text);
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
