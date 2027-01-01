using OpenStream.Core.Models;
using OpenStream.Playback;

namespace OpenStream.Helpers;

/// <summary>Where a click goes, the same from every page.</summary>
public static class Navigator
{
    public static void Go(System.Type page, object? parameter = null) => App.Shell?.NavigateTo(page, parameter);

    public static void OpenMedia(MediaItem item) => Go(typeof(Pages.DetailsPage), new DetailsRequest(item));

    public static void PlayMedia(MediaItem item) => Go(typeof(Pages.DetailsPage), new DetailsRequest(item, AutoPlay: true));

    public static void OpenDetails(MediaDetails details) => Go(typeof(Pages.DetailsPage), new DetailsRequest(details.ToItem()));

    public static void OpenWatch(PlaybackRequest request) => Go(typeof(Pages.WatchPage), request);

    public static void OpenPerson(int personId) => Go(typeof(Pages.PersonPage), personId);

    public static void OpenSearch(string query) => Go(typeof(Pages.SearchPage), query);
}

public sealed record DetailsRequest(MediaItem Item, bool AutoPlay = false);
