using Windows.Media;
using Windows.Storage.Streams;

namespace OpenStream.Playback;

/// <summary>The film in Windows' own media controls: keyboard and headset keys, the volume
/// flyout and the lock screen.</summary>
internal sealed class MediaKeys
{
    private readonly SystemMediaTransportControls? _controls;
    private string? _shown;

    public MediaKeys(nint window, Action<SystemMediaTransportControlsButton> pressed, Action<double> seek)
    {
        try
        {
            _controls = SystemMediaTransportControlsInterop.GetForWindow(window);
            _controls.IsEnabled = false;
            _controls.IsPlayEnabled = _controls.IsPauseEnabled = _controls.IsStopEnabled = true;
            _controls.IsFastForwardEnabled = _controls.IsRewindEnabled = true;
            _controls.ButtonPressed += (_, args) => pressed(args.Button);
            _controls.PlaybackPositionChangeRequested += (_, args) => seek(args.RequestedPlaybackPosition.TotalSeconds);
        }
        catch (Exception error)
        {
            // Media keys are an extra. The film plays without them.
            App.WriteError("media keys", error);
        }
    }

    /// <summary>Hands Windows the picture itself. Given its address, Windows would fetch it with the
    /// network's DNS, which may not find it.</summary>
    private async void ShowArt(string key, string art)
    {
        try
        {
            if (await App.Images.GetAsync(art) is not { } path)
            {
                return;
            }

            var picture = new InMemoryRandomAccessStream();
            using (var writer = new DataWriter(picture.GetOutputStreamAt(0)))
            {
                writer.WriteBytes(await File.ReadAllBytesAsync(path));
                await writer.StoreAsync();
            }

            if (_shown == key)
            {
                _controls!.DisplayUpdater.Thumbnail = RandomAccessStreamReference.CreateFromStream(picture);
                _controls.DisplayUpdater.Update();
            }
        }
        catch (Exception)
        {
            // The title is there without it.
        }
    }

    public void Update(PlaybackRequest? request, string? art, bool playing, double position, double duration)
    {
        if (_controls is null)
        {
            return;
        }

        try
        {
            if (request is null)
            {
                _shown = null;
                _controls.PlaybackStatus = MediaPlaybackStatus.Closed;
                _controls.IsEnabled = false;
                return;
            }

            _controls.IsEnabled = true;
            _controls.IsNextEnabled = request.NextEpisode is not null;
            _controls.PlaybackStatus = playing ? MediaPlaybackStatus.Playing : MediaPlaybackStatus.Paused;
            if (_shown != request.Key)
            {
                _shown = request.Key;
                var display = _controls.DisplayUpdater;
                display.ClearAll();
                display.Type = MediaPlaybackType.Video;
                display.VideoProperties.Title = request.Title;
                display.VideoProperties.Subtitle = request.EpisodeLine;
                display.Update();
                if (art is not null)
                {
                    ShowArt(request.Key, art);
                }
            }

            if (duration > 0)
            {
                _controls.UpdateTimelineProperties(new SystemMediaTransportControlsTimelineProperties
                {
                    EndTime = TimeSpan.FromSeconds(duration),
                    MaxSeekTime = TimeSpan.FromSeconds(duration),
                    Position = TimeSpan.FromSeconds(Math.Clamp(position, 0, duration)),
                });
            }
        }
        catch (Exception)
        {
        }
    }
}
