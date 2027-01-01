using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using OpenStream.Core.Models;

namespace OpenStream.Controls;

/// <summary>Picks the card shape a shelf asked for.</summary>
public sealed partial class ShelfCardSelector : DataTemplateSelector
{
    public DataTemplate? Poster { get; set; }

    public DataTemplate? Ranked { get; set; }

    public DataTemplate? Landscape { get; set; }

    protected override DataTemplate? SelectTemplateCore(object item, DependencyObject container) =>
        Select(item);

    protected override DataTemplate? SelectTemplateCore(object item) => Select(item);

    private DataTemplate? Select(object item)
    {
        if (item is not ShelfCard card)
        {
            return Poster;
        }

        return card.Style switch
        {
            ShelfStyle.Ranked => Ranked ?? Poster,
            ShelfStyle.Landscape => Landscape ?? Poster,
            _ => Poster,
        };
    }
}
