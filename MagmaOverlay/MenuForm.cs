using System.Drawing;
using System.Windows.Forms;

namespace MagmaOverlay;

/// <summary>Обычное (не прозрачное) окно настроек: включение модулей, их параметры, темы и путь к мосту.</summary>
public sealed class MenuForm : Form
{
    private readonly OverlayForm _overlay;
    private readonly BridgeState _bridge;
    private readonly ProfileData _profile;
    private readonly Label _bridgeStatus;

    public MenuForm(OverlayForm overlay, BridgeState bridge, ProfileData profile)
    {
        _overlay = overlay;
        _bridge = bridge;
        _profile = profile;

        Text = "Magma Overlay";
        Size = new Size(560, 480);
        StartPosition = FormStartPosition.CenterScreen;
        BackColor = Color.FromArgb(18, 20, 31);
        ForeColor = Color.White;
        Font = new Font("Segoe UI", 9f);
        FormClosing += (_, e) =>
        {
            // Крестик просто прячет окно, оверлей продолжает работать.
            e.Cancel = true;
            Hide();
            _overlay.SetEditMode(false);
        };

        var tabs = new TabControl { Dock = DockStyle.Fill };
        tabs.TabPages.Add(BuildCategoryTab(ModuleCategory.Visual, "Визуал"));
        tabs.TabPages.Add(BuildCategoryTab(ModuleCategory.Utility, "Утилиты"));
        tabs.TabPages.Add(BuildCategoryTab(ModuleCategory.Hud, "HUD"));
        tabs.TabPages.Add(BuildThemeTab());
        tabs.TabPages.Add(BuildBridgeTab(out _bridgeStatus));
        Controls.Add(tabs);

        var bottom = new FlowLayoutPanel { Dock = DockStyle.Bottom, Height = 36, FlowDirection = FlowDirection.LeftToRight };
        var moveButton = new Button { Text = "Переместить элементы", AutoSize = true };
        moveButton.Click += (_, _) =>
        {
            _overlay.SetEditMode(!IsEditing(moveButton));
            moveButton.Text = IsEditing(moveButton) ? "Закончить перестановку" : "Переместить элементы";
        };
        bottom.Controls.Add(moveButton);
        Controls.Add(bottom);

        var refresh = new System.Windows.Forms.Timer { Interval = 500 };
        refresh.Tick += (_, _) => UpdateBridgeStatus();
        refresh.Start();
    }

    private static bool IsEditing(Button b) => b.Text.StartsWith("Закончить");

    private TabPage BuildCategoryTab(ModuleCategory category, string title)
    {
        var page = new TabPage(title) { BackColor = BackColor, AutoScroll = true };
        var flow = new FlowLayoutPanel
        {
            Dock = DockStyle.Fill, FlowDirection = FlowDirection.TopDown, WrapContents = false, AutoScroll = true,
        };
        foreach (ModuleBase m in ModuleManager.All)
        {
            if (m.Category == category)
            {
                flow.Controls.Add(BuildModuleRow(m));
            }
        }
        page.Controls.Add(flow);
        return page;
    }

    private Panel BuildModuleRow(ModuleBase m)
    {
        var outer = new Panel { Width = 500, AutoSize = true, Padding = new Padding(8), Margin = new Padding(4) };
        outer.BackColor = Color.FromArgb(26, 29, 44);

        var header = new FlowLayoutPanel { FlowDirection = FlowDirection.LeftToRight, AutoSize = true };
        var check = new CheckBox { Text = m.Name, Checked = m.Enabled, AutoSize = true, ForeColor = Color.White };
        check.CheckedChanged += (_, _) =>
        {
            m.Enabled = check.Checked;
            Notifications.Push(m.Name + (m.Enabled ? " включён" : " выключен"));
            ModuleManager.Save(_profile);
        };
        var about = new Label { Text = "  " + m.About, AutoSize = true, ForeColor = Color.Gray };
        header.Controls.Add(check);
        header.Controls.Add(about);
        outer.Controls.Add(header);

        int y = header.PreferredSize.Height + 4;
        foreach (Setting s in m.Settings)
        {
            Control row = s.IsBool ? BoolRow(s) : SliderRow(s);
            row.Top = y;
            row.Left = 4;
            outer.Controls.Add(row);
            y += row.Height + 2;
        }
        return outer;
    }

    private Control BoolRow(Setting s)
    {
        var box = new CheckBox { Text = s.Name, Checked = s.On, AutoSize = true, ForeColor = Color.White };
        box.CheckedChanged += (_, _) =>
        {
            s.Set(box.Checked ? 1 : 0);
            ModuleManager.Save(_profile);
        };
        return box;
    }

    private Control SliderRow(Setting s)
    {
        var panel = new Panel { Width = 460, Height = 40 };
        var label = new Label { Text = $"{s.Name}: {s.Value:0.##}", AutoSize = true, ForeColor = Color.White };
        int ticks = Math.Max(1, (int) Math.Round((s.Max - s.Min) / s.Step));
        var track = new TrackBar
        {
            Minimum = 0, Maximum = ticks, TickFrequency = Math.Max(1, ticks / 10),
            Value = (int) Math.Round((s.Value - s.Min) / s.Step), Width = 440, Top = 18,
        };
        track.ValueChanged += (_, _) =>
        {
            s.Set(s.Min + track.Value * s.Step);
            label.Text = $"{s.Name}: {s.Value:0.##}";
            ModuleManager.Save(_profile);
        };
        panel.Controls.Add(label);
        panel.Controls.Add(track);
        return panel;
    }

    private TabPage BuildThemeTab()
    {
        var page = new TabPage("Темы") { BackColor = BackColor };
        var flow = new FlowLayoutPanel { Dock = DockStyle.Fill, Padding = new Padding(12) };
        for (int i = 0; i < ColorTheme.Names.Length; i++)
        {
            int index = i;
            var button = new Button
            {
                Text = ColorTheme.Names[i], Width = 140, Height = 40,
                BackColor = ColorTheme.ColorFor(i, 0.5f), ForeColor = Color.White, FlatStyle = FlatStyle.Flat,
            };
            button.Click += (_, _) =>
            {
                ColorTheme.Theme = index;
                ModuleManager.Save(_profile);
            };
            flow.Controls.Add(button);
        }
        page.Controls.Add(flow);
        return page;
    }

    private TabPage BuildBridgeTab(out Label status)
    {
        var page = new TabPage("Мост") { BackColor = BackColor };
        var layout = new TableLayoutPanel { Dock = DockStyle.Fill, Padding = new Padding(12), ColumnCount = 1 };

        var info = new Label
        {
            AutoSize = true, MaximumSize = new Size(500, 0), ForeColor = Color.Gray,
            Text = "Координаты, броня, пинг и цель под прицелом приходят из файла, который пишет " +
                   "Fabric-мод Magma Visuals (включите в нём модуль \"Мост для оверлея\"). " +
                   "Без этого файла эти элементы покажут \"нет данных\".",
        };
        var pathBox = new TextBox { Width = 440, Text = _profile.BridgePath };
        pathBox.TextChanged += (_, _) =>
        {
            _profile.BridgePath = pathBox.Text;
            _bridge.FilePath = pathBox.Text;
            ModuleManager.Save(_profile);
        };
        var browse = new Button { Text = "Обзор..." };
        browse.Click += (_, _) =>
        {
            using var dialog = new OpenFileDialog { Filter = "magmavisuals-state.json|*.json|Все файлы|*.*" };
            if (dialog.ShowDialog(this) == DialogResult.OK)
            {
                pathBox.Text = dialog.FileName;
            }
        };
        status = new Label { AutoSize = true, Text = "Статус: проверяется..." };

        var row = new FlowLayoutPanel { AutoSize = true };
        row.Controls.Add(pathBox);
        row.Controls.Add(browse);

        layout.Controls.Add(info);
        layout.Controls.Add(row);
        layout.Controls.Add(status);
        page.Controls.Add(layout);
        return page;
    }

    private void UpdateBridgeStatus()
    {
        _bridgeStatus.Text = _bridge.IsFresh
            ? $"Статус: подключён (игрок {_bridge.Snapshot!.Player})"
            : "Статус: нет свежих данных - проверьте путь и что мост включён в моде";
        _bridgeStatus.ForeColor = _bridge.IsFresh ? Color.LightGreen : Color.Gray;
    }
}
