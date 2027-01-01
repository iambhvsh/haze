using System;
using System.Collections.Generic;
using System.Linq;
using System.Threading.Tasks;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Media;
using Microsoft.UI.Xaml.Navigation;
using OpenStream.Controls;
using OpenStream.Core.Models;
using OpenStream.Core.Services;
using OpenStream.Helpers;
using OpenStream.Playback;
using Windows.ApplicationModel.DataTransfer;
using Windows.System;

namespace OpenStream.Pages;

public sealed partial class DetailsPage : Page
{
    private MediaItem? _item;
    private MediaDetails? _details;
    private Season? _season;
    private IReadOnlyList<EpisodeCard> _episodeCards = [];
    private WatchProgress? _lastProgress;
    private bool _autoPlay;
    private bool _loading;
    private bool _active;
    private bool _suppressSeasonChange;
    private int _seasonRequest;

    public DetailsPage()
    {
        InitializeComponent();
    }

    protected override void OnNavigatedTo(NavigationEventArgs args)
    {
        base.OnNavigatedTo(args);
        _active = true;
        App.Library.ProgressChanged += OnLibraryChanged;
        App.Library.WatchLaterChanged += OnLibraryChanged;

        var request = args.Parameter switch
        {
            DetailsRequest detailsRequest => detailsRequest,
            MediaItem item => new DetailsRequest(item),
            _ => null,
        };

        if (request is null)
        {
            Error.Show("Nothing to open", "This title page did not receive a title.", "\uE8B2", "Go home", () => Navigator.Go(typeof(HomePage)));
            return;
        }

        _item = request.Item;
        _autoPlay = request.AutoPlay;
        TitleText.Text = _item.Title;
        MetaText.Text = _item.MetaLine;
        Art.SetPixels(PosterImage, 210);
        Art.SetSource(PosterImage, _item.PosterUrl);
        Art.SetPixels(BackdropImage, 1600);
        Art.SetSource(BackdropImage, _item.BackdropUrl);
        _ = LoadAsync();
    }

    protected override void OnNavigatedFrom(NavigationEventArgs args)
    {
        base.OnNavigatedFrom(args);
        _active = false;
        App.Library.ProgressChanged -= OnLibraryChanged;
        App.Library.WatchLaterChanged -= OnLibraryChanged;
    }

    private void OnLibraryChanged() => DispatcherQueue.TryEnqueue(UpdatePersonalState);

    private void MarkWatched(IEnumerable<Episode> episodes, bool watched)
    {
        App.Library.SetWatched(
            episodes.Select(RequestFor).OfType<PlaybackRequest>().Select(request => request.ToProgress()).ToArray(), watched);
        ShowEpisodes();
        UpdatePersonalState();
    }

    private void OnMarkFilmClick(object sender, RoutedEventArgs args)
    {
        if (_details is not { } details)
        {
            return;
        }

        if (details.Kind == MediaKind.Tv)
        {
            var today = DateOnly.FromDateTime(DateTime.Today);
            var aired = _season?.Episodes.Where(episode => episode.AirDate is null || episode.AirDate <= today).ToArray() ?? [];
            var watched = !aired.All(episode => App.Library.IsWatched(MediaKind.Tv, details.Id, episode.SeasonNumber, episode.EpisodeNumber));
            MarkWatched(aired, watched);
            App.Shell?.Note(watched ? "Season marked as watched." : "Season marked as not watched.");
            return;
        }

        var seen = App.Library.GetProgress(details.Key)?.IsFinished == true;
        App.Library.SetWatched([PlaybackRequest.ForMovie(details).ToProgress()], !seen);
        App.Shell?.Note(seen ? "Marked as not watched." : "Marked as watched.");
    }

    /// <summary>Room is spent in order: the poster shrinks, the hero loses height, the secondary
    /// buttons step aside, then the facts card moves under the overview. Nothing is allowed to
    /// run past the page edge at any width.</summary>
    private void OnPageSizeChanged(object sender, SizeChangedEventArgs args) => ApplyLayout(args.NewSize.Width);

    private void ApplyLayout(double width)
    {
        if (width <= 0)
        {
            return;
        }

        var narrow = width < 900;
        var tight = width < 700;
        var stacked = width < 1120;

        PosterFrame.Visibility = tight ? Visibility.Collapsed : Visibility.Visible;
        PosterColumn.Width = tight ? new GridLength(0) : new GridLength(narrow ? 150 : 210);
        PosterFrame.Width = narrow ? 150 : 210;
        PosterFrame.Height = narrow ? 225 : 315;

        HeroHost.Height = narrow ? 400 : 460;
        HeroContent.Padding = narrow ? new Thickness(24, 0, 24, 24) : new Thickness(36, 0, 36, 32);
        HeroContent.ColumnSpacing = narrow ? 18 : 28;
        TitleText.FontSize = narrow ? 30 : 40;
        PlayDetail.Visibility = narrow ? Visibility.Collapsed : Visibility.Visible;

        if (_details is { } details)
        {
            TrailerButton.Visibility = !narrow && details.TrailerKey is not null
                ? Visibility.Visible
                : Visibility.Collapsed;
            var downloadable = details.Kind != MediaKind.Tv || details.Seasons.Count > 0;
            DownloadButton.Visibility = !tight && downloadable ? Visibility.Visible : Visibility.Collapsed;
        }
        else if (tight)
        {
            DownloadButton.Visibility = Visibility.Collapsed;
        }

        SaveText.Visibility = tight ? Visibility.Collapsed : Visibility.Visible;

        BodyGrid.Margin = narrow ? new Thickness(24, 24, 24, 32) : new Thickness(36, 28, 36, 40);
        FactsColumn.Width = stacked ? new GridLength(0) : new GridLength(330);
        Grid.SetColumn(FactsCard, stacked ? 0 : 1);
        Grid.SetRow(FactsCard, stacked ? 1 : 0);
    }

    private async Task LoadAsync()
    {
        if (_item is null || _loading)
        {
            return;
        }

        _loading = true;
        Error.Visibility = Visibility.Collapsed;
        MainPanel.Visibility = Visibility.Collapsed;

        try
        {
            var stale = App.Tmdb.StaleAnswers;
            var load = App.Tmdb.GetDetailsAsync(_item.Kind, _item.Id);
            // A page seen before opens at once. A placeholder would only flicker.
            await Task.WhenAny(load, Task.Delay(120));
            if (!load.IsCompleted && _active)
            {
                SkeletonHost.Content = Skeletons.Details();
                SkeletonHost.Visibility = Visibility.Visible;
            }

            var details = await load;
            if (!_active)
            {
                return;
            }

            _details = details;
            Populate(details);
            SkeletonHost.Visibility = Visibility.Collapsed;
            MainPanel.Visibility = Visibility.Visible;
            UpdatePersonalState();

            if (details.Kind == MediaKind.Tv && details.Seasons.Count > 0)
            {
                var season = ChooseSeason(details);
                if (season is not null)
                {
                    _suppressSeasonChange = true;
                    SeasonBox.SelectedItem = season;
                    _suppressSeasonChange = false;
                    await LoadSeasonAsync(season);
                    UpdatePersonalState();
                }
            }

            if (_autoPlay)
            {
                _autoPlay = false;
                await PlayCurrentAsync();
                return;
            }

            _ = PrepareAsync();
            if (App.Tmdb.StaleAnswers > stale)
            {
                _ = RefreshQuietlyAsync(details);
            }
        }
        catch (Exception error)
        {
            if (!_active)
            {
                return;
            }

            SkeletonHost.Visibility = Visibility.Collapsed;
            MainPanel.Visibility = Visibility.Collapsed;
            Error.ShowError(error, () => _ = LoadAsync());
        }
        finally
        {
            _loading = false;
        }
    }

    /// <summary>Finds the stream Play would use while the page is being read, so Play is
    /// close to instant. A page only passed through is left alone.</summary>
    private async Task PrepareAsync()
    {
        await Task.Delay(500);
        if (_active && _details?.AirDate is { } released && released <= DateOnly.FromDateTime(DateTime.Today) &&
            NextRequest() is { } request && App.Playback.FindDownload(request.Key) is null)
        {
            await App.Finder.WarmAsync(request.Identity, App.Playback.WishFor(request.IsAnime));
        }
    }

    /// <summary>The page was drawn from an old copy. Once the new one is in, show it if a new
    /// episode or season has come out since.</summary>
    private async Task RefreshQuietlyAsync(MediaDetails shown)
    {
        await Task.Delay(3000);
        if (!_active)
        {
            return;
        }

        try
        {
            var fresh = await App.Tmdb.GetDetailsAsync(shown.Kind, shown.Id);
            if (_active && (fresh.NumberOfEpisodes != shown.NumberOfEpisodes || fresh.Status != shown.Status ||
                            fresh.LastEpisode?.Id != shown.LastEpisode?.Id))
            {
                _details = fresh;
                Populate(fresh);
                if (ChooseSeason(fresh) is { } season && fresh.Kind == MediaKind.Tv)
                {
                    _suppressSeasonChange = true;
                    SeasonBox.SelectedItem = season;
                    _suppressSeasonChange = false;
                    await LoadSeasonAsync(season);
                }
            }
        }
        catch (Exception)
        {
            // The older copy stays on screen.
        }
    }

    private void Populate(MediaDetails details)
    {
        TitleText.Text = details.Title;
        TaglineText.Text = details.Tagline ?? "";
        TaglineText.Visibility = string.IsNullOrWhiteSpace(details.Tagline) ? Visibility.Collapsed : Visibility.Visible;
        MetaText.Text = BuildMeta(details);
        OverviewText.Text = string.IsNullOrWhiteSpace(details.Overview) ? "No overview yet." : details.Overview;
        GenreList.ItemsSource = details.Genres;
        _ = App.Images.WarmAsync(details.Cast.Take(30).Select(person => person.ProfileUrl));
        Art.SetSource(PosterImage, details.PosterUrl ?? _item?.PosterUrl);
        Art.SetSource(BackdropImage, details.BackdropUrl ?? _item?.BackdropUrl);

        TrailerButton.Visibility = details.TrailerKey is null ? Visibility.Collapsed : Visibility.Visible;
        DownloadButton.Visibility = details.Kind == MediaKind.Tv && details.Seasons.Count == 0
            ? Visibility.Collapsed
            : Visibility.Visible;

        FactStatus.Text = string.IsNullOrWhiteSpace(details.Status) ? "Unknown" : details.Status;
        FactReleased.Text = details.AirDate is { } date ? Format.Date(date) : "Not announced";

        var runtime = details.RuntimeText;
        FactRuntime.Text = runtime;
        FactRuntimeRow.Visibility = details.Kind == MediaKind.Movie && !string.IsNullOrWhiteSpace(runtime)
            ? Visibility.Visible
            : Visibility.Collapsed;

        FactSeasons.Text = details.NumberOfSeasons?.ToString() ?? "";
        FactSeasonsRow.Visibility = details.Kind == MediaKind.Tv && details.NumberOfSeasons is > 0 ? Visibility.Visible : Visibility.Collapsed;
        FactEpisodes.Text = details.EpisodeCountText;
        FactEpisodesRow.Visibility = details.Kind == MediaKind.Tv && details.NumberOfEpisodes is > 0 ? Visibility.Visible : Visibility.Collapsed;

        FactOriginal.Text = details.OriginalTitle ?? "";
        FactOriginalRow.Visibility = string.IsNullOrWhiteSpace(details.OriginalTitle) ||
                                     string.Equals(details.OriginalTitle, details.Title, StringComparison.OrdinalIgnoreCase)
            ? Visibility.Collapsed
            : Visibility.Visible;

        CastList.ItemsSource = details.Cast.Take(24).ToArray();
        CastSection.Visibility = details.Cast.Count > 0 ? Visibility.Visible : Visibility.Collapsed;

        var similar = details.Recommendations
            .Where(item => !string.IsNullOrWhiteSpace(item.PosterPath))
            .Select(item => new ShelfCard(item, ShelfStyle.Poster))
            .ToArray();
        SimilarList.ItemsSource = similar;
        SimilarSection.Visibility = similar.Length > 0 ? Visibility.Visible : Visibility.Collapsed;

        if (details.Kind == MediaKind.Tv)
        {
            var seasons = details.Seasons
                .Where(season => season.SeasonNumber >= 0 && (season.EpisodeCount > 0 || season.SeasonNumber > 0))
                .ToArray();
            SeasonBox.ItemsSource = seasons;
            EpisodesSection.Visibility = seasons.Length > 0 ? Visibility.Visible : Visibility.Collapsed;
        }
        else
        {
            EpisodesSection.Visibility = Visibility.Collapsed;
        }

        // The page may already be narrower than the layout the buttons were written for.
        ApplyLayout(PageRoot.ActualWidth);
    }

    private static string BuildMeta(MediaDetails details)
    {
        var parts = new List<string>(4);
        if (details.VoteAverage > 0)
        {
            parts.Add($"\u2605 {details.RatingText}");
        }

        if (details.Year is { } year)
        {
            parts.Add(year.ToString());
        }

        if (details.Kind == MediaKind.Movie)
        {
            if (!string.IsNullOrWhiteSpace(details.RuntimeText))
            {
                parts.Add(details.RuntimeText);
            }
        }
        else if (details.NumberOfSeasons is > 0)
        {
            parts.Add(details.NumberOfSeasons == 1 ? "1 season" : $"{details.NumberOfSeasons} seasons");
        }

        parts.Add(details.Kind.Label());
        return string.Join("  \u00B7  ", parts);
    }

    private Season? ChooseSeason(MediaDetails details)
    {
        var seasons = details.Seasons.Where(season => season.SeasonNumber >= 0).ToArray();
        if (seasons.Length == 0)
        {
            return null;
        }

        _lastProgress = App.Library.ContinueWatching.FirstOrDefault(progress =>
            progress.Kind == MediaKind.Tv && progress.TmdbId == details.Id);

        if (_lastProgress is { Season: > 0 })
        {
            var matching = seasons.FirstOrDefault(season => season.SeasonNumber == _lastProgress.Season);
            if (matching is not null)
            {
                return matching;
            }
        }

        return seasons.FirstOrDefault(season => season.SeasonNumber > 0 && season.EpisodeCount > 0)
               ?? seasons.First(season => season.SeasonNumber >= 0);
    }

    private async Task LoadSeasonAsync(Season season)
    {
        if (_details is null)
        {
            return;
        }

        var request = ++_seasonRequest;
        _season = null;
        EpisodeList.ItemsSource = null;
        EpisodeList.Visibility = Visibility.Collapsed;
        EpisodeError.Visibility = Visibility.Collapsed;

        try
        {
            var load = App.Tmdb.GetSeasonAsync(_details.Id, season.SeasonNumber);
            await Task.WhenAny(load, Task.Delay(120));
            if (!load.IsCompleted)
            {
                EpisodeSkeleton.Content = Skeletons.Rows(6);
                EpisodeSkeleton.Visibility = Visibility.Visible;
            }

            var full = await load;
            if (request != _seasonRequest || !_active)
            {
                return;
            }

            _season = full;
            ShowEpisodes();
            EpisodeList.Visibility = _episodeCards.Count > 0 ? Visibility.Visible : Visibility.Collapsed;
            EpisodeSkeleton.Visibility = Visibility.Collapsed;
            EpisodeError.Visibility = Visibility.Collapsed;
        }
        catch (Exception error)
        {
            if (request != _seasonRequest || !_active)
            {
                return;
            }

            EpisodeSkeleton.Visibility = Visibility.Collapsed;
            EpisodeList.Visibility = Visibility.Collapsed;
            EpisodeError.ShowError(error, () => _ = LoadSeasonAsync(season));
        }
    }

    private async void OnSeasonChanged(object sender, SelectionChangedEventArgs args)
    {
        if (_suppressSeasonChange || SeasonBox.SelectedItem is not Season season)
        {
            return;
        }

        await LoadSeasonAsync(season);
    }

    private void ShowEpisodes()
    {
        if (_details is null || _season is null)
        {
            return;
        }

        _episodeCards = _season.Episodes
            .Select(episode => new EpisodeCard(
                episode,
                App.Library.GetProgress(MediaKey.Of(MediaKind.Tv, _details.Id, _season.SeasonNumber, episode.EpisodeNumber))))
            .ToArray();
        EpisodeList.ItemsSource = _episodeCards;
    }

    private void OnEpisodeClick(object sender, ItemClickEventArgs args)
    {
        if (args.ClickedItem is EpisodeCard card)
        {
            PlayEpisode(card);
        }
    }

    private void OnEpisodePlayClick(object sender, RoutedEventArgs args)
    {
        if (sender is FrameworkElement { Tag: EpisodeCard card })
        {
            PlayEpisode(card);
        }
    }

    private void PlayEpisode(EpisodeCard card)
    {
        if (card.IsUpcoming)
        {
            App.Shell?.Note($"This episode comes out on {card.AirDateText}.");
            return;
        }

        if (RequestFor(card.Episode) is { } request)
        {
            Navigator.OpenWatch(request);
        }
    }

    private PlaybackRequest? RequestFor(Episode episode) => _details is null || _season is null
        ? null
        : PlaybackRequest.ForEpisode(_details, _season, episode, PlaybackRequest.Run(_season));

    /// <summary>What Play means right now: the film, the episode to resume, or the first one not
    /// watched in the season on screen.</summary>
    private PlaybackRequest? NextRequest()
    {
        if (_details is null)
        {
            return null;
        }

        if (_details.Kind == MediaKind.Movie)
        {
            return PlaybackRequest.ForMovie(_details);
        }

        var resume = App.Library.ContinueWatching.FirstOrDefault(item =>
            item.Kind == MediaKind.Tv && item.TmdbId == _details.Id);
        if (resume is not null && resume.Season != _season?.SeasonNumber)
        {
            return PlaybackRequest.FromProgress(resume);
        }

        var today = DateOnly.FromDateTime(DateTime.Today);
        var aired = _season?.Episodes.Where(episode => episode.AirDate is null || episode.AirDate <= today).ToArray() ?? [];
        var episode = aired.FirstOrDefault(item => item.EpisodeNumber == resume?.Episode)
                      ?? aired.FirstOrDefault(item => !App.Library.IsWatched(MediaKind.Tv, _details.Id, item.SeasonNumber, item.EpisodeNumber))
                      ?? aired.FirstOrDefault();
        return episode is null ? null : RequestFor(episode);
    }

    private Task PlayCurrentAsync()
    {
        if (NextRequest() is { } request)
        {
            Navigator.OpenWatch(request);
        }
        else
        {
            App.Shell?.Note("There is nothing to watch here yet.");
        }

        return Task.CompletedTask;
    }

    private void UpdatePersonalState()
    {
        if (_details is null)
        {
            return;
        }

        var saved = App.Library.IsSaved(_details.Key);
        SaveIcon.Glyph = saved ? "\uE73E" : "\uE728";
        SaveText.Text = saved ? "In Watch Later" : "Watch Later";
        ToolTipService.SetToolTip(SaveButton, saved ? "Remove from Watch Later" : "Add to Watch Later");

        _lastProgress = App.Library.ContinueWatching.FirstOrDefault(progress =>
            progress.Kind == _details.Kind && progress.TmdbId == _details.Id);

        if (_lastProgress is not null)
        {
            PlayText.Text = _lastProgress.IsUpNext ? "Play next episode" : "Resume";
            PlayDetail.Text = _lastProgress.IsUpNext
                ? _lastProgress.EpisodeLine
                : _lastProgress.Kind == MediaKind.Movie
                    ? Format.Remaining(_lastProgress.RemainingSeconds)
                    : $"{_lastProgress.EpisodeLine}  \u00B7  {Format.Remaining(_lastProgress.RemainingSeconds)}";
        }
        else
        {
            PlayText.Text = "Play";
            PlayDetail.Text = _details.Kind == MediaKind.Movie
                ? (_details.RuntimeText is { Length: > 0 } runtime ? runtime : "")
                : (NextRequest()?.EpisodeLine ?? "");
        }

    }

    private async void OnPlayClick(object sender, RoutedEventArgs args)
    {
        _autoPlay = false;
        await PlayCurrentAsync();
    }

    private void OnSaveClick(object sender, RoutedEventArgs args)
    {
        if (_details is null)
        {
            return;
        }

        var saved = App.Library.ToggleSaved(_details);
        UpdatePersonalState();
        App.Shell?.Note(saved
            ? $"Added \u201C{_details.Title}\u201D to Watch Later."
            : $"Removed \u201C{_details.Title}\u201D from Watch Later.");
    }

    private async void OnTrailerClick(object sender, RoutedEventArgs args)
    {
        if (_details?.TrailerKey is not { Length: > 0 } key)
        {
            return;
        }

        await Launcher.LaunchUriAsync(new Uri($"https://www.youtube.com/watch?v={Uri.EscapeDataString(key)}"));
    }

    private async void OnDownloadClick(object sender, RoutedEventArgs args)
    {
        if (_details is null)
        {
            return;
        }

        if (_details.Kind == MediaKind.Movie)
        {
            await EnqueueDownloadAsync(
                new MediaIdentity
                {
                    TmdbId = _details.Id,
                    Kind = MediaKind.Movie,
                    Title = _details.Title,
                    Year = _details.Year,
                    ImdbId = _details.ImdbId,
                    Season = 0,
                    Episode = 0,
                },
                null,
                0,
                0);
            return;
        }

        var progress = _lastProgress ?? App.Library.ContinueWatching.FirstOrDefault(item =>
            item.Kind == MediaKind.Tv && item.TmdbId == _details.Id);
        var episode = _season?.Episodes.FirstOrDefault(item => progress is not null &&
                                                              item.SeasonNumber == progress.Season &&
                                                              item.EpisodeNumber == progress.Episode)
                      ?? _season?.Episodes.FirstOrDefault();

        if (episode is null)
        {
            App.Shell?.Note("Choose a season and an episode first.", InfoBarSeverity.Informational);
            return;
        }

        await EnqueueDownloadAsync(
            new MediaIdentity
            {
                TmdbId = _details.Id,
                Kind = MediaKind.Tv,
                Title = _details.Title,
                Year = _details.Year,
                ImdbId = _details.ImdbId,
                Season = episode.SeasonNumber,
                Episode = episode.EpisodeNumber,
            },
            episode.Name,
            episode.SeasonNumber,
            episode.EpisodeNumber);
    }

    private Task EnqueueDownloadAsync(
        MediaIdentity identity,
        string? episodeTitle,
        int season,
        int episode)
    {
        if (_details is null)
        {
            return Task.CompletedTask;
        }

        var entry = App.Downloads.Enqueue(new DownloadRequest(
            identity,
            _details.Title,
            episodeTitle,
            _details.PosterPath,
            _details.BackdropPath));
        App.Shell?.Note($"Downloading {entry.Title}{(season > 0 ? " \u00B7 " + entry.EpisodeLine : "")}. It will be in Downloads when it is ready.");
        return Task.CompletedTask;
    }

    private void OnEpisodeContextRequested(UIElement sender, Microsoft.UI.Xaml.Input.ContextRequestedEventArgs args)
    {
        if (FindContext<EpisodeCard>(args.OriginalSource as DependencyObject) is not { } card)
        {
            return;
        }

        var menu = new MenuFlyout();
        var play = new MenuFlyoutItem { Text = "Play episode", Icon = new FontIcon { Glyph = "\uE768" } };
        play.Click += (_, _) => PlayEpisode(card);
        menu.Items.Add(play);

        var download = new MenuFlyoutItem { Text = "Download episode", Icon = new FontIcon { Glyph = "\uE896" } };
        download.Click += (_, _) => _ = DownloadEpisodeAsync(card);
        menu.Items.Add(download);

        menu.Items.Add(new MenuFlyoutSeparator());
        var mark = new MenuFlyoutItem
        {
            Text = card.Watched ? "Mark as not watched" : "Mark as watched",
            Icon = new FontIcon { Glyph = card.Watched ? "\uE711" : "\uE73E" },
        };
        mark.Click += (_, _) => MarkWatched([card.Episode], !card.Watched);
        menu.Items.Add(mark);
        if (_season?.Episodes.TakeWhile(episode => episode.EpisodeNumber <= card.Episode.EpisodeNumber).ToArray() is { Length: > 1 } before)
        {
            var upTo = new MenuFlyoutItem { Text = "Mark all up to here as watched" };
            upTo.Click += (_, _) => MarkWatched(before, true);
            menu.Items.Add(upTo);
        }

        if (sender is FrameworkElement host)
        {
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
    }

    private async Task DownloadEpisodeAsync(EpisodeCard card)
    {
        if (_details is null || _season is null)
        {
            return;
        }

        await EnqueueDownloadAsync(
            new MediaIdentity
            {
                TmdbId = _details.Id,
                Kind = MediaKind.Tv,
                Title = _details.Title,
                Year = _details.Year,
                ImdbId = _details.ImdbId,
                Season = _season.SeasonNumber,
                Episode = card.Episode.EpisodeNumber,
            },
            card.Episode.Name,
            _season.SeasonNumber,
            card.Episode.EpisodeNumber);
    }

    private void OnCastClick(object sender, ItemClickEventArgs args)
    {
        if (args.ClickedItem is CastMember cast)
        {
            Navigator.OpenPerson(cast.Id);
        }
    }

    private void OnSimilarClick(object sender, ItemClickEventArgs args)
    {
        if (args.ClickedItem is ShelfCard card)
        {
            Navigator.OpenMedia(card.Media);
        }
    }

    private async void OnOpenTmdbClick(object sender, RoutedEventArgs args)
    {
        if (_details is null)
        {
            return;
        }

        await Launcher.LaunchUriAsync(new Uri($"https://www.themoviedb.org/{_details.Kind.Slug()}/{_details.Id}"));
    }

    private void OnCopyLinkClick(object sender, RoutedEventArgs args)
    {
        if (_details is null)
        {
            return;
        }

        try
        {
            var package = new DataPackage();
            package.SetText($"https://www.themoviedb.org/{_details.Kind.Slug()}/{_details.Id}");
            Clipboard.SetContent(package);
            App.Shell?.Note("Link copied.");
        }
        catch (Exception)
        {
            App.Shell?.Note("The link could not be copied.", InfoBarSeverity.Warning);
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
