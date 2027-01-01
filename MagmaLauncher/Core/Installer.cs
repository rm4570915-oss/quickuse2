using System;
using System.Collections.Generic;
using System.IO;
using System.Linq;
using System.Net.Http;
using System.Security.Cryptography;
using System.Text.Json;
using System.Threading.Tasks;

namespace MagmaLauncher;

public sealed record RemoteFile(string Name, string Url, string Algorithm, string Hash);

/// <summary>Скачивает Magma Visuals и Fabric API в папку mods. Чужие моды не удаляет.</summary>
public sealed class Installer
{
    public const string ReleasesUrl = "https://api.github.com/repos/rm4570915-oss/quickuse2/releases?per_page=100";
    public const string FabricApiUrl = "https://api.modrinth.com/v2/project/fabric-api/version/0.119.2%2B1.21.4";

    private readonly HttpClient _http;

    public Installer(HttpClient http)
    {
        _http = http;
        if (_http.DefaultRequestHeaders.UserAgent.Count == 0)
            _http.DefaultRequestHeaders.UserAgent.ParseAdd("MagmaLauncher/1.0");
    }

    public async Task<RemoteFile> FindModAsync()
    {
        using var doc = JsonDocument.Parse(await _http.GetStringAsync(ReleasesUrl));
        RemoteFile? best = null;
        int bestBuild = -1;
        foreach (var release in doc.RootElement.EnumerateArray())
        {
            var tag = release.GetProperty("tag_name").GetString() ?? "";
            // только релизы мода: в репозитории есть и другие (в том числе старый оверлей)
            if (!tag.StartsWith("magma-") || !int.TryParse(tag.Split('.').Last(), out var build) || build <= bestBuild)
                continue;
            foreach (var asset in release.GetProperty("assets").EnumerateArray())
            {
                var name = asset.GetProperty("name").GetString() ?? "";
                var digest = asset.TryGetProperty("digest", out var d) ? d.GetString() ?? "" : "";
                if (!IsModJar(name) || !digest.StartsWith("sha256:")) continue;
                best = new RemoteFile(name, asset.GetProperty("browser_download_url").GetString()!, "sha256", digest[7..]);
                bestBuild = build;
            }
        }
        return best ?? throw new InvalidOperationException("Не найден релиз Magma Visuals.");
    }

    public async Task<RemoteFile> FindFabricApiAsync()
    {
        using var doc = JsonDocument.Parse(await _http.GetStringAsync(FabricApiUrl));
        var files = doc.RootElement.GetProperty("files").EnumerateArray().ToList();
        var file = files.FirstOrDefault(f => f.GetProperty("primary").GetBoolean());
        if (file.ValueKind == JsonValueKind.Undefined) file = files[0];
        return new RemoteFile(file.GetProperty("filename").GetString()!, file.GetProperty("url").GetString()!,
            "sha512", file.GetProperty("hashes").GetProperty("sha512").GetString()!);
    }

    private static bool IsModJar(string name) =>
        name == Path.GetFileName(name) && name.StartsWith("magma-visuals-") && name.EndsWith(".jar");

    /// <summary>Другие версии Fabric API, из-за которых игра может не запуститься.</summary>
    public static List<string> OtherFabricApi(string mods, string wanted) =>
        !Directory.Exists(mods) ? new List<string>() :
        Directory.GetFiles(mods, "*.jar")
            .Where(p => Path.GetFileName(p).StartsWith("fabric-api-", StringComparison.OrdinalIgnoreCase)
                        && !Path.GetFileName(p).Equals(wanted, StringComparison.OrdinalIgnoreCase))
            .ToList();

    /// <summary>Файл скачивается во временный, проверяется по хешу и только потом ставится на место.</summary>
    public async Task DownloadAsync(RemoteFile file, string mods)
    {
        if (file.Name != Path.GetFileName(file.Name)) throw new InvalidOperationException("Неверное имя файла.");
        var target = Path.Combine(mods, file.Name);
        if (File.Exists(target) && Matches(File.ReadAllBytes(target), file)) return;
        var data = await _http.GetByteArrayAsync(file.Url);
        if (!Matches(data, file)) throw new InvalidOperationException($"{file.Name}: файл скачался с ошибкой, попробуйте ещё раз.");
        var temp = target + ".part";
        File.WriteAllBytes(temp, data);
        File.Move(temp, target, true);
    }

    private static bool Matches(byte[] data, RemoteFile file)
    {
        var hash = file.Algorithm == "sha512" ? SHA512.HashData(data) : SHA256.HashData(data);
        return Convert.ToHexString(hash).Equals(file.Hash, StringComparison.OrdinalIgnoreCase);
    }

    /// <param name="disableOtherApi">Переименовать другие версии Fabric API в .disabled (с согласия игрока).</param>
    public async Task InstallAsync(string mods, RemoteFile mod, RemoteFile api, bool disableOtherApi)
    {
        Directory.CreateDirectory(mods);
        await DownloadAsync(api, mods);
        await DownloadAsync(mod, mods);
        // старые версии только нашего мода
        foreach (var old in Directory.GetFiles(mods, "magma-visuals-*.jar"))
            if (!Path.GetFileName(old).Equals(mod.Name, StringComparison.OrdinalIgnoreCase)) File.Delete(old);
        if (disableOtherApi)
            foreach (var other in OtherFabricApi(mods, api.Name)) File.Move(other, other + ".disabled", true);
    }
}
