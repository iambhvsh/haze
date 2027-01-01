using OpenStream.Core.Models;
using OpenStream.Core.Services;

namespace OpenStream.Core.Tests;

public sealed class ExtensionCatalogTests
{
    private const string Catalog = """
        { "extensions": [
            { "id": "gone", "name": "Gone", "status": 0, "installedByDefault": true, "engine": { "type": "stremio", "endpoint": "https://a.test", "priority": 0 } },
            { "id": "main", "name": "Main", "installedByDefault": true, "engine": { "type": "stremio", "endpoint": "https://b.test", "priority": 2 } },
            { "id": "extra", "name": "Extra", "installedByDefault": false, "engine": { "type": "stremio", "endpoint": "https://c.test", "priority": 3 } },
            { "id": "web", "name": "Web", "installedByDefault": true, "engine": { "type": "web-embed", "priority": 4 } }
        ] }
        """;

    [Fact]
    public void RetiredAndUnsupportedSourcesAreNeverUsed() =>
        Assert.Equal(["main"], Enabled(new AppSettings()));

    [Fact]
    public void AnOptionalSourceCanBeTurnedOnAndADefaultOneOff()
    {
        Assert.Equal(["main", "extra"], Enabled(new AppSettings { EnabledSources = ["extra"] }));
        Assert.Empty(Enabled(new AppSettings { DisabledSources = ["main"] }));
    }

    [Fact]
    public void AnAddonAddedByAddressIsUsed() =>
        Assert.Equal(["main", "mine"], Enabled(new AppSettings { CustomAddons = [new CustomAddon("mine", "Mine", "https://d.test")] }));

    [Fact]
    public void TheShippedCatalogHasWorkingDefaults()
    {
        var path = Path.GetFullPath(Path.Combine(
            AppContext.BaseDirectory, "..", "..", "..", "..", "..", "src", "OpenStream.Desktop", "Assets", "extensions.json"));
        var enabled = new ExtensionCatalog(path).EnabledManifests(new AppSettings()).Select(item => item.Id).ToArray();

        Assert.Contains("hdhub", enabled);
        Assert.Contains("anikoto", enabled);
        Assert.DoesNotContain("yoru", enabled);
    }

    private static string[] Enabled(AppSettings settings)
    {
        var path = Path.Combine(Path.GetTempPath(), "openstream-catalog-" + Guid.NewGuid().ToString("N") + ".json");
        File.WriteAllText(path, Catalog);
        try
        {
            return new ExtensionCatalog(path).EnabledManifests(settings).Select(item => item.Id).ToArray();
        }
        finally
        {
            File.Delete(path);
        }
    }
}
