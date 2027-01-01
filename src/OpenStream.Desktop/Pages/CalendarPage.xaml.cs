using System.Globalization;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using OpenStream.Core.Models;
using OpenStream.Core.Services;
using OpenStream.Helpers;

namespace OpenStream.Pages;

public sealed class UpcomingDay
{
    public string Title { get; init; } = "";

    public IReadOnlyList<UpcomingRow> Items { get; init; } = [];
}

public sealed class UpcomingRow(UpcomingItem item)
{
    public MediaItem Media => item.Media;

    public string Title => item.Media.Title;

    public string? ImageUrl => item.Media.BackdropUrl;

    public string Detail => item.Episode is null
        ? "Film"
        : $"S{item.Season:00}E{item.Episode:00}" + (string.IsNullOrWhiteSpace(item.EpisodeName) ? "" : "  \u00B7  " + item.EpisodeName);
}

public sealed partial class CalendarPage : Page, IRefreshable
{
    private bool _loading;
    private bool _hasContent;

    public CalendarPage()
    {
        InitializeComponent();
    }

    public Task RefreshAsync() => LoadAsync();

    private void OnPageLoaded(object sender, RoutedEventArgs args) => _ = LoadAsync();

    private async Task LoadAsync()
    {
        if (_loading)
        {
            return;
        }

        _loading = true;
        try
        {
            var today = DateOnly.FromDateTime(DateTime.Today);
            var load = new UpcomingBuilder(App.Tmdb, App.Library).LoadAsync(today);
            if (!_hasContent)
            {
                await Task.WhenAny(load, Task.Delay(150));
                if (!load.IsCompleted)
                {
                    SkeletonHost.Content = Skeletons.Rows(6);
                    SkeletonHost.Visibility = Visibility.Visible;
                }
            }

            var schedule = await load;
            var days = schedule.Items
                .GroupBy(item => item.Date)
                .Select(day => new UpcomingDay
                {
                    Title = DayTitle(day.Key, today),
                    Items = day.Select(item => new UpcomingRow(item)).ToArray(),
                })
                .ToArray();
            Days.ItemsSource = days;
            _hasContent = days.Length > 0;
            EmptyHost.Visibility = _hasContent ? Visibility.Collapsed : Visibility.Visible;
            if (!_hasContent)
            {
                EmptyState.ShowEmpty(
                    schedule.Followed == 0 ? "Nothing to follow yet" : "Nothing coming up",
                    schedule.Followed == 0
                        ? "Add something to Watch Later or start a series, and its new episodes show up here."
                        : "There are no new episodes from your titles in the next two months.",
                    "\uE787",
                    "Browse Home",
                    () => Navigator.Go(typeof(HomePage)));
            }
        }
        catch (Exception error)
        {
            if (!_hasContent)
            {
                EmptyHost.Visibility = Visibility.Visible;
                EmptyState.ShowError(error, () => _ = LoadAsync());
            }
        }
        finally
        {
            SkeletonHost.Visibility = Visibility.Collapsed;
            _loading = false;
        }
    }

    private static string DayTitle(DateOnly day, DateOnly today) => (day.DayNumber - today.DayNumber) switch
    {
        -1 => "Yesterday",
        0 => "Today",
        1 => "Tomorrow",
        > 1 and < 7 => day.ToString("dddd", CultureInfo.CurrentCulture),
        _ => day.ToString("dddd, d MMMM", CultureInfo.CurrentCulture),
    };

    private void OnItemClick(object sender, ItemClickEventArgs args)
    {
        if (args.ClickedItem is UpcomingRow row)
        {
            Navigator.OpenMedia(row.Media);
        }
    }
}
