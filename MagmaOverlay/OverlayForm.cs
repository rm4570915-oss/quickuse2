using System.Drawing;
using System.Drawing.Drawing2D;
using System.Drawing.Text;
using System.Windows.Forms;

namespace MagmaOverlay;

/// <summary>
/// Прозрачное окно поверх всего экрана. По умолчанию "прозрачно" и для мыши
/// (клики проходят в игру); режим перестановки временно снимает это свойство,
/// чтобы элементы можно было перетащить.
/// </summary>
public sealed class OverlayForm : Form
{
    private static readonly Color KeyColor = Color.FromArgb(255, 1, 2, 3);
    private const int VK_INSERT = 0x2D;

    private readonly System.Windows.Forms.Timer _timer;
    private readonly BridgeState _bridge;
    private readonly ProfileData _profile;
    private bool _editMode;
    private ModuleBase? _dragging;
    private Point _dragOffset;
    private bool _insertWasDown;

    public event Action? ToggleMenuRequested;

    public OverlayForm(BridgeState bridge, ProfileData profile)
    {
        _bridge = bridge;
        _profile = profile;

        FormBorderStyle = FormBorderStyle.None;
        ShowInTaskbar = false;
        StartPosition = FormStartPosition.Manual;
        Bounds = SystemInformation.VirtualScreen;
        BackColor = KeyColor;
        TransparencyKey = KeyColor;
        TopMost = true;
        DoubleBuffered = true;
        SetStyle(ControlStyles.OptimizedDoubleBuffer | ControlStyles.AllPaintingInWmPaint
                 | ControlStyles.UserPaint | ControlStyles.ResizeRedraw, true);

        _timer = new System.Windows.Forms.Timer { Interval = 16 };
        _timer.Tick += (_, _) =>
        {
            PollHotkey();
            Invalidate();
        };
        _timer.Start();
    }

    protected override CreateParams CreateParams
    {
        get
        {
            CreateParams cp = base.CreateParams;
            cp.ExStyle |= NativeMethods.WS_EX_LAYERED | NativeMethods.WS_EX_TOOLWINDOW | NativeMethods.WS_EX_NOACTIVATE;
            return cp;
        }
    }

    protected override void OnHandleCreated(EventArgs e)
    {
        base.OnHandleCreated(e);
        SetClickThrough(true);
    }

    /// <summary>true - клики проходят сквозь окно в игру; false - окно само ловит мышь (для перетаскивания).</summary>
    public void SetClickThrough(bool enabled)
    {
        long style = NativeMethods.GetWindowLongPtr(Handle, NativeMethods.GWL_EXSTYLE).ToInt64();
        style = enabled ? style | NativeMethods.WS_EX_TRANSPARENT : style & ~(long) NativeMethods.WS_EX_TRANSPARENT;
        NativeMethods.SetWindowLongPtr(Handle, NativeMethods.GWL_EXSTYLE, (IntPtr) style);
    }

    public void SetEditMode(bool on)
    {
        _editMode = on;
        SetClickThrough(!on);
        Cursor = on ? Cursors.SizeAll : Cursors.Default;
    }

    private void PollHotkey()
    {
        bool down = NativeMethods.IsDown(VK_INSERT);
        if (down && !_insertWasDown)
        {
            ToggleMenuRequested?.Invoke();
        }
        _insertWasDown = down;
    }

    /// <summary>Положение по умолчанию для модуля, пока пользователь сам его не передвинул.</summary>
    private (int X, int Y) DefaultPos(ModuleBase m, ref int leftTop, ref int rightTop)
    {
        switch (m.Id)
        {
            case "watermark": case "hudinfo": case "coords": case "ping": case "timer": case "armor":
                return (8, leftTop);
            case "keys":
                return (8, ClientSize.Height - 96);
            case "cps":
                return (8, ClientSize.Height - 22);
            case "arraylist":
                return (ClientSize.Width - 170, rightTop);
            default:
                return (0, 0);
        }
    }

    protected override void OnPaint(PaintEventArgs e)
    {
        Graphics g = e.Graphics;
        g.Clear(KeyColor);
        g.SmoothingMode = SmoothingMode.AntiAlias;
        g.TextRenderingHint = TextRenderingHint.AntiAliasGridFit;

        var ctx = new OverlayContext
        {
            Screen = ClientRectangle,
            State = _bridge.Snapshot,
            StateFresh = _bridge.IsFresh,
            AllModules = ModuleManager.All,
            Dragging = _editMode,
        };

        int leftTop = 8;
        int rightTop = 8;
        foreach (ModuleBase m in ModuleManager.All)
        {
            if (!m.Enabled)
            {
                continue;
            }
            try
            {
                (int defX, int defY) = DefaultPos(m, ref leftTop, ref rightTop);
                m.Render(g, ctx, defX, defY);
                if (m.X < 0 && (m.Id is "watermark" or "hudinfo" or "coords" or "ping" or "timer" or "armor"))
                {
                    leftTop = m.Bounds.Bottom + 4; // следующий элемент стопки встанет сразу под этим
                }
            }
            catch (Exception ex)
            {
                // Ошибка одного модуля не должна останавливать отрисовку остальных.
                Logger.Error($"Module.{m.Id}", ex);
            }
        }

        if (_editMode)
        {
            using var pen = new Pen(Color.White, 2) { DashStyle = DashStyle.Dash };
            g.DrawRectangle(pen, 20, 20, Math.Max(1, ClientSize.Width - 40), Math.Max(1, ClientSize.Height - 40));
            Draw.TextShadow(g, "Режим перестановки: таскайте элементы мышью. Insert или кнопка в меню - выход",
                Draw.UiFont, new PointF(30, 30), Color.White);
            foreach (ModuleBase m in ModuleManager.All)
            {
                if (m.Enabled && m.Bounds.Width > 0)
                {
                    using var hp = new Pen(ColorTheme.Color(), 1.5f);
                    g.DrawRectangle(hp, m.Bounds);
                }
            }
        }
    }

    protected override void OnMouseDown(MouseEventArgs e)
    {
        if (!_editMode)
        {
            return;
        }
        foreach (ModuleBase m in ModuleManager.All)
        {
            if (m.Enabled && m.Bounds.Contains(e.Location))
            {
                _dragging = m;
                _dragOffset = new Point(e.X - m.Bounds.X, e.Y - m.Bounds.Y);
                return;
            }
        }
    }

    protected override void OnMouseMove(MouseEventArgs e)
    {
        if (_dragging != null)
        {
            _dragging.X = Math.Max(0, e.X - _dragOffset.X);
            _dragging.Y = Math.Max(0, e.Y - _dragOffset.Y);
        }
    }

    protected override void OnMouseUp(MouseEventArgs e)
    {
        if (_dragging != null)
        {
            _dragging = null;
            ModuleManager.Save(_profile);
        }
    }
}
