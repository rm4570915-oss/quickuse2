using System;
using System.IO;
using System.Windows.Forms;

namespace MagmaOverlay;

/// <summary>
/// Файловый лог и перехват необработанных исключений: ошибка одного модуля
/// не должна ронять всё приложение.
/// </summary>
internal static class Logger
{
    private static readonly string Dir = Path.Combine(
        Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData), "MagmaVisuals", "logs");
    private static readonly object Lock = new();

    public static void Install()
    {
        Application.ThreadException += (_, e) => Error("UI", e.Exception);
        AppDomain.CurrentDomain.UnhandledException += (_, e) =>
            Error("Fatal", e.ExceptionObject as Exception ?? new Exception(e.ExceptionObject?.ToString()));
        TaskScheduler.UnobservedTaskException += (_, e) =>
        {
            Error("Task", e.Exception);
            e.SetObserved();
        };
    }

    public static void Error(string scope, Exception ex) => Write($"[{scope}] {ex}");

    public static void Write(string line)
    {
        try
        {
            lock (Lock)
            {
                Directory.CreateDirectory(Dir);
                string file = Path.Combine(Dir, $"{DateTime.Now:yyyy-MM-dd}.log");
                File.AppendAllText(file, $"{DateTime.Now:HH:mm:ss} {line}{Environment.NewLine}");
            }
        }
        catch
        {
            // Если и логирование не удалось - молча продолжаем, лишь бы не упасть.
        }
    }
}
