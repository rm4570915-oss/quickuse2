using System.Text.Json;

namespace MagmaOverlay;

public sealed class ModuleConfig
{
    public bool Enabled { get; set; }
    public int X { get; set; } = -1;
    public int Y { get; set; } = -1;
    public Dictionary<string, float> Settings { get; set; } = new();
}

public sealed class ProfileData
{
    public int Theme { get; set; }
    public string BridgePath { get; set; } = BridgeState.DefaultPath();
    public Dictionary<string, ModuleConfig> Modules { get; set; } = new();
}

/// <summary>Загрузка и сохранение config.json. Профиль - это просто именованный ProfileData.</summary>
public static class Profiles
{
    private static readonly string Root = Path.Combine(
        Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData), "MagmaVisuals");

    private static readonly string FilePath = Path.Combine(Root, "config.json");
    private static readonly JsonSerializerOptions Options = new() { WriteIndented = true };

    public static ProfileData Load()
    {
        try
        {
            if (File.Exists(FilePath))
            {
                string json = File.ReadAllText(FilePath);
                ProfileData? data = JsonSerializer.Deserialize<ProfileData>(json);
                if (data != null)
                {
                    return data;
                }
            }
        }
        catch (Exception ex)
        {
            Logger.Error("Profiles.Load", ex);
        }
        return new ProfileData();
    }

    public static void Save(ProfileData data)
    {
        try
        {
            Directory.CreateDirectory(Root);
            File.WriteAllText(FilePath, JsonSerializer.Serialize(data, Options));
        }
        catch (Exception ex)
        {
            Logger.Error("Profiles.Save", ex);
        }
    }
}
