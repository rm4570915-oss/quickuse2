using System.Drawing;

namespace MagmaOverlay;

public enum ModuleCategory { Visual, Utility, Hud }

/// <summary>
/// Один элемент оверлея. Rect - прямоугольник на экране, который модуль сам
/// сообщает после отрисовки, чтобы по нему можно было таскать мышью в режиме
/// настройки положения.
/// </summary>
public abstract class ModuleBase
{
    public string Id { get; }
    public string Name { get; }
    public string About { get; }
    public ModuleCategory Category { get; }
    public bool Enabled { get; set; }
    public int X { get; set; } = -1;
    public int Y { get; set; } = -1;
    public Setting[] Settings { get; }
    public Rectangle Bounds { get; protected set; }

    protected ModuleBase(string id, string name, string about, ModuleCategory category, bool enabled,
        params Setting[] settings)
    {
        Id = id;
        Name = name;
        About = about;
        Category = category;
        Enabled = enabled;
        Settings = settings;
    }

    public float Value(int index) => Settings[index].Value;

    /// <summary>Рисует модуль в точке по умолчанию (defX, defY), если позиция ещё не сохранена.</summary>
    public abstract void Render(Graphics g, OverlayContext ctx, int defX, int defY);
}

/// <summary>Общие данные, которые нужны модулям на каждый кадр.</summary>
public sealed class OverlayContext
{
    public required Rectangle Screen { get; init; }
    public required BridgeSnapshot? State { get; init; }
    public required bool StateFresh { get; init; }
    public required IReadOnlyList<ModuleBase> AllModules { get; init; }
    public required bool Dragging { get; init; }
}
