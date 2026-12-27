namespace MagmaOverlay;

/// <summary>Список всех модулей оверлея (аналог Modules.java в Fabric-моде).</summary>
public static class ModuleManager
{
    public static readonly List<ModuleBase> All = new();

    public static readonly CustomCrosshair Crosshair = Add(new CustomCrosshair());
    public static readonly ScreenEffects ScreenEffects = Add(new ScreenEffects());
    public static readonly Keystrokes Keystrokes = Add(new Keystrokes());
    public static readonly CpsCounter Cps = Add(new CpsCounter());

    public static readonly Watermark Watermark = Add(new Watermark());
    public static readonly HudInfo HudInfo = Add(new HudInfo());
    public static readonly CoordinatesHud Coordinates = Add(new CoordinatesHud());
    public static readonly ArmorHud Armor = Add(new ArmorHud());
    public static readonly PingHud Ping = Add(new PingHud());
    public static readonly TimerHud Timer = Add(new TimerHud());
    public static readonly Arraylist Arraylist = Add(new Arraylist());
    public static readonly Notifications Notifications = Add(new Notifications());

    private static T Add<T>(T module) where T : ModuleBase
    {
        All.Add(module);
        return module;
    }

    public static void Load(ProfileData data)
    {
        ColorTheme.Theme = data.Theme;
        foreach (ModuleBase m in All)
        {
            if (data.Modules.TryGetValue(m.Id, out ModuleConfig? cfg))
            {
                m.Enabled = cfg.Enabled;
                m.X = cfg.X;
                m.Y = cfg.Y;
                foreach (Setting s in m.Settings)
                {
                    if (cfg.Settings.TryGetValue(s.Id, out float v))
                    {
                        s.Set(v);
                    }
                }
            }
        }
    }

    public static ProfileData Save(ProfileData data)
    {
        data.Theme = ColorTheme.Theme;
        data.Modules.Clear();
        foreach (ModuleBase m in All)
        {
            var cfg = new ModuleConfig { Enabled = m.Enabled, X = m.X, Y = m.Y };
            foreach (Setting s in m.Settings)
            {
                cfg.Settings[s.Id] = s.Value;
            }
            data.Modules[m.Id] = cfg;
        }
        Profiles.Save(data);
        return data;
    }
}
