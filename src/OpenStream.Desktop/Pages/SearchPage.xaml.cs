using System;
using System.Collections.Generic;
using System.Linq;
using System.Threading;
using System.Threading.Tasks;
using Microsoft.UI.Dispatching;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Navigation;
using OpenStream.Controls;
using OpenStream.Core.Models;
using OpenStream.Core.Services;
using OpenStream.Helpers;

namespace OpenStream.Pages;

public sealed partial class SearchPage : Page
{
    private readonly DispatcherQueueTimer _searchTimer;
    private readonly List<ShelfCard> _results = [];
    private CancellationTokenSource? _searchCancellation;
    private bool _active;
    private bool _trendingLoaded;
    private int _nextPage = 1;

    public SearchPage()
    {
        InitializeComponent();
        _searchTimer = DispatcherQueue.CreateTimer();
        _searchTimer.Interval = TimeSpan.FromMilliseconds(320);
        _searchTimer.IsRepeating = false;
        _searchTimer.Tick += (_, _) => _ = SearchAsync(append: false);
    }

    protected override void OnNavigatedTo(NavigationEventArgs args)
    {
        base.OnNavigatedTo(args);
        _active = true;
        RefreshRecent();
        _ = LoadTrendingAsync();

        if (args.Parameter is string query && !string.IsNullOrWhiteSpace(query))
        {
            QueryBox.Text = query;
            _ = SearchAsync(append: false);
        }
        else
        {
            ShowIdle();
        }
    }

    protected override void OnNavigatedFrom(NavigationEventArgs args)
    {
        base.OnNavigatedFrom(args);
        _active = false;
        _searchTimer.Stop();
        _searchCancellation?.Cancel();
    }

    private void OnPageLoaded(object sender, RoutedEventArgs args)
    {
        if (string.IsNullOrWhiteSpace(QueryBox.Text))
        {
            QueryBox.Focus(FocusState.Programmatic);
        }
    }

    private async Task LoadTrendingAsync()
    {
        if (_trendingLoaded)
        {
            return;
        }

        _trendingLoaded = true;
        try
        {
            var items = await App.Tmdb.GetTrendingAsync();
            if (!_active)
            {
                return;
            }

            var cards = items
                .Where(item => !string.IsNullOrWhiteSpace(item.PosterPath))
                .Take(18)
                .Select(item => new ShelfCard(item, ShelfStyle.Poster))
                .ToArray();
            TrendingGrid.ItemsSource = cards;
            TrendingSection.Visibility = cards.Length > 0 ? Visibility.Visible : Visibility.Collapsed;
        }
        catch (Exception)
        {
            TrendingSection.Visibility = Visibility.Collapsed;
        }
    }

    private void OnQueryTextChanged(AutoSuggestBox sender, AutoSuggestBoxTextChangedEventArgs args)
    {
        if (args.Reason != AutoSuggestionBoxTextChangeReason.UserInput)
        {
            return;
        }

        _searchTimer.Stop();
        _searchCancellation?.Cancel();
        _nextPage = 1;

        if (string.IsNullOrWhiteSpace(sender.Text))
        {
            ShowIdle();
            return;
        }

        _searchTimer.Start();
    }

    private void OnQuerySubmitted(AutoSuggestBox sender, AutoSuggestBoxQuerySubmittedEventArgs args) => _ = SearchSubmittedAsync();

    private async Task SearchSubmittedAsync()
    {
        _searchTimer.Stop();
        var query = QueryBox.Text.Trim();
        if (query.Length == 0)
        {
            ShowIdle();
            return;
        }

        App.Library.AddSearch(query);
        RefreshRecent();
        await SearchAsync(append: false);
    }

    private async Task SearchAsync(bool append)
    {
        var query = QueryBox.Text.Trim();
        if (query.Length == 0)
        {
            ShowIdle();
            return;
        }

        if (query.Length < 2)
        {
            ShowIdle();
            ResultCount.Text = "Type at least 2 characters";
            return;
        }

        _searchCancellation?.Cancel();
        _searchCancellation?.Dispose();
        _searchCancellation = new CancellationTokenSource();
        var cancellation = _searchCancellation.Token;

        if (!append)
        {
            _nextPage = 1;
            _results.Clear();
            ResultsGrid.ItemsSource = null;
            ResultsSection.Visibility = Visibility.Collapsed;
            EmptyHost.Visibility = Visibility.Collapsed;
            Error.Visibility = Visibility.Collapsed;
            RecentSection.Visibility = Visibility.Collapsed;
            TrendingSection.Visibility = Visibility.Collapsed;
            SkeletonHost.Content = Skeletons.PosterGrid(2, 6);
            SkeletonHost.Visibility = Visibility.Visible;
            ResultCount.Text = "";
        }

        try
        {
            var filter = SelectedFilter();
            var page = await App.Tmdb.SearchAsync(query, filter, _nextPage, cancellation);
            if (!_active || cancellation.IsCancellationRequested)
            {
                return;
            }

            var cards = page.Items
                .Where(item => !string.IsNullOrWhiteSpace(item.PosterPath))
                .Select(item => new ShelfCard(item, ShelfStyle.Poster))
                .ToArray();

            if (append)
            {
                _results.AddRange(cards);
            }
            else
            {
                _results.Clear();
                _results.AddRange(cards);
            }

            ResultsGrid.ItemsSource = _results.ToArray();
            ResultsSection.Visibility = _results.Count > 0 ? Visibility.Visible : Visibility.Collapsed;
            LoadMoreButton.Visibility = page.Page < page.TotalPages ? Visibility.Visible : Visibility.Collapsed;
            _nextPage = page.Page + 1;

            SkeletonHost.Visibility = Visibility.Collapsed;
            Error.Visibility = Visibility.Collapsed;
            TrendingSection.Visibility = Visibility.Collapsed;
            RecentSection.Visibility = Visibility.Collapsed;
            ResultCount.Text = _results.Count == 0 ? "" : Format.Count(_results.Count, "result");

            if (_results.Count == 0 && !append)
            {
                EmptyHost.Visibility = Visibility.Visible;
                EmptyState.ShowEmpty(
                    "No matches",
                    $"Nothing found for \u201C{query}\u201D. Try a shorter title, or a different spelling.",
                    "\uE721",
                    "Clear search",
                    ClearSearch);

                void ClearSearch()
                {
                    QueryBox.Text = "";
                    ShowIdle();
                }
            }
            else
            {
                EmptyHost.Visibility = Visibility.Collapsed;
            }
        }
        catch (OperationCanceledException)
        {
        }
        catch (Exception error)
        {
            if (!_active || cancellation.IsCancellationRequested)
            {
                return;
            }

            SkeletonHost.Visibility = Visibility.Collapsed;
            if (append && _results.Count > 0)
            {
                App.Shell?.Note(ErrorText.Describe(error), InfoBarSeverity.Warning, "Search");
                ResultsSection.Visibility = Visibility.Visible;
            }
            else
            {
                ResultsSection.Visibility = Visibility.Collapsed;
                EmptyHost.Visibility = Visibility.Collapsed;
                Error.ShowError(error, () => _ = SearchAsync(append: false));
            }
        }
    }

    private SearchFilter SelectedFilter()
    {
        var tag = (FilterBox.SelectedItem as ComboBoxItem)?.Tag as string;
        return tag switch
        {
            "movie" => SearchFilter.Movies,
            "tv" => SearchFilter.Series,
            _ => SearchFilter.All,
        };
    }

    private void ShowIdle()
    {
        if (!_active)
        {
            return;
        }

        SkeletonHost.Visibility = Visibility.Collapsed;
        ResultsSection.Visibility = Visibility.Collapsed;
        EmptyHost.Visibility = Visibility.Collapsed;
        Error.Visibility = Visibility.Collapsed;
        ResultCount.Text = "";
        RefreshRecent();
        if (App.Library.RecentSearches.Count == 0)
        {
            RecentSection.Visibility = Visibility.Collapsed;
        }

        if (_trendingLoaded)
        {
            TrendingSection.Visibility = TrendingGrid.ItemsSource is not null ? Visibility.Visible : Visibility.Collapsed;
        }
    }

    private void RefreshRecent()
    {
        var searches = App.Library.RecentSearches;
        RecentList.ItemsSource = searches;
        RecentSection.Visibility = searches.Count > 0 && string.IsNullOrWhiteSpace(QueryBox.Text)
            ? Visibility.Visible
            : Visibility.Collapsed;
    }

    private void OnFilterChanged(object sender, SelectionChangedEventArgs args)
    {
        if (!_active || string.IsNullOrWhiteSpace(QueryBox.Text))
        {
            return;
        }

        _ = SearchAsync(append: false);
    }

    private void OnRecentClick(object sender, RoutedEventArgs args)
    {
        if (sender is not FrameworkElement { DataContext: string query })
        {
            return;
        }

        QueryBox.Text = query;
        _ = SearchSubmittedAsync();
    }

    private void OnClearRecentClick(object sender, RoutedEventArgs args)
    {
        App.Library.ClearSearches();
        RefreshRecent();
    }

    private void OnLoadMoreClick(object sender, RoutedEventArgs args) => _ = SearchAsync(append: true);

    private void OnResultClick(object sender, ItemClickEventArgs args)
    {
        if (args.ClickedItem is not ShelfCard card)
        {
            return;
        }

        var query = QueryBox.Text.Trim();
        if (query.Length > 0)
        {
            App.Library.AddSearch(query);
        }

        Navigator.OpenMedia(card.Media);
    }
}
