using System;
using System.Collections.Generic;
using System.Linq;
using System.Threading.Tasks;
using Microsoft.UI.Dispatching;
using Microsoft.UI.Input;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Controls.Primitives;
using Microsoft.UI.Xaml.Input;
using Microsoft.UI.Xaml.Media;
using Microsoft.UI.Xaml.Navigation;
using OpenStream.Controls;
using OpenStream.Core.Models;
using OpenStream.Core.Services;
using OpenStream.Helpers;
using OpenStream.Playback;

namespace OpenStream.Pages;

public sealed partial class WatchPage : Page
{
    private readonly DispatcherQueueTimer _controlsTimer;
    private PlaybackRequest? _request;
    private bool _active;
    private bool _scrubbing;
    private bool _syncingScrubber;
    private bool _syncingVolume;
    private bool _theater;
    private bool _theaterBeforeFullScreen;
    private bool _fullScreen;
    private bool _controlsVisible = true;
    private bool _controlsTimerRunning;
    private bool _menuOpen;
    private Windows.Foundation.Point _lastPointer;
    private bool _small;
    private bool _tapToggled;
    private readonly DispatcherQueueTimer _flashTimer;

    public WatchPage()
    {
        InitializeComponent();
        // Slider marks its own pointer events handled, so handlers wired in XAML never run:
        // the thumb would move but the player would never be asked to seek. Register with
        // handledEventsToo so the drag is always seen.
        Scrubber.AddHandler(PointerPressedEvent, new PointerEventHandler(OnScrubberPressed), true);
        Scrubber.AddHandler(PointerReleasedEvent, new PointerEventHandler(OnScrubberReleased), true);
        Scrubber.AddHandler(PointerCaptureLostEvent, new PointerEventHandler(OnScrubberCaptureLost), true);
        foreach (var menu in new[] { CaptionsMenu, AudioMenu, SourcesMenu })
        {
            menu.Opening += (_, _) =>
            {
                _menuOpen = true;
                SetControlsVisible(true);
            };
            menu.Closed += (_, _) =>
            {
                // Stay a moment longer, then hide as usual.
                _menuOpen = false;
                DisarmControlsTimer();
                SetControlsVisible(true);
            };
        }

        _flashTimer = DispatcherQueue.CreateTimer();
        _flashTimer.Interval = TimeSpan.FromMilliseconds(900);
        _flashTimer.IsRepeating = false;
        _flashTimer.Tick += (_, _) => FlashHost.Opacity = 0;
        _controlsTimer = DispatcherQueue.CreateTimer();
        _controlsTimer.Interval = TimeSpan.FromSeconds(3);
        _controlsTimer.IsRepeating = false;
        _controlsTimer.Tick += (_, _) =>
        {
            _controlsTimerRunning = false;
            if (App.Playback.IsPlaying && App.Playback.Error is null)
            {
                SetControlsVisible(false);
            }
        };
    }

    protected override void OnNavigatedTo(NavigationEventArgs args)
    {
        base.OnNavigatedTo(args);
        _active = true;
        App.Playback.CurrentChanged += OnPlaybackChanged;
        App.Playback.StateChanged += OnPlaybackChanged;
        App.Playback.PositionChanged += OnPlaybackChanged;
        App.Playback.AutoplayChanged += OnPlaybackChanged;
        App.Library.WatchLaterChanged += OnLibraryChanged;
        if (App.Shell is { } shell)
        {
            shell.Activated += OnShellActivated;
        }

        _request = args.Parameter as PlaybackRequest ?? App.Playback.Current;
        if (_request is null)
        {
            ErrorHost.Visibility = Visibility.Visible;
            PlayerError.Show("Nothing to play", "This player did not receive a title.", "\uE8B2", "Go home", () => Navigator.Go(typeof(HomePage)));
            return;
        }

        UpdateRequestUi();
        _ = StartPlaybackAsync(_request);
    }

    protected override void OnNavigatedFrom(NavigationEventArgs args)
    {
        base.OnNavigatedFrom(args);
        _active = false;
        _controlsTimer.Stop();
        App.Playback.CurrentChanged -= OnPlaybackChanged;
        App.Playback.StateChanged -= OnPlaybackChanged;
        App.Playback.PositionChanged -= OnPlaybackChanged;
        App.Playback.AutoplayChanged -= OnPlaybackChanged;
        App.Library.WatchLaterChanged -= OnLibraryChanged;
        if (App.Shell is { } shell)
        {
            shell.Activated -= OnShellActivated;
        }

        // Never leave the pointer hidden behind on another page or over another window.
        SetCursorHidden(false);
        App.Playback.Detach(PlayerElement);

        if (App.Shell?.IsFullScreen == true)
        {
            App.Shell.ToggleFullScreen();
        }

        if (App.Shell?.IsSmall == true)
        {
            App.Shell.ToggleSmall();
        }
    }

    private void OnLoaded(object sender, RoutedEventArgs args)
    {
        App.Playback.Attach(PlayerElement);
        UpdatePlaybackUi();
        ApplyChromeLayout(ActualWidth);
        UpdatePlayerHeight();
        // Keys only arrive when something on the page has focus.
        PlayPauseButton.Focus(FocusState.Programmatic);
    }

    private async Task StartPlaybackAsync(PlaybackRequest request)
    {
        try
        {
            await App.Playback.PlayAsync(request);
        }
        catch (Exception error)
        {
            if (_active)
            {
                ShowPlaybackError(ErrorText.Describe(error));
            }
        }
    }

    private void OnPlaybackChanged() => DispatcherQueue.TryEnqueue(() =>
    {
        if (!_active)
        {
            return;
        }

        if (App.Playback.Current is { } current && !ReferenceEquals(current, _request))
        {
            _request = current;
            UpdateRequestUi();
        }

        UpdatePlaybackUi();
    });

    private void OnLibraryChanged() => DispatcherQueue.TryEnqueue(UpdateSaveButton);

    private void UpdateRequestUi()
    {
        if (_request is null)
        {
            return;
        }

        TitleText.Text = _request.Title;
        PlayerTitle.Text = _request.Title;
        EpisodeText.Text = _request.EpisodeLine;
        EpisodeText.Visibility = string.IsNullOrWhiteSpace(_request.EpisodeLine) ? Visibility.Collapsed : Visibility.Visible;
        PlayerEpisode.Text = _request.EpisodeLine;
        PlayerEpisode.Visibility = string.IsNullOrWhiteSpace(_request.EpisodeLine) ? Visibility.Collapsed : Visibility.Visible;

        var meta = new List<string>(3);
        if (_request.Year is { } year)
        {
            meta.Add(year.ToString());
        }

        if (!_request.IsOwnFile)
        {
            meta.Add(_request.Kind.Label());
        }

        if (_request.RuntimeMinutes is > 0)
        {
            meta.Add(MediaDetails.FormatMinutes(_request.RuntimeMinutes.Value));
        }

        if (_request.LocalFilePath is not null)
        {
            meta.Add("On this PC");
        }

        MetaText.Text = string.Join("  \u00B7  ", meta);
        OverviewText.Text = _request.Overview ?? "";
        OverviewText.Visibility = string.IsNullOrWhiteSpace(_request.Overview) ? Visibility.Collapsed : Visibility.Visible;

        var backdrop = TmdbImage.Backdrop(_request.BackdropPath, 1280);
        var ownFile = _request.IsOwnFile ? Visibility.Collapsed : Visibility.Visible;
        SaveButton.Visibility = ownFile;
        TitleButton.Visibility = ownFile;
        DownloadButton.Visibility = _request.LocalFilePath is null ? Visibility.Visible : Visibility.Collapsed;

        Art.SetPixels(PosterFallback, 640);
        Art.SetSource(PosterFallback, backdrop);

        UpdateSaveButton();
        UpdateUpNext();
    }

    private void UpdateSaveButton()
    {
        if (_request is null)
        {
            return;
        }

        var item = ToMediaItem(_request);
        var saved = App.Library.IsSaved(item.Key);
        SaveIcon.Glyph = saved ? "\uE73E" : "\uE728";
        SaveText.Text = saved ? "In Watch Later" : "Watch Later";
        ToolTipService.SetToolTip(SaveButton, saved ? "Remove from Watch Later" : "Add to Watch Later");
    }

    private static MediaItem ToMediaItem(PlaybackRequest request) => new()
    {
        Id = request.TmdbId,
        Kind = request.Kind,
        Title = request.Title,
        PosterPath = request.PosterPath,
        BackdropPath = request.BackdropPath,
        AirDate = request.Year is { } year ? new DateOnly(year, 1, 1) : null,
    };

    private void UpdateUpNext()
    {
        if (_request?.Episodes is not { Count: > 0 } episodes || _request.Kind != MediaKind.Tv)
        {
            UpNextSection.Visibility = Visibility.Collapsed;
            return;
        }

        var index = -1;
        for (var position = 0; position < episodes.Count; position++)
        {
            if (episodes[position].Season == _request.Season && episodes[position].Episode == _request.Episode)
            {
                index = position;
                break;
            }
        }

        var next = index < 0
            ? episodes.Take(4).ToArray()
            : episodes.Skip(index + 1).Take(4).ToArray();
        UpNextList.ItemsSource = next;
        UpNextSection.Visibility = next.Length > 0 ? Visibility.Visible : Visibility.Collapsed;
    }

    private void UpdatePlaybackUi()
    {
        var playback = App.Playback;
        var playing = playback.IsPlaying;
        var loading = playback.IsLoading;
        var busy = playback.IsBusy;

        PlayPauseIcon.Glyph = playing ? "\uE769" : "\uE768";
        CenterPlayIcon.Glyph = playing ? "\uE769" : "\uE768";
        CenterPlay.Visibility = !playing && !busy && playback.Error is null ? Visibility.Visible : Visibility.Collapsed;

        BusyHost.Visibility = busy ? Visibility.Visible : Visibility.Collapsed;
        Busy.IsActive = busy;
        BusyLabel.Text = playback.BusyText;
        BusyLabel.Visibility = playback.BusyText.Length > 0 ? Visibility.Visible : Visibility.Collapsed;
        PlayerElement.Opacity = playback.HasPicture ? 1 : 0;

        SkipSegmentButton.Content = playback.CurrentSkip?.Label;
        SkipSegmentButton.Visibility = playback.CurrentSkip is null ? Visibility.Collapsed : Visibility.Visible;

        var duration = playback.Duration;
        var position = playback.Position;
        _syncingScrubber = true;
        Scrubber.Maximum = Math.Max(1, duration);
        if (!_scrubbing)
        {
            Scrubber.Value = Math.Clamp(position, 0, Scrubber.Maximum);
        }

        _syncingScrubber = false;
        ElapsedText.Text = Format.Time(_scrubbing ? Scrubber.Value : position);
        TotalText.Text = Format.Time(duration);

        _syncingVolume = true;
        VolumeSlider.Value = playback.Volume;
        _syncingVolume = false;
        MuteIcon.Glyph = playback.IsMuted || playback.Volume <= 0 ? "\uE74F" : "\uE767";

        NextButton.Visibility = playback.Current?.NextEpisode is not null && !_small ? Visibility.Visible : Visibility.Collapsed;
        AudioButton.Visibility = _small ? Visibility.Collapsed : Visibility.Visible;

        if (playback.Error is { Length: > 0 } error)
        {
            ShowPlaybackError(error);
            // The way back and the volume stay in reach.
            TransportBar.Visibility = Visibility.Collapsed;
            SetControlsVisible(true);
            CenterPlay.Visibility = Visibility.Collapsed;
            BusyHost.Visibility = Visibility.Collapsed;
        }
        else
        {
            ErrorHost.Visibility = Visibility.Collapsed;
            TransportBar.Visibility = Visibility.Visible;
        }

        if (playback.AutoplayNext is { } next)
        {
            AutoplayCard.Visibility = Visibility.Visible;
            AutoplayTitle.Text = next.DisplayTitle;
            AutoplayCountdown.Text = $"Playing in {playback.AutoplayCountdown} seconds";
        }
        else
        {
            AutoplayCard.Visibility = Visibility.Collapsed;
        }

        if (playback.Error is null)
        {
            if (!playing || loading)
            {
                SetControlsVisible(true);
            }
            else if (_controlsVisible)
            {
                ArmControlsTimer();
            }
        }
    }

    private void ShowPlaybackError(string message)
    {
        ErrorHost.Visibility = Visibility.Visible;
        PlayerError.Show(
            _request?.LocalFilePath is null ? "Can't play this right now" : "Can't play this file",
            message,
            "\uE8B2",
            "Try again",
            () => _ = App.Playback.PlayAsync(_request!, restart: true));
    }

    private void SetControlsVisible(bool visible)
    {
        // A menu lies outside the player, so using one looks like the mouse has left.
        if (!visible && _menuOpen)
        {
            return;
        }

        _controlsVisible = visible;
        Chrome.Opacity = visible ? 1 : 0;
        Chrome.IsHitTestVisible = visible;
        if (visible)
        {
            // Any pointer movement that brings the transport back must bring the pointer
            // back with it.
            SetCursorHidden(false);
            if (App.Playback.IsPlaying)
            {
                ArmControlsTimer();
            }
        }
        else
        {
            DisarmControlsTimer();

            // This only hides it over the film, so the page around it is not affected.
            if (App.Playback.IsPlaying && App.Playback.Error is null)
            {
                SetCursorHidden(true);
            }
        }
    }

    private void SetCursorHidden(bool hidden)
    {
        if (PlayerHost.IsPointerHidden != hidden)
        {
            PlayerHost.IsPointerHidden = hidden;
        }
    }

    private void ArmControlsTimer()
    {
        if (_controlsTimerRunning)
        {
            return;
        }

        _controlsTimerRunning = true;
        _controlsTimer.Start();
    }

    private void DisarmControlsTimer()
    {
        _controlsTimerRunning = false;
        _controlsTimer.Stop();
    }

    private void OnPlayerPointerMoved(object sender, PointerRoutedEventArgs args)
    {
        // Windows also reports a move when only the pointer's shape or the layout changed.
        var point = args.GetCurrentPoint(null).Position;
        if (point == _lastPointer)
        {
            return;
        }

        _lastPointer = point;
        SetControlsVisible(true);

        // Movement keeps the controls up. Without this the timer set when they appeared can
        // fire mid-approach, and the click meant for the scrubber lands on the video instead.
        if (_controlsTimerRunning)
        {
            _controlsTimer.Stop();
            _controlsTimer.Start();
        }
    }

    private void OnPlayerPointerExited(object sender, PointerRoutedEventArgs args)
    {
        SetCursorHidden(false);

        if (App.Playback.IsPlaying && App.Playback.Error is null)
        {
            SetControlsVisible(false);
        }
    }

    /// <summary>Switching away from the app must not leave the pointer invisible when the
    /// listener comes back with the mouse already over the video.</summary>
    private void OnShellActivated(object sender, WindowActivatedEventArgs args)
    {
        if (args.WindowActivationState == WindowActivationState.Deactivated)
        {
            SetCursorHidden(false);
        }
    }

    private void OnPlayerTapped(object sender, TappedRoutedEventArgs args)
    {
        if (IsControlSurface(args.OriginalSource as DependencyObject))
        {
            return;
        }

        _tapToggled = Chrome.Opacity >= 1 || args.PointerDeviceType == PointerDeviceType.Mouse;
        SetControlsVisible(true);
        if (_tapToggled)
        {
            App.Playback.Toggle();
        }
    }

    private void OnPlayerDoubleTapped(object sender, DoubleTappedRoutedEventArgs args)
    {
        if (IsControlSurface(args.OriginalSource as DependencyObject))
        {
            return;
        }

        // The first of the two clicks paused the film. Undo that.
        if (_tapToggled)
        {
            _tapToggled = false;
            App.Playback.Toggle();
        }

        if (_small)
        {
            OnSmallClick(sender, args);
            return;
        }

        ToggleFullScreen();
    }

    /// <summary>Taps on the transport or on any button belong to those controls. Without this
    /// check the tap bubbles to the player and pauses playback while seeking.</summary>
    private bool IsControlSurface(DependencyObject? source) =>
        FindAncestor<Button>(source) is not null ||
        FindAncestor<Slider>(source) is not null ||
        IsWithin(source, TransportBar);

    private void OnPlayPauseClick(object sender, RoutedEventArgs args) => App.Playback.Toggle();

    private void OnCenterPlayClick(object sender, RoutedEventArgs args) => App.Playback.Toggle();

    private void OnSkipBackClick(object sender, RoutedEventArgs args) => App.Playback.Skip(-10);

    private void OnSkipForwardClick(object sender, RoutedEventArgs args) => App.Playback.Skip(10);

    private async void OnNextClick(object sender, RoutedEventArgs args) => await App.Playback.PlayNextAsync();

    private void OnMuteClick(object sender, RoutedEventArgs args) => App.Playback.ToggleMute();

    private void OnScrubberPressed(object sender, PointerRoutedEventArgs args)
    {
        _scrubbing = true;
        ElapsedText.Text = Format.Time(Scrubber.Value);
    }

    private void OnScrubberReleased(object sender, PointerRoutedEventArgs args) => CommitSeek();

    private void OnScrubberCaptureLost(object sender, PointerRoutedEventArgs args) => CommitSeek();

    private void CommitSeek()
    {
        if (!_scrubbing)
        {
            return;
        }

        _scrubbing = false;
        if (!App.Playback.Seek(Scrubber.Value))
        {
            // The source cannot seek (yet): put the thumb back where the film really is.
            Scrubber.Value = Math.Clamp(App.Playback.Position, 0, Scrubber.Maximum);
            ElapsedText.Text = Format.Time(App.Playback.Position);
        }
    }

    private void OnScrubberValueChanged(object sender, RangeBaseValueChangedEventArgs args)
    {
        if (_syncingScrubber)
        {
            return;
        }

        if (_scrubbing)
        {
            ElapsedText.Text = Format.Time(args.NewValue);
        }
    }

    private void OnVolumeChanged(object sender, RangeBaseValueChangedEventArgs args)
    {
        // The slider also reports the value it is created with, which is nobody's choice.
        if (_syncingVolume || !IsLoaded)
        {
            return;
        }

        App.Playback.SetVolume(args.NewValue);
    }

    private static MenuFlyoutItem Choice(string text, bool selected, Action click)
    {
        var item = new MenuFlyoutItem { Text = text, Icon = selected ? new FontIcon { Glyph = "\uE73E" } : null };
        item.Click += (_, _) => click();
        return item;
    }

    private void OnCaptionsMenuOpening(object sender, object args)
    {
        var playback = App.Playback;
        var preferred = App.Settings.Current.PreferredSubtitleLanguage;
        CaptionsMenu.Items.Clear();
        CaptionsMenu.Items.Add(Choice("Off", !playback.SubtitlesOn, () => _ = playback.SelectSubtitleAsync(null)));

        var tracks = playback.Subtitles
            .OrderByDescending(track => track.Selected)
            .ThenByDescending(track => Languages.Same(track.Language, preferred))
            .ToArray();
        foreach (var track in tracks.Take(8))
        {
            CaptionsMenu.Items.Add(Choice(track.Label, track.Selected, () => _ = playback.SelectSubtitleAsync(track.Id)));
        }

        if (tracks.Length > 8)
        {
            var more = new MenuFlyoutSubItem { Text = "More" };
            foreach (var track in tracks.Skip(8))
            {
                more.Items.Add(Choice(track.Label, track.Selected, () => _ = playback.SelectSubtitleAsync(track.Id)));
            }

            CaptionsMenu.Items.Add(more);
        }

        CaptionsMenu.Items.Add(new MenuFlyoutSeparator());
        if (_request is { IsOwnFile: false })
        {
            CaptionsMenu.Items.Add(Choice($"Find {preferred} subtitles", false, () => _ = FindSubtitlesAsync(preferred)));
        }

        CaptionsMenu.Items.Add(Choice("Choose a file", false, () => _ = App.Shell?.PickFileAsync(subtitles: true)));

        var size = new MenuFlyoutSubItem { Text = "Size" };
        foreach (var (label, scale) in new[] { ("Small", 0.75), ("Normal", 1.0), ("Large", 1.35), ("Very large", 1.75) })
        {
            size.Items.Add(Choice(
                label, Math.Abs(App.Settings.Current.SubtitleScale - scale) < 0.05, () => playback.SetSubtitleScale(scale)));
        }

        CaptionsMenu.Items.Add(size);
        if (!playback.SubtitlesOn)
        {
            return;
        }

        var timing = new MenuFlyoutSubItem { Text = "Words out of step?" };
        timing.Items.Add(Choice("Show half a second earlier", false, () => Shift(-0.5)));
        timing.Items.Add(Choice("Show half a second later", false, () => Shift(0.5)));
        if (playback.SubtitleDelay != 0)
        {
            timing.Items.Add(Choice("Back to normal", false, () => Shift(-playback.SubtitleDelay)));
        }

        CaptionsMenu.Items.Add(timing);

        void Shift(double by)
        {
            playback.SetSubtitleDelay(playback.SubtitleDelay + by);
            Flash(playback.SubtitleDelay switch
            {
                0 => "Subtitles back to normal",
                < 0 => $"Subtitles {-playback.SubtitleDelay:0.0} s earlier",
                _ => $"Subtitles {playback.SubtitleDelay:0.0} s later",
            });
        }
    }

    private async Task FindSubtitlesAsync(string language)
    {
        Flash("Looking for subtitles");
        var before = App.Playback.Subtitles.Count;
        await App.Playback.FindSubtitlesAsync(language);
        var found = App.Playback.Subtitles;
        if (found.Count == before)
        {
            Flash($"No more {language} subtitles");
            return;
        }

        // The most downloaded one is first and nearly always right.
        await App.Playback.SelectSubtitleAsync(found[before].Id);
        Flash($"{language} subtitles on");
    }

    private void OnAudioMenuOpening(object sender, object args)
    {
        var playback = App.Playback;
        AudioMenu.Items.Clear();
        var tracks = playback.AudioTracks;
        foreach (var track in tracks)
        {
            // A copy with one unnamed track often still says its language.
            var label = tracks.Count == 1 && track.Language is null && playback.CurrentSource?.AudioLanguage is { } known
                ? known
                : track.Label;
            AudioMenu.Items.Add(Choice(label, track.Selected, () => playback.SelectAudio(track.Id)));
        }

        foreach (var language in playback.OtherAudio)
        {
            var kind = _request?.IsAnime != true ? "" : language == "Japanese" ? " (original)" : " (dub)";
            AudioMenu.Items.Add(Choice(language + kind, false, () =>
            {
                Flash($"Switching to {language}");
                _ = playback.SwitchAudioAsync(language);
            }));
        }

        if (AudioMenu.Items.Count > 0)
        {
            AudioMenu.Items.Add(new MenuFlyoutSeparator());
        }

        var boost = new MenuFlyoutSubItem
        {
            Text = playback.VolumeBoost > 100 ? $"Volume boost ({playback.VolumeBoost}%)" : "Volume boost",
        };
        foreach (var percent in new[] { 100, 125, 150, 200, 250, 300 })
        {
            boost.Items.Add(Choice(percent == 100 ? "Off" : $"{percent}%", playback.VolumeBoost == percent, () =>
            {
                playback.SetVolumeBoost(percent);
                Flash(percent == 100 ? "Volume boost off" : $"Volume boost {percent}%");
            }));
        }

        AudioMenu.Items.Add(boost);
        AudioMenu.Items.Add(Choice("Even out loud and quiet parts", playback.NightMode, () => playback.SetNightMode(!playback.NightMode)));
    }

    private void OnSourcesMenuOpening(object sender, object args)
    {
        var playback = App.Playback;
        SourcesMenu.Items.Clear();

        if (playback.Qualities is { Count: > 0 } heights)
        {
            var quality = new MenuFlyoutSubItem { Text = "Quality" };
            var now = playback.CurrentSource?.Height is > 0 and var known ? known : playback.PictureHeight;
            quality.Items.Add(Choice(
                playback.ChosenQuality is null && now > 0 ? $"Automatic ({StreamQuality.Label(now)})" : "Automatic",
                playback.ChosenQuality is null,
                () => _ = playback.SetQualityAsync(null)));
            foreach (var height in heights)
            {
                quality.Items.Add(Choice(
                    StreamQuality.Label(height), playback.ChosenQuality == height, () => _ = playback.SetQualityAsync(height)));
            }

            SourcesMenu.Items.Add(quality);
        }

        var speed = new MenuFlyoutSubItem { Text = "Speed" };
        foreach (var value in new[] { 0.5, 0.75, 1, 1.25, 1.5, 2 })
        {
            speed.Items.Add(Choice(value == 1 ? "Normal" : $"{value}x", playback.Speed == value, () => playback.SetSpeed(value)));
        }

        SourcesMenu.Items.Add(speed);

        var sleep = new MenuFlyoutSubItem { Text = "Sleep timer" };
        sleep.Items.Add(Choice("Off", playback.SleepAt is null && !playback.SleepAfterThis, () => playback.SetSleep(null)));
        foreach (var minutes in new[] { 15, 30, 60, 90 })
        {
            sleep.Items.Add(Choice($"In {minutes} minutes", false, () =>
            {
                playback.SetSleep(TimeSpan.FromMinutes(minutes));
                Flash($"Pausing in {minutes} minutes");
            }));
        }

        sleep.Items.Add(Choice(
            _request?.Kind == MediaKind.Tv ? "After this episode" : "After this film",
            playback.SleepAfterThis,
            () => playback.SetSleep(null, afterThis: true)));
        SourcesMenu.Items.Add(sleep);

        SourcesMenu.Items.Add(new MenuFlyoutSeparator());
        SourcesMenu.Items.Add(Choice("Fill the screen", playback.FillScreen, () => playback.SetFillScreen(!playback.FillScreen)));
        if (playback.HasPicture)
        {
            SourcesMenu.Items.Add(Choice("Save this picture", false, () =>
            {
                playback.TakeScreenshot();
                Flash("Saved to Pictures");
            }));
        }

        if (_request?.LocalFilePath is null)
        {
            SourcesMenu.Items.Add(new MenuFlyoutSeparator());
            SourcesMenu.Items.Add(Choice("Something wrong? Try another version", false, () => _ = playback.TryAnotherVersionAsync()));
        }
    }

    private void Flash(string text)
    {
        FlashText.Text = text;
        FlashHost.Opacity = 1;
        _flashTimer.Stop();
        _flashTimer.Start();
    }

    /// <summary>The keys every video player has. Returns whether the key was used.</summary>
    public bool HandleKey(Windows.System.VirtualKey key)
    {
        var playback = App.Playback;
        switch (key)
        {
            case Windows.System.VirtualKey.Space:
            case Windows.System.VirtualKey.K:
                playback.Toggle();
                return true;
            case Windows.System.VirtualKey.Left:
                playback.Skip(-10);
                Flash("10 seconds back");
                return true;
            case Windows.System.VirtualKey.Right:
                playback.Skip(10);
                Flash("10 seconds ahead");
                return true;
            case Windows.System.VirtualKey.Up:
            case Windows.System.VirtualKey.Down:
                playback.SetVolume(playback.Volume + (key == Windows.System.VirtualKey.Up ? 5 : -5));
                Flash($"Volume {playback.Volume:0}%");
                return true;
            case Windows.System.VirtualKey.N when playback.Current?.NextEpisode is not null:
                _ = playback.PlayNextAsync();
                return true;
            case Windows.System.VirtualKey.S when playback.CurrentSkip is not null:
                playback.SkipSegment();
                return true;
            case Windows.System.VirtualKey.P:
                OnSmallClick(this, new RoutedEventArgs());
                return true;
            default:
                return false;
        }
    }

    private void OnSkipSegmentClick(object sender, RoutedEventArgs args) => App.Playback.SkipSegment();

    private void OnSmallClick(object sender, RoutedEventArgs args)
    {
        if (App.Shell is not { } shell)
        {
            return;
        }

        if (_fullScreen)
        {
            ToggleFullScreen();
        }

        if (!_small)
        {
            _theaterBeforeFullScreen = _theater;
        }

        shell.ToggleSmall();
        _small = shell.IsSmall;
        SetTheater(_small || _theaterBeforeFullScreen);
        Scroller.VerticalScrollBarVisibility = _small ? ScrollBarVisibility.Disabled : ScrollBarVisibility.Auto;
        SmallButtonIcon.Glyph = _small ? "\uE740" : "\uE944";
        ToolTipService.SetToolTip(SmallButton, _small ? "Back to the full window (P)" : "Small window on top (P)");
        ApplyChromeLayout(ActualWidth);
        UpdatePlayerHeight();
        UpdatePlaybackUi();
    }

    private void OnTheaterClick(object sender, RoutedEventArgs args)
    {
        if (!_fullScreen)
        {
            SetTheater(!_theater);
        }
    }

    private void SetTheater(bool enabled)
    {
        _theater = enabled;
        DetailsPanel.Visibility = enabled ? Visibility.Collapsed : Visibility.Visible;
        // The theater button's "on" glyph is the windowed arrow, so it never reads the same as
        // the full-screen button next to it.
        TheaterIcon.Glyph = enabled ? "\uE73F" : "\uE9A6";
        UpdatePlayerHeight();
    }

    public void ToggleFullScreen()
    {
        if (App.Shell is not { } shell)
        {
            return;
        }

        if (shell.IsFullScreen)
        {
            shell.ToggleFullScreen();
            _fullScreen = false;
            SetTheater(_theaterBeforeFullScreen);
            Scroller.VerticalScrollBarVisibility = ScrollBarVisibility.Auto;
        }
        else
        {
            // The small window goes first: it leaves full screen when _fullScreen is set, so
            // setting that before this made the two call each other until the app crashed.
            if (_small)
            {
                OnSmallClick(this, new RoutedEventArgs());
            }

            _theaterBeforeFullScreen = _theater;
            _fullScreen = true;
            shell.ToggleFullScreen();
            SetTheater(true);
            // A scrollbar over the film would give away the window frame.
            Scroller.VerticalScrollBarVisibility = ScrollBarVisibility.Disabled;
        }

        UpdateFullScreenButton();
        ApplyChromeLayout(ActualWidth);
        UpdatePlayerHeight();
    }

    /// <summary>The full-screen button promises the next click and shows it: whether it enters
    /// or leaves, the glyph and the label both change, so two look-alike buttons never appear.</summary>
    private void UpdateFullScreenButton()
    {
        FullScreenIcon.Glyph = _fullScreen ? "\uE73F" : "\uE740";
        var label = _fullScreen ? "Exit full screen" : "Full screen";
        ToolTipService.SetToolTip(FullScreenButton, $"{label} (F)");
        AutomationProperties.SetName(FullScreenButton, label);
    }

    private void OnFullScreenClick(object sender, RoutedEventArgs args) => ToggleFullScreen();

    private void OnBackClick(object sender, RoutedEventArgs args)
    {
        if (App.Shell?.IsFullScreen == true)
        {
            ToggleFullScreen();
            return;
        }

        if (Frame.CanGoBack)
        {
            Frame.GoBack();
        }
    }

    private void OnPageSizeChanged(object sender, SizeChangedEventArgs args)
    {
        UpdatePlayerHeight();
        ApplyChromeLayout(args.NewSize.Width);
    }

    /// <summary>Under a narrow window the player keeps Play, the scrubber and the source picker;
    /// the volume slider, the source label and the secondary buttons step aside in that order.</summary>
    private void ApplyChromeLayout(double width)
    {
        if (width <= 0)
        {
            return;
        }

        var narrow = width < 720;
        var tight = width < 560;

        VolumeSlider.Visibility = narrow ? Visibility.Collapsed : Visibility.Visible;
        MuteButton.Visibility = tight ? Visibility.Collapsed : Visibility.Visible;
        // Full screen has its own toggle; theater mode would only add a second exit button.
        TheaterButton.Visibility = (_fullScreen || tight) ? Visibility.Collapsed : Visibility.Visible;
        var full = _small ? Visibility.Collapsed : Visibility.Visible;
        CaptionsButton.Visibility = full;
        SourcesButton.Visibility = full;
        FullScreenButton.Visibility = full;
        PlayerBackButton.Visibility = full;
        PlayerTitle.Visibility = full;
        PlayerEpisode.Opacity = _small ? 0 : 1;
        SkipSegmentButton.Margin = _small ? new Thickness(0, 0, 12, 84) : new Thickness(0, 0, 24, 112);

        AutoplayCard.Width = Math.Max(240, Math.Min(320, width - 32));
        SaveText.Visibility = tight ? Visibility.Collapsed : Visibility.Visible;

        DetailsPanel.Margin = narrow ? new Thickness(20, 16, 20, 32) : new Thickness(36, 18, 36, 40);

        var stacked = width < 760;
        DetailsActionsColumn.Width = stacked ? new GridLength(0) : GridLength.Auto;
        Grid.SetColumn(DetailsActions, stacked ? 0 : 1);
        Grid.SetRow(DetailsActions, stacked ? 1 : 0);
        DetailsActions.Margin = stacked ? new Thickness(0, 12, 0, 0) : new Thickness(0);
    }

    private void UpdatePlayerHeight()
    {
        if (ActualWidth <= 0)
        {
            return;
        }

        if (_fullScreen || _small)
        {
            // Fill the window edge to edge: the app chrome above is gone, so no gap is left
            // for it.
            PlayerHost.Height = Math.Max(120, ActualHeight);
            return;
        }

        PlayerHost.Height = _theater
            ? Math.Max(280, ActualHeight - 8)
            : Math.Clamp(ActualWidth * 9 / 16, 280, 700);
    }

    private void OnSaveClick(object sender, RoutedEventArgs args)
    {
        if (_request is null)
        {
            return;
        }

        var item = ToMediaItem(_request);
        var saved = App.Library.ToggleSaved(item);
        UpdateSaveButton();
        App.Shell?.Note(saved
            ? $"Added \u201C{_request.Title}\u201D to Watch Later."
            : $"Removed \u201C{_request.Title}\u201D from Watch Later.");
    }

    private void OnDownloadClick(object sender, RoutedEventArgs args)
    {
        if (_request is null)
        {
            return;
        }

        App.Downloads.Enqueue(new DownloadRequest(
            _request.Identity,
            _request.Title,
            _request.EpisodeTitle,
            _request.PosterPath,
            _request.BackdropPath));
        App.Shell?.Note($"Downloading {_request.DisplayTitle}. It will be in Downloads when it is ready.");
    }

    private void OnGoToTitleClick(object sender, RoutedEventArgs args)
    {
        if (_request is not null)
        {
            Navigator.OpenMedia(ToMediaItem(_request));
        }
    }

    private async void OnUpNextClick(object sender, ItemClickEventArgs args)
    {
        if (args.ClickedItem is not PlayableEpisode episode)
        {
            return;
        }

        var current = App.Playback.Current ?? _request;
        if (current is null)
        {
            return;
        }

        var next = current.ForEpisode(episode);
        _request = next;
        // Playing the next episode must not drop the film back to a windowed layout.
        if (!_fullScreen)
        {
            SetTheater(false);
        }
        await App.Playback.PlayAsync(next);
        UpdateRequestUi();
    }

    private void OnAutoplayNowClick(object sender, RoutedEventArgs args)
    {
        App.Playback.CancelAutoplay();
        _ = App.Playback.PlayNextAsync();
    }

    private void OnAutoplayCancelClick(object sender, RoutedEventArgs args) => App.Playback.CancelAutoplay();

    private void OnSkipBackAccelerator(KeyboardAccelerator sender, KeyboardAcceleratorInvokedEventArgs args)
    {
        App.Playback.Skip(-10);
        args.Handled = true;
    }

    private void OnSkipForwardAccelerator(KeyboardAccelerator sender, KeyboardAcceleratorInvokedEventArgs args)
    {
        App.Playback.Skip(10);
        args.Handled = true;
    }

    private void OnMuteAccelerator(KeyboardAccelerator sender, KeyboardAcceleratorInvokedEventArgs args)
    {
        App.Playback.ToggleMute();
        args.Handled = true;
    }

    private void OnCaptionsAccelerator(KeyboardAccelerator sender, KeyboardAcceleratorInvokedEventArgs args)
    {
        CaptionsButton.Flyout?.ShowAt(CaptionsButton);
        args.Handled = true;
    }

    private void OnFullScreenAccelerator(KeyboardAccelerator sender, KeyboardAcceleratorInvokedEventArgs args)
    {
        ToggleFullScreen();
        args.Handled = true;
    }

    private void OnTheaterAccelerator(KeyboardAccelerator sender, KeyboardAcceleratorInvokedEventArgs args)
    {
        if (!_fullScreen)
        {
            SetTheater(!_theater);
        }
        args.Handled = true;
    }

    private void OnEscapeAccelerator(KeyboardAccelerator sender, KeyboardAcceleratorInvokedEventArgs args)
    {
        if (App.Shell?.IsFullScreen == true)
        {
            ToggleFullScreen();
            args.Handled = true;
            return;
        }

        if (_small)
        {
            OnSmallClick(this, new RoutedEventArgs());
            args.Handled = true;
            return;
        }

        if (_theater)
        {
            SetTheater(false);
            args.Handled = true;
            return;
        }

        if (Frame.CanGoBack)
        {
            Frame.GoBack();
            args.Handled = true;
        }
    }

    private static T? FindAncestor<T>(DependencyObject? node) where T : class
    {
        while (node is not null)
        {
            if (node is T match)
            {
                return match;
            }

            node = VisualTreeHelper.GetParent(node);
        }

        return null;
    }

    private static bool IsWithin(DependencyObject? node, DependencyObject container)
    {
        while (node is not null)
        {
            if (ReferenceEquals(node, container))
            {
                return true;
            }

            node = VisualTreeHelper.GetParent(node);
        }

        return false;
    }
}

