using System.Text.Json;
using System.Text.Json.Serialization;

namespace MagmaOverlay;

public sealed class ArmorPiece
{
    [JsonPropertyName("name")] public string Name { get; set; } = "";
    [JsonPropertyName("durability")] public float Durability { get; set; }
}

public sealed class EffectInfo
{
    [JsonPropertyName("name")] public string Name { get; set; } = "";
    [JsonPropertyName("amplifier")] public int Amplifier { get; set; }
    [JsonPropertyName("infinite")] public bool Infinite { get; set; }
    [JsonPropertyName("seconds")] public int Seconds { get; set; }
}

public sealed class TargetInfo
{
    [JsonPropertyName("name")] public string Name { get; set; } = "";
    [JsonPropertyName("health")] public float Health { get; set; }
    [JsonPropertyName("maxHealth")] public float MaxHealth { get; set; }
    [JsonPropertyName("distance")] public float Distance { get; set; }
}

/// <summary>Снимок состояния игрока, как его пишет Fabric-мод Magma Visuals.</summary>
public sealed class BridgeSnapshot
{
    [JsonPropertyName("updated")] public long Updated { get; set; }
    [JsonPropertyName("player")] public string Player { get; set; } = "";
    [JsonPropertyName("x")] public float X { get; set; }
    [JsonPropertyName("y")] public float Y { get; set; }
    [JsonPropertyName("z")] public float Z { get; set; }
    [JsonPropertyName("health")] public float Health { get; set; }
    [JsonPropertyName("maxHealth")] public float MaxHealth { get; set; } = 20;
    [JsonPropertyName("fps")] public int Fps { get; set; }
    [JsonPropertyName("ping")] public int Ping { get; set; } = -1;
    [JsonPropertyName("armor")] public List<ArmorPiece> Armor { get; set; } = new();
    [JsonPropertyName("effects")] public List<EffectInfo> Effects { get; set; } = new();
    [JsonPropertyName("target")] public TargetInfo? Target { get; set; }
    [JsonPropertyName("enabledModules")] public List<string> EnabledModules { get; set; } = new();
    [JsonPropertyName("theme")] public int Theme { get; set; }
}

/// <summary>
/// Опрашивает файл раз в ~150 мс. Не инжектируется и не читает память игры -
/// только то, что сам Fabric-мод записал на диск.
/// </summary>
public sealed class BridgeState
{
    private readonly System.Windows.Forms.Timer _timer;
    private DateTime _lastWrite = DateTime.MinValue;

    public BridgeSnapshot? Snapshot { get; private set; }
    public string FilePath { get; set; }

    /// <summary>Свежими считаем данные младше 2 секунд - иначе игра могла закрыться.</summary>
    public bool IsFresh => Snapshot != null && (DateTime.UtcNow - DateTimeOffset.FromUnixTimeMilliseconds(Snapshot.Updated).UtcDateTime).TotalSeconds < 2;

    public BridgeState(string defaultPath)
    {
        FilePath = defaultPath;
        _timer = new System.Windows.Forms.Timer { Interval = 150 };
        _timer.Tick += (_, _) => Poll();
        _timer.Start();
    }

    public static string DefaultPath() => Path.Combine(
        Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData),
        ".minecraft", "config", "magmavisuals-state.json");

    private void Poll()
    {
        try
        {
            if (!File.Exists(FilePath))
            {
                return;
            }
            DateTime written = File.GetLastWriteTimeUtc(FilePath);
            if (written == _lastWrite)
            {
                return;
            }
            using FileStream stream = File.Open(FilePath, FileMode.Open, FileAccess.Read, FileShare.ReadWrite);
            BridgeSnapshot? snapshot = JsonSerializer.Deserialize<BridgeSnapshot>(stream);
            if (snapshot != null)
            {
                Snapshot = snapshot;
                _lastWrite = written;
            }
        }
        catch (Exception ex)
        {
            // Файл мог обновляться прямо в этот момент - просто попробуем в следующий раз.
            Logger.Write($"[Bridge] {ex.Message}");
        }
    }
}
