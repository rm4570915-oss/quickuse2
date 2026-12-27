using System.Drawing;

namespace MagmaOverlay;

/// <summary>Показывает WASD и кнопки мыши - читает только глобальное состояние клавиш (GetAsyncKeyState), без хуков.</summary>
public sealed class Keystrokes : ModuleBase
{
    private const int VK_W = 0x57, VK_A = 0x41, VK_S = 0x53, VK_D = 0x44;
    private const int VK_LBUTTON = 0x01, VK_RBUTTON = 0x02, VK_SPACE = 0x20;

    public Keystrokes() : base("keys", "Клавиши", "WASD и мышь на экране", ModuleCategory.Hud, false)
    {
    }

    public override void Render(Graphics g, OverlayContext ctx, int defX, int defY)
    {
        int x = X < 0 ? defX : X;
        int y = Y < 0 ? defY : Y;
        Key(g, "W", NativeMethods.IsDown(VK_W), x + 22, y, 20);
        Key(g, "A", NativeMethods.IsDown(VK_A), x, y + 22, 20);
        Key(g, "S", NativeMethods.IsDown(VK_S), x + 22, y + 22, 20);
        Key(g, "D", NativeMethods.IsDown(VK_D), x + 44, y + 22, 20);
        Key(g, "ЛКМ", NativeMethods.IsDown(VK_LBUTTON), x, y + 44, 31);
        Key(g, "ПКМ", NativeMethods.IsDown(VK_RBUTTON), x + 33, y + 44, 31);
        Key(g, "—", NativeMethods.IsDown(VK_SPACE), x, y + 66, 64);
        Bounds = new Rectangle(x, y, 64, 86);
    }

    private static void Key(Graphics g, string label, bool down, int x, int y, int w)
    {
        var r = new RectangleF(x, y, w, 20);
        Draw.Panel(g, r, 4, down ? ColorTheme.Color(x / 300f) : Color.FromArgb(230, 24, 27, 41));
        SizeF size = Draw.Measure(g, label, Draw.UiSmall);
        Draw.TextShadow(g, label, Draw.UiSmall, new PointF(x + (w - size.Width) / 2, y + 5), Color.White);
    }
}
