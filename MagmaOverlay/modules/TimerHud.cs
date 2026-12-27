using System.Diagnostics;
using System.Drawing;

namespace MagmaOverlay;

/// <summary>Секундомер игровой сессии: сбрасывается при каждом новом подключении (смене ника в данных моста).</summary>
public sealed class TimerHud : ModuleBase
{
    private readonly Stopwatch _stopwatch = new();
    private string? _lastPlayer;

    public TimerHud() : base("timer", "Таймер", "Сколько идёт текущая сессия", ModuleCategory.Hud, false)
    {
    }

    public override void Render(Graphics g, OverlayContext ctx, int defX, int defY)
    {
        if (ctx.StateFresh && ctx.State!.Player != _lastPlayer)
        {
            _lastPlayer = ctx.State.Player;
            _stopwatch.Restart();
        }
        if (!ctx.StateFresh)
        {
            _stopwatch.Reset();
            _lastPlayer = null;
        }
        string text = _stopwatch.IsRunning ? $"Сессия {_stopwatch.Elapsed:hh\\:mm\\:ss}" : "Сессия: нет данных";
        int x = X < 0 ? defX : X;
        int y = Y < 0 ? defY : Y;
        SizeF size = Draw.Measure(g, text);
        int w = (int) size.Width + 16;
        Draw.Panel(g, new RectangleF(x, y, w, 17), 7, Color.FromArgb(230, 24, 27, 41));
        Draw.TextShadow(g, text, Draw.UiFont, new PointF(x + 8, y + 3), _stopwatch.IsRunning ? Color.White : Color.Gray);
        Bounds = new Rectangle(x, y, w, 17);
    }
}
