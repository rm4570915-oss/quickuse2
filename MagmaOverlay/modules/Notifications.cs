using System.Drawing;

namespace MagmaOverlay;

/// <summary>Всплывающие уведомления по центру сверху, затухают за пару секунд.</summary>
public sealed class Notifications : ModuleBase
{
    private sealed record Toast(string Text, DateTime Shown);

    private static readonly Queue<Toast> Queue = new();
    private static Toast? _current;

    public Notifications() : base("notify", "Уведомления", "Сообщения о включении модулей", ModuleCategory.Hud, true)
    {
    }

    public static void Push(string text) => Queue.Enqueue(new Toast(text, DateTime.UtcNow));

    public override void Render(Graphics g, OverlayContext ctx, int defX, int defY)
    {
        if (_current == null && Queue.Count > 0)
        {
            _current = Queue.Dequeue() with { Shown = DateTime.UtcNow };
        }
        if (_current == null)
        {
            Bounds = Rectangle.Empty;
            return;
        }
        double age = (DateTime.UtcNow - _current.Shown).TotalSeconds;
        if (age > 2.2)
        {
            _current = null;
            Bounds = Rectangle.Empty;
            return;
        }
        float fade = (float) Math.Clamp(age < 0.2 ? age / 0.2 : (2.2 - age) / 0.5, 0, 1);
        SizeF size = Draw.Measure(g, _current.Text);
        int w = (int) size.Width + 24;
        int x = X < 0 ? ctx.Screen.Width / 2 - w / 2 : X;
        int y = Y < 0 ? 60 : Y;
        Draw.Panel(g, new RectangleF(x, y, w, 20), 8, Color.FromArgb((int) (230 * fade), 24, 27, 41));
        Draw.TextShadow(g, _current.Text, Draw.UiFont, new PointF(x + 12, y + 4),
            Color.FromArgb((int) (255 * fade), 255, 255, 255));
        Bounds = new Rectangle(x, y, w, 20);
    }
}
