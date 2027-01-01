using System;
using System.Diagnostics;
using System.Drawing;
using System.IO;
using System.Net.Http;
using System.Text.Json;
using System.Windows.Forms;

namespace MagmaLauncher;

internal static class Program
{
    [STAThread]
    private static void Main()
    {
        ApplicationConfiguration.Initialize();
        Application.Run(new MainForm());
    }
}

internal sealed class Settings
{
    public string Mods { get; set; } = Path.Combine(
        Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData), ".minecraft", "mods");
    public string Launcher { get; set; } = "";

    private static string FilePath => Path.Combine(
        Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData), "MagmaLauncher", "settings.json");

    public static Settings Load()
    {
        try { return JsonSerializer.Deserialize<Settings>(File.ReadAllText(FilePath)) ?? new Settings(); }
        catch (Exception e) when (e is IOException or JsonException or UnauthorizedAccessException) { return new Settings(); }
    }

    public void Save()
    {
        Directory.CreateDirectory(Path.GetDirectoryName(FilePath)!);
        File.WriteAllText(FilePath, JsonSerializer.Serialize(this));
    }
}

/// <summary>Обычное окно Windows: с рамкой, крестиком и значком на панели задач.</summary>
internal sealed class MainForm : Form
{
    private static readonly Color Back = Color.FromArgb(24, 27, 41);
    private static readonly Color Card = Color.FromArgb(52, 59, 92);

    private readonly Settings _settings = Settings.Load();
    private readonly Installer _installer = new(new HttpClient { Timeout = TimeSpan.FromSeconds(60) });
    private readonly Label _mods = new(), _status = new();
    private readonly Button _install, _folder, _open, _choose;

    public MainForm()
    {
        Text = "Magma Launcher";
        ClientSize = new Size(460, 300);
        FormBorderStyle = FormBorderStyle.FixedSingle;
        MaximizeBox = false;
        StartPosition = FormStartPosition.CenterScreen;
        BackColor = Back;
        ForeColor = Color.White;
        Font = new Font("Segoe UI", 10);

        Controls.Add(new Label { Text = "Magma Visuals", Font = new Font("Segoe UI", 18, FontStyle.Bold),
            ForeColor = Color.FromArgb(255, 95, 150), Bounds = new Rectangle(20, 15, 420, 36) });
        _mods.Bounds = new Rectangle(20, 60, 420, 40);
        _mods.AutoEllipsis = true;
        Controls.Add(_mods);

        _folder = Add("Выбрать папку mods", 20, 105, 420, ChooseFolder);
        _install = Add("Установить / обновить", 20, 150, 420, Install);
        _open = Add("Открыть лаунчер", 20, 195, 300, OpenLauncher);
        _choose = Add("Выбрать…", 330, 195, 110, () => { if (ChooseLauncher()) _status.Text = "Лаунчер сохранён."; });

        _status.Bounds = new Rectangle(20, 240, 420, 50);
        _status.Text = "В лаунчере выберите версию 1.21.4 Fabric.";
        Controls.Add(_status);
        Refreshed();
    }

    private Button Add(string text, int x, int y, int w, Action click)
    {
        var b = new Button { Text = text, Bounds = new Rectangle(x, y, w, 36), FlatStyle = FlatStyle.Flat, BackColor = Card };
        b.FlatAppearance.BorderSize = 0;
        b.Click += (_, _) => click();
        Controls.Add(b);
        return b;
    }

    private void Refreshed() => _mods.Text = "Папка модов: " + _settings.Mods;

    private void ChooseFolder()
    {
        using var dialog = new FolderBrowserDialog { Description = "Папка mods вашего Minecraft", UseDescriptionForTitle = true };
        if (dialog.ShowDialog(this) != DialogResult.OK) return;
        if (!Path.GetFileName(dialog.SelectedPath).Equals("mods", StringComparison.OrdinalIgnoreCase) &&
            MessageBox.Show(this, "Эта папка называется не mods. Всё равно использовать?", Text,
                MessageBoxButtons.YesNo) != DialogResult.Yes) return;
        _settings.Mods = dialog.SelectedPath;
        TrySave();
        Refreshed();
    }

    private async void Install()
    {
        SetBusy(true);
        try
        {
            _status.Text = "Ищу последнюю версию…";
            var mod = await _installer.FindModAsync();
            var api = await _installer.FindFabricApiAsync();
            var others = Installer.OtherFabricApi(_settings.Mods, api.Name);
            var disable = others.Count > 0 && MessageBox.Show(this,
                "В папке есть другая версия Fabric API:\n" + string.Join("\n", others.ConvertAll(Path.GetFileName)) +
                "\n\nОтключить её (переименовать в .disabled)? Если эта папка нужна и для других версий игры, ответьте «Нет» и выберите отдельную.",
                Text, MessageBoxButtons.YesNo) == DialogResult.Yes;
            _status.Text = "Скачиваю…";
            await _installer.InstallAsync(_settings.Mods, mod, api, disable);
            _status.Text = $"Готово: {mod.Name}. Запускайте 1.21.4 Fabric.";
        }
        catch (Exception e)
        {
            _status.Text = "Не получилось: " + e.Message + " (закройте Minecraft и повторите)";
        }
        finally { SetBusy(false); }
    }

    private bool ChooseLauncher()
    {
        using var dialog = new OpenFileDialog { Title = "Укажите ярлык или exe вашего лаунчера",
            Filter = "Программы и ярлыки|*.exe;*.lnk", DereferenceLinks = false };
        if (dialog.ShowDialog(this) != DialogResult.OK) return false;
        _settings.Launcher = dialog.FileName;
        TrySave();
        return true;
    }

    private void OpenLauncher()
    {
        if (!File.Exists(_settings.Launcher) && !ChooseLauncher()) return;
        try { Process.Start(new ProcessStartInfo(_settings.Launcher) { UseShellExecute = true }); }
        catch (Exception e) { _status.Text = "Не удалось открыть: " + e.Message; }
    }

    private void TrySave()
    {
        try { _settings.Save(); }
        catch (Exception e) when (e is IOException or UnauthorizedAccessException) { _status.Text = "Настройки не сохранились: " + e.Message; }
    }

    private void SetBusy(bool busy) => _install.Enabled = _folder.Enabled = !busy;
}
