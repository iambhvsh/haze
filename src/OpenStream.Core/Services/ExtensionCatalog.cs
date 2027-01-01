using System.Text.Json;
using OpenStream.Core.Models;

namespace OpenStream.Core.Services;

/// <summary>
/// The source catalog. The bundled file is a copy of the one Android publishes, so a source
/// retired there (status 0) disappears here as well. Stremio add-ons the user pasted in
/// Settings are listed after it.
/// </summary>
public sealed class ExtensionCatalog
{
    /// <summary>Android backs its direct sources up with web players that need a hidden
    /// browser. Windows has none, so this optional add-on is on by default as the backup.</summary>
    private static readonly string[] WindowsDefaults = ["yastream"];

    private readonly List<ExtensionManifest> _manifests;

    public ExtensionCatalog(string? path = null)
    {
        _manifests = Load(path ?? Path.Combine(AppContext.BaseDirectory, "Assets", "extensions.json"));
    }

    public IReadOnlyList<ExtensionManifest> Manifests => _manifests;

    public static bool IsOnByDefault(ExtensionManifest manifest) =>
        manifest.IsAvailableOnWindows &&
        (manifest.InstalledByDefault || WindowsDefaults.Contains(manifest.Id, StringComparer.OrdinalIgnoreCase));

    public static bool IsEnabled(ExtensionManifest manifest, AppSettings settings) =>
        manifest.IsAvailableOnWindows &&
        !settings.DisabledSources.Contains(manifest.Id, StringComparer.OrdinalIgnoreCase) &&
        (IsOnByDefault(manifest) ||
         manifest.IsCustom ||
         settings.EnabledSources.Contains(manifest.Id, StringComparer.OrdinalIgnoreCase));

    /// <summary>Everything the resolver should try, in order.</summary>
    public IReadOnlyList<ExtensionManifest> EnabledManifests(AppSettings settings) =>
        All(settings)
            .Where(manifest => IsEnabled(manifest, settings))
            .OrderBy(manifest => manifest.Engine.Priority)
            .ToArray();

    public IReadOnlyList<SourceProviderInfo> ProviderInfos(AppSettings settings) =>
        All(settings)
            .OrderByDescending(manifest => manifest.IsAvailableOnWindows)
            .ThenBy(manifest => manifest.Engine.Priority)
            .ThenBy(manifest => manifest.Name, StringComparer.CurrentCulture)
            .Select(manifest => new SourceProviderInfo(
                manifest.Id,
                manifest.Name,
                manifest.Description,
                manifest.Engine.Type,
                manifest.Language ?? manifest.Engine.Language,
                manifest.Engine.Priority,
                manifest.IsAvailableOnWindows,
                IsEnabled(manifest, settings),
                manifest.IsCustom))
            .ToArray();

    private IEnumerable<ExtensionManifest> All(AppSettings settings) =>
        _manifests.Concat(settings.CustomAddons.Select((addon, index) => new ExtensionManifest
        {
            Id = addon.Id,
            Name = addon.Name,
            Description = addon.Url,
            IsCustom = true,
            Engine = new ExtensionEngine { Type = "stremio", Endpoint = addon.Url, Priority = 200 + index },
        }));

    private static List<ExtensionManifest> Load(string path)
    {
        try
        {
            if (File.Exists(path))
            {
                var catalog = JsonSerializer.Deserialize<ExtensionCatalogFile>(File.ReadAllText(path), JsonFile.Catalog);
                return catalog?.Extensions.Where(manifest => manifest.Status != 0).ToList() ?? [];
            }
        }
        catch (Exception error) when (error is JsonException or IOException or UnauthorizedAccessException)
        {
        }

        return [];
    }
}
