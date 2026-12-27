using System.Drawing;

namespace MagmaOverlay;

/// <summary>Пинг до сервера - по данным файла-моста (не измеряется самим оверлеем).</summary>
public sealed class PingHud : ModuleBase
{
    public PingHud() : base("ping", "Пинг", "Задержка до сервера", ModuleCategory.Hud, false)
    {
    }

    public override void Render(Graphics g, OverlayContext ctx, int defX, int defY)
    {
        bool has = ctx.StateFresh && ctx.State!.Ping >= 0;
        string text = has ? $"Пинг {ctx.State!.Ping} мс" : "Пинг: нет данных";
        Color color = !has ? Color.Gray
            : ctx.State!.Ping < 80 ? Color.FromArgb(255, 110, 220, 120)
            : ctx.State.Ping < 180 ? Color.FromArgb(255, 230, 200, 90) : Color.FromArgb(255, 220, 90, 90);
        int x = X < 0 ? defX : X;
        int y = Y < 0 ? defY : Y;
        SizeF size = Draw.Measure(g, text);
        int w = (int) size.Width + 16;
        Draw.Panel(g, new RectangleF(x, y, w, 17), 7, Color.FromArgb(230, 24, 27, 41));
        Draw.TextShadow(g, text, Draw.UiFont, new PointF(x + 8, y + 3), color);
        Bounds = new Rectangle(x, y, w, 17);
    }
}
