using System.Drawing;
using System.Drawing.Drawing2D;
using System.Drawing.Text;

namespace MagmaOverlay;

/// <summary>Общие приёмы рисования: скруглённые панели, текст с тенью, текст-перелив.</summary>
public static class Draw
{
    public static readonly Font UiFont = LoadFont();
    public static readonly Font UiSmall = new(UiFont.FontFamily, 8.5f, FontStyle.Regular, GraphicsUnit.Pixel);

    private static Font LoadFont()
    {
        try
        {
            // Шрифт, похожий на интерфейс мода: чистый, без засечек, есть во всех Windows 10/11.
            return new Font("Segoe UI Semibold", 10.5f, FontStyle.Regular, GraphicsUnit.Pixel);
        }
        catch
        {
            return SystemFonts.DefaultFont;
        }
    }

    public static GraphicsPath RoundRect(RectangleF r, float radius)
    {
        var path = new GraphicsPath();
        if (radius <= 0 || r.Width <= 0 || r.Height <= 0)
        {
            path.AddRectangle(r);
            return path;
        }
        radius = Math.Min(radius, Math.Min(r.Width, r.Height) / 2f);
        float d = radius * 2;
        path.AddArc(r.X, r.Y, d, d, 180, 90);
        path.AddArc(r.Right - d, r.Y, d, d, 270, 90);
        path.AddArc(r.Right - d, r.Bottom - d, d, d, 0, 90);
        path.AddArc(r.X, r.Bottom - d, d, d, 90, 90);
        path.CloseFigure();
        return path;
    }

    public static void Panel(Graphics g, RectangleF r, float radius, Color fill, Color? border = null)
    {
        using GraphicsPath path = RoundRect(r, radius);
        using var brush = new SolidBrush(fill);
        g.FillPath(brush, path);
        if (border is { } b)
        {
            using var pen = new Pen(b, 1f);
            g.DrawPath(pen, path);
        }
    }

    public static void TextShadow(Graphics g, string text, Font font, PointF p, Color color)
    {
        using var shadow = new SolidBrush(Color.FromArgb(140, 0, 0, 0));
        g.DrawString(text, font, shadow, p.X + 1, p.Y + 1);
        using var brush = new SolidBrush(color);
        g.DrawString(text, font, brush, p.X, p.Y);
    }

    public static void Gradient(Graphics g, string text, Font font, PointF p)
    {
        float x = p.X;
        for (int i = 0; i < text.Length; i++)
        {
            string letter = text[i].ToString();
            TextShadow(g, letter, font, new PointF(x, p.Y), ColorTheme.Color(i * 0.05f));
            x += g.MeasureString(letter, font).Width;
        }
    }

    public static SizeF Measure(Graphics g, string text, Font? font = null) => g.MeasureString(text, font ?? UiFont);

    public static Color Mix(Color a, Color b, float t)
    {
        t = Math.Clamp(t, 0f, 1f);
        int Ch(int x, int y) => (int) (x + (y - x) * t);
        return Color.FromArgb(Ch(a.A, b.A), Ch(a.R, b.R), Ch(a.G, b.G), Ch(a.B, b.B));
    }
}
