namespace MagmaOverlay;

/// <summary>Ползунок или галочка внутри модуля - то же самое, что и в Fabric-моде.</summary>
public sealed class Setting
{
    public string Id { get; }
    public string Name { get; }
    public float Min { get; }
    public float Max { get; }
    public float Step { get; }
    public float Value { get; set; }

    private Setting(string id, string name, float value, float min, float max, float step)
    {
        Id = id;
        Name = name;
        Value = value;
        Min = min;
        Max = max;
        Step = step;
    }

    public static Setting Slider(string id, string name, float value, float min, float max, float step) =>
        new(id, name, value, min, max, step);

    public static Setting Bool(string id, string name, bool value) => new(id, name, value ? 1 : 0, 0, 1, 0);

    public bool IsBool => Step == 0;
    public bool On => Value > 0.5f;

    public void Set(float v)
    {
        v = Math.Clamp(v, Min, Max);
        Value = Step == 0 ? v : MathF.Round(v / Step) * Step;
    }
}
