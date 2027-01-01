using OpenStream.Core.Models;

namespace OpenStream.Helpers;

/// <summary>A title in the titlebar's suggestion list, with its year so two remakes differ.</summary>
public sealed class SearchSuggestion
{
    public SearchSuggestion(MediaItem item)
    {
        Item = item;
        Text = item.Year is { } year ? $"{item.Title} ({year})" : item.Title;
    }

    public MediaItem Item { get; }

    public string Text { get; }

    /// <summary>The suggestion list falls back to this when it has no template.</summary>
    public override string ToString() => Text;
}
