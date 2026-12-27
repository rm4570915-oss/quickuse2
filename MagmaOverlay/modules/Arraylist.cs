using System.Drawing;

namespace MagmaOverlay;

/// <summary>Список включённых модулей сбоку экрана - чисто информационный элемент.</summary>
public sealed class Arraylist : ModuleBase
{
    public Arraylist() : base("arraylist", "Список модулей", "Включённые модули справа", ModuleCategory.Hud, false)
    {
    }

    public override void Render(Graphics g, OverlayContext ctx, int defX, int defY)
    {
        var names = ctx.AllModules.Where(m => m.Enabled && m != this).Select(m => m.Name).ToList();
        int x = X < 0 ? defX : X;
        int y = Y < 0 ? defY : Y;
        int cy = y;
        int w = 0;
        foreach (string name in names)
        {
            w = Math.Max(w, (int) Draw.Measure(g, name).Width + 16);
        }
        w = Math.Max(w, 90);
        foreach (string name in names)
        {
            Draw.Panel(g, new RectangleF(x, cy, w, 16), 5, Color.FromArgb(220, 24, 27, 41));
            Draw.Panel(g, new RectangleF(x + 1, cy + 3, 2, 10), 1, ColorTheme.Color(cy / 200f));
            Draw.TextShadow(g, name, Draw.UiSmall, new PointF(x + 8, cy + 2), Color.White);
            cy += 18;
        }
        Bounds = new Rectangle(x, y, w, Math.Max(16, cy - y));
    }
}
