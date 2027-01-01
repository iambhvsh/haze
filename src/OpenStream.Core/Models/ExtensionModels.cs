namespace OpenStream.Core.Models;

/// <summary>The official catalog file: the same shape the Android build ships.</summary>
public sealed class ExtensionCatalogFile
{
    public int ManifestVersion { get; set; } = 1;

    public string Name { get; set; } = "";

    public string? Description { get; set; }

    public string? Website { get; set; }

    public List<ExtensionManifest> Extensions { get; set; } = [];
}

public sealed class ExtensionManifest
{
    public string Id { get; set; } = "";

    public string Name { get; set; } = "";

    public string? Description { get; set; }

    public string? Version { get; set; }

    public int VersionCode { get; set; }

    public int ApiVersion { get; set; } = 1;

    public string? Language { get; set; }

    public List<string> Tags { get; set; } = [];

    public int Status { get; set; } = 1;

    public bool InstalledByDefault { get; set; }

    public bool IsFallback { get; set; }

    public ExtensionEngine Engine { get; set; } = new();

    public string EngineType => Engine.Type;

    /// <summary>A Stremio add-on the user pasted in Settings.</summary>
    [System.Text.Json.Serialization.JsonIgnore]
    public bool IsCustom { get; init; }

    public bool IsAvailableOnWindows =>
        string.Equals(Engine.Type, "stremio", StringComparison.OrdinalIgnoreCase) ||
        string.Equals(Engine.Type, "anikoto", StringComparison.OrdinalIgnoreCase);
}

public sealed class ExtensionEngine
{
    public string Type { get; set; } = "";

    public string Endpoint { get; set; } = "";

    public int Priority { get; set; }

    public string? Language { get; set; }

    public string? QualityFilter { get; set; }

    public string? MovieUrl { get; set; }

    public string? TvUrl { get; set; }
}

/// <summary>What Settings shows under Sources: a provider and whether the resolver uses it.</summary>
public sealed record SourceProviderInfo(
    string Id,
    string Name,
    string? Description,
    string EngineType,
    string? Language,
    int Priority,
    bool Available,
    bool Enabled,
    bool IsCustom = false);
