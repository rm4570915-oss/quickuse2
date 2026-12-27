using System.Drawing;

namespace MagmaOverlay;

/// <summary>Прочность брони в процентах - по данным файла-моста.</summary>
public sealed class ArmorHud : ModuleBase
{
    public ArmorHud() : base("armor", "Броня", "Прочность каждого предмета", ModuleCategory.Hud, true)
    {
    }

    public override void Render(Graphics g, OverlayContext ctx, int defX, int defY)
    {
        int x = X < 0 ? defX : X;
        int y = Y < 0 ? defY : Y;
        var pieces = ctx.StateFresh ? ctx.State!.Armor : new List<ArmorPiece>();
        int w = Math.Max(140, pieces.Count * 0 + 150);
        int h = 20 + Math.Max(1, pieces.Count) * 14;
        Draw.Panel(g, new RectangleF(x, y, w, h), 7, Color.FromArgb(230, 24, 27, 41));
        Draw.Gradient(g, "Броня", Draw.UiFont, new PointF(x + 8, y + 3));
        if (pieces.Count == 0)
        {
            Draw.TextShadow(g, ctx.StateFresh ? "Брони нет" : "нет данных (нужен мост)",
                Draw.UiSmall, new PointF(x + 8, y + 19), Color.Gray);
        }
        else
        {
            for (int i = 0; i < pieces.Count; i++)
            {
                ArmorPiece p = pieces[i];
                int py = y + 19 + i * 14;
                Color bar = p.Durability < 0.15f ? Color.FromArgb(255, 220, 70, 70) : ColorTheme.Color(i * 0.1f);
                Draw.Panel(g, new RectangleF(x + 8, py + 2, 60, 5), 2, Color.FromArgb(255, 58, 63, 88));
                Draw.Panel(g, new RectangleF(x + 8, py + 2, 60 * Math.Clamp(p.Durability, 0, 1), 5), 2, bar);
                Draw.TextShadow(g, p.Name, Draw.UiSmall, new PointF(x + 74, py), Color.White);
            }
        }
        Bounds = new Rectangle(x, y, w, h);
    }
}
