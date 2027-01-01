using System;
using System.IO;
using System.Net;
using System.Net.Http;
using System.Security.Cryptography;
using System.Text;
using System.Threading;
using System.Threading.Tasks;
using MagmaLauncher;

var dir = Path.Combine(Path.GetTempPath(), "magma-test-" + Guid.NewGuid());
var online = args.Length > 0 && args[0] == "--online";
var installer = new Installer(online ? new HttpClient() : new HttpClient(new Fake()));
try
{
    Directory.CreateDirectory(dir);
    foreach (var n in new[] { "sodium.jar", "magma-visuals-0.1.jar", "fabric-api-0.1+1.20.jar" })
        File.WriteAllText(Path.Combine(dir, n), "old");
    var mod = await installer.FindModAsync();
    var api = await installer.FindFabricApiAsync();
    Check(Installer.OtherFabricApi(dir, api.Name).Count == 1, "другой Fabric API найден");
    await installer.InstallAsync(dir, mod, api, false);
    Check(File.Exists(Path.Combine(dir, mod.Name)) && File.Exists(Path.Combine(dir, api.Name)), "файлы установлены");
    Check(File.Exists(Path.Combine(dir, "sodium.jar")), "чужой мод цел");
    Check(!File.Exists(Path.Combine(dir, "magma-visuals-0.1.jar")), "старая версия удалена");
    Check(File.Exists(Path.Combine(dir, "fabric-api-0.1+1.20.jar")), "без согласия API не трогаем");
    await installer.InstallAsync(dir, mod, api, true);
    Check(File.Exists(Path.Combine(dir, "fabric-api-0.1+1.20.jar.disabled")), "с согласием отключаем");
    try
    {
        await installer.DownloadAsync(mod with { Name = "magma-visuals-bad.jar", Hash = "00" }, dir);
        Check(false, "плохой хеш");
    }
    catch (InvalidOperationException) { Check(!File.Exists(Path.Combine(dir, "magma-visuals-bad.jar")), "плохой файл отклонён"); }
    Console.WriteLine("OK " + mod.Name + " + " + api.Name);
}
finally { Directory.Delete(dir, true); }

static void Check(bool ok, string what)
{
    if (!ok) throw new Exception("FAIL: " + what);
    Console.WriteLine("ok: " + what);
}

sealed class Fake : HttpMessageHandler
{
    protected override Task<HttpResponseMessage> SendAsync(HttpRequestMessage r, CancellationToken ct)
    {
        var url = r.RequestUri!.AbsoluteUri;
        var jar = Encoding.UTF8.GetBytes("jar");
        var s = Convert.ToHexString(SHA256.HashData(jar)).ToLowerInvariant();
        var l = Convert.ToHexString(SHA512.HashData(jar)).ToLowerInvariant();
        string Rel(string tag, string name) =>
            $$"""{"tag_name":"{{tag}}","assets":[{"name":"{{name}}","digest":"sha256:{{s}}","browser_download_url":"https://x/f"}]}""";
        var body = url.Contains("github")
            ? $"[{Rel("overlay-1.0.99", "magma-visuals-evil.jar")},{Rel("magma-1.3.9", "magma-visuals-1.2.jar")},{Rel("magma-1.3.11", "magma-visuals-1.3.jar")}]"
            : url.Contains("modrinth")
                ? "{\"files\":[{\"primary\":true,\"filename\":\"fabric-api-9+1.21.4.jar\",\"url\":\"https://x/f\",\"hashes\":{\"sha512\":\"" + l + "\"}}]}"
                : "jar";
        return Task.FromResult(new HttpResponseMessage(HttpStatusCode.OK) { Content = new StringContent(body) });
    }
}
