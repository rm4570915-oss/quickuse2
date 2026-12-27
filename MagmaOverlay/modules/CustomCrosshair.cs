using System.Drawing;

namespace MagmaOverlay;

/// <summary>Свой прицел по центру экрана. Независим от игры - просто рисуется в центре.</summary>
public sealed class CustomCrosshair : ModuleBase
{
    public CustomCrosshair() : base("crosshair", "Прицел", "Статичный прицел по центру", ModuleCategory.Visual, true,
        Setting.Slider("radius", "Радиус", 7, 4, 16, 1),
        Setting.Bool("dot", "Точка в центре", true))
    {
    }

    public override void Render(Graphics g, OverlayContext ctx, int defX, int defY)
    {
        int cx = ctx.Screen.Width / 2;
        int cy = ctx.Screen.Height / 2;
        float radius = Value(0);
        using var pen = new Pen(Color.White, 1.4f);
        g.DrawLine(pen, cx - radius, cy, cx - radius + 4, cy);
        g.DrawLine(pen, cx + radius - 4, cy, cx + radius, cy);
        g.DrawLine(pen, cx, cy - radius, cx, cy - radius + 4);
        g.DrawLine(pen, cx, cy + radius - 4, cx, cy + radius);
        if (Settings[1].On)
        {
            using var brush = new SolidBrush(ColorTheme.Color());
            g.FillEllipse(brush, cx - 1.5f, cy - 1.5f, 3, 3);
        }
        Bounds = new Rectangle(cx - (int) radius - 4, cy - (int) radius - 4, (int) radius * 2 + 8, (int) radius * 2 + 8);
    }
}
