using System;
using System.Collections.Generic;
using System.Linq;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Media;
using OpenStream.Controls;
using OpenStream.Core.Models;
using OpenStream.Helpers;

namespace OpenStream.Pages;

public sealed partial class SavedPage : Page
{
    private List<SavedTitle> _all = [];
    private bool _ready;

    public SavedPage()
    {
        InitializeComponent();
    }

    private void OnPageLoaded(object sender, RoutedEventArgs args)
    {
        _ready = true;
        App.Library.WatchLaterChanged -= OnLibraryChanged;
        App.Library.WatchLaterChanged += OnLibraryChanged;
        RefreshList();
    }

    private void OnPageUnloaded(object sender, RoutedEventArgs args)
    {
        _ready = false;
        App.Library.WatchLaterChanged -= OnLibraryChanged;
    }

    private void OnLibraryChanged() => DispatcherQueue.TryEnqueue(RefreshList);

    private void RefreshList()
    {
        if (!_ready)
        {
            return;
        }

        _all = App.Library.WatchLater.ToList();
        var query = SearchBox.Text.Trim();
        var kindTag = (KindBox.SelectedItem as ComboBoxItem)?.Tag as string;
        var sortTag = (SortBox.SelectedItem as ComboBoxItem)?.Tag as string;

        IEnumerable<SavedTitle> items = _all;
        if (query.Length > 0)
        {
            items = items.Where(item => item.Title.Contains(query, StringComparison.CurrentCultureIgnoreCase));
        }

        if (kindTag == "movie")
        {
            items = items.Where(item => item.Kind == MediaKind.Movie);
        }
        else if (kindTag == "tv")
        {
            items = items.Where(item => item.Kind == MediaKind.Tv);
        }

        items = sortTag switch
        {
            "title" => items.OrderBy(item => item.Title, StringComparer.CurrentCultureIgnoreCase),
            "rating" => items.OrderByDescending(item => item.VoteAverage),
            _ => items.OrderByDescending(item => item.AddedAt),
        };

        var cards = items.Select(item => new ShelfCard(item.ToItem(), ShelfStyle.Poster)).ToArray();
        SavedGrid.ItemsSource = cards;
        SavedGrid.Visibility = cards.Length > 0 ? Visibility.Visible : Visibility.Collapsed;
        ClearAllButton.Visibility = _all.Count > 0 ? Visibility.Visible : Visibility.Collapsed;

        Subtitle.Text = _all.Count switch
        {
            0 => "Films and series you want to come back to.",
            1 => "1 title saved",
            _ => $"{_all.Count} titles saved",
        };

        if (cards.Length == 0)
        {
            EmptyHost.Visibility = Visibility.Visible;
            if (_all.Count == 0)
            {
                EmptyState.ShowEmpty(
                    "Nothing saved yet",
                    "Use Watch Later on any title page to keep it here.",
                    "\uE728",
                    "Browse Home",
                    () => Navigator.Go(typeof(HomePage)));
            }
            else
            {
                EmptyState.ShowEmpty(
                    "No matches",
                    "Nothing in Watch Later matches this filter.",
                    "\uE721",
                    "Clear filters",
                    ClearFilters);
            }
        }
        else
        {
            EmptyHost.Visibility = Visibility.Collapsed;
        }
    }

    private void ClearFilters()
    {
        SearchBox.Text = "";
        KindBox.SelectedIndex = 0;
        SortBox.SelectedIndex = 0;
        RefreshList();
    }

    private void OnSearchChanged(AutoSuggestBox sender, AutoSuggestBoxTextChangedEventArgs args)
    {
        if (args.Reason == AutoSuggestionBoxTextChangeReason.UserInput)
        {
            RefreshList();
        }
    }

    private void OnKindChanged(object sender, SelectionChangedEventArgs args) => RefreshList();

    private void OnSortChanged(object sender, SelectionChangedEventArgs args) => RefreshList();

    private void OnSavedClick(object sender, ItemClickEventArgs args)
    {
        if (args.ClickedItem is ShelfCard card)
        {
            Navigator.OpenMedia(card.Media);
        }
    }

    private void OnSavedContextRequested(UIElement sender, Microsoft.UI.Xaml.Input.ContextRequestedEventArgs args)
    {
        var card = FindContext<ShelfCard>(args.OriginalSource as DependencyObject);
        if (card is null || sender is not FrameworkElement host)
        {
            return;
        }

        var menu = new MenuFlyout();
        var open = new MenuFlyoutItem { Text = "Open", Icon = new FontIcon { Glyph = "\uE8A7" } };
        open.Click += (_, _) => Navigator.OpenMedia(card.Media);
        menu.Items.Add(open);

        var remove = new MenuFlyoutItem { Text = "Remove from Watch Later", Icon = new FontIcon { Glyph = "\uE74D" } };
        remove.Click += (_, _) =>
        {
            App.Library.RemoveSaved(card.Media.Key);
            App.Shell?.Note($"Removed \u201C{card.Title}\u201D from Watch Later.");
        };
        menu.Items.Add(remove);

        if (args.TryGetPosition(host, out var point))
        {
            menu.ShowAt(host, point);
        }
        else
        {
            menu.ShowAt(host);
        }

        args.Handled = true;
    }

    private async void OnClearAllClick(object sender, RoutedEventArgs args)
    {
        if (_all.Count == 0)
        {
            return;
        }

        var dialog = new ContentDialog
        {
            Title = "Clear Watch Later?",
            Content = $"This removes {_all.Count} saved {(_all.Count == 1 ? "title" : "titles")}. It does not touch your history.",
            PrimaryButtonText = "Clear",
            CloseButtonText = "Cancel",
            DefaultButton = ContentDialogButton.Close,
            XamlRoot = XamlRoot,
        };

        if (await dialog.ShowAsync() == ContentDialogResult.Primary)
        {
            App.Library.ClearWatchLater();
            App.Shell?.Note("Watch Later cleared.");
        }
    }

    private static T? FindContext<T>(DependencyObject? node) where T : class
    {
        while (node is not null)
        {
            if (node is FrameworkElement { DataContext: T value })
            {
                return value;
            }

            node = VisualTreeHelper.GetParent(node);
        }

        return null;
    }
}
