using System.Drawing;

namespace MagmaOverlay;

/// <summary>Считает клики левой кнопки мыши в секунду - опрос GetAsyncKeyState, без глобальных хуков.</summary>
public sealed class CpsCounter : ModuleBase
{
    private const int VK_LBUTTON = 0x01;
    private readonly Queue<DateTime> _clicks = new();
    private bool _wasDown;

    public CpsCounter() : base("cps", "CPS", "Клики в секунду", ModuleCategory.Hud, false)
    {
    }

    public override void Render(Graphics g, OverlayContext ctx, int defX, int defY)
    {
        bool down = NativeMethods.IsDown(VK_LBUTTON);
        if (down && !_wasDown)
        {
            _clicks.Enqueue(DateTime.UtcNow);
        }
        _wasDown = down;
        DateTime limit = DateTime.UtcNow.AddSeconds(-1);
        while (_clicks.Count > 0 && _clicks.Peek() < limit)
        {
            _clicks.Dequeue();
        }
        string text = $"CPS {_clicks.Count}";
        int x = X < 0 ? defX : X;
        int y = Y < 0 ? defY : Y;
        SizeF size = Draw.Measure(g, text);
        int w = (int) size.Width + 16;
        Draw.Panel(g, new RectangleF(x, y, w, 17), 7, Color.FromArgb(230, 24, 27, 41));
        Draw.TextShadow(g, text, Draw.UiFont, new PointF(x + 8, y + 3), Color.White);
        Bounds = new Rectangle(x, y, w, 17);
    }
}
