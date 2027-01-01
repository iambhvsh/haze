using System;
using System.Collections.Generic;
using System.Linq;
using System.Threading.Tasks;
using Microsoft.UI;
using Microsoft.UI.Dispatching;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Media;
using OpenStream.Controls;
using OpenStream.Core.Models;
using OpenStream.Helpers;
using OpenStream.Playback;

namespace OpenStream.Pages;

public sealed partial class HomePage : Page, IRefreshable
{
    private readonly DispatcherQueueTimer _heroTimer;
    private bool _loaded;
    private bool _loading;
    private bool _heroPaused;
    private DateTimeOffset _loadedAt;
    private string _shown = "";

    public HomePage()
    {
        InitializeComponent();
        _heroTimer = DispatcherQueue.CreateTimer();
        _heroTimer.Interval = TimeSpan.FromSeconds(9);
        _heroTimer.IsRepeating = true;
        _heroTimer.Tick += (_, _) => AdvanceHero(1);
        Skeletons.Breathe(HeroSkeleton);
    }

    public async Task RefreshAsync() => await LoadAsync(forceRefresh: true);

    private void OnPageLoaded(object sender, RoutedEventArgs args)
    {
        App.Library.ProgressChanged -= OnLibraryChanged;
        App.Library.ProgressChanged += OnLibraryChanged;
        RefreshContinueWatching();
        _heroTimer.Start();
        if (!_loaded || DateTimeOffset.UtcNow - _loadedAt > TimeSpan.FromHours(3))
        {
            _ = LoadAsync(forceRefresh: false);
        }
    }

    private void OnPageUnloaded(object sender, RoutedEventArgs args)
    {
        App.Library.ProgressChanged -= OnLibraryChanged;
        _heroTimer.Stop();
    }

    private void OnLibraryChanged() => DispatcherQueue.TryEnqueue(RefreshContinueWatching);

    private async Task LoadAsync(bool forceRefresh)
    {
        if (_loading)
        {
            return;
        }

        _loading = true;
        RefreshButton.IsEnabled = false;
        Error.Visibility = Visibility.Collapsed;

        var stale = App.Tmdb.StaleAnswers;
        var load = App.Home.LoadAsync(forceRefresh);
        await Task.WhenAny(load, Task.Delay(150));
        if (!_loaded && !load.IsCompleted)
        {
            SkeletonHost.Content = Skeletons.Home();
            SkeletonHost.Visibility = Visibility.Visible;
            Shelves.Visibility = Visibility.Collapsed;
            HeroSkeleton.Visibility = Visibility.Visible;
            HeroFrame.Visibility = Visibility.Collapsed;
        }

        try
        {
            var feed = await load;
            if (!IsLoaded)
            {
                return;
            }

            _loadedAt = DateTimeOffset.UtcNow;
            if (App.Tmdb.StaleAnswers > stale)
            {
                // Drawn from the last visit. The new rows are on their way.
                _ = RefreshQuietlyAsync();
            }

            var content = string.Join(',', feed.Shelves.SelectMany(shelf => shelf.Items).Concat(feed.Hero).Select(item => item.Key));
            if (_loaded && content == _shown)
            {
                return;
            }

            _shown = content;
            HeroFlip.ItemsSource = feed.Hero;
            _ = App.Images.WarmAsync(feed.Hero.Select(item => item.BackdropUrl));
            HeroFrame.Visibility = feed.Hero.Count > 0 ? Visibility.Visible : Visibility.Collapsed;
            HeroSkeleton.Visibility = Visibility.Collapsed;
            DispatcherQueue.TryEnqueue(HideFlipViewButtons);
            if (feed.Hero.Count > 0)
            {
                HeroFlip.SelectedIndex = 0;
                BuildDots(feed.Hero.Count);
            }

            Shelves.Shelves = feed.Shelves
                .Select(shelf => new ShelfView
                {
                    Title = shelf.Title,
                    Strapline = shelf.Strapline,
                    Style = shelf.Style,
                    Cards = shelf.Items
                        .Select((item, index) => new ShelfCard(item, shelf.Style, shelf.Style == ShelfStyle.Ranked ? index + 1 : 0))
                        .ToArray(),
                })
                .ToArray();
            Shelves.Visibility = feed.Shelves.Count > 0 ? Visibility.Visible : Visibility.Collapsed;

            SkeletonHost.Visibility = Visibility.Collapsed;
            _loaded = true;
            RefreshContinueWatching();
        }
        catch (Exception error)
        {
            if (_loaded)
            {
                App.Shell?.Note(ErrorText.Describe(error), InfoBarSeverity.Warning, "Home");
            }
            else
            {
                HeroSkeleton.Visibility = Visibility.Collapsed;
                HeroFrame.Visibility = Visibility.Collapsed;
                SkeletonHost.Visibility = Visibility.Collapsed;
                Error.ShowError(error, () => _ = RefreshAsync());
            }
        }
        finally
        {
            _loading = false;
            RefreshButton.IsEnabled = true;
        }
    }

    /// <summary>Swaps in the new rows, unless someone has already started browsing.</summary>
    private async Task RefreshQuietlyAsync()
    {
        await Task.Delay(4000);
        if (IsLoaded && Scroll.VerticalOffset < 40)
        {
            await LoadAsync(forceRefresh: false);
        }
    }

    private void RefreshContinueWatching()
    {
        var items = App.Settings.Current.ShowContinueWatching
            ? App.Library.ContinueWatching
            : [];
        ContinueList.ItemsSource = items;
        ContinueSection.Visibility = items.Count > 0 ? Visibility.Visible : Visibility.Collapsed;
    }

    private void BuildDots(int count)
    {
        HeroDots.Children.Clear();
        for (var index = 0; index < count; index++)
        {
            HeroDots.Children.Add(new Border
            {
                Width = 6,
                Height = 6,
                CornerRadius = new CornerRadius(3),
                Background = new SolidColorBrush(Colors.Transparent),
                BorderBrush = new SolidColorBrush(Windows.UI.Color.FromArgb(0x99, 0xFF, 0xFF, 0xFF)),
                BorderThickness = new Thickness(1),
            });
        }

        UpdateDots();
    }

    private void UpdateDots()
    {
        for (var index = 0; index < HeroDots.Children.Count; index++)
        {
            if (HeroDots.Children[index] is Border dot)
            {
                dot.Background = index == HeroFlip.SelectedIndex
                    ? new SolidColorBrush(Colors.White)
                    : new SolidColorBrush(Colors.Transparent);
            }
        }
    }

    private void AdvanceHero(int direction)
    {
        if (_heroPaused || HeroFlip.Items.Count < 2)
        {
            return;
        }

        var count = HeroFlip.Items.Count;
        HeroFlip.SelectedIndex = (HeroFlip.SelectedIndex + direction + count) % count;
    }

    private bool _flipButtonsHidden;

    private void OnHeroFlipLoaded(object sender, RoutedEventArgs args)
    {
        HeroFlip.LayoutUpdated += OnHeroFlipLayoutUpdated;
        DispatcherQueue.TryEnqueue(HideFlipViewButtons);
    }

    private void OnHeroFlipLayoutUpdated(object? sender, object args)
    {
        if (!_flipButtonsHidden)
        {
            HideFlipViewButtons();
        }
    }

    /// <summary>
    /// FlipView draws its own previous/next chevrons, which land in the middle of the picture.
    /// The hero has its own labelled pair in the corner, so the template's pair is hidden.
    /// </summary>
    private void HideFlipViewButtons()
    {
        var found = false;
        foreach (var button in Descendants<Button>(HeroFlip))
        {
            var automationName = AutomationProperties.GetName(button);
            if (button.Name is "PreviousButton" or "NextButton" ||
                automationName is "Previous" or "Next")
            {
                button.Visibility = Visibility.Collapsed;
                found = true;
            }
        }

        if (found)
        {
            _flipButtonsHidden = true;
            HeroFlip.LayoutUpdated -= OnHeroFlipLayoutUpdated;
        }
    }

    private static IEnumerable<T> Descendants<T>(DependencyObject root) where T : DependencyObject
    {
        for (var index = 0; index < VisualTreeHelper.GetChildrenCount(root); index++)
        {
            var child = VisualTreeHelper.GetChild(root, index);
            if (child is T match)
            {
                yield return match;
            }

            foreach (var deeper in Descendants<T>(child))
            {
                yield return deeper;
            }
        }
    }

    private void OnHeroSelectionChanged(object sender, SelectionChangedEventArgs args) => UpdateDots();

    private void OnHeroPrevious(object sender, RoutedEventArgs args) => AdvanceHero(-1);

    private void OnHeroNext(object sender, RoutedEventArgs args) => AdvanceHero(1);

    private void OnHeroPointerEntered(object sender, Microsoft.UI.Xaml.Input.PointerRoutedEventArgs args) => _heroPaused = true;

    private void OnHeroPointerExited(object sender, Microsoft.UI.Xaml.Input.PointerRoutedEventArgs args) => _heroPaused = false;

    private void OnHeroSizeChanged(object sender, SizeChangedEventArgs args)
    {
        var target = Math.Clamp(args.NewSize.Width * 0.36, 344, 440);
        if (Math.Abs(HeroHost.Height - target) > 1)
        {
            HeroHost.Height = target;
        }
    }

    private void OnHeroPlayClick(object sender, RoutedEventArgs args)
    {
        if (sender is FrameworkElement { Tag: MediaItem item })
        {
            Navigator.PlayMedia(item);
        }
    }

    private void OnHeroDetailsClick(object sender, RoutedEventArgs args)
    {
        if (sender is FrameworkElement { Tag: MediaItem item })
        {
            Navigator.OpenMedia(item);
        }
    }

    private void OnHeroSaveClick(object sender, RoutedEventArgs args)
    {
        if (sender is not FrameworkElement { Tag: MediaItem item })
        {
            return;
        }

        var saved = App.Library.ToggleSaved(item);
        if (sender is Button { Content: FontIcon icon })
        {
            icon.Glyph = saved ? "\uE73E" : "\uE728";
        }

        App.Shell?.Note(saved ? $"Added \u201C{item.Title}\u201D to Watch Later." : $"Removed \u201C{item.Title}\u201D from Watch Later.");
    }

    private void OnContinueClick(object sender, ItemClickEventArgs args)
    {
        if (args.ClickedItem is WatchProgress progress)
        {
            Navigator.OpenWatch(PlaybackRequest.FromProgress(progress));
        }
    }

    private void OnSeeHistoryClick(object sender, RoutedEventArgs args) => Navigator.Go(typeof(HistoryPage));

    private async void OnRefreshClick(object sender, RoutedEventArgs args) => await RefreshAsync();
}
