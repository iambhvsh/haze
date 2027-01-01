using System.Collections.Concurrent;
using OpenStream.Core.Models;

namespace OpenStream.Core.Services;

/// <summary>What the player wants from a search.</summary>
public sealed record StreamWish(int CapHeight, string? AudioLanguage, int? ExactHeight = null, bool OnlyThisAudio = false, string? First = null);

/// <summary>
/// Keeps one search per film or episode, started as early as possible: when a title page opens,
/// and near the end of an episode for the one after it. Pressing Play joins the search already
/// running, so there is usually nothing left to wait for.
/// </summary>
public sealed class StreamFinder
{
    public delegate Task<StreamResolution> Resolve(
        MediaIdentity identity,
        CancellationToken cancellation,
        Action<StreamResolution>? progress);

    public delegate Task<StreamHealth> Check(StreamSource source, CancellationToken cancellation);

    // No source says how long its links stay valid, so a search is only trusted for a short while.
    private static readonly TimeSpan Lifetime = TimeSpan.FromMinutes(10);

    private readonly ConcurrentDictionary<string, StreamSearch> _searches = new(StringComparer.OrdinalIgnoreCase);
    private readonly Resolve _resolve;
    private readonly Check _check;

    public StreamFinder(Resolve resolve, Check check)
    {
        _resolve = resolve;
        _check = check;
    }

    public StreamSearch Get(MediaIdentity identity, bool fresh = false)
    {
        lock (_searches)
        {
            foreach (var old in _searches.Where(pair => pair.Value.IsStale(Lifetime)).ToArray())
            {
                _searches.TryRemove(old.Key, out _);
            }

            if (!fresh && _searches.TryGetValue(identity.Key, out var running))
            {
                return running;
            }

            return _searches[identity.Key] = new StreamSearch(identity, _resolve, _check);
        }
    }

    /// <summary>Told which stream Play would use, so its first part can be fetched as well.</summary>
    public Action<StreamSource>? Warmed { get; set; }

    /// <summary>Starts the search and checks the likely first pick, without anyone waiting on it.</summary>
    public async Task WarmAsync(MediaIdentity identity, StreamWish wish)
    {
        try
        {
            if (await Get(identity).NextAsync(wish, new HashSet<string>(), CancellationToken.None) is { } first)
            {
                Warmed?.Invoke(first);
            }
        }
        catch (Exception)
        {
            // Pressing Play searches again and reports any real problem.
        }
    }

    /// <summary>Settings that decide which sources are asked have changed.</summary>
    public void Clear() => _searches.Clear();
}

public sealed class StreamSearch
{
    /// <summary>Once one source has answered, how long a better one may still turn up.</summary>
    private static readonly TimeSpan Grace = TimeSpan.FromSeconds(2);

    /// <summary>How long the preferred source may take, counted from the start of the search.</summary>
    private static readonly TimeSpan FirstSourceLimit = TimeSpan.FromSeconds(8);
    private const int ChecksAtOnce = 4;

    private readonly StreamFinder.Check _check;
    private readonly ConcurrentDictionary<string, Task<StreamHealth>> _checks = new(StringComparer.Ordinal);
    private readonly TaskCompletionSource _firstAnswer = new(TaskCreationOptions.RunContinuationsAsynchronously);
    private readonly DateTimeOffset _started = DateTimeOffset.UtcNow;
    private readonly Task _finished;
    private volatile StreamResolution _found = new();

    internal StreamSearch(MediaIdentity identity, StreamFinder.Resolve resolve, StreamFinder.Check check)
    {
        _check = check;
        _finished = Task.Run(async () =>
        {
            try
            {
                Publish(await resolve(identity, CancellationToken.None, Publish));
            }
            finally
            {
                _firstAnswer.TrySetResult();
            }
        });
    }

    public event Action? Changed;

    public StreamResolution Found => _found;

    /// <summary>A search that failed or found nothing is never reused.</summary>
    public bool IsStale(TimeSpan lifetime) =>
        DateTimeOffset.UtcNow - _started > lifetime ||
        _finished.IsFaulted ||
        (_finished.IsCompleted && !_found.HasSources);

    private void Publish(StreamResolution resolution)
    {
        _found = resolution;
        if (resolution.HasSources)
        {
            _firstAnswer.TrySetResult();
        }

        Changed?.Invoke();
    }

    /// <summary>The best stream that really plays and is not in <paramref name="tried"/>, or null
    /// when every source has answered and nothing is left.</summary>
    public async Task<StreamSource?> NextAsync(
        StreamWish wish,
        IReadOnlySet<string> tried,
        CancellationToken cancellation)
    {
        await _firstAnswer.Task.WaitAsync(cancellation);
        while (wish.First is { } first && !_finished.IsCompleted &&
               _found.Waiting.Contains(first) && DateTimeOffset.UtcNow - _started < FirstSourceLimit)
        {
            await Task.WhenAny(_finished, NextChangeAsync(cancellation));
            cancellation.ThrowIfCancellationRequested();
        }

        // Nothing beats the preferred source, so there is no reason to wait for the others.
        var settled = wish.First is not null && _found.Sources.Any(source =>
            source.ProviderId == wish.First && (wish.CapHeight <= 0 || source.Height <= wish.CapHeight));
        if (!_finished.IsCompleted && !settled)
        {
            await Task.WhenAny(_finished, Task.Delay(Grace, cancellation));
            cancellation.ThrowIfCancellationRequested();
        }

        while (true)
        {
            var complete = _finished.IsCompleted;
            var pick = await PickAsync(wish, tried, complete, cancellation);
            if (pick is not null || complete)
            {
                if (pick is null)
                {
                    // Surfaces a search that failed outright instead of calling it "nothing found".
                    await _finished;
                }

                return pick;
            }

            await Task.WhenAny(_finished, NextChangeAsync(cancellation));
            cancellation.ThrowIfCancellationRequested();
        }
    }

    private async Task<StreamSource?> PickAsync(
        StreamWish wish,
        IReadOnlySet<string> tried,
        bool complete,
        CancellationToken cancellation)
    {
        IEnumerable<StreamSource> ranked = _found.Ranked(wish.CapHeight, wish.AudioLanguage, wish.First);
        if (wish.OnlyThisAudio)
        {
            ranked = ranked.Where(source => source.Speaks(wish.AudioLanguage));
        }

        if (wish.ExactHeight is { } exact)
        {
            ranked = ranked.OrderBy(source => source.Height == exact ? 0 : 1);
        }

        StreamSource? unsure = null;
        foreach (var batch in ranked.Where(source => !tried.Contains(source.Url)).Chunk(ChecksAtOnce))
        {
            var checks = batch.Select(source => (Source: source, Health: HealthOf(source))).ToArray();
            foreach (var (source, health) in checks)
            {
                switch (await health.WaitAsync(cancellation))
                {
                    case StreamHealth.Playable:
                        return source;
                    case StreamHealth.Unknown:
                        unsure ??= source;
                        break;
                }
            }
        }

        // A link that would not answer is worth one try, but only when nothing better can come.
        return complete ? unsure : null;
    }

    private Task<StreamHealth> HealthOf(StreamSource source) =>
        _checks.GetOrAdd(source.Url, _ => _check(source, CancellationToken.None));

    private async Task NextChangeAsync(CancellationToken cancellation)
    {
        var changed = new TaskCompletionSource(TaskCreationOptions.RunContinuationsAsynchronously);
        void Signal() => changed.TrySetResult();
        Changed += Signal;
        try
        {
            // Also wakes on its own, in case the answer landed just before the handler was added.
            await Task.WhenAny(changed.Task, Task.Delay(500, cancellation));
        }
        finally
        {
            Changed -= Signal;
        }
    }
}
