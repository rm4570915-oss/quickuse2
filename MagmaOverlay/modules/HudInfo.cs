using System.Diagnostics;
using System.Drawing;

namespace MagmaOverlay;

/// <summary>Короткая строка о самом оверлее: сколько он работает и с какой частотой рисует кадры.</summary>
public sealed class HudInfo : ModuleBase
{
    private static readonly Stopwatch Uptime = Stopwatch.StartNew();
    private readonly Queue<DateTime> _frames = new();

    public HudInfo() : base("hudinfo", "Инфо оверлея", "Аптайм и FPS отрисовки", ModuleCategory.Hud, false)
    {
    }

    public override void Render(Graphics g, OverlayContext ctx, int defX, int defY)
    {
        _frames.Enqueue(DateTime.UtcNow);
        DateTime limit = DateTime.UtcNow.AddSeconds(-1);
        while (_frames.Count > 0 && _frames.Peek() < limit)
        {
            _frames.Dequeue();
        }
        TimeSpan up = Uptime.Elapsed;
        string text = $"Аптайм {up:hh\\:mm\\:ss}   render {_frames.Count} fps";
        int x = X < 0 ? defX : X;
        int y = Y < 0 ? defY : Y;
        SizeF size = Draw.Measure(g, text);
        int w = (int) size.Width + 16;
        Draw.Panel(g, new RectangleF(x, y, w, 17), 7, Color.FromArgb(230, 24, 27, 41));
        Draw.TextShadow(g, text, Draw.UiFont, new PointF(x + 8, y + 3), Color.White);
        Bounds = new Rectangle(x, y, w, 17);
    }
}
