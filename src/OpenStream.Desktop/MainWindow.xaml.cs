using System;
using System.Collections.Generic;
using System.Linq;
using System.Threading;
using System.Threading.Tasks;
using Microsoft.UI;
using Microsoft.UI.Dispatching;
using Microsoft.UI.Input;
using Microsoft.UI.Windowing;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Controls.Primitives;
using Microsoft.UI.Xaml.Input;
using Microsoft.UI.Xaml.Media;
using Microsoft.UI.Xaml.Navigation;
using OpenStream.Core.Models;
using OpenStream.Core.Services;
using OpenStream.Helpers;
using OpenStream.Pages;
using OpenStream.Playback;
using Windows.Graphics;

namespace OpenStream;

public sealed partial class MainWindow : Window
{
    /// <summary>The title bar is the standard Windows height and its caption buttons are drawn
    /// by Windows, so this is the floor rather than something to grow.</summary>
    private const double TitleBarMinScale = 0.8;

    /// <summary>The strip NavigationView keeps when the pane is closed to icons.</summary>
    private const double CompactPaneWidth = 52;

    /// <summary>Below this window width the pane starts closed, so content keeps its room.</summary>
    private const double WidePaneBreakpoint = 1000;

    /// <summary>Below this the title bar stops showing a search field: there is no room to
    /// make it worth the click.</summary>
    private const double SearchFloor = 190;

    private readonly DispatcherQueueTimer _suggestTimer;
    private readonly DispatcherQueueTimer _statusTimer;
    private readonly DispatcherQueueTimer _placementTimer;
    private readonly WindowPlacementState _placement;
    private CancellationTokenSource? _suggestCancellation;
    private bool _syncingScrubber;
    // True until the saved volume is on the slider, which first reports its own starting value.
    private bool _syncingVolume = true;
    private bool _miniScrubbing;
    private bool _closing;
    private bool _placementRestored;
    private bool _paneHidden;
    private bool _paneOpenBeforeFullScreen;
    private bool _paneInitialized;
    private bool _wasWidePane = true;
    private bool _titleRegionsQueued;
    private double _titleScale = 1;
    private string? _currentTag;
    private readonly TaskbarProgress _taskbar;
    private RectInt32 _boundsBeforeSmall;
    private bool _maximizedBeforeSmall;

    public MainWindow()
    {
        InitializeComponent();
        // A Slider handles its own pointer events, so XAML-wired handlers never run. Without
        // these the mini thumb moves but the player is never asked to seek.
        MiniScrubber.AddHandler(UIElement.PointerPressedEvent, new PointerEventHandler(OnMiniScrubberPressed), true);
        MiniScrubber.AddHandler(UIElement.PointerReleasedEvent, new PointerEventHandler(OnMiniScrubberReleased), true);
        MiniScrubber.AddHandler(UIElement.PointerCaptureLostEvent, new PointerEventHandler(OnMiniScrubberCaptureLost), true);
        Title = "OpenStream";
        SystemBackdrop = new MicaBackdrop();
        AppWindow.SetIcon(System.IO.Path.Combine(AppContext.BaseDirectory, "Assets", "icon.ico"));

        _placement = WindowPlacement.Load();
        _paneHidden = _placement.SidebarHidden;
        WindowPlacement.Apply(AppWindow, _placement);
        var handle = WinRT.Interop.WindowNative.GetWindowHandle(this);
        WindowSizing.Apply(handle, 720, 520);
        App.Playback.UseWindow(handle);
        _taskbar = new TaskbarProgress(handle);
        App.Downloads.Changed += () => DispatcherQueue.TryEnqueue(UpdateTaskbar);
        App.Downloads.Finished += entry => DispatcherQueue.TryEnqueue(() => Note(
            entry.State == DownloadState.Completed
                ? $"\u201C{entry.Title}\u201D is ready to watch offline."
                : $"\u201C{entry.Title}\u201D didn't download. {entry.Error}",
            entry.State == DownloadState.Completed ? InfoBarSeverity.Success : InfoBarSeverity.Warning));
        if (_placement.Maximized)
        {
            DispatcherQueue.TryEnqueue(() => (AppWindow.Presenter as OverlappedPresenter)?.Maximize());
        }

        ExtendsContentIntoTitleBar = true;
        SetTitleBar(AppTitleBar);
        AppWindow.TitleBar.PreferredHeightOption = TitleBarHeightOption.Standard;
        PaintCaptionButtons();
        AppTitleBar.SizeChanged += OnTitleBarPartsChanged;
        Root.SizeChanged += OnRootSizeChanged;
        Root.ActualThemeChanged += (_, _) => PaintCaptionButtons();
        Activated += OnActivated;

        _suggestTimer = DispatcherQueue.CreateTimer();
        _suggestTimer.Interval = TimeSpan.FromMilliseconds(280);
        _suggestTimer.IsRepeating = false;
        _suggestTimer.Tick += (_, _) => _ = LoadSuggestionsAsync(TitleSearch.Text);

        _statusTimer = DispatcherQueue.CreateTimer();
        _statusTimer.Interval = TimeSpan.FromSeconds(7);
        _statusTimer.IsRepeating = false;
        _statusTimer.Tick += (_, _) => StatusRibbon.IsOpen = false;

        _placementTimer = DispatcherQueue.CreateTimer();
        _placementTimer.Interval = TimeSpan.FromMilliseconds(600);
        _placementTimer.IsRepeating = false;
        _placementTimer.Tick += (_, _) => SavePlacement();

        AppWindow.Changed += (_, args) =>
        {
            if (args.DidSizeChange || args.DidPositionChange)
            {
                _placementTimer.Stop();
                _placementTimer.Start();
            }
        };

        App.Settings.Changed += _ => DispatcherQueue.TryEnqueue(() =>
        {
            ShellChrome.ApplyTheme();
            PaintCaptionButtons();
        });

        App.Playback.CurrentChanged += OnPlaybackChanged;
        App.Playback.StateChanged += OnPlaybackChanged;
        App.Playback.PositionChanged += OnPlaybackChanged;
        App.Playback.AutoplayChanged += OnPlaybackChanged;

        _syncingVolume = true;
        MiniVolume.Value = App.Settings.Current.Volume;
        _syncingVolume = false;

        ContentFrame.Navigated += OnContentNavigated;
        ApplyPaneState();
        NavigateTo(StartPageType(), null, StartPageTag());
        RefreshNowPlaying();

        Closed += OnClosed;
    }

    public void NavigateTo(Type page, object? parameter = null, string? tag = null)
    {
        if (ContentFrame.CurrentSourcePageType == page && parameter is null && tag == _currentTag)
        {
            return;
        }

        if (page == typeof(SearchPage))
        {
            SearchResultsItem.Visibility = Visibility.Visible;
        }

        ContentFrame.Navigate(page, parameter);
        if (tag is not null)
        {
            _currentTag = tag;
        }

        SelectNavForPage(page, tag);
    }

    public void Note(string message, InfoBarSeverity severity = InfoBarSeverity.Informational, string? title = null)
    {
        StatusRibbon.Title = title ?? "";
        StatusRibbon.Message = message;
        StatusRibbon.Severity = severity;
        StatusRibbon.IsOpen = true;
        _statusTimer.Stop();
        _statusTimer.Start();
    }

    public void ClearNote() => StatusRibbon.IsOpen = false;

    public bool IsFullScreen { get; private set; }

    /// <summary>The film in a small window that stays above every other one.</summary>
    public bool IsSmall { get; private set; }

    private bool IsImmersive => IsFullScreen || IsSmall;

    public void ToggleSmall()
    {
        if (IsSmall)
        {
            AppWindow.SetPresenter(AppWindowPresenterKind.Overlapped);
            IsSmall = false;
            WindowSizing.Relaxed = false;
            SmallDragStrip.Visibility = Visibility.Collapsed;
            SetTitleBar(AppTitleBar);
            AppWindow.MoveAndResize(_boundsBeforeSmall);
            if (_maximizedBeforeSmall)
            {
                (AppWindow.Presenter as OverlappedPresenter)?.Maximize();
            }

            ShowChrome();
            return;
        }

        if (IsFullScreen)
        {
            ExitFullScreen();
        }

        _maximizedBeforeSmall = AppWindow.Presenter is OverlappedPresenter { State: OverlappedPresenterState.Maximized };
        if (_maximizedBeforeSmall)
        {
            (AppWindow.Presenter as OverlappedPresenter)?.Restore();
        }

        _boundsBeforeSmall = new RectInt32(AppWindow.Position.X, AppWindow.Position.Y, AppWindow.Size.Width, AppWindow.Size.Height);
        IsSmall = true;
        HideChrome();
        WindowSizing.Relaxed = true;
        SmallDragStrip.Visibility = Visibility.Visible;
        SetTitleBar(SmallDragStrip);
        AppWindow.SetPresenter(AppWindowPresenterKind.CompactOverlay);

        var scale = Root.XamlRoot?.RasterizationScale ?? 1;
        var area = DisplayArea.GetFromWindowId(AppWindow.Id, DisplayAreaFallback.Nearest).WorkArea;
        var (width, height) = ((int)(480 * scale), (int)(270 * scale));
        var margin = (int)(20 * scale);
        AppWindow.MoveAndResize(new RectInt32(
            area.X + area.Width - width - margin, area.Y + area.Height - height - margin, width, height));
    }

    /// <summary>Full screen is the whole window, so the app's own chrome (title bar, sidebar,
    /// mini player) steps out of the way and comes back exactly as it was. Only the window
    /// presenter changes beyond that: the watch page itself fills the space.</summary>
    public void ToggleFullScreen()
    {
        if (IsFullScreen)
        {
            ExitFullScreen();
        }
        else
        {
            EnterFullScreen();
        }
    }

    private void EnterFullScreen()
    {
        if (IsSmall)
        {
            ToggleSmall();
        }

        IsFullScreen = true;

        // Hide before the presenter switch so the reflow is never visible.
        HideChrome();
        AppWindow.SetPresenter(AppWindowPresenterKind.FullScreen);
    }

    private void HideChrome()
    {
        _paneOpenBeforeFullScreen = Nav.IsPaneOpen;
        AppTitleBar.Visibility = Visibility.Collapsed;
        Root.RowDefinitions[0].Height = new GridLength(0);
        Nav.IsPaneVisible = false;
        Nav.IsPaneToggleButtonVisible = false;
        StatusRibbon.IsOpen = false;
        UpdatePlayerBar();
    }

    private void ExitFullScreen()
    {
        AppWindow.SetPresenter(AppWindowPresenterKind.Overlapped);
        IsFullScreen = false;
        ShowChrome();
    }

    private void ShowChrome()
    {
        Root.RowDefinitions[0].Height = new GridLength(32);
        AppTitleBar.Visibility = Visibility.Visible;
        ApplyPaneState();
        if (!_paneHidden)
        {
            Nav.IsPaneOpen = _paneOpenBeforeFullScreen;
        }

        UpdatePlayerBar();
    }

    private void OnContentNavigated(object sender, NavigationEventArgs args)
    {
        BackButton.IsEnabled = ContentFrame.CanGoBack;

        // A page change must never reopen a pane the listener closed. In a narrow window an
        // open pane squeezes the page, and navigating has finished with it.
        if (!IsImmersive && !_paneHidden && !IsWidePane() && Nav.IsPaneOpen)
        {
            Nav.IsPaneOpen = false;
        }

        UpdateSidebarButton();

        _currentTag = TagForPage(ContentFrame.CurrentSourcePageType) ?? _currentTag;
        SelectNavForPage(ContentFrame.CurrentSourcePageType, _currentTag);
        UpdatePlayerBar();
    }

    private void SelectNavForPage(Type? page, string? tag)
    {
        if (page == typeof(SettingsPage))
        {
            Nav.SelectedItem = Nav.SettingsItem;
            return;
        }

        if (page == typeof(DetailsPage) || page == typeof(WatchPage) || page == typeof(PersonPage))
        {
            return;
        }

        var wanted = tag ?? TagForPage(page);
        if (wanted is null)
        {
            return;
        }

        foreach (var item in Nav.MenuItems.OfType<NavigationViewItem>())
        {
            if (string.Equals(item.Tag as string, wanted, StringComparison.OrdinalIgnoreCase))
            {
                Nav.SelectedItem = item;
                return;
            }
        }
    }

    private static string? TagForPage(Type? page)
    {
        if (page == typeof(HomePage)) return "home";
        if (page == typeof(BrowsePage)) return "browse";
        if (page == typeof(SearchPage)) return "search";
        if (page == typeof(SavedPage)) return "saved";
        if (page == typeof(CalendarPage)) return "calendar";
        if (page == typeof(HistoryPage)) return "history";
        if (page == typeof(DownloadsPage)) return "downloads";
        if (page == typeof(SettingsPage)) return "settings";
        return null;
    }

    private Type StartPageType() => App.Settings.Current.StartPage switch
    {
        "Browse" => typeof(BrowsePage),
        "Search" => typeof(SearchPage),
        "Watch Later" => typeof(SavedPage),
        "Calendar" => typeof(CalendarPage),
        "History" => typeof(HistoryPage),
        "Downloads" => typeof(DownloadsPage),
        "Settings" => typeof(SettingsPage),
        _ => typeof(HomePage),
    };

    private string StartPageTag() => App.Settings.Current.StartPage switch
    {
        "Browse" => "browse",
        "Search" => "search",
        "Watch Later" => "saved",
        "Calendar" => "calendar",
        "History" => "history",
        "Downloads" => "downloads",
        "Settings" => "settings",
        _ => "home",
    };

    private void OnNavItemInvoked(NavigationView sender, NavigationViewItemInvokedEventArgs args)
    {
        if (args.IsSettingsInvoked)
        {
            NavigateTo(typeof(SettingsPage), null, "settings");
            return;
        }

        var tag = args.InvokedItemContainer?.Tag as string;
        switch (tag)
        {
            case "home":
                NavigateTo(typeof(HomePage), null, "home");
                break;
            case "browse":
                NavigateTo(typeof(BrowsePage), null, "browse");
                break;
            case "search":
                NavigateTo(typeof(SearchPage), TitleSearch.Text, "search");
                break;
            case "saved":
                NavigateTo(typeof(SavedPage), null, "saved");
                break;
            case "calendar":
                NavigateTo(typeof(CalendarPage), null, "calendar");
                break;
            case "history":
                NavigateTo(typeof(HistoryPage), null, "history");
                break;
            case "downloads":
                NavigateTo(typeof(DownloadsPage), null, "downloads");
                break;
            case "now-playing":
                OpenNowPlaying();
                break;
        }
    }

    private void OnBackClick(object sender, RoutedEventArgs args) => GoBack();

    private void GoBack()
    {
        if (ContentFrame.CanGoBack)
        {
            ContentFrame.GoBack();
        }
    }

    private void OnBackInvoked(KeyboardAccelerator sender, KeyboardAcceleratorInvokedEventArgs args)
    {
        GoBack();
        args.Handled = true;
    }

    private void OnSidebarClick(object sender, RoutedEventArgs args) => ToggleSidebar();

    private void ToggleSidebar()
    {
        // Nothing to show or hide while the film has the whole window.
        if (IsImmersive)
        {
            return;
        }

        if (_paneHidden)
        {
            _paneHidden = false;
            // No display-mode switch is involved now, so the pane can simply come back the way
            // it was before it was hidden.
            _paneInitialized = false;
            ApplyPaneState();
            SavePlacement();
            return;
        }

        if (!IsWidePane())
        {
            // Narrow: the pane squeezes the page instead of removing the icon strip the
            // listener navigates with, so the button just opens and closes it.
            Nav.IsPaneOpen = !Nav.IsPaneOpen;
            UpdateSidebarButton();
            return;
        }

        _paneHidden = true;
        ApplyPaneState();
        SavePlacement();
    }

    private bool IsWidePane() => Root.ActualWidth <= 0 || Root.ActualWidth >= WidePaneBreakpoint;

    /// <summary>The pane as the window's width and the listener's choice allow it. Hidden, it
    /// takes no room at all instead of leaving the compact strip behind; shown, it opens wide
    /// only when there is room for the page beside it. Once the listener has chosen, only a
    /// breakpoint crossing changes the pane: navigation leaves it alone. The display mode
    /// stays Left throughout: switching to Minimal to hide the pane leaves its items measured
    /// at the compact width after it comes back.</summary>
    private void ApplyPaneState()
    {
        if (Nav is null)
        {
            return;
        }

        // While the window is full screen the pane is hidden on purpose; the size change that
        // comes with it must not undo that, and the saved state is restored on the way out.
        if (IsImmersive)
        {
            return;
        }

        if (Nav.PaneDisplayMode != NavigationViewPaneDisplayMode.Left)
        {
            Nav.PaneDisplayMode = NavigationViewPaneDisplayMode.Left;
        }

        var wide = IsWidePane();

        Nav.IsPaneVisible = !_paneHidden;
        Nav.CompactPaneLength = CompactPaneWidth;
        Nav.IsPaneToggleButtonVisible = !_paneHidden;

        if (_paneHidden)
        {
            Nav.IsPaneOpen = false;
        }
        else if (!_paneInitialized || wide != _wasWidePane)
        {
            // Startup, showing the pane again and breakpoint crossings use the remembered
            // choice; every other call keeps whatever the listener left the pane at.
            Nav.IsPaneOpen = wide && _placement.SidebarOpen;
            _paneInitialized = true;
        }

        _wasWidePane = wide;
        UpdateSidebarButton();
    }

    private void UpdateSidebarButton()
    {
        // The label promises the next click: a narrow window opens or closes the overlay,
        // a wide one removes or restores the whole strip.
        var showNext = _paneHidden || (!IsWidePane() && !Nav.IsPaneOpen);
        SidebarIcon.Glyph = showNext ? "\uE8A0" : "\uE89F";
        var label = showNext ? "Show sidebar" : "Hide sidebar";
        ToolTipService.SetToolTip(SidebarButton, $"{label} (Ctrl+B)");
        AutomationProperties.SetName(SidebarButton, label);
    }

    private void OnRootSizeChanged(object sender, SizeChangedEventArgs args)
    {
        ApplyPaneState();
        ApplyTitleBarScale();
    }

    private void OnSidebarInvoked(KeyboardAccelerator sender, KeyboardAcceleratorInvokedEventArgs args)
    {
        ToggleSidebar();
        args.Handled = true;
    }

    private void OnNavPaneOpened(NavigationView sender, object args) => OnPaneSettled();

    private void OnNavPaneClosed(NavigationView sender, object args) => OnPaneSettled();

    /// <summary>Remembers the pane for the next start, but only when it was the viewer's choice:
    /// a narrow window, full screen and hiding the pane all close it too. These events arrive
    /// after an animation, so the pane is read as it is now, and not between a resize and
    /// <see cref="ApplyPaneState"/>.</summary>
    private void OnPaneSettled()
    {
        UpdateSidebarButton();
        if (_closing || IsImmersive || _paneHidden || !IsWidePane() || !_wasWidePane ||
            _placement.SidebarOpen == Nav.IsPaneOpen)
        {
            return;
        }

        _placement.SidebarOpen = Nav.IsPaneOpen;
        SavePlacement();
    }

    private void OnHomeInvoked(KeyboardAccelerator sender, KeyboardAcceleratorInvokedEventArgs args)
    {
        NavigateTo(typeof(HomePage), null, "home");
        args.Handled = true;
    }

    private void OnFindInvoked(KeyboardAccelerator sender, KeyboardAcceleratorInvokedEventArgs args)
    {
        TitleSearch.Focus(FocusState.Keyboard);
        args.Handled = true;
    }

    private async void OnRefreshInvoked(KeyboardAccelerator sender, KeyboardAcceleratorInvokedEventArgs args)
    {
        args.Handled = true;
        await RefreshCurrentPageAsync();
    }

    private async Task RefreshCurrentPageAsync()
    {
        if (ContentFrame.Content is IRefreshable refreshable)
        {
            await refreshable.RefreshAsync();
        }
    }

    private void OnSpaceInvoked(KeyboardAccelerator sender, KeyboardAcceleratorInvokedEventArgs args)
    {
        var focused = FocusManager.GetFocusedElement(Root.XamlRoot);
        if (ContentFrame.Content is WatchPage || focused is TextBox or PasswordBox or AutoSuggestBox or RichEditBox or ComboBox or Button or ToggleButton or CheckBox or RadioButton or Slider)
        {
            return;
        }

        if (App.Playback.Current is not null)
        {
            App.Playback.Toggle();
            args.Handled = true;
        }
    }

    private void OnFullScreenInvoked(KeyboardAccelerator sender, KeyboardAcceleratorInvokedEventArgs args)
    {
        if (ContentFrame.Content is WatchPage watch)
        {
            watch.ToggleFullScreen();
            args.Handled = true;
        }
    }

    /// <summary>While a film is on the page, the arrow keys and Space belong to it, whichever
    /// button was clicked last.</summary>
    private void OnPreviewKeyDown(object sender, KeyRoutedEventArgs args)
    {
        if (ContentFrame.Content is WatchPage watch &&
            FocusManager.GetFocusedElement(Root.XamlRoot) is not (TextBox or PasswordBox or RichEditBox or ComboBox))
        {
            args.Handled = watch.HandleKey(args.Key);
        }
    }

    // Files ------------------------------------------------------------------

    private static readonly string[] VideoTypes =
        [".mkv", ".mp4", ".m4v", ".avi", ".mov", ".webm", ".ts", ".m2ts", ".wmv", ".flv", ".mpg", ".mpeg"];

    private static readonly string[] SubtitleTypes = [".srt", ".vtt", ".ass", ".ssa"];

    /// <summary>Plays the first video among some paths, or adds a subtitle to the film playing.</summary>
    public void OpenFiles(IEnumerable<string> paths)
    {
        foreach (var path in paths.Where(System.IO.File.Exists).Select(System.IO.Path.GetFullPath))
        {
            var type = System.IO.Path.GetExtension(path).ToLowerInvariant();
            if (VideoTypes.Contains(type))
            {
                var request = PlaybackRequest.FromFile(path);
                if (ContentFrame.Content is WatchPage)
                {
                    _ = App.Playback.PlayAsync(request);
                }
                else
                {
                    Navigator.OpenWatch(request);
                }

                return;
            }

            if (SubtitleTypes.Contains(type) && App.Playback.HasPicture)
            {
                App.Playback.AddSubtitleFile(path);
                Note("Subtitles added.");
                return;
            }
        }
    }

    public async Task PickFileAsync(bool subtitles = false)
    {
        var picker = new Windows.Storage.Pickers.FileOpenPicker();
        WinRT.Interop.InitializeWithWindow.Initialize(picker, WinRT.Interop.WindowNative.GetWindowHandle(this));
        foreach (var type in subtitles ? SubtitleTypes : VideoTypes)
        {
            picker.FileTypeFilter.Add(type);
        }

        if (await picker.PickSingleFileAsync() is { } file)
        {
            OpenFiles([file.Path]);
        }
    }

    private async void OnOpenFileInvoked(KeyboardAccelerator sender, KeyboardAcceleratorInvokedEventArgs args)
    {
        args.Handled = true;
        await PickFileAsync();
    }

    private void OnDragOver(object sender, DragEventArgs args)
    {
        if (args.DataView.Contains(Windows.ApplicationModel.DataTransfer.StandardDataFormats.StorageItems))
        {
            args.AcceptedOperation = Windows.ApplicationModel.DataTransfer.DataPackageOperation.Copy;
            args.DragUIOverride.Caption = "Play in OpenStream";
        }
    }

    private async void OnDrop(object sender, DragEventArgs args)
    {
        try
        {
            if (args.DataView.Contains(Windows.ApplicationModel.DataTransfer.StandardDataFormats.StorageItems))
            {
                OpenFiles((await args.DataView.GetStorageItemsAsync()).Select(item => item.Path));
            }
        }
        catch (Exception error)
        {
            App.WriteError("drop", error);
        }
    }

    public void BringToFront()
    {
        if (AppWindow.Presenter is OverlappedPresenter { State: OverlappedPresenterState.Minimized } presenter)
        {
            presenter.Restore();
        }

        Activate();
        SetForegroundWindow(WinRT.Interop.WindowNative.GetWindowHandle(this));
    }

    [System.Runtime.InteropServices.DllImport("user32.dll")]
    private static extern bool SetForegroundWindow(nint window);

    private void UpdateTaskbar()
    {
        var active = App.Downloads.Downloads
            .Where(entry => entry.State is DownloadState.Downloading or DownloadState.Queued)
            .ToArray();
        _taskbar.Show(active.Length == 0 ? null : active.Average(entry => entry.Fraction));
    }

    // Search -----------------------------------------------------------------

    private void OnSearchTextChanged(AutoSuggestBox sender, AutoSuggestBoxTextChangedEventArgs args)
    {
        if (args.Reason != AutoSuggestionBoxTextChangeReason.UserInput)
        {
            return;
        }

        _suggestCancellation?.Cancel();
        _suggestCancellation?.Dispose();
        _suggestCancellation = new CancellationTokenSource();

        if (sender.Text.Trim().Length < 2)
        {
            sender.ItemsSource = null;
            _suggestTimer.Stop();
            return;
        }

        _suggestTimer.Stop();
        _suggestTimer.Start();
    }

    private async Task LoadSuggestionsAsync(string query)
    {
        var trimmed = query.Trim();
        if (trimmed.Length < 2)
        {
            TitleSearch.ItemsSource = null;
            return;
        }

        var cancellation = _suggestCancellation?.Token ?? CancellationToken.None;
        try
        {
            var page = await App.Tmdb.SearchAsync(trimmed, SearchFilter.All, 1, cancellation);
            if (cancellation.IsCancellationRequested || !string.Equals(TitleSearch.Text.Trim(), trimmed, StringComparison.Ordinal))
            {
                return;
            }

            TitleSearch.ItemsSource = page.Items
                .Take(6)
                .Select(item => new SearchSuggestion(item))
                .ToArray();
        }
        catch (OperationCanceledException)
        {
        }
        catch (Exception)
        {
            // Suggestions are a convenience; the search page owns the real error state.
        }
    }

    private void OnSearchSuggestionChosen(AutoSuggestBox sender, AutoSuggestBoxSuggestionChosenEventArgs args)
    {
        if (args.SelectedItem is SearchSuggestion suggestion)
        {
            App.Library.AddSearch(suggestion.Text);
            Navigator.OpenMedia(suggestion.Item);
        }
    }

    private void OnSearchQuerySubmitted(AutoSuggestBox sender, AutoSuggestBoxQuerySubmittedEventArgs args)
    {
        if (args.ChosenSuggestion is SearchSuggestion suggestion)
        {
            App.Library.AddSearch(suggestion.Text);
            Navigator.OpenMedia(suggestion.Item);
            return;
        }

        var query = args.QueryText.Trim();
        if (query.Length == 0)
        {
            return;
        }

        App.Library.AddSearch(query);
        SearchResultsItem.Visibility = Visibility.Visible;
        NavigateTo(typeof(SearchPage), query, "search");
    }

    // Playback bar -----------------------------------------------------------

    private void OnPlaybackChanged() => DispatcherQueue.TryEnqueue(RefreshNowPlaying);

    private void RefreshNowPlaying()
    {
        var current = App.Playback.Current;
        if (current is null)
        {
            NowPlayingItem.Visibility = Visibility.Collapsed;
            UpdatePlayerBar();
            return;
        }

        NowPlayingItem.Visibility = Visibility.Visible;
        NowPlayingTitle.Text = current.DisplayTitle;
        NowPlayingDetail.Text = string.IsNullOrWhiteSpace(current.EpisodeLine) ? (current.IsOwnFile ? "On this PC" : "Movie") : current.EpisodeLine;

        MiniTitle.Text = current.Title;
        MiniEpisode.Text = string.IsNullOrWhiteSpace(current.EpisodeLine) ? (current.IsOwnFile ? "On this PC" : "Movie") : current.EpisodeLine;

        MiniState.Text = App.Playback.Error ??
                         (App.Playback.BusyText is { Length: > 0 } waiting ? waiting
                             : App.Playback.IsBusy || App.Playback.IsPlaying ? "" : "Paused");
        MiniState.Visibility = MiniState.Text.Length > 0 ? Visibility.Visible : Visibility.Collapsed;
        MiniVideo.Opacity = App.Playback.HasPicture ? 1 : 0;
        MiniPlayPauseIcon.Glyph = App.Playback.IsPlaying ? "\uE769" : "\uE768";
        MiniLoading.IsActive = App.Playback.IsBusy;
        MiniLoading.Visibility = App.Playback.IsBusy ? Visibility.Visible : Visibility.Collapsed;
        MiniNextButton.IsEnabled = current.NextEpisode is not null;

        var duration = App.Playback.Duration;
        var position = App.Playback.Position;
        _syncingScrubber = true;
        MiniScrubber.Maximum = Math.Max(1, duration);
        if (!_miniScrubbing)
        {
            MiniScrubber.Value = Math.Clamp(position, 0, MiniScrubber.Maximum);
        }

        _syncingScrubber = false;
        MiniElapsed.Text = Format.Time(_miniScrubbing ? MiniScrubber.Value : position);
        MiniTotal.Text = Format.Time(duration);

        _syncingVolume = true;
        MiniVolume.Value = App.Playback.Volume;
        _syncingVolume = false;
        MiniMuteIcon.Glyph = App.Playback.IsMuted ? "\uE74F" : (App.Playback.Volume <= 0 ? "\uE74F" : "\uE767");

        UpdatePlayerBar();
    }

    private void UpdatePlayerBar()
    {
        var onWatchPage = ContentFrame.CurrentSourcePageType == typeof(WatchPage);
        var show = !IsImmersive && App.Playback.Current is not null && !onWatchPage;
        PlayerBar.Visibility = show ? Visibility.Visible : Visibility.Collapsed;

        if (show)
        {
            App.Playback.Attach(MiniVideo);
        }
        else
        {
            App.Playback.Detach(MiniVideo);
        }
    }

    private void OnNowPlayingTapped(object sender, TappedRoutedEventArgs args) => OpenNowPlaying();

    private void OpenNowPlaying()
    {
        if (App.Playback.Current is not { } current)
        {
            return;
        }

        if (ContentFrame.CurrentSourcePageType == typeof(WatchPage))
        {
            return;
        }

        Navigator.OpenWatch(current);
    }

    private void OnMiniPlayPauseClick(object sender, RoutedEventArgs args) => App.Playback.Toggle();

    private void OnMiniSkipBackClick(object sender, RoutedEventArgs args) => App.Playback.Skip(-10);

    private void OnMiniSkipForwardClick(object sender, RoutedEventArgs args) => App.Playback.Skip(10);

    private async void OnMiniNextClick(object sender, RoutedEventArgs args) => await App.Playback.PlayNextAsync();

    private void OnMiniOpenClick(object sender, RoutedEventArgs args) => OpenNowPlaying();

    private void OnMiniCloseClick(object sender, RoutedEventArgs args) => App.Playback.Stop();

    private void OnMiniScrubberPressed(object sender, PointerRoutedEventArgs args)
    {
        _miniScrubbing = true;
        MiniElapsed.Text = Format.Time(MiniScrubber.Value);
    }

    private void OnMiniScrubberReleased(object sender, PointerRoutedEventArgs args) => CommitMiniSeek();

    private void OnMiniScrubberCaptureLost(object sender, PointerRoutedEventArgs args) => CommitMiniSeek();

    private void CommitMiniSeek()
    {
        if (!_miniScrubbing)
        {
            return;
        }

        _miniScrubbing = false;
        if (!App.Playback.Seek(MiniScrubber.Value))
        {
            MiniScrubber.Value = Math.Clamp(App.Playback.Position, 0, MiniScrubber.Maximum);
            MiniElapsed.Text = Format.Time(App.Playback.Position);
        }
    }

    private void OnMiniScrubberValueChanged(object sender, Microsoft.UI.Xaml.Controls.Primitives.RangeBaseValueChangedEventArgs args)
    {
        if (_syncingScrubber)
        {
            return;
        }

        if (_miniScrubbing)
        {
            MiniElapsed.Text = Format.Time(args.NewValue);
        }
    }

    private void OnMiniVolumeChanged(object sender, Microsoft.UI.Xaml.Controls.Primitives.RangeBaseValueChangedEventArgs args)
    {
        if (_syncingVolume)
        {
            return;
        }

        App.Playback.SetVolume(args.NewValue);
    }

    private void OnMiniMuteClick(object sender, RoutedEventArgs args) => App.Playback.ToggleMute();

    // Window chrome ----------------------------------------------------------

    private void PaintCaptionButtons()
    {
        var bar = AppWindow.TitleBar;
        var dark = Root.ActualTheme == ElementTheme.Dark;
        bar.ButtonBackgroundColor = Colors.Transparent;
        bar.ButtonInactiveBackgroundColor = Colors.Transparent;
        bar.ButtonForegroundColor = dark ? Colors.White : Colors.Black;
        bar.ButtonInactiveForegroundColor = dark
            ? Windows.UI.Color.FromArgb(0x80, 0xFF, 0xFF, 0xFF)
            : Windows.UI.Color.FromArgb(0x80, 0, 0, 0);
        bar.ButtonHoverBackgroundColor = dark
            ? Windows.UI.Color.FromArgb(0x18, 0xFF, 0xFF, 0xFF)
            : Windows.UI.Color.FromArgb(0x10, 0, 0, 0);
        bar.ButtonHoverForegroundColor = bar.ButtonForegroundColor;
        bar.ButtonPressedBackgroundColor = dark
            ? Windows.UI.Color.FromArgb(0x10, 0xFF, 0xFF, 0xFF)
            : Windows.UI.Color.FromArgb(0x08, 0, 0, 0);
        bar.ButtonPressedForegroundColor = bar.ButtonForegroundColor;
    }

    private void OnActivated(object sender, WindowActivatedEventArgs args)
    {
        AppTitle.Foreground = (Brush)Application.Current.Resources[
            args.WindowActivationState == WindowActivationState.Deactivated
                ? "TextFillColorTertiaryBrush"
                : "TextFillColorPrimaryBrush"];

        if (!_placementRestored)
        {
            _placementRestored = true;
            if (_placement.Maximized)
            {
                (AppWindow.Presenter as OverlappedPresenter)?.Maximize();
            }
        }
    }

    private void OnTitleBarPartsChanged(object sender, SizeChangedEventArgs args) => ApplyTitleBarScale();

    /// <summary>The title bar lays out at the room divided by its scale, then is scaled back up,
    /// the way Koda does it: the bar shrinks with the window instead of the search field running
    /// under the caption buttons or off the edge. Windows' caption buttons keep their native size.</summary>
    private void ApplyTitleBarScale()
    {
        var width = Root.ActualWidth;
        var height = AppTitleBar.ActualHeight;
        if (width <= 0 || height <= 0)
        {
            return;
        }

        _titleScale = width >= 860 ? 1 : Math.Max(TitleBarMinScale, width / 860);
        var layoutWidth = width / _titleScale;
        var layoutHeight = height / _titleScale;

        if (double.IsNaN(TitleBarContent.Width) || Math.Abs(TitleBarContent.Width - layoutWidth) > 0.5)
        {
            TitleBarContent.Width = layoutWidth;
        }

        if (double.IsNaN(TitleBarContent.Height) || Math.Abs(TitleBarContent.Height - layoutHeight) > 0.5)
        {
            TitleBarContent.Height = layoutHeight;
        }

        TitleBarScale.ScaleX = _titleScale;
        TitleBarScale.ScaleY = _titleScale;

        var raster = Root.XamlRoot?.RasterizationScale ?? 1;
        var leftInset = Math.Max(0, AppWindow.TitleBar.LeftInset / raster / _titleScale);
        var rightInset = Math.Max(0, AppWindow.TitleBar.RightInset / raster / _titleScale);
        if (Math.Abs(LeftInset.Width.Value - leftInset) > 0.5)
        {
            LeftInset.Width = new GridLength(leftInset);
        }

        if (Math.Abs(RightInset.Width.Value - rightInset) > 0.5)
        {
            RightInset.Width = new GridLength(rightInset);
        }

        // What is left for the search once the buttons, the name, the insets and a little air
        // are accounted for. It shrinks to fit and then goes away rather than overflow.
        var available = layoutWidth - leftInset - rightInset - TitleBarCluster.ActualWidth - 12;
        AppTitle.Visibility = layoutWidth < 880 ? Visibility.Collapsed : Visibility.Visible;

        if (available >= SearchFloor)
        {
            TitleSearch.Visibility = Visibility.Visible;
            var target = Math.Min(420, Math.Max(SearchFloor, available - 48));
            if (Math.Abs(TitleSearch.Width - target) > 0.5)
            {
                TitleSearch.Width = target;
            }
        }
        else
        {
            TitleSearch.Visibility = Visibility.Collapsed;
        }

        QueueTitleBarRegions();
    }

    /// <summary>The rectangles are read from laid-out bounds, so they are only right after the
    /// new sizes have been arranged. Queue once per frame rather than reading a stale layout.</summary>
    private void QueueTitleBarRegions()
    {
        if (_titleRegionsQueued)
        {
            return;
        }

        _titleRegionsQueued = true;
        DispatcherQueue.TryEnqueue(() =>
        {
            _titleRegionsQueued = false;
            UpdateTitleBarRegions();
        });
    }

    /// <summary>Everything interactive in the bar has to stay clickable: the drag region covers
    /// the rest, so these rectangles are handed to Windows as pass-through.</summary>
    private void UpdateTitleBarRegions()
    {
        if (AppTitleBar.XamlRoot is null)
        {
            return;
        }

        try
        {
            var raster = AppTitleBar.XamlRoot.RasterizationScale;
            var rects = new List<RectInt32>(3);
            foreach (var element in new FrameworkElement[] { BackButton, SidebarButton, TitleSearch })
            {
                if (element.Visibility != Visibility.Visible || element.ActualWidth <= 0)
                {
                    continue;
                }

                var bounds = element.TransformToVisual(null).TransformBounds(
                    new Windows.Foundation.Rect(0, 0, element.ActualWidth, element.ActualHeight));
                rects.Add(new RectInt32(
                    (int)Math.Round(bounds.X * raster),
                    (int)Math.Round(bounds.Y * raster),
                    (int)Math.Round(bounds.Width * raster),
                    (int)Math.Round(bounds.Height * raster)));
            }

            InputNonClientPointerSource.GetForWindowId(AppWindow.Id)
                .SetRegionRects(NonClientRegionKind.Passthrough, [.. rects]);
        }
        catch (Exception)
        {
            // The region API is best-effort; the buttons still work through XAML hit-testing.
        }
    }

    /// <summary>The player bar gives up its poster, then its volume, then the extras as the
    /// window narrows, so the transport and the scrubber never leave the screen.</summary>
    private void OnPlayerBarSizeChanged(object sender, SizeChangedEventArgs args)
    {
        var width = args.NewSize.Width;
        if (width <= 0)
        {
            return;
        }

        var showPoster = width >= 940;
        MiniPoster.Visibility = showPoster ? Visibility.Visible : Visibility.Collapsed;
        MiniPosterColumn.Width = showPoster ? new GridLength(112) : new GridLength(0);

        MiniVolume.Visibility = width >= 780 ? Visibility.Visible : Visibility.Collapsed;
        MiniMuteButton.Visibility = width >= 660 ? Visibility.Visible : Visibility.Collapsed;
        MiniOpenButton.Visibility = width >= 620 ? Visibility.Visible : Visibility.Collapsed;
        MiniNextButton.Visibility = width >= 560 ? Visibility.Visible : Visibility.Collapsed;

        var showTimes = width >= 600;
        MiniElapsed.Visibility = showTimes ? Visibility.Visible : Visibility.Collapsed;
        MiniTotal.Visibility = showTimes ? Visibility.Visible : Visibility.Collapsed;
    }

    private void SavePlacement()
    {
        // Neither of these is a window placement worth restoring at launch.
        if (IsImmersive)
        {
            return;
        }

        _placement.SidebarHidden = _paneHidden;
        WindowPlacement.Save(AppWindow, _placement);
    }

    private void OnClosed(object sender, WindowEventArgs args)
    {
        if (_closing)
        {
            return;
        }

        _closing = true;
        try
        {
            SavePlacement();
            App.Playback.Dispose();
            App.Downloads.Dispose();
            App.Streams.Dispose();
        }
        catch (Exception error)
        {
            App.WriteError("closing", error);
        }
        finally
        {
            App.ForgetShell(this);
            Environment.Exit(0);
        }
    }
}


