using System;
using System.Collections.Generic;
using System.Linq;
using System.Threading.Tasks;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Controls.Primitives;
using OpenStream.Controls;
using OpenStream.Core.Models;
using OpenStream.Core.Services;
using OpenStream.Helpers;

namespace OpenStream.Pages;

public sealed partial class BrowsePage : Page, IRefreshable
{
    private readonly List<ShelfCard> _results = [];
    private IReadOnlyList<Genre> _genres = [];
    private MediaKind _genresKind;
    private int? _genreId;
    private int _nextPage = 1;
    private int _loadToken;
    private bool _loaded;
    private bool _initializing;

    public BrowsePage()
    {
        InitializeComponent();
    }

    public async Task RefreshAsync()
    {
        if (_initializing)
        {
            return;
        }

        App.Tmdb.ClearCache();
        _genres = [];
        await InitializeAsync();
    }

    protected override void OnNavigatedTo(Microsoft.UI.Xaml.Navigation.NavigationEventArgs args)
    {
        base.OnNavigatedTo(args);
        if (!_loaded && !_initializing)
        {
            _ = InitializeAsync();
        }
    }

    private async Task InitializeAsync()
    {
        _initializing = true;
        Error.Visibility = Visibility.Collapsed;
        EmptyHost.Visibility = Visibility.Collapsed;
        ResultsGrid.Visibility = Visibility.Collapsed;
        LoadMoreButton.Visibility = Visibility.Collapsed;
        SkeletonHost.Content = Skeletons.PosterGrid(2, 6);
        SkeletonHost.Visibility = Visibility.Visible;

        try
        {
            await LoadGenresAsync(SelectedKind());
            _initializing = false;
            await LoadResultsAsync(reset: true);
            _loaded = true;
        }
        catch (Exception error)
        {
            SkeletonHost.Visibility = Visibility.Collapsed;
            Error.ShowError(error, () => _ = RefreshAsync());
        }
        finally
        {
            _initializing = false;
        }
    }

    private async Task LoadGenresAsync(MediaKind kind)
    {
        if (_genres.Count > 0 && _genresKind == kind)
        {
            BuildGenreChips();
            return;
        }

        try
        {
            _genres = await App.Tmdb.GetGenresAsync(kind);
            _genresKind = kind;
        }
        catch (Exception error)
        {
            _genres = [];
            App.Shell?.Note(ErrorText.Describe(error), InfoBarSeverity.Warning, "Genres");
        }

        BuildGenreChips();
    }

    private void BuildGenreChips()
    {
        GenreChips.Children.Clear();
        GenreChips.Children.Add(CreateChip("All", null));
        foreach (var genre in _genres)
        {
            GenreChips.Children.Add(CreateChip(genre.Name, genre.Id));
        }
    }

    private ToggleButton CreateChip(string label, int? genreId)
    {
        var chip = new ToggleButton
        {
            Content = label,
            Tag = genreId ?? 0,
            IsChecked = genreId == _genreId || (genreId is null && _genreId is null),
            CornerRadius = new CornerRadius(16),
            Padding = new Thickness(12, 6, 12, 6),
            MinHeight = 32,
        };
        AutomationProperties.SetName(chip, label);
        chip.Click += OnGenreClick;
        return chip;
    }

    private async void OnGenreClick(object sender, RoutedEventArgs args)
    {
        if (sender is not ToggleButton chip)
        {
            return;
        }

        var id = chip.Tag is int value && value > 0 ? value : (int?)null;
        chip.IsChecked = true;
        foreach (var other in GenreChips.Children.OfType<ToggleButton>())
        {
            other.IsChecked = ReferenceEquals(other, chip);
        }

        _genreId = id;
        await LoadResultsAsync(reset: true);
    }

    private async Task LoadResultsAsync(bool reset)
    {
        var token = ++_loadToken;
        if (reset)
        {
            _nextPage = 1;
            _results.Clear();
            ResultsGrid.ItemsSource = null;
            ResultsGrid.Visibility = Visibility.Collapsed;
            EmptyHost.Visibility = Visibility.Collapsed;
            Error.Visibility = Visibility.Collapsed;
            SkeletonHost.Content = Skeletons.PosterGrid(2, 6);
            SkeletonHost.Visibility = Visibility.Visible;
            LoadMoreButton.Visibility = Visibility.Collapsed;
            ResultCount.Text = "";
        }
        else
        {
            LoadMoreButton.IsEnabled = false;
        }

        try
        {
            var page = await App.Tmdb.DiscoverAsync(SelectedKind(), _genreId, SelectedSort(), _nextPage);
            if (token != _loadToken)
            {
                return;
            }

            var cards = page.Items
                .Where(item => !string.IsNullOrWhiteSpace(item.PosterPath))
                .Select(item => new ShelfCard(item, ShelfStyle.Poster))
                .ToArray();

            _results.AddRange(cards);
            ResultsGrid.ItemsSource = _results.ToArray();
            ResultsGrid.Visibility = _results.Count > 0 ? Visibility.Visible : Visibility.Collapsed;
            SkeletonHost.Visibility = Visibility.Collapsed;
            LoadMoreButton.Visibility = page.Page < page.TotalPages ? Visibility.Visible : Visibility.Collapsed;
            LoadMoreButton.IsEnabled = true;
            _nextPage = page.Page + 1;
            ResultCount.Text = _results.Count == 0 ? "" : Format.Count(_results.Count, "title");

            if (_results.Count == 0 && reset)
            {
                EmptyHost.Visibility = Visibility.Visible;
                EmptyState.ShowEmpty(
                    "Nothing in this lane",
                    "No titles came back for this combination. Try another genre or sort order.",
                    "\uE8B2",
                    "Clear genre",
                    () => _ = ClearGenreAsync());
            }
            else
            {
                EmptyHost.Visibility = Visibility.Collapsed;
            }
        }
        catch (Exception error)
        {
            if (token != _loadToken)
            {
                return;
            }

            SkeletonHost.Visibility = Visibility.Collapsed;
            LoadMoreButton.IsEnabled = true;
            if (reset || _results.Count == 0)
            {
                ResultsGrid.Visibility = Visibility.Collapsed;
                Error.ShowError(error, () => _ = LoadResultsAsync(reset: true));
            }
            else
            {
                ResultsGrid.Visibility = Visibility.Visible;
                App.Shell?.Note(ErrorText.Describe(error), InfoBarSeverity.Warning, "Browse");
            }
        }
    }

    private async Task ClearGenreAsync()
    {
        _genreId = null;
        foreach (var chip in GenreChips.Children.OfType<ToggleButton>())
        {
            chip.IsChecked = (int)chip.Tag! == 0;
        }

        await LoadResultsAsync(reset: true);
    }

    private MediaKind SelectedKind()
    {
        var tag = (KindBox.SelectedItem as ComboBoxItem)?.Tag as string;
        return tag == "tv" ? MediaKind.Tv : MediaKind.Movie;
    }

    private BrowseSort SelectedSort()
    {
        var tag = (SortBox.SelectedItem as ComboBoxItem)?.Tag as string;
        return tag switch
        {
            "rating" => BrowseSort.Rating,
            "newest" => BrowseSort.Newest,
            _ => BrowseSort.Popularity,
        };
    }

    private async void OnKindChanged(object sender, SelectionChangedEventArgs args)
    {
        if (!_loaded || _initializing)
        {
            return;
        }

        _genreId = null;
        _loaded = false;
        try
        {
            await LoadGenresAsync(SelectedKind());
            await LoadResultsAsync(reset: true);
        }
        finally
        {
            _loaded = true;
        }
    }

    private async void OnSortChanged(object sender, SelectionChangedEventArgs args)
    {
        if (!_loaded || _initializing)
        {
            return;
        }

        await LoadResultsAsync(reset: true);
    }

    private void OnLoadMoreClick(object sender, RoutedEventArgs args) => _ = LoadResultsAsync(reset: false);

    private void OnResultClick(object sender, ItemClickEventArgs args)
    {
        if (args.ClickedItem is ShelfCard card)
        {
            Navigator.OpenMedia(card.Media);
        }
    }
}
