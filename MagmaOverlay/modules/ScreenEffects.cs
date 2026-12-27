using System.Drawing;
using System.Drawing.Drawing2D;

namespace MagmaOverlay;

/// <summary>Декоративная виньетка по краям экрана, темнеет при низком здоровье (если есть данные моста).</summary>
public sealed class ScreenEffects : ModuleBase
{
    public ScreenEffects() : base("screenfx", "Экранные эффекты", "Виньетка при низком HP", ModuleCategory.Visual,
        false, Setting.Slider("strength", "Сила", 90, 20, 160, 10))
    {
    }

    public override void Render(Graphics g, OverlayContext ctx, int defX, int defY)
    {
        float lowHealth = 0f;
        if (ctx.StateFresh && ctx.State is { MaxHealth: > 0 } s)
        {
            lowHealth = Math.Clamp(1f - s.Health / s.MaxHealth, 0f, 1f);
        }
        int alpha = (int) (Value(0) * (0.4f + lowHealth));
        if (alpha <= 1)
        {
            return;
        }
        Rectangle r = ctx.Screen;
        using var path = new GraphicsPath();
        path.AddRectangle(r);
        using var brush = new PathGradientBrush(path)
        {
            CenterColor = Color.FromArgb(0, 120, 0, 0),
            SurroundColors = new[] { Color.FromArgb(Math.Min(255, alpha), 120, 0, 0) },
            CenterPoint = new PointF(r.Width / 2f, r.Height / 2f),
        };
        g.FillRectangle(brush, r);
        Bounds = Rectangle.Empty;
    }
}
