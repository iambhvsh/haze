using OpenStream.Core.Models;

namespace OpenStream.Core.Services;

/// <summary>
/// The listener's own state: Watch Later, resume points, history and recent searches.
/// One object owns the files so two pages can never disagree about what is saved.
/// </summary>
public sealed class LibraryStore
{
    private readonly object _gate = new();
    private readonly List<SavedTitle> _watchLater;
    private readonly Dictionary<string, WatchProgress> _progress;
    private readonly List<HistoryEntry> _history;
    private readonly List<string> _searches;

    public LibraryStore()
    {
        DataPaths.EnsureCreated();
        _watchLater = JsonFile.Load(DataPaths.WatchLaterFile, () => new List<SavedTitle>());
        _progress = JsonFile.Load(DataPaths.ProgressFile, () => new List<WatchProgress>())
            .Where(item => !string.IsNullOrWhiteSpace(item.Key))
            .GroupBy(item => item.Key, StringComparer.OrdinalIgnoreCase)
            .ToDictionary(group => group.Key, group => group.First(), StringComparer.OrdinalIgnoreCase);
        _history = JsonFile.Load(DataPaths.HistoryFile, () => new List<HistoryEntry>());
        _searches = JsonFile.Load(DataPaths.SearchesFile, () => new List<string>());

        _watchLater.Sort((left, right) => right.AddedAt.CompareTo(left.AddedAt));
        _history.Sort((left, right) => right.WatchedAt.CompareTo(left.WatchedAt));
        _searches = _searches.Where(query => !string.IsNullOrWhiteSpace(query)).Distinct(StringComparer.OrdinalIgnoreCase).Take(12).ToList();
    }

    public event Action? Changed;

    public event Action? WatchLaterChanged;

    public event Action? ProgressChanged;

    public event Action? HistoryChanged;

    // Watch Later ---------------------------------------------------------

    public IReadOnlyList<SavedTitle> WatchLater
    {
        get
        {
            lock (_gate)
            {
                return _watchLater.ToArray();
            }
        }
    }

    public bool IsSaved(string key)
    {
        lock (_gate)
        {
            return _watchLater.Any(item => string.Equals(item.Key, key, StringComparison.OrdinalIgnoreCase));
        }
    }

    public bool IsSaved(MediaItem item) => IsSaved(item.Key);

    /// <summary>Adds or removes a title; returns whether it is now saved.</summary>
    public bool ToggleSaved(MediaItem item)
    {
        bool saved;
        lock (_gate)
        {
            var existing = _watchLater.FindIndex(entry => string.Equals(entry.Key, item.Key, StringComparison.OrdinalIgnoreCase));
            if (existing >= 0)
            {
                _watchLater.RemoveAt(existing);
                saved = false;
            }
            else
            {
                _watchLater.Insert(0, SavedTitle.From(item));
                saved = true;
            }

            SaveWatchLater();
        }

        WatchLaterChanged?.Invoke();
        Changed?.Invoke();
        return saved;
    }

    public bool ToggleSaved(MediaDetails details) => ToggleSaved(details.ToItem());

    public void RemoveSaved(string key)
    {
        lock (_gate)
        {
            _watchLater.RemoveAll(item => string.Equals(item.Key, key, StringComparison.OrdinalIgnoreCase));
            SaveWatchLater();
        }

        WatchLaterChanged?.Invoke();
        Changed?.Invoke();
    }

    public void ClearWatchLater()
    {
        lock (_gate)
        {
            _watchLater.Clear();
            SaveWatchLater();
        }

        WatchLaterChanged?.Invoke();
        Changed?.Invoke();
    }

    // Progress ------------------------------------------------------------

    public IReadOnlyList<WatchProgress> ContinueWatching
    {
        get
        {
            lock (_gate)
            {
                return _progress.Values
                    .Where(item => !item.IsFinished &&
                                   (item.IsUpNext || (item.PositionSeconds >= 15 && item.Fraction is > 0.01 and < 0.95)))
                    .GroupBy(item => MediaKey.Of(item.Kind, item.TmdbId))
                    .Select(group => group.MaxBy(item => item.UpdatedAt)!)
                    .OrderByDescending(item => item.UpdatedAt)
                    .Take(20)
                    .Select(item => item.Clone())
                    .ToArray();
            }
        }
    }

    public WatchProgress? GetProgress(string key)
    {
        lock (_gate)
        {
            return _progress.TryGetValue(key, out var progress) ? progress.Clone() : null;
        }
    }

    public bool IsWatched(MediaKind kind, int tmdbId, int season, int episode) =>
        IsWatched(MediaKey.Of(kind, tmdbId, season, episode));

    public bool IsWatched(string key)
    {
        lock (_gate)
        {
            return _progress.TryGetValue(key, out var progress) && progress.IsFinished;
        }
    }

    public IReadOnlyDictionary<string, WatchProgress> SeriesProgress(int tmdbId)
    {
        lock (_gate)
        {
            return _progress.Values
                .Where(item => item.Kind == MediaKind.Tv && item.TmdbId == tmdbId)
                .ToDictionary(item => item.Key, item => item.Clone(), StringComparer.OrdinalIgnoreCase);
        }
    }

    public void SaveProgress(WatchProgress progress)
    {
        if (string.IsNullOrWhiteSpace(progress.Key))
        {
            progress.Key = MediaKey.Of(progress.Kind, progress.TmdbId, progress.Season, progress.Episode);
        }

        progress.UpdatedAt = DateTimeOffset.UtcNow;

        lock (_gate)
        {
            _progress[progress.Key] = progress.Clone();
            Remember(progress);
            SaveProgressFile();
            SaveHistoryFile();
        }

        ProgressChanged?.Invoke();
        HistoryChanged?.Invoke();
        Changed?.Invoke();
    }

    /// <summary>Keeps a series in Continue watching after an episode ends, pointing at the next
    /// one. An episode already started or finished is left as it is.</summary>
    public void QueueNext(WatchProgress next)
    {
        lock (_gate)
        {
            if (_progress.TryGetValue(next.Key, out var existing) && !existing.IsUpNext)
            {
                return;
            }

            next.IsUpNext = true;
            // A moment later than the episode that just ended, so it wins the row.
            next.UpdatedAt = DateTimeOffset.UtcNow.AddMilliseconds(1);
            _progress[next.Key] = next.Clone();
            SaveProgressFile();
        }

        ProgressChanged?.Invoke();
        Changed?.Invoke();
    }

    /// <summary>Marks episodes watched or not watched without adding them to History.</summary>
    public void SetWatched(IEnumerable<WatchProgress> items, bool watched)
    {
        lock (_gate)
        {
            foreach (var item in items)
            {
                if (watched)
                {
                    var entry = item.Clone();
                    entry.Completed = true;
                    entry.IsUpNext = false;
                    entry.UpdatedAt = DateTimeOffset.UtcNow;
                    _progress[entry.Key] = entry;
                }
                else
                {
                    _progress.Remove(item.Key);
                }
            }

            SaveProgressFile();
        }

        ProgressChanged?.Invoke();
        Changed?.Invoke();
    }

    /// <summary>Every followed series and film: saved titles plus series with progress.</summary>
    public IReadOnlyList<(MediaKind Kind, int TmdbId)> Followed
    {
        get
        {
            lock (_gate)
            {
                return _watchLater.Select(item => (item.Kind, item.TmdbId))
                    .Concat(_progress.Values.Where(item => item.Kind == MediaKind.Tv).Select(item => (item.Kind, item.TmdbId)))
                    .Where(item => item.TmdbId > 0)
                    .Distinct()
                    .ToArray();
            }
        }
    }

    // Backup --------------------------------------------------------------

    public LibraryBackup Export()
    {
        lock (_gate)
        {
            return new LibraryBackup
            {
                CreatedAt = DateTimeOffset.UtcNow,
                WatchLater = [.. _watchLater],
                Progress = _progress.Values.Select(item => item.Clone()).ToList(),
                History = [.. _history],
            };
        }
    }

    /// <summary>Adds a backup to what is here. Nothing is removed, and for an episode in both,
    /// the one watched most recently wins.</summary>
    public void Import(LibraryBackup backup)
    {
        lock (_gate)
        {
            foreach (var item in backup.WatchLater.Where(item => !string.IsNullOrWhiteSpace(item.Key)))
            {
                if (!_watchLater.Any(entry => string.Equals(entry.Key, item.Key, StringComparison.OrdinalIgnoreCase)))
                {
                    _watchLater.Add(item);
                }
            }

            foreach (var item in backup.Progress.Where(item => !string.IsNullOrWhiteSpace(item.Key)))
            {
                if (!_progress.TryGetValue(item.Key, out var existing) || existing.UpdatedAt < item.UpdatedAt)
                {
                    _progress[item.Key] = item;
                }
            }

            foreach (var item in backup.History.Where(item => !string.IsNullOrWhiteSpace(item.Id)))
            {
                if (!_history.Any(entry => string.Equals(entry.Id, item.Id, StringComparison.Ordinal)))
                {
                    _history.Add(item);
                }
            }

            _watchLater.Sort((left, right) => right.AddedAt.CompareTo(left.AddedAt));
            _history.Sort((left, right) => right.WatchedAt.CompareTo(left.WatchedAt));
            SaveWatchLater();
            SaveProgressFile();
            SaveHistoryFile();
        }

        WatchLaterChanged?.Invoke();
        ProgressChanged?.Invoke();
        HistoryChanged?.Invoke();
        Changed?.Invoke();
    }

    public void RemoveProgress(string key)
    {
        lock (_gate)
        {
            _progress.Remove(key);
            SaveProgressFile();
        }

        ProgressChanged?.Invoke();
        Changed?.Invoke();
    }

    public void ClearContinueWatching()
    {
        lock (_gate)
        {
            _progress.Clear();
            SaveProgressFile();
        }

        ProgressChanged?.Invoke();
        Changed?.Invoke();
    }

    // History -------------------------------------------------------------

    public IReadOnlyList<HistoryEntry> History
    {
        get
        {
            lock (_gate)
            {
                return _history
                    .OrderByDescending(entry => entry.WatchedAt)
                    .Select(entry => new HistoryEntry
                    {
                        Id = entry.Id,
                        Key = entry.Key,
                        Kind = entry.Kind,
                        TmdbId = entry.TmdbId,
                        Season = entry.Season,
                        Episode = entry.Episode,
                        Title = entry.Title,
                        EpisodeTitle = entry.EpisodeTitle,
                        PosterPath = entry.PosterPath,
                        BackdropPath = entry.BackdropPath,
                        PositionSeconds = entry.PositionSeconds,
                        DurationSeconds = entry.DurationSeconds,
                        Completed = entry.Completed,
                        WatchedAt = entry.WatchedAt,
                    })
                    .ToArray();
            }
        }
    }

    public void ClearHistory(bool includeProgress = true)
    {
        lock (_gate)
        {
            _history.Clear();
            if (includeProgress)
            {
                _progress.Clear();
                SaveProgressFile();
            }

            SaveHistoryFile();
        }

        HistoryChanged?.Invoke();
        ProgressChanged?.Invoke();
        Changed?.Invoke();
    }

    public void RemoveHistory(string id)
    {
        lock (_gate)
        {
            _history.RemoveAll(entry => string.Equals(entry.Id, id, StringComparison.Ordinal));
            SaveHistoryFile();
        }

        HistoryChanged?.Invoke();
        Changed?.Invoke();
    }

    // Recent searches -----------------------------------------------------

    public IReadOnlyList<string> RecentSearches
    {
        get
        {
            lock (_gate)
            {
                return _searches.ToArray();
            }
        }
    }

    public void AddSearch(string query)
    {
        var trimmed = query.Trim();
        if (trimmed.Length < 2)
        {
            return;
        }

        lock (_gate)
        {
            _searches.RemoveAll(item => string.Equals(item, trimmed, StringComparison.OrdinalIgnoreCase));
            _searches.Insert(0, trimmed);
            if (_searches.Count > 12)
            {
                _searches.RemoveRange(12, _searches.Count - 12);
            }

            JsonFile.Save(DataPaths.SearchesFile, _searches);
        }

        Changed?.Invoke();
    }

    public void ClearSearches()
    {
        lock (_gate)
        {
            _searches.Clear();
            JsonFile.Save(DataPaths.SearchesFile, _searches);
        }

        Changed?.Invoke();
    }

    // Files ---------------------------------------------------------------

    private void Remember(WatchProgress progress)
    {
        var recent = _history.FirstOrDefault(entry =>
            string.Equals(entry.Key, progress.Key, StringComparison.OrdinalIgnoreCase) &&
            DateTimeOffset.UtcNow - entry.WatchedAt < TimeSpan.FromHours(6));

        if (recent is null)
        {
            recent = new HistoryEntry { Id = Guid.NewGuid().ToString("N"), Key = progress.Key };
            _history.Insert(0, recent);
        }

        recent.Kind = progress.Kind;
        recent.TmdbId = progress.TmdbId;
        recent.Season = progress.Season;
        recent.Episode = progress.Episode;
        recent.Title = progress.Title;
        recent.EpisodeTitle = progress.EpisodeTitle;
        recent.PosterPath = progress.PosterPath;
        recent.BackdropPath = progress.BackdropPath;
        recent.PositionSeconds = progress.PositionSeconds;
        recent.DurationSeconds = progress.DurationSeconds;
        recent.Completed = progress.IsFinished;
        recent.WatchedAt = DateTimeOffset.UtcNow;

        if (_history.Count > 500)
        {
            _history.RemoveRange(500, _history.Count - 500);
        }
    }

    private void SaveWatchLater() => JsonFile.Save(DataPaths.WatchLaterFile, _watchLater);

    private void SaveProgressFile() => JsonFile.Save(DataPaths.ProgressFile, _progress.Values.ToList());

    private void SaveHistoryFile() => JsonFile.Save(DataPaths.HistoryFile, _history);
}
