namespace OpenStream.Core.Models;

/// <summary>Everything the library holds, in one file. Downloads and the TMDB key are not in it.</summary>
public sealed class LibraryBackup
{
    public string App { get; set; } = "OpenStream for Windows";

    public int Version { get; set; } = 1;

    public DateTimeOffset CreatedAt { get; set; }

    public List<SavedTitle> WatchLater { get; set; } = [];

    public List<WatchProgress> Progress { get; set; } = [];

    public List<HistoryEntry> History { get; set; } = [];

    /// <summary>Null when the text is not one of these backups.</summary>
    public static LibraryBackup? Parse(string text)
    {
        try
        {
            var backup = System.Text.Json.JsonSerializer.Deserialize<LibraryBackup>(text, Services.JsonFile.Stored);
            return backup is { WatchLater: not null, Progress: not null, History: not null } &&
                   text.Contains("OpenStream for Windows", StringComparison.Ordinal) ? backup : null;
        }
        catch (System.Text.Json.JsonException)
        {
            return null;
        }
    }
}
