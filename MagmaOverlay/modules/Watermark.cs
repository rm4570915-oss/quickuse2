using System.Drawing;

namespace MagmaOverlay;

/// <summary>Чипы сверху: название, FPS оверлея, время, и - если мост подключён - данные игры.</summary>
public sealed class Watermark : ModuleBase
{
    public Watermark() : base("watermark", "Watermark", "Название, часы, статус моста", ModuleCategory.Hud, true)
    {
    }

    public override void Render(Graphics g, OverlayContext ctx, int defX, int defY)
    {
        int x = X < 0 ? defX : X;
        int y = Y < 0 ? defY : Y;
        int cx = x;
        cx += Chip(g, cx, y, "Magma Overlay", gradient: true);
        cx += Chip(g, cx, y, DateTime.Now.ToString("HH:mm:ss"));
        cx += Chip(g, cx, y, ctx.StateFresh ? "Мост: подключён" : "Мост: нет данных");
        Bounds = new Rectangle(x, y, cx - x, 17);
    }

    private static int Chip(Graphics g, int x, int y, string text, bool gradient = false)
    {
        SizeF size = Draw.Measure(g, text);
        int w = (int) size.Width + 20;
        Draw.Panel(g, new RectangleF(x, y, w, 17), 6, Color.FromArgb(230, 24, 27, 41));
        Draw.Panel(g, new RectangleF(x + 6, y + 6.5f, 4, 4), 2, ColorTheme.Color(x / 400f));
        if (gradient)
        {
            Draw.Gradient(g, text, Draw.UiFont, new PointF(x + 14, y + 3));
        }
        else
        {
            Draw.TextShadow(g, text, Draw.UiFont, new PointF(x + 14, y + 3), Color.White);
        }
        return w + 4;
    }
}
