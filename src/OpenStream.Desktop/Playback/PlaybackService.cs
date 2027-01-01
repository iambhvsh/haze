using System.Globalization;
using System.Runtime.InteropServices;
using System.Text.Json;
using Microsoft.UI.Dispatching;
using OpenStream.Core.Models;
using OpenStream.Core.Services;
using Windows.Media;

namespace OpenStream.Playback;

/// <summary>
/// One player for the whole app. The watch page and the small player show the same picture, and
/// leaving the page never stops the film. When a stream fails, the next one takes over at the same
/// position; an error is only shown once nothing is left to try.
/// </summary>
public sealed class PlaybackService : IDisposable
{
    private const int LoadSeconds = 25;

    private readonly SettingsStore _settings;
    private readonly LibraryStore _library;
    private readonly StreamFinder _finder;
    private readonly TmdbClient _tmdb;
    private readonly StreamProbe _probe;
    private readonly SubtitleService _subtitleService = new();
    private readonly SkipTimes _skipTimes;
    private readonly RemoteFiles _files = new();
    private readonly PlayerProxy _proxy = new(Network.Dns);
    private readonly System.Collections.Concurrent.ConcurrentDictionary<string, RemoteFile> _served = new();
    private readonly DispatcherQueue _dispatcher;
    private readonly DispatcherQueueTimer _ticker;
    private readonly DispatcherQueueTimer _autoplayTimer;
    private readonly DispatcherQueueTimer _saveVolumeTimer;
    private readonly DispatcherQueueTimer _loadTimer;
    private readonly DispatcherQueueTimer _sleepTimer;
    private readonly MpvPlayer _player;
    private readonly HashSet<string> _tried = new(StringComparer.Ordinal);
    private readonly Dictionary<string, string> _subtitleFiles = new(StringComparer.Ordinal);

    private DateTimeOffset _loadStarted;
    private DateTimeOffset _lastRetry;
    private bool _offline;
    private bool _picture;
    private MediaKeys? _keys;
    private VideoSurface? _host;
    private nint _swapChain;
    private CancellationTokenSource _session = new();
    private StreamSearch? _search;
    private string? _loadingUrl;
    private double _position;
    private double _duration;
    private bool _paused;
    private bool _buffering;
    private bool _seeking;
    private bool _seekable;
    private bool _loaded;
    private bool _displayHeld;
    private bool _nextWarmed;
    private bool _advancing;
    private bool _disposed;
    private int _retries;
    private int? _exactHeight;
    private double _lastSavedPosition;
    private double _movedPosition;
    private DateTimeOffset _movedAt;
    private bool _soundRestarted;
    private DateTimeOffset _lastSavedAt;
    private IReadOnlyList<Track> _tracks = [];
    private IReadOnlyList<(string? Title, double Start)> _chapters = [];
    private IReadOnlyList<SkipSegment> _segments = [];
    private IReadOnlyList<SubtitleTrack> _online = [];
    private string? _subtitleId;
    private bool _subtitleChosen;

    public PlaybackService(
        SettingsStore settings,
        LibraryStore library,
        StreamFinder finder,
        StreamProbe probe,
        TmdbClient tmdb)
    {
        _settings = settings;
        _library = library;
        _finder = finder;
        _probe = probe;
        _tmdb = tmdb;
        _skipTimes = new SkipTimes(tmdb);
        _dispatcher = DispatcherQueue.GetForCurrentThread()
            ?? throw new InvalidOperationException("Playback needs a UI dispatcher.");

        var current = settings.Current;
        Volume = current.Volume;
        IsMuted = current.Muted;
        _player = new MpvPlayer(new Dictionary<string, string>
        {
            ["config"] = "no",
            ["terminal"] = "no",
            ["idle"] = "yes",
            ["force-window"] = "yes",
            ["vo"] = "gpu-next",
            ["gpu-api"] = "d3d11",
            ["gpu-context"] = "d3d11",
            ["d3d11-output-mode"] = "composition",
            ["d3d11-composition-size"] = "1280x720",
            // XAML composes in standard range, so HDR films are tone mapped here.
            ["target-colorspace-hint"] = "no",
            ["hwdec"] = current.HardwareDecoding ? "auto-safe" : "no",
            ["osc"] = "no",
            ["osd-level"] = "0",
            ["input-default-bindings"] = "no",
            ["input-media-keys"] = "no",
            ["media-controls"] = "no",
            // Links come from strangers: no helper programs, no scripts, no local files.
            ["ytdl"] = "no",
            ["load-scripts"] = "no",
            ["load-unsafe-playlists"] = "no",
            ["sub-auto"] = "no",
            ["audio-file-auto"] = "no",
            ["audio-client-name"] = "OpenStream",
            ["audio-fallback-to-null"] = "yes",
            ["volume-max"] = "100",
            ["af"] = SoundFilter(current.VolumeBoost, night: false),
            ["volume"] = Number(Volume),
            ["mute"] = IsMuted ? "yes" : "no",
            ["cache"] = "yes",
            ["cache-pause-wait"] = "2",
            ["demuxer-max-bytes"] = "256MiB",
            ["demuxer-max-back-bytes"] = "96MiB",
            ["demuxer-readahead-secs"] = "120",
            ["network-timeout"] = "20",
            ["stream-lavf-o"] = "reconnect=1,reconnect_streamed=1,reconnect_on_network_error=1,reconnect_delay_max=6",
            // Some hosts give video segments picture or page file names.
            ["demuxer-lavf-o"] = "extension_picky=0,allowed_extensions=ALL,allowed_segment_extensions=ALL",
            ["hr-seek"] = "yes",
            ["sub-scale"] = Number(current.SubtitleScale),
            // For finding a fault: set OPENSTREAM_PLAYER_LOG to a file name. Off otherwise.
            ["log-file"] = Environment.GetEnvironmentVariable("OPENSTREAM_PLAYER_LOG") ?? "",
        });

        _finder.Warmed = source =>
        {
            if (!source.IsHls)
            {
                _files.Get(source);
            }
        };
        _player.ServeFiles(address => _served.TryGetValue(address, out var file) ? file.Open() : null);
        _player.PropertyChanged += OnProperty;
        _player.FileLoaded += path => Post(() => OnLoaded(path));
        _player.FileEnded += (path, reason, error) => Post(() => OnEnded(path, reason, error));
        _player.PlaybackRestarted += () => Post(OnRestarted);
        _player.VideoChanged += TakeSwapChain;
        _player.FileLoaded += _ => TakeSwapChain();
        _player.PlaybackRestarted += TakeSwapChain;
        _player.Start(
        [
            ("time-pos", MpvFormat.Number), ("duration", MpvFormat.Number), ("pause", MpvFormat.Flag),
            ("paused-for-cache", MpvFormat.Flag), ("seekable", MpvFormat.Flag), ("track-list", MpvFormat.Text),
            ("chapter-list", MpvFormat.Text), ("height", MpvFormat.Whole),
        ]);

        _ticker = Timer(TimeSpan.FromMilliseconds(250), true, Tick);
        _autoplayTimer = Timer(TimeSpan.FromSeconds(1), true, TickAutoplay);
        _loadTimer = Timer(TimeSpan.FromSeconds(LoadSeconds), false, () => _ = RecoverAsync("load timed out"));
        _sleepTimer = Timer(TimeSpan.FromMinutes(30), false, SleepNow);
        _saveVolumeTimer = Timer(TimeSpan.FromMilliseconds(600), false, () => _settings.Update(changed =>
        {
            changed.Volume = Math.Round(Volume);
            changed.Muted = IsMuted;
        }));
    }

    public event Action? CurrentChanged;

    public event Action? StateChanged;

    public event Action? PositionChanged;

    public event Action? AutoplayChanged;

    /// <summary>The finished download of a title, when there is one. It always wins over a stream.</summary>
    public Func<string, string?> FindDownload { get; init; } = _ => null;

    public PlaybackRequest? Current { get; private set; }

    public StreamSource? CurrentSource { get; private set; }

    public bool IsLoading { get; private set; }

    public bool IsBuffering => _buffering;

    public bool IsBusy => IsLoading || _buffering || _seeking || (_loaded && !_picture);

    /// <summary>What to say while waiting. Nothing at first: most films start before a sentence
    /// could be read.</summary>
    public string BusyText => _offline
        ? "Waiting for your internet connection"
        : !IsLoading ? "" : (DateTimeOffset.UtcNow - _loadStarted).TotalSeconds switch
        {
            < 4 => "",
            < 15 => "Getting it ready",
            _ => "Almost there. This one is taking a little longer.",
        };

    public bool IsPlaying => _loaded && !_paused;

    /// <summary>There is a picture to show. Until then the page keeps the artwork up.</summary>
    public bool HasPicture => _loaded && _picture;

    public double Position => _position;

    public double Duration => _duration;

    public bool IsMuted { get; private set; }

    public double Volume { get; private set; }

    public double Speed { get; private set; } = 1;

    public bool NightMode { get; private set; }

    public bool FillScreen { get; private set; }

    public double SubtitleDelay { get; private set; }

    public DateTimeOffset? SleepAt { get; private set; }

    public bool SleepAfterThis { get; private set; }

    public string? Error { get; private set; }

    public PlayableEpisode? AutoplayNext { get; private set; }

    public int AutoplayCountdown { get; private set; }

    /// <summary>The intro, recap or credits playing right now, when there is one to skip.</summary>
    public SkipSegment? CurrentSkip => _loaded && _settings.Current.ShowSkipButton
        ? _segments.FirstOrDefault(item => _position >= item.Start && _position < item.End - 2)
        : null;

    // Starting ------------------------------------------------------------

    public StreamWish Wish => WishFor(Current?.IsAnime) with { ExactHeight = _exactHeight };

    /// <summary>What Play would ask for, for a title that is not playing yet.</summary>
    public StreamWish WishFor(bool? isAnime)
    {
        var settings = _settings.Current;
        return new StreamWish(settings.StreamQualityCap, settings.AudioFor(isAnime), First: StreamResolution.FirstFor(isAnime));
    }

    public async Task PlayAsync(PlaybackRequest request, bool restart = false)
    {
        if (!restart && Current?.Key == request.Key && (_loaded || IsLoading) && Error is null)
        {
            if (_loaded && _paused)
            {
                Toggle();
            }

            return;
        }

        CancelAutoplay();
        SaveProgress();
        var cancellation = NewSession();
        Current = request;
        _exactHeight = null;
        IsLoading = true;
        _loadStarted = DateTimeOffset.UtcNow;
        CurrentChanged?.Invoke();
        RaiseState();

        try
        {
            var startAt = request.StartSeconds;
            if (request.LocalFilePath is null && FindDownload(request.Key) is { } download)
            {
                Current = request = request.FromDisk(download);
            }

            if (request.LocalFilePath is { } file)
            {
                if (!File.Exists(file))
                {
                    Fail("That file is no longer on this PC.");
                    return;
                }

                startAt = ResumePoint(request, startAt);
                Load(new StreamSource { Id = "file", Name = "On this PC", Url = file }, startAt);
                // The file plays at once; the next episode is filled in when the catalog answers.
                await CompleteAsync(request, cancellation);
                return;
            }

            request = await CompleteAsync(request, cancellation);
            startAt = ResumePoint(request, startAt);
            _position = startAt;
            if (restart)
            {
                _probe.Forget();
            }

            _search = _finder.Get(request.Identity, fresh: restart);
            await AdvanceAsync(startAt, cancellation);
        }
        catch (OperationCanceledException) when (cancellation.IsCancellationRequested)
        {
        }
        catch (Exception error) when (!cancellation.IsCancellationRequested)
        {
            App.WriteError("play", error);
            Fail(error is TmdbException ? error.Message : "Check your internet connection, then try again.");
        }
    }

    private double ResumePoint(PlaybackRequest request, double asked)
    {
        if (!_settings.Current.SaveHistory || _library.GetProgress(request.Key) is not { } saved)
        {
            return asked;
        }

        return saved is { IsFinished: false, PositionSeconds: >= 15 } ? saved.PositionSeconds : 0;
    }

    /// <summary>A title resumed from Home or History only knows its number. Sources need the IMDb
    /// id, and the next episode needs the season, so both are filled in first.</summary>
    private async Task<PlaybackRequest> CompleteAsync(PlaybackRequest request, CancellationToken cancellation)
    {
        if (request.TmdbId <= 0 || (request.ImdbId is not null && (request.Kind == MediaKind.Movie || request.Episodes.Count > 0)))
        {
            return request;
        }

        MediaDetails details;
        Season? season = null;
        try
        {
            details = await _tmdb.GetDetailsAsync(request.Kind, request.TmdbId, cancellation);
            if (request.Kind == MediaKind.Tv && request.Episodes.Count == 0)
            {
                season = await _tmdb.GetSeasonAsync(request.TmdbId, request.Season, cancellation);
            }
        }
        catch (Exception error) when (error is not OperationCanceledException || !cancellation.IsCancellationRequested)
        {
            // Some sources can still find it by name.
            return request;
        }

        cancellation.ThrowIfCancellationRequested();
        var complete = request.Completed(details, season);
        Current = complete;
        CurrentChanged?.Invoke();
        return complete;
    }

    /// <summary>Moves to the best stream not tried yet.</summary>
    private async Task AdvanceAsync(double position, CancellationToken cancellation)
    {
        IsLoading = true;
        RaiseState();
        var next = _search is null ? null : await _search.NextAsync(Wish, _tried, cancellation);
        cancellation.ThrowIfCancellationRequested();
        if (next is null)
        {
            Fail(_tried.Count > 0
                ? "This isn't playing right now. Try again in a little while."
                : "This isn't available to watch yet. New releases can take a few days.");
            return;
        }

        _retries = 0;
        var address = await AddressAsync(next, cancellation);
        cancellation.ThrowIfCancellationRequested();
        Load(next, position, address);
    }

    /// <summary>A plain file is read by the app, which starts it sooner and rides out dropped
    /// connections. Playlists, and servers that cannot send part of a file, go to the player as
    /// they are.</summary>
    private async Task<string> AddressAsync(StreamSource source, CancellationToken cancellation)
    {
        if (source.IsHls)
        {
            return source.Url;
        }

        var file = _files.Get(source);
        if (!await file.Ready.WaitAsync(cancellation))
        {
            return source.Url;
        }

        var address = "osfile://" + Guid.NewGuid().ToString("N");
        _served.Clear();
        _served[address] = file;
        return address;
    }

    private void Load(StreamSource source, double position, string? address = null)
    {
        address ??= source.Url;
        _tried.Add(source.Url);
        CurrentSource = source;
        Error = null;
        IsLoading = true;
        _loaded = false;
        _picture = false;
        _paused = false;
        _buffering = false;
        _seeking = false;
        _position = position;
        _loadingUrl = address;
        _tracks = [];
        _chapters = [];
        _segments = [];
        _subtitleId = _subtitleChosen ? _subtitleId : null;

        var settings = _settings.Current;
        _player.Command("change-list", "http-header-fields", "clr", "");
        _player.Set("user-agent", source.Headers.GetValueOrDefault("User-Agent", "Mozilla/5.0"));
        // Set for each film, so a change of DNS counts from the next one on. A proxy that the PC is
        // set up with finds the addresses itself, and the player already knows about it.
        var direct = settings.Dns == DnsProvider.System || Environment.GetEnvironmentVariable("http_proxy") is not null;
        _player.Set("http-proxy", direct ? "" : _proxy.Address);
        _player.Set("referrer", source.Headers.GetValueOrDefault("Referer", ""));
        foreach (var (name, value) in source.Headers)
        {
            if (!name.Equals("User-Agent", StringComparison.OrdinalIgnoreCase) &&
                !name.Equals("Referer", StringComparison.OrdinalIgnoreCase) &&
                !name.Equals("Range", StringComparison.OrdinalIgnoreCase))
            {
                _player.Command("change-list", "http-header-fields", "append", $"{name}: {value}");
            }
        }

        // Subtitles lying next to a file on this PC come along with it.
        _player.Set("sub-auto", Current?.LocalFilePath is null ? "no" : "exact");
        _player.Set("alang", Languages.MpvList(settings.AudioFor(Current?.IsAnime)));
        _player.Set("aid", "auto");
        _player.Set("sid", "no");
        _player.Set("pause", "no");
        _player.Command("loadfile", address, "replace", "-1", "start=" + Number(Math.Max(0, position)));
        _loadTimer.Stop();
        _loadTimer.Start();
        RaiseState();
        PositionChanged?.Invoke();
    }

    private void OnLoaded(string path)
    {
        if (Current is null || path != _loadingUrl)
        {
            return;
        }

        _loadTimer.Stop();
        _loaded = true;
        IsLoading = false;
        _lastSavedAt = DateTimeOffset.UtcNow;
        _ticker.Start();
        RaiseState();
        ApplyDefaultSubtitle();
        _ = FindSegmentsAsync(_session.Token);
    }

    // Recovering ----------------------------------------------------------

    private void OnEnded(string? path, MpvEnd reason, string error)
    {
        if (Current is null || path != _loadingUrl || reason is not (MpvEnd.Finished or MpvEnd.Failed))
        {
            return;
        }

        // A dropped connection can look like a normal ending, far from the real one.
        var early = _duration > 0 && _position < _duration - Math.Max(90, _duration * 0.1);
        if (reason == MpvEnd.Failed || !_loaded || (early && Current.LocalFilePath is null))
        {
            _ = RecoverAsync(error.Length > 0 ? error : "ended early");
            return;
        }

        Finish();
    }

    private async Task RecoverAsync(string reason)
    {
        if (Current is not { } request || CurrentSource is not { } source || _advancing)
        {
            return;
        }

        _loadTimer.Stop();
        if (request.LocalFilePath is not null)
        {
            Fail("Windows couldn't play this file. It may be damaged or incomplete.");
            return;
        }

        var cancellation = _session.Token;
        var position = _position;
        _advancing = true;
        try
        {
            // A film that was already playing most likely lost its connection for a moment.
            var wasPlaying = _loaded;
            _loaded = false;
            IsLoading = true;
            _loadStarted = DateTimeOffset.UtcNow;
            RaiseState();
            await WaitForNetworkAsync(cancellation);
            if (DateTimeOffset.UtcNow - _lastRetry > TimeSpan.FromMinutes(5))
            {
                _retries = 0;
            }

            if (wasPlaying && _retries++ < 2)
            {
                _lastRetry = DateTimeOffset.UtcNow;
                await Task.Delay(TimeSpan.FromSeconds(_retries), cancellation);
                var address = await AddressAsync(source, cancellation);
                cancellation.ThrowIfCancellationRequested();
                Load(source, position, address);
                return;
            }

            App.WriteError("stream dropped", new IOException($"{source.ProviderName}: {reason}"));
            _probe.MarkDead(source);
            await AdvanceAsync(position, cancellation);
        }
        catch (OperationCanceledException)
        {
        }
        catch (Exception error) when (!cancellation.IsCancellationRequested)
        {
            App.WriteError("recover: " + reason, error);
            Fail("Check your internet connection, then try again.");
        }
        finally
        {
            _advancing = false;
        }
    }

    private async Task WaitForNetworkAsync(CancellationToken cancellation)
    {
        while (!System.Net.NetworkInformation.NetworkInterface.GetIsNetworkAvailable())
        {
            _offline = true;
            RaiseState();
            await Task.Delay(2000, cancellation);
        }

        _offline = false;
    }

    private void Fail(string message)
    {
        _player.Command("stop");
        _loadTimer.Stop();
        _loaded = false;
        _loadingUrl = null;
        IsLoading = false;
        _buffering = false;
        _seeking = false;
        Error = message;
        RaiseState();
    }

    private void Finish()
    {
        SaveProgress(completed: true);
        _loaded = false;
        _paused = true;
        var next = Current?.NextEpisode;
        if (next is not null && _settings.Current.SaveHistory)
        {
            _library.QueueNext(Current!.ForEpisode(next).ToProgress());
        }

        if (SleepAfterThis)
        {
            SleepAfterThis = false;
        }
        else if (next is not null && _settings.Current.AutoplayNext)
        {
            AutoplayNext = next;
            AutoplayCountdown = 8;
            _autoplayTimer.Start();
            AutoplayChanged?.Invoke();
        }

        RaiseState();
    }

    // Controls ------------------------------------------------------------

    public void Toggle()
    {
        if (Current is null || IsLoading)
        {
            return;
        }

        if (!_loaded)
        {
            // Finished, or stopped by an error: Play means play it again.
            _ = PlayAsync(Current, restart: Error is not null);
            return;
        }

        _paused = !_paused;
        _player.Set("pause", _paused ? "yes" : "no");
        if (_paused)
        {
            SaveProgress();
        }

        RaiseState();
    }

    public bool Seek(double seconds)
    {
        if (!_loaded || !_seekable)
        {
            return false;
        }

        _position = Math.Clamp(seconds, 0, Math.Max(0, _duration - 1));
        _seeking = true;
        _player.Command("seek", Number(_position), "absolute");
        PositionChanged?.Invoke();
        RaiseState();
        return true;
    }

    public void Skip(double seconds) => Seek(_position + seconds);

    public void SkipSegment()
    {
        if (CurrentSkip is not { } segment)
        {
            return;
        }

        if (segment.Label == "Skip credits" && _duration - segment.End < 20 && Current?.NextEpisode is not null)
        {
            _ = PlayNextAsync();
            return;
        }

        Seek(segment.End);
    }

    public async Task PlayNextAsync()
    {
        if (Current?.NextEpisode is not { } next)
        {
            return;
        }

        // Moving on during the credits counts as having watched the episode.
        if (_duration > 0 && _position > _duration * 0.85)
        {
            SaveProgress(completed: true);
        }

        await PlayAsync(Current.ForEpisode(next));
    }

    public void SetVolume(double value)
    {
        Volume = Math.Clamp(value, 0, 100);
        IsMuted = false;
        _player.Set("volume", Number(Volume));
        _player.Set("mute", "no");
        _saveVolumeTimer.Start();
        RaiseState();
    }

    public void ToggleMute()
    {
        IsMuted = !IsMuted;
        _player.Set("mute", IsMuted ? "yes" : "no");
        _saveVolumeTimer.Start();
        RaiseState();
    }

    public void SetSpeed(double speed)
    {
        Speed = speed;
        _player.Set("speed", Number(speed));
        RaiseState();
    }

    public void SetNightMode(bool on)
    {
        NightMode = on;
        _player.Set("af", SoundFilter(VolumeBoost, on));
    }

    public int VolumeBoost => _settings.Current.VolumeBoost;

    public void SetVolumeBoost(int percent)
    {
        _settings.Update(settings => settings.VolumeBoost = percent);
        _player.Set("af", SoundFilter(percent, NightMode));
    }

    /// <summary>The same steps as on Android: 200% is 6 dB and 300% is 10 dB. The limiter holds
    /// the loud parts back, so a boosted film does not crackle.</summary>
    private static string SoundFilter(int boost, bool night)
    {
        var filters = new List<string>();
        if (night)
        {
            filters.Add("dynaudnorm=f=250:g=15:p=0.7");
        }

        if (boost > 100)
        {
            var decibels = boost <= 200 ? (boost - 100) * 0.06 : 6 + (boost - 200) * 0.04;
            filters.Add($"volume={Number(decibels)}dB");
            filters.Add("alimiter=limit=0.95:level=0");
        }

        return filters.Count == 0 ? "" : $"lavfi=[{string.Join(',', filters)}]";
    }

    public void SetFillScreen(bool on)
    {
        FillScreen = on;
        ApplyFill();
    }

    public void SetSubtitleDelay(double seconds)
    {
        SubtitleDelay = Math.Round(seconds, 1);
        _player.Set("sub-delay", Number(SubtitleDelay));
    }

    public void SetSubtitleScale(double scale)
    {
        _settings.Update(changed => changed.SubtitleScale = scale);
        _player.Set("sub-scale", Number(scale));
    }

    public void SetHardwareDecoding(bool on) => _player.Set("hwdec", on ? "auto-safe" : "no");

    public string TakeScreenshot()
    {
        var folder = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.MyPictures), "OpenStream");
        Directory.CreateDirectory(folder);
        var title = string.Concat((Current?.DisplayTitle ?? "OpenStream").Split(Path.GetInvalidFileNameChars()));
        var path = Path.Combine(folder, $"{title} {DateTime.Now:yyyy-MM-dd HH.mm.ss}.png");
        _player.Command("screenshot-to-file", path, "video");
        return path;
    }

    // Quality and versions --------------------------------------------------

    /// <summary>The picture heights on offer, tallest first.</summary>
    public IReadOnlyList<int> Qualities => _search?.Found.Sources
        .Where(source => source.Height > 0 && !_probe.IsKnownDead(source))
        .Select(source => source.Height)
        .Distinct()
        .OrderDescending()
        .ToArray() ?? [];

    public int? ChosenQuality => _exactHeight;

    /// <summary>The height of the picture on screen.</summary>
    public int PictureHeight { get; private set; }

    public Task SetQualityAsync(int? height)
    {
        _exactHeight = height;
        _tried.Clear();
        return SwitchAsync();
    }

    /// <summary>The same film from somewhere else, for wrong audio or a bad copy.</summary>
    public Task TryAnotherVersionAsync() => SwitchAsync();

    /// <summary>Languages other sources have and the one playing does not. Dubs are usually a
    /// separate copy and not a track in the same file.</summary>
    public IReadOnlyList<string> OtherAudio
    {
        get
        {
            var here = _tracks.Where(track => track.Type == "audio").Select(track => track.Language)
                .Append(CurrentSource?.AudioLanguage).ToArray();
            return _search?.Found.Sources
                .Where(source => !_probe.IsKnownDead(source))
                .SelectMany(source => source.AudioLanguages)
                .Select(language => Languages.Name(language)!)
                .Distinct()
                .Where(language => !here.Any(spoken => Languages.Same(spoken, language)))
                .Order()
                .ToArray() ?? [];
        }
    }

    /// <summary>The same film at the same moment, in another language.</summary>
    public Task SwitchAudioAsync(string language) => SwitchAsync(language);

    // Remembered for the next title, as on Android. Anime keeps its own choice.
    private void RememberAudio(string? language)
    {
        if (Languages.Name(language) is { } name && Languages.OpenSubtitlesId(name) is not null)
        {
            var anime = Current?.IsAnime == true;
            _settings.Update(settings =>
            {
                if (anime)
                {
                    settings.AnimeAudioLanguage = name;
                }
                else
                {
                    settings.PreferredAudioLanguage = name;
                }
            });
        }
    }

    private async Task SwitchAsync(string? language = null)
    {
        if (Current is null || _search is null)
        {
            return;
        }

        var previous = CurrentSource;
        var position = _position;
        var cancellation = _session.Token;
        try
        {
            var next = language is null
                ? await _search.NextAsync(Wish, _tried, cancellation)
                : await _search.NextAsync(
                    Wish with { AudioLanguage = language, ExactHeight = null, OnlyThisAudio = true }, new HashSet<string>(), cancellation);
            if (next is null)
            {
                App.Shell?.Note(language is null
                    ? "This is the only version available right now."
                    : $"{language} isn't available right now. The current version keeps playing.");
                return;
            }

            if (next.Url != previous?.Url)
            {
                _retries = 0;
                var address = await AddressAsync(next, cancellation);
                cancellation.ThrowIfCancellationRequested();
                if (language is not null)
                {
                    _exactHeight = null;
                    RememberAudio(language);
                }

                // The film kept playing while the other version was looked for.
                Load(next, Math.Max(position, _position), address);
            }
        }
        catch (OperationCanceledException)
        {
        }
        catch (Exception error)
        {
            App.WriteError("switch", error);
            App.Shell?.Note("That didn't work. The current version keeps playing.");
        }
    }

    // Sound and subtitles ---------------------------------------------------

    public IReadOnlyList<TrackChoice> AudioTracks => _tracks
        .Where(track => track.Type == "audio")
        .Select((track, index) => new TrackChoice(
            track.Id.ToString(CultureInfo.InvariantCulture),
            Describe(track, $"Track {index + 1}"),
            track.Language,
            track.Selected))
        .ToArray();

    public void SelectAudio(string id)
    {
        _player.Set("aid", id);
        RememberAudio(AudioTracks.FirstOrDefault(track => track.Id == id)?.Language);
    }

    public IReadOnlyList<TrackChoice> Subtitles
    {
        get
        {
            // Files this service added are listed under their own names below.
            var inside = _tracks.Where(track => track.Type == "sub" && !(track.File is { } file && _subtitleFiles.ContainsValue(file)))
                .Select((track, index) => new TrackChoice(
                    "in:" + track.Id, Describe(track, $"Subtitles {index + 1}"), track.Language, _subtitleId == "in:" + track.Id || (track.File is not null && track.File == _subtitleId)));
            var offered = (CurrentSource?.Subtitles ?? []).Concat(_online)
                .DistinctBy(track => track.Url)
                .Select(track => new TrackChoice(
                    track.Url, Languages.Name(track.Label) ?? track.Label, Languages.Name(track.Language), _subtitleId == track.Url));
            return inside.Concat(offered).ToArray();
        }
    }

    public bool SubtitlesOn => _subtitleId is not null;

    public async Task SelectSubtitleAsync(string? id, bool byUser = true)
    {
        _subtitleChosen |= byUser;
        _subtitleId = id;
        if (id is null)
        {
            _player.Set("sid", "no");
            return;
        }

        if (id.StartsWith("in:", StringComparison.Ordinal))
        {
            _player.Set("sid", id[3..]);
            return;
        }

        if ((CurrentSource?.Subtitles ?? []).Concat(_online).FirstOrDefault(item => item.Url == id) is not { } track)
        {
            return;
        }

        var cancellation = _session.Token;
        try
        {
            if (!_subtitleFiles.TryGetValue(id, out var file))
            {
                file = await _subtitleService.FetchAsync(track, cancellation);
                if (file is not null)
                {
                    _subtitleFiles[id] = file;
                }
            }

            if (_subtitleId != id || cancellation.IsCancellationRequested)
            {
                return;
            }

            if (file is null)
            {
                _subtitleId = null;
                if (byUser)
                {
                    App.Shell?.Note("Those subtitles didn't load. Try another one.");
                }

                return;
            }

            _player.Command("sub-add", file, "select");
        }
        catch (OperationCanceledException)
        {
        }
    }

    public void AddSubtitleFile(string path)
    {
        _subtitleChosen = true;
        _subtitleId = path;
        _player.Command("sub-add", path, "select");
    }

    public async Task<int> FindSubtitlesAsync(string language)
    {
        if (Current is not { } request)
        {
            return 0;
        }

        var cancellation = _session.Token;
        try
        {
            var found = await _subtitleService.SearchAsync(request.Identity, language, cancellation);
            _online = _online.Concat(found).DistinctBy(track => track.Url).ToArray();
            return found.Count;
        }
        catch (OperationCanceledException)
        {
            return 0;
        }
    }

    /// <summary>Subtitles come on when Settings says so, or when the sound is in a language other
    /// than the preferred one. A choice made for this film is kept when the stream changes.</summary>
    private async void ApplyDefaultSubtitle()
    {
        try
        {
            if (_subtitleChosen)
            {
                // Track numbers belong to one file, so only a separate file carries over.
                var keep = _subtitleId?.StartsWith("in:", StringComparison.Ordinal) == true ? null : _subtitleId;
                if (keep is not null || _subtitleId is null)
                {
                    if (keep is not null && File.Exists(keep))
                    {
                        _player.Command("sub-add", keep, "select");
                    }
                    else
                    {
                        await SelectSubtitleAsync(keep, byUser: false);
                    }

                    return;
                }
            }

            var url = _loadingUrl;
            // The track list arrives just after the file opens.
            for (var wait = 0; wait < 20 && _tracks.Count == 0; wait++)
            {
                await Task.Delay(100);
            }

            var settings = _settings.Current;
            var wanted = settings.PreferredSubtitleLanguage;
            var spoken = _tracks.FirstOrDefault(track => track is { Type: "audio", Selected: true })?.Language
                         ?? CurrentSource?.AudioLanguage;
            var foreign = !string.IsNullOrWhiteSpace(spoken) && spoken != "und" &&
                          !string.IsNullOrWhiteSpace(settings.PreferredAudioLanguage) &&
                          !Languages.Same(spoken, settings.PreferredAudioLanguage) &&
                          !Languages.Same(spoken, wanted);
            if (url != _loadingUrl || (!settings.SubtitlesOn && !foreign && !_subtitleChosen))
            {
                return;
            }

            var pick = BestSubtitle(wanted);
            if (pick is null && Current?.LocalFilePath is null && await FindSubtitlesAsync(wanted) > 0)
            {
                pick = BestSubtitle(wanted);
            }

            if (pick is not null && url == _loadingUrl)
            {
                await SelectSubtitleAsync(pick.Id, byUser: false);
            }
        }
        catch (Exception error)
        {
            App.WriteError("subtitles", error);
        }
    }

    private TrackChoice? BestSubtitle(string language) => Subtitles
        .Where(track => Languages.Same(track.Language, language) || Languages.Same(track.Label, language))
        // "Signs" and "forced" tracks only cover a few lines.
        .OrderBy(track => track.Label.Contains("sign", StringComparison.OrdinalIgnoreCase) ||
                          track.Label.Contains("song", StringComparison.OrdinalIgnoreCase) ||
                          track.Label.Contains("forced", StringComparison.OrdinalIgnoreCase))
        .FirstOrDefault();

    private static string Describe(Track track, string fallback)
    {
        var language = Languages.Name(track.Language is "und" ? null : track.Language);
        var title = track.Title?.Trim();
        // Release names in a track title mean nothing to a viewer.
        if (title is not null && (title.Contains("http", StringComparison.OrdinalIgnoreCase) || title.Contains("www.") || title.Length > 40))
        {
            title = null;
        }

        return (language, title) switch
        {
            ({ } name, { Length: > 0 } text) when !text.Contains(name, StringComparison.OrdinalIgnoreCase) => $"{name} ({text})",
            (_, { Length: > 0 } text) => text,
            ({ } name, _) => name,
            _ => fallback,
        };
    }

    private async Task FindSegmentsAsync(CancellationToken cancellation)
    {
        try
        {
            var url = _loadingUrl;
            for (var wait = 0; wait < 20 && _duration <= 0; wait++)
            {
                await Task.Delay(250, cancellation);
            }

            var segments = SkipTimes.FromChapters(_chapters, _duration);
            if (segments.Count == 0 && _duration > 0 && Current is { TmdbId: > 0, IsAnime: true } request)
            {
                segments = await _skipTimes.FindAsync(request.Identity, _duration, cancellation);
            }

            if (url == _loadingUrl)
            {
                _segments = segments;
            }
        }
        catch (OperationCanceledException)
        {
        }
        catch (Exception error)
        {
            App.WriteError("skip times", error);
        }
    }

    // Sleep timer and autoplay ----------------------------------------------

    public void SetSleep(TimeSpan? after, bool afterThis = false)
    {
        _sleepTimer.Stop();
        SleepAfterThis = afterThis;
        SleepAt = after is { } time ? DateTimeOffset.Now + time : null;
        if (after is { } delay)
        {
            _sleepTimer.Interval = delay;
            _sleepTimer.Start();
        }
    }

    private void SleepNow()
    {
        SleepAt = null;
        CancelAutoplay();
        if (IsPlaying)
        {
            Toggle();
        }
    }

    public void CancelAutoplay()
    {
        _autoplayTimer.Stop();
        if (AutoplayNext is not null)
        {
            AutoplayNext = null;
            AutoplayCountdown = 0;
            AutoplayChanged?.Invoke();
        }
    }

    private void TickAutoplay()
    {
        if (--AutoplayCountdown > 0)
        {
            AutoplayChanged?.Invoke();
            return;
        }

        CancelAutoplay();
        _ = PlayNextAsync();
    }

    // The picture -----------------------------------------------------------

    public void UseWindow(nint window) => _keys = new MediaKeys(
        window,
        button => Post(() =>
        {
            switch (button)
            {
                case SystemMediaTransportControlsButton.Play when !IsPlaying:
                case SystemMediaTransportControlsButton.Pause when IsPlaying:
                    Toggle();
                    break;
                case SystemMediaTransportControlsButton.Stop:
                    Stop();
                    break;
                case SystemMediaTransportControlsButton.Next:
                    _ = PlayNextAsync();
                    break;
                case SystemMediaTransportControlsButton.FastForward:
                    Skip(10);
                    break;
                case SystemMediaTransportControlsButton.Rewind:
                    Skip(-10);
                    break;
            }
        }),
        seconds => Post(() => Seek(seconds)));

    public void Attach(VideoSurface surface)
    {
        if (ReferenceEquals(_host, surface))
        {
            return;
        }

        if (_host is { } old)
        {
            old.Resized -= OnSurfaceResized;
            old.Show(0);
        }

        _host = surface;
        surface.Resized += OnSurfaceResized;
        OnSurfaceResized(surface);
        ApplyFill();
        surface.Show(_swapChain);
    }

    public void Detach(VideoSurface surface)
    {
        if (!ReferenceEquals(_host, surface))
        {
            return;
        }

        surface.Resized -= OnSurfaceResized;
        surface.Show(0);
        _host = null;
    }

    private void OnSurfaceResized(VideoSurface surface)
    {
        var (width, height) = surface.PixelSize;
        _player.Set("d3d11-composition-size", $"{width}x{height}");
    }

    private void ApplyFill() => _player.Set("panscan", FillScreen || _host?.Fill == true ? "1" : "0");

    /// <summary>Runs on the player's thread. The reference taken here keeps the swap chain alive
    /// until the window has let go of it.</summary>
    private void TakeSwapChain()
    {
        if (!long.TryParse(_player.Get("display-swapchain"), out var address) || address == 0)
        {
            return;
        }

        var chain = (nint)address;
        Marshal.AddRef(chain);
        Post(() =>
        {
            if (_disposed || chain == _swapChain)
            {
                Marshal.Release(chain);
                return;
            }

            var old = _swapChain;
            _swapChain = chain;
            _host?.Show(chain);
            if (old != 0)
            {
                Marshal.Release(old);
            }
        });
    }

    // State from the player -------------------------------------------------

    private void OnProperty(string name, object? value)
    {
        switch (name)
        {
            // Many times a second, so these are stored and the ticker tells the pages.
            case "time-pos" when value is double position:
                Post(() =>
                {
                    if (_loaded && !_seeking)
                    {
                        _position = position;
                    }
                });
                break;
            case "duration":
                Post(() => _duration = value is double seconds ? seconds : _loaded ? _duration : 0);
                break;
            case "pause" when value is bool paused:
                Post(() =>
                {
                    _paused = paused;
                    RaiseState();
                });
                break;
            case "paused-for-cache" when value is bool waiting:
                Post(() =>
                {
                    _buffering = waiting;
                    RaiseState();
                });
                break;
            case "seekable":
                Post(() => _seekable = value is true);
                break;
            case "height":
                Post(() => PictureHeight = value is long height ? (int)height : 0);
                break;
            case "track-list" when value is string json:
                var tracks = ReadTracks(json);
                Post(() => _tracks = tracks);
                break;
            case "chapter-list" when value is string json:
                var chapters = ReadChapters(json);
                Post(() => _chapters = chapters);
                break;
        }
    }

    private static IReadOnlyList<Track> ReadTracks(string json)
    {
        using var document = JsonDocument.Parse(json);
        return document.RootElement.EnumerateArray().Select(item => new Track(
            item.GetProperty("id").GetInt64(),
            item.GetProperty("type").GetString() ?? "",
            item.TryGetProperty("title", out var title) ? title.GetString() : null,
            item.TryGetProperty("lang", out var language) ? language.GetString() : null,
            item.TryGetProperty("selected", out var selected) && selected.GetBoolean(),
            item.TryGetProperty("external-filename", out var file) ? file.GetString() : null)).ToArray();
    }

    private static IReadOnlyList<(string? Title, double Start)> ReadChapters(string json)
    {
        using var document = JsonDocument.Parse(json);
        return document.RootElement.EnumerateArray().Select(item => (
            item.TryGetProperty("title", out var title) ? title.GetString() : null,
            item.TryGetProperty("time", out var time) ? time.GetDouble() : 0)).ToArray();
    }

    private void OnRestarted()
    {
        _picture |= _loaded;
        _seeking = false;
        RaiseState();
    }

    /// <summary>The film follows the sound device's clock, so headphones that fell asleep can
    /// freeze it with nothing reported. Restart the sound first, then the stream.</summary>
    private void KeepMoving(PlaybackRequest request)
    {
        var now = DateTimeOffset.UtcNow;
        if (_paused || _buffering || _seeking || !_picture || _position != _movedPosition ||
            _duration - _position < 3 || now - _movedAt > TimeSpan.FromSeconds(30))
        {
            // The last case is a PC that was asleep: start counting again.
            _soundRestarted &= _position == _movedPosition;
            _movedPosition = _position;
            _movedAt = now;
            return;
        }

        if (now - _movedAt < TimeSpan.FromSeconds(3))
        {
            return;
        }

        _movedAt = now;
        if (!_soundRestarted)
        {
            _soundRestarted = true;
            App.WriteError("playback", new TimeoutException("The film stood still. Restarting the sound."));
            _player.Command("ao-reload");
        }
        else if (request.LocalFilePath is null)
        {
            _soundRestarted = false;
            _ = RecoverAsync("stood still");
        }
    }

    private void Tick()
    {
        if (Current is not { } request || !_loaded)
        {
            return;
        }

        PositionChanged?.Invoke();
        KeepMoving(request);
        if (_paused)
        {
            return;
        }

        if (DateTimeOffset.UtcNow - _lastSavedAt >= TimeSpan.FromSeconds(10) && Math.Abs(_position - _lastSavedPosition) >= 2)
        {
            SaveProgress();
            UpdateKeys();
        }

        // Five minutes from the end, get the next episode ready.
        if (!_nextWarmed && _duration > 0 && _duration - _position < 300 && request.NextEpisode is { } next &&
            FindDownload(request.ForEpisode(next).Key) is null)
        {
            _nextWarmed = true;
            _ = _finder.WarmAsync(request.ForEpisode(next).Identity, WishFor(request.IsAnime));
        }
    }

    private void SaveProgress(bool completed = false)
    {
        if (Current is not { TmdbId: > 0 } request || !_settings.Current.SaveHistory || _duration <= 0 || (!_loaded && !completed))
        {
            return;
        }

        _lastSavedPosition = _position;
        _lastSavedAt = DateTimeOffset.UtcNow;
        var progress = request.ToProgress();
        progress.PositionSeconds = completed ? _duration : Math.Clamp(_position, 0, _duration);
        progress.DurationSeconds = _duration;
        progress.Completed = completed;
        _library.SaveProgress(progress);
    }

    private CancellationToken NewSession()
    {
        _session.Cancel();
        _session = new CancellationTokenSource();
        _player.Command("stop");
        _loadTimer.Stop();
        _ticker.Stop();
        _search = null;
        _loadingUrl = null;
        _tried.Clear();
        _loaded = false;
        _paused = false;
        _buffering = false;
        _seeking = false;
        _nextWarmed = false;
        _advancing = false;
        _offline = false;
        _picture = false;
        _retries = 0;
        _position = 0;
        _duration = 0;
        _tracks = [];
        _chapters = [];
        _segments = [];
        _online = [];
        _subtitleId = null;
        _subtitleChosen = false;
        _subtitleFiles.Clear();
        SubtitleDelay = 0;
        _player.Set("sub-delay", "0");
        CurrentSource = null;
        Error = null;
        PictureHeight = 0;
        return _session.Token;
    }

    public void Stop()
    {
        CancelAutoplay();
        SaveProgress();
        NewSession();
        SetSleep(null);
        SetSpeed(1);
        Current = null;
        IsLoading = false;
        CurrentChanged?.Invoke();
        RaiseState();
    }

    private void RaiseState()
    {
        HoldDisplay(IsPlaying);
        UpdateKeys();
        StateChanged?.Invoke();
    }

    private void UpdateKeys() => _keys?.Update(
        Current, TmdbImage.Poster(Current?.PosterPath, 342), IsPlaying, _position, _duration);

    /// <summary>Keeps the screen and the PC awake while a film plays, and only then.</summary>
    private void HoldDisplay(bool hold)
    {
        if (_displayHeld != hold)
        {
            _displayHeld = hold;
            _ = SetThreadExecutionState(hold ? 0x80000003 : 0x80000000);
        }
    }

    [DllImport("kernel32.dll")]
    private static extern uint SetThreadExecutionState(uint state);

    private DispatcherQueueTimer Timer(TimeSpan interval, bool repeats, Action tick)
    {
        var timer = _dispatcher.CreateTimer();
        timer.Interval = interval;
        timer.IsRepeating = repeats;
        timer.Tick += (_, _) => tick();
        return timer;
    }

    private void Post(Action action) => _dispatcher.TryEnqueue(() =>
    {
        if (!_disposed)
        {
            action();
        }
    });

    private static string Number(double value) => value.ToString("0.###", CultureInfo.InvariantCulture);

    public void Dispose()
    {
        if (_disposed)
        {
            return;
        }

        SaveProgress();
        HoldDisplay(false);
        _disposed = true;
        _session.Cancel();
        foreach (var timer in new[] { _ticker, _autoplayTimer, _saveVolumeTimer, _loadTimer, _sleepTimer })
        {
            timer.Stop();
        }

        _host?.Show(0);
        _player.Dispose();
        _subtitleService.Dispose();
        _skipTimes.Dispose();
        _files.Dispose();
        _proxy.Dispose();
        SubtitleService.ClearTemporaryFiles();
    }

    private sealed record Track(long Id, string Type, string? Title, string? Language, bool Selected, string? File);
}

/// <summary>One audio or subtitle choice, in words a viewer knows.</summary>
public sealed record TrackChoice(string Id, string Label, string? Language, bool Selected);
