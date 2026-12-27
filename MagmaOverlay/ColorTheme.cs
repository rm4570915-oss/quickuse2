using System.Drawing;

namespace MagmaOverlay;

/// <summary>Пять переливающихся тем - те же пары цветов, что и в Fabric-моде.</summary>
public static class ColorTheme
{
    public static readonly string[] Names = { "Магма", "Аметист", "Лёд", "Изумруд", "Сакура" };

    private static readonly (int A, int B)[] Pairs =
    {
        (0xFF3D00, 0xFFB300), (0x7B2FFF, 0xE05CFF), (0x0090FF, 0x6FF0FF),
        (0x00B060, 0x9CFF6A), (0xFF3D8B, 0xFFC1DA),
    };

    public static int Theme { get; set; }

    public static Color Color(float offset = 0f) => ColorFor(Theme, offset);

    public static Color ColorFor(int index, float offset)
    {
        double phase = DateTime.Now.Ticks % 30_000_000L / 30_000_000.0 + offset;
        float t = (float) (0.5 + 0.5 * Math.Sin(phase * Math.PI * 2));
        var (a, b) = Pairs[((index % Pairs.Length) + Pairs.Length) % Pairs.Length];
        int Mix(int shift)
        {
            int from = (a >> shift) & 0xFF;
            int to = (b >> shift) & 0xFF;
            return (int) (from + (to - from) * t);
        }

        return System.Drawing.Color.FromArgb(255, Mix(16), Mix(8), Mix(0));
    }
}
