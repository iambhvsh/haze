namespace OpenStream.Core.Services;

/// <summary>
/// Where OpenStream keeps its state. The environment variable OPENSTREAM_DATA points the
/// whole app somewhere else, which keeps a development build out of the real library.
/// </summary>
public static class DataPaths
{
    public static string Root { get; } = ResolveRoot();

    public static string SettingsFile => Path.Combine(Root, "settings.json");

    public static string LibraryFolder => Path.Combine(Root, "library");

    public static string WatchLaterFile => Path.Combine(LibraryFolder, "watch-later.json");

    public static string ProgressFile => Path.Combine(LibraryFolder, "progress.json");

    public static string HistoryFile => Path.Combine(LibraryFolder, "history.json");

    public static string SearchesFile => Path.Combine(LibraryFolder, "searches.json");

    public static string DownloadsFolder => Path.Combine(Root, "downloads");

    public static string DownloadsFile => Path.Combine(Root, "downloads.json");

    public static string CacheFolder => Path.Combine(Root, "cache");

    public static string HomeCacheFile => Path.Combine(CacheFolder, "home.json");

    public static string MetadataCacheFolder => Path.Combine(CacheFolder, "metadata");

    public static string ImageCacheFolder => Path.Combine(CacheFolder, "images");

    public static string SubtitlesFolder => Path.Combine(CacheFolder, "subtitles");

    public static string CrashLog => Path.Combine(Root, "crash.log");

    public static string SecretsFile => Path.Combine(Root, "secrets.dat");

    public static void EnsureCreated()
    {
        Directory.CreateDirectory(Root);
        Directory.CreateDirectory(LibraryFolder);
        Directory.CreateDirectory(DownloadsFolder);
        Directory.CreateDirectory(CacheFolder);
    }

    private static string ResolveRoot()
    {
        var custom = Environment.GetEnvironmentVariable("OPENSTREAM_DATA");
        if (!string.IsNullOrWhiteSpace(custom))
        {
            try
            {
                return Path.GetFullPath(custom);
            }
            catch (Exception)
            {
                // A malformed override is not worth failing startup over.
            }
        }

        var local = Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData);
        return Path.Combine(local, "OpenStream");
    }
}
