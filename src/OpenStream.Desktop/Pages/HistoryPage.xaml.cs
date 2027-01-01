using System;
using System.Collections.Generic;
using System.Linq;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Media;
using OpenStream.Core.Models;
using OpenStream.Helpers;
using OpenStream.Playback;

namespace OpenStream.Pages;

public sealed class HistoryGroup
{
    public string Title { get; init; } = "";

    public IReadOnlyList<HistoryEntry> Items { get; init; } = [];
}

public sealed partial class HistoryPage : Page
{
    private List<HistoryEntry> _history = [];
    private bool _ready;

    public HistoryPage()
    {
        InitializeComponent();
    }

    private void OnPageLoaded(object sender, RoutedEventArgs args)
    {
        _ready = true;
        App.Library.HistoryChanged -= OnHistoryChanged;
        App.Library.HistoryChanged += OnHistoryChanged;
        RefreshList();
    }

    private void OnPageUnloaded(object sender, RoutedEventArgs args)
    {
        _ready = false;
        App.Library.HistoryChanged -= OnHistoryChanged;
    }

    private void OnHistoryChanged() => DispatcherQueue.TryEnqueue(RefreshList);

    private void RefreshList()
    {
        if (!_ready)
        {
            return;
        }

        _history = App.Library.History.ToList();
        var query = SearchBox.Text.Trim();
        var kindTag = (KindBox.SelectedItem as ComboBoxItem)?.Tag as string;

        IEnumerable<HistoryEntry> items = _history;
        if (query.Length > 0)
        {
            items = items.Where(entry =>
                entry.Title.Contains(query, StringComparison.CurrentCultureIgnoreCase) ||
                (entry.EpisodeTitle?.Contains(query, StringComparison.CurrentCultureIgnoreCase) ?? false));
        }

        if (kindTag == "movie")
        {
            items = items.Where(entry => entry.Kind == MediaKind.Movie);
        }
        else if (kindTag == "tv")
        {
            items = items.Where(entry => entry.Kind == MediaKind.Tv);
        }

        var groups = items
            .GroupBy(entry => entry.WatchedAt.ToLocalTime().Date)
            .OrderByDescending(group => group.Key)
            .Select(group => new HistoryGroup
            {
                Title = DateTitle(group.Key),
                Items = group.OrderByDescending(entry => entry.WatchedAt).ToArray(),
            })
            .ToArray();

        Groups.ItemsSource = groups;
        Groups.Visibility = groups.Length > 0 ? Visibility.Visible : Visibility.Collapsed;
        ClearButton.Visibility = _history.Count > 0 ? Visibility.Visible : Visibility.Collapsed;

        Subtitle.Text = _history.Count switch
        {
            0 => "Everything you watch appears here.",
            1 => "1 play",
            _ => $"{_history.Count} plays",
        };

        EmptyHost.Visibility = groups.Length == 0 ? Visibility.Visible : Visibility.Collapsed;
        if (groups.Length == 0)
        {
            if (_history.Count == 0)
            {
                EmptyState.ShowEmpty(
                    "Nothing watched yet",
                    "Start something on Home and it will show up here.",
                    "\uE81C",
                    "Browse Home",
                    () => Navigator.Go(typeof(HomePage)));
            }
            else
            {
                EmptyState.ShowEmpty(
                    "No matches",
                    "No plays match this filter.",
                    "\uE721",
                    "Clear filters",
                    ClearFilters);
            }
        }
    }

    private static string DateTitle(DateTime date)
    {
        var today = DateTime.Today;
        if (date == today)
        {
            return "Today";
        }

        if (date == today.AddDays(-1))
        {
            return "Yesterday";
        }

        return date.ToString("dddd, d MMMM");
    }

    private void ClearFilters()
    {
        SearchBox.Text = "";
        KindBox.SelectedIndex = 0;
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

    private void OnHistoryItemClick(object sender, ItemClickEventArgs args)
    {
        if (args.ClickedItem is HistoryEntry entry)
        {
            OpenEntry(entry);
        }
    }

    private static void OpenEntry(HistoryEntry entry)
    {
        if (entry.Completed)
        {
            Navigator.OpenMedia(new MediaItem
            {
                Id = entry.TmdbId,
                Kind = entry.Kind,
                Title = entry.Title,
                PosterPath = entry.PosterPath,
                BackdropPath = entry.BackdropPath,
            });
            return;
        }

        Navigator.OpenWatch(new PlaybackRequest
        {
            Kind = entry.Kind,
            TmdbId = entry.TmdbId,
            Title = entry.Title,
            EpisodeTitle = entry.EpisodeTitle,
            Season = entry.Season,
            Episode = entry.Episode,
            PosterPath = entry.PosterPath,
            BackdropPath = entry.BackdropPath,
            StartSeconds = entry.PositionSeconds,
        });
    }

    private void OnHistoryContextRequested(UIElement sender, Microsoft.UI.Xaml.Input.ContextRequestedEventArgs args)
    {
        var entry = FindContext<HistoryEntry>(args.OriginalSource as DependencyObject);
        if (entry is null || sender is not FrameworkElement host)
        {
            return;
        }

        var menu = new MenuFlyout();
        var open = new MenuFlyoutItem { Text = "Open", Icon = new FontIcon { Glyph = "\uE8A7" } };
        open.Click += (_, _) => OpenEntry(entry);
        menu.Items.Add(open);

        var details = new MenuFlyoutItem { Text = "Go to title", Icon = new FontIcon { Glyph = "\uE8B2" } };
        details.Click += (_, _) => Navigator.OpenMedia(new MediaItem
        {
            Id = entry.TmdbId,
            Kind = entry.Kind,
            Title = entry.Title,
            PosterPath = entry.PosterPath,
            BackdropPath = entry.BackdropPath,
        });
        menu.Items.Add(details);

        var remove = new MenuFlyoutItem { Text = "Remove from history", Icon = new FontIcon { Glyph = "\uE74D" } };
        remove.Click += (_, _) => App.Library.RemoveHistory(entry.Id);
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

    private async void OnClearClick(object sender, RoutedEventArgs args)
    {
        if (_history.Count == 0)
        {
            return;
        }

        var dialog = new ContentDialog
        {
            Title = "Clear history?",
            Content = "This removes every play and every resume point on this PC. Watch Later is kept.",
            PrimaryButtonText = "Clear",
            CloseButtonText = "Cancel",
            DefaultButton = ContentDialogButton.Close,
            XamlRoot = XamlRoot,
        };

        if (await dialog.ShowAsync() == ContentDialogResult.Primary)
        {
            App.Library.ClearHistory(includeProgress: true);
            App.Shell?.Note("History cleared.");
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
