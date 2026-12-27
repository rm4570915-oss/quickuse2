using System.Drawing;
using System.Globalization;

namespace MagmaOverlay;

/// <summary>XYZ игрока. Данные приходят только из файла-моста, который пишет Fabric-мод.</summary>
public sealed class CoordinatesHud : ModuleBase
{
    public CoordinatesHud() : base("coords", "Координаты", "XYZ из файла-моста", ModuleCategory.Hud, true)
    {
    }

    public override void Render(Graphics g, OverlayContext ctx, int defX, int defY)
    {
        string text = ctx.StateFresh && ctx.State != null
            ? string.Format(CultureInfo.InvariantCulture, "XYZ {0:0} {1:0} {2:0}",
                ctx.State.X, ctx.State.Y, ctx.State.Z)
            : "XYZ: нет данных (нужен мост)";
        int x = X < 0 ? defX : X;
        int y = Y < 0 ? defY : Y;
        SizeF size = Draw.Measure(g, text);
        int w = (int) size.Width + 16;
        Draw.Panel(g, new RectangleF(x, y, w, 17), 7, Color.FromArgb(230, 24, 27, 41));
        Draw.TextShadow(g, text, Draw.UiFont, new PointF(x + 8, y + 3), ctx.StateFresh ? Color.White : Color.Gray);
        Bounds = new Rectangle(x, y, w, 17);
    }
}
