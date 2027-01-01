using System;
using System.IO;
using System.Reflection;
using Microsoft.UI.Xaml;
using OpenStream.Core.Services;
using OpenStream.Helpers;
using OpenStream.Playback;

namespace OpenStream;

/// <summary>
/// The app object owns the long-lived services. Pages read them from here and subscribe to
/// their events; nothing is copied into a page and left to go stale.
/// </summary>
public partial class App : Application
{
    private const string ApiKeyTarget = "OpenStream/TMDB";

    public App()
    {
        var arguments = Environment.GetCommandLineArgs()[1..];
        if (!SingleInstance.TryClaim(arguments))
        {
            Environment.Exit(0);
        }

        InitializeComponent();

        DataPaths.EnsureCreated();
        Settings = new SettingsStore();
        Network.Dns.Provider = Settings.Current.Dns;
        Settings.Changed += settings => Network.Dns.Provider = settings.Dns;
        Library = new LibraryStore();
        Tmdb = new TmdbClient(Settings);
        (ApiKey, ApiKeySource) = ResolveApiKey();
        Tmdb.Configure(ApiKey);
        Catalog = new ExtensionCatalog();
        Streams = new StreamResolver(Catalog, Settings);
        Finder = new StreamFinder(Streams.ResolveAsync, Streams.Probe.CheckAsync);
        Home = new HomeFeedBuilder(Tmdb);
        Downloads = new DownloadManager(Settings, Streams);

        UnhandledException += (_, args) =>
        {
            // A handler that failed is logged and the film keeps playing.
            WriteError("unhandled", args.Exception);
            args.Handled = true;
        };
        TaskScheduler.UnobservedTaskException += (_, args) => args.SetObserved();
        DebugSettings.XamlResourceReferenceFailed += (_, args) => WriteError("resource", new Exception(args.Message));
        DebugSettings.BindingFailed += (_, args) => System.Diagnostics.Debug.WriteLine(args.Message);
    }

    public static MainWindow? Shell { get; private set; }

    public static SettingsStore Settings { get; private set; } = null!;

    public static LibraryStore Library { get; private set; } = null!;

    public static TmdbClient Tmdb { get; private set; } = null!;

    public static ExtensionCatalog Catalog { get; private set; } = null!;

    public static ImageCache Images { get; } = new();

    public static StreamResolver Streams { get; private set; } = null!;

    public static StreamFinder Finder { get; private set; } = null!;

    public static HomeFeedBuilder Home { get; private set; } = null!;

    public static DownloadManager Downloads { get; private set; } = null!;

    public static PlaybackService Playback { get; private set; } = null!;

    /// <summary>The key in use, from the environment, local.properties or the Credential Manager.</summary>
    public static string? ApiKey { get; private set; }

    /// <summary>Where the key came from, for the Settings status line.</summary>
    public static string ApiKeySource { get; private set; } = "Demo";

    public static event Action? ApiKeyChanged;

    protected override void OnLaunched(LaunchActivatedEventArgs args)
    {
        try
        {
            Playback = new PlaybackService(Settings, Library, Finder, Streams.Probe, Tmdb)
            {
                FindDownload = key => Downloads.Find(key) is { State: Core.Models.DownloadState.Completed } entry &&
                                      File.Exists(entry.FilePath) ? entry.FilePath : null,
            };
            Shell = new MainWindow();
        }
        catch (Exception error)
        {
            // Without this the app would vanish without a word.
            WriteError("start", error);
            MessageBox(0, "OpenStream couldn't start. Install it again to repair it.", "OpenStream", 0x10);
            Environment.Exit(1);
            return;
        }

        Shell.Activate();
        ShellChrome.ApplyTheme();
        Shell.OpenFiles(Environment.GetCommandLineArgs()[1..]);
        SingleInstance.Listen(files => Shell?.DispatcherQueue.TryEnqueue(() =>
        {
            Shell?.BringToFront();
            Shell?.OpenFiles(files);
        }));
        _ = Task.Run(() =>
        {
            Tmdb.TrimDisk();
            Images.Trim();
            SubtitleService.ClearTemporaryFiles();
        });
    }

    [System.Runtime.InteropServices.DllImport("user32.dll", CharSet = System.Runtime.InteropServices.CharSet.Unicode, EntryPoint = "MessageBoxW")]
    private static extern int MessageBox(nint window, string text, string caption, uint type);

    internal static void ForgetShell(MainWindow window)
    {
        if (ReferenceEquals(Shell, window))
        {
            Shell = null;
        }
    }

    /// <summary>Stores a key in the Windows vault and points the client at it at once.</summary>
    public static bool SetApiKey(string? key)
    {
        var trimmed = string.IsNullOrWhiteSpace(key) ? null : key.Trim();
        var saved = trimmed is null || CredentialStore.Write(ApiKeyTarget, trimmed);

        // If the vault refuses, keep the key for this session rather than silently dropping it.
        ApiKey = trimmed;
        ApiKeySource = trimmed is null ? "Demo" : "Credential Manager";
        Tmdb.Configure(trimmed);
        ApiKeyChanged?.Invoke();
        return saved;
    }

    public static void ClearApiKey()
    {
        CredentialStore.Delete(ApiKeyTarget);
        (ApiKey, ApiKeySource) = ResolveApiKey();
        Tmdb.Configure(ApiKey);
        ApiKeyChanged?.Invoke();
    }

    private static (string? Key, string Source) ResolveApiKey()
    {
        var fromEnvironment = Environment.GetEnvironmentVariable("TMDB_API_KEY")
                              ?? Environment.GetEnvironmentVariable("OPENSTREAM_TMDB_KEY");
        if (!string.IsNullOrWhiteSpace(fromEnvironment))
        {
            return (fromEnvironment.Trim(), "Environment");
        }

        var saved = CredentialStore.Read(ApiKeyTarget);
        if (!string.IsNullOrWhiteSpace(saved))
        {
            return (saved, "Credential Manager");
        }

        var builtIn = typeof(App).Assembly.GetCustomAttributes<AssemblyMetadataAttribute>()
            .FirstOrDefault(item => item.Key == "TmdbKey")?.Value;
        if (!string.IsNullOrWhiteSpace(builtIn))
        {
            return (builtIn, "Built in");
        }

        // While the desktop build lives in the OpenStream repo, reuse the Android key so the
        // desktop loop needs no setup. A released app has no local.properties to find.
        var local = LocalProperties.Read("TMDB_API_KEY");
        if (!string.IsNullOrWhiteSpace(local))
        {
            return (local, "local.properties");
        }

        return (null, "Demo");
    }

    internal static void WriteError(string source, Exception? error)
    {
        try
        {
            DataPaths.EnsureCreated();
            File.AppendAllText(
                DataPaths.CrashLog,
                $"--- {DateTime.Now:yyyy-MM-dd HH:mm:ss} [{source}]\n{error}\n");
        }
        catch (Exception)
        {
            // Nothing more to do while going down.
        }
    }
}
