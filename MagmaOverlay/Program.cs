using System.Drawing;
using System.Windows.Forms;

namespace MagmaOverlay;

internal static class Program
{
    [STAThread]
    private static void Main()
    {
        Logger.Install();
        Application.SetHighDpiMode(HighDpiMode.PerMonitorV2);
        Application.EnableVisualStyles();
        Application.SetCompatibleTextRenderingDefault(false);

        ProfileData profile = Profiles.Load();
        ModuleManager.Load(profile);

        var bridge = new BridgeState(profile.BridgePath);
        var overlay = new OverlayForm(bridge, profile);
        MenuForm? menu = null;

        void ToggleMenu()
        {
            menu ??= new MenuForm(overlay, bridge, profile);
            if (menu.Visible)
            {
                menu.Hide();
            }
            else
            {
                menu.Show();
                menu.Activate();
            }
        }

        overlay.ToggleMenuRequested += ToggleMenu;

        var trayMenu = new ContextMenuStrip();
        trayMenu.Items.Add("Открыть меню (Insert)", null, (_, _) => ToggleMenu());
        trayMenu.Items.Add("Выход", null, (_, _) => Application.Exit());

        using var tray = new NotifyIcon
        {
            Icon = SystemIcons.Application,
            Text = "Magma Overlay",
            Visible = true,
            ContextMenuStrip = trayMenu,
        };
        tray.MouseClick += (_, e) =>
        {
            if (e.Button == MouseButtons.Left)
            {
                ToggleMenu();
            }
        };

        overlay.Show();
        Application.Run();
    }
}
