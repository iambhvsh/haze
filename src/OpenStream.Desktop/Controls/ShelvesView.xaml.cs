using System.Collections.Generic;
using System.Linq;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Input;
using Microsoft.UI.Xaml.Media;
using OpenStream.Helpers;

namespace OpenStream.Controls;

/// <summary>
/// Rows of poster cards. A plain wheel scrolls the page; Shift+wheel or a sideways wheel
/// steps a shelf, as in File Explorer and the Store.
/// </summary>
public sealed partial class ShelvesView : UserControl
{
    public ShelvesView()
    {
        InitializeComponent();
    }

    public IReadOnlyList<ShelfView> Shelves
    {
        get => ShelfList.ItemsSource as IReadOnlyList<ShelfView> ?? [];
        set
        {
            ShelfList.ItemsSource = value;
            // The cards further along are fetched before anyone scrolls to them.
            _ = App.Images.WarmAsync(value.SelectMany(shelf => shelf.Cards.Select(card =>
                shelf.Style == Core.Models.ShelfStyle.Landscape ? card.BackdropUrl : card.PosterUrl)));
        }
    }

    private void OnCardClick(object sender, ItemClickEventArgs args)
    {
        if (args.ClickedItem is ShelfCard card)
        {
            Navigator.OpenMedia(card.Media);
        }
    }

    private void OnShelfLoaded(object sender, RoutedEventArgs args)
    {
        if (sender is ListView list && list.Tag is null)
        {
            list.Tag = "menu";
            list.AddHandler(PointerWheelChangedEvent, new PointerEventHandler(OnShelfWheel), true);
        }
    }

    private static void OnShelfWheel(object sender, PointerRoutedEventArgs args)
    {
        if (sender is not ListView list || Descendant<ScrollViewer>(list) is not { } scroller)
        {
            return;
        }

        var point = args.GetCurrentPoint(list).Properties;
        var shift = (args.KeyModifiers & Windows.System.VirtualKeyModifiers.Shift) != 0;
        if (!point.IsHorizontalMouseWheel && !shift)
        {
            return;
        }

        var step = point.IsHorizontalMouseWheel ? point.MouseWheelDelta : -point.MouseWheelDelta;
        scroller.ChangeView(System.Math.Max(0, scroller.HorizontalOffset + step * 1.5), null, null, true);
        args.Handled = true;
    }

    private void OnStepLeft(object sender, RoutedEventArgs args) => Step(sender, -1);

    private void OnStepRight(object sender, RoutedEventArgs args) => Step(sender, 1);

    private static void Step(object sender, int direction)
    {
        if (sender is not FrameworkElement button || FindShelfList(button) is not { } list ||
            Descendant<ScrollViewer>(list) is not { } scroller)
        {
            return;
        }

        var target = scroller.HorizontalOffset + direction * scroller.ViewportWidth * 0.85;
        scroller.ChangeView(System.Math.Max(0, target), null, null);
    }

    private static ListView? FindShelfList(FrameworkElement from)
    {
        DependencyObject? node = from;
        while (node is not null && node is not Grid { RowDefinitions.Count: 2 })
        {
            node = VisualTreeHelper.GetParent(node);
        }

        return node is Grid grid ? grid.Children.OfType<ListView>().FirstOrDefault() : null;
    }

    private static T? Descendant<T>(DependencyObject root) where T : DependencyObject
    {
        for (var index = 0; index < VisualTreeHelper.GetChildrenCount(root); index++)
        {
            var child = VisualTreeHelper.GetChild(root, index);
            if (child is T match)
            {
                return match;
            }

            if (Descendant<T>(child) is { } deeper)
            {
                return deeper;
            }
        }

        return null;
    }
}
