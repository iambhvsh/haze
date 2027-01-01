using System;
using System.Collections.Generic;
using System.Diagnostics;
using System.Linq;
using System.Reflection;
using System.Threading.Tasks;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Controls.Primitives;
using Microsoft.UI.Xaml.Media;
using OpenStream.Core.Models;
using OpenStream.Core.Services;
using OpenStream.Helpers;
using Windows.System;

namespace OpenStream.Pages;

public sealed partial class SettingsPage : Page
{
    private bool _loading;
    private bool _buildingSources;
    private bool _loadingNav;
    private bool _loaded;
    private bool _stackedRows;
    private StackPanel[] _sections = [];

    public SettingsPage()
    {
        InitializeComponent();
    }

    private void OnPageLoaded(object sender, RoutedEventArgs args)
    {
        _sections = SettingsRoot.Children
            .OfType<StackPanel>()
            .Where(section => (section.Tag as string) == "section")
            .ToArray();

        LoadSettings();
        BuildSources();
        VersionText.Text = "Version " + (typeof(App).Assembly.GetName().Version?.ToString(3) ?? "");
        ApplyFilter();
        ApplyRowLayout(ActualWidth, force: true);
        _loaded = true;

        _loadingNav = true;
        SettingsNav.SelectedIndex = 0;
        _loadingNav = false;
        ShowCategory(0);
    }

    private void OnSettingsNavChanged(object sender, SelectionChangedEventArgs args)
    {
        if (_loadingNav || SettingsNav.SelectedIndex < 0)
        {
            return;
        }

        if (!string.IsNullOrWhiteSpace(SettingsSearch.Text))
        {
            SettingsSearch.Text = "";
        }

        ShowCategory(SettingsNav.SelectedIndex);
    }

    private void ShowCategory(int index)
    {
        if (_sections.Length == 0)
        {
            return;
        }

        // Without the rail there is nothing to pick a category with, so every section shows
        // and the page reads as one list.
        var showAll = SettingsRail.Visibility == Visibility.Collapsed;
        for (var position = 0; position < _sections.Length; position++)
        {
            var section = _sections[position];
            section.Visibility = showAll || position == index ? Visibility.Visible : Visibility.Collapsed;
            foreach (var card in section.Children.OfType<Border>())
            {
                card.Visibility = Visibility.Visible;
            }
        }

        NoResults.Visibility = Visibility.Collapsed;
        if (!showAll)
        {
            SettingsScroll.ChangeView(null, 0, null, true);
        }
    }

    private void OnPageSizeChanged(object sender, SizeChangedEventArgs args)
    {
        var width = args.NewSize.Width;
        if (width <= 0)
        {
            return;
        }

        var compact = width < 980;
        var wasCompact = SettingsRail.Visibility == Visibility.Collapsed;
        SettingsRail.Visibility = compact ? Visibility.Collapsed : Visibility.Visible;
        SettingsRailColumn.Width = compact ? new GridLength(0) : new GridLength(210);
        SettingsRoot.Margin = compact
            ? new Thickness(24, 20, 24, 40)
            : new Thickness(32, 24, 32, 48);

        ApplyRowLayout(width);

        if (compact != wasCompact && string.IsNullOrWhiteSpace(SettingsSearch.Text))
        {
            ShowCategory(SettingsNav.SelectedIndex);
        }
    }

    /// <summary>A settings row is a label and its control side by side; with no room for both
    /// the control drops onto its own line instead of being pushed off the right edge.</summary>
    private void ApplyRowLayout(double width, bool force = false)
    {
        var stacked = width > 0 && width < 640;
        if (!force && stacked == _stackedRows)
        {
            return;
        }

        _stackedRows = stacked;
        foreach (var row in FindSettingsRows(SettingsRoot))
        {
            if (row.Children.Count < 2 || row.Children[1] is not FrameworkElement second)
            {
                continue;
            }

            if (stacked)
            {
                if (row.RowDefinitions.Count < 2)
                {
                    row.RowDefinitions.Add(new RowDefinition { Height = GridLength.Auto });
                    row.RowDefinitions.Add(new RowDefinition { Height = GridLength.Auto });
                }

                Grid.SetColumn(second, 0);
                Grid.SetRow(second, 1);
                second.HorizontalAlignment = HorizontalAlignment.Left;
                second.Margin = new Thickness(0, 10, 0, 0);
            }
            else
            {
                row.RowDefinitions.Clear();
                Grid.SetColumn(second, 1);
                Grid.SetRow(second, 0);
                second.HorizontalAlignment = HorizontalAlignment.Right;
                second.Margin = new Thickness(0);
            }
        }
    }

    /// <summary>Every two-column row wearing the shared row style, at any depth: the section
    /// cards and the source list built in code both use it.</summary>
    private static IEnumerable<Grid> FindSettingsRows(DependencyObject root)
    {
        var rowStyle = Application.Current.Resources["SettingsRow"] as Style;
        var stack = new Stack<DependencyObject>();
        stack.Push(root);
        while (stack.Count > 0)
        {
            var node = stack.Pop();
            for (var index = 0; index < VisualTreeHelper.GetChildrenCount(node); index++)
            {
                var child = VisualTreeHelper.GetChild(node, index);
                if (child is Grid grid && rowStyle is not null && ReferenceEquals(grid.Style, rowStyle))
                {
                    yield return grid;
                }

                stack.Push(child);
            }
        }
    }

    private void LoadSettings()
    {
        _loading = true;
        var settings = App.Settings.Current;

        SelectByTag(ThemeBox, settings.Theme.ToString().ToLowerInvariant());
        SelectByTag(StartPageBox, settings.StartPage);
        SelectByTag(LanguageBox, settings.Language);
        var region = string.IsNullOrWhiteSpace(settings.Region) ? App.Settings.EffectiveRegion : settings.Region;
        SelectByTag(RegionBox, region);
        SelectByTag(QualityBox, settings.StreamQualityCap.ToString());
        SelectByTag(SubtitleBox, settings.PreferredSubtitleLanguage);
        SelectByTag(AudioLanguageBox, settings.PreferredAudioLanguage);
        SelectByTag(AnimeAudioBox, settings.AnimeAudioLanguage);

        SelectByTag(DnsBox, settings.Dns.ToString());

        AutoplaySwitch.IsOn = settings.AutoplayNext;
        SkipSwitch.IsOn = settings.ShowSkipButton;
        SubtitlesSwitch.IsOn = settings.SubtitlesOn;
        HardwareSwitch.IsOn = settings.HardwareDecoding;
        SelectByTag(SubtitleSizeBox, settings.SubtitleScale.ToString(System.Globalization.CultureInfo.InvariantCulture));
        HistorySwitch.IsOn = settings.SaveHistory;
        ContinueSwitch.IsOn = settings.ShowContinueWatching;

        UpdateApiKeyStatus();
        _loading = false;
    }

    private static void SelectByTag(ComboBox box, string? tag)
    {
        var match = box.Items
            .OfType<ComboBoxItem>()
            .FirstOrDefault(item => string.Equals(item.Tag as string, tag, StringComparison.OrdinalIgnoreCase));
        if (match is not null)
        {
            box.SelectedItem = match;
        }
    }

    private static string? SelectedTag(ComboBox box) => (box.SelectedItem as ComboBoxItem)?.Tag as string;

    private void ShowNotice(string message, InfoBarSeverity severity = InfoBarSeverity.Success)
    {
        SettingsNotice.Title = "";
        SettingsNotice.Message = message;
        SettingsNotice.Severity = severity;
        SettingsNotice.IsOpen = true;
    }

    private void OnThemeChanged(object sender, SelectionChangedEventArgs args)
    {
        if (_loading)
        {
            return;
        }

        var tag = SelectedTag(ThemeBox);
        var theme = tag switch
        {
            "light" => AppTheme.Light,
            "dark" => AppTheme.Dark,
            _ => AppTheme.System,
        };
        App.Settings.Update(settings => settings.Theme = theme);
        ShellChrome.ApplyTheme();
    }

    private void OnStartPageChanged(object sender, SelectionChangedEventArgs args)
    {
        if (_loading)
        {
            return;
        }

        var tag = SelectedTag(StartPageBox) ?? "Home";
        App.Settings.Update(settings => settings.StartPage = tag);
        ShowNotice($"OpenStream will open on {tag} next time.");
    }

    private void OnLanguageChanged(object sender, SelectionChangedEventArgs args)
    {
        if (_loading)
        {
            return;
        }

        var tag = SelectedTag(LanguageBox) ?? "en-US";
        App.Settings.Update(settings => settings.Language = tag);
        App.Tmdb.ClearCache();
        ShowNotice("Language saved.");
    }

    private void OnRegionChanged(object sender, SelectionChangedEventArgs args)
    {
        if (_loading)
        {
            return;
        }

        var tag = SelectedTag(RegionBox) ?? "US";
        App.Settings.Update(settings => settings.Region = tag);
        App.Tmdb.ClearCache();
        ShowNotice("Region saved.");
    }

    private void OnQualityChanged(object sender, SelectionChangedEventArgs args)
    {
        if (_loading)
        {
            return;
        }

        var tag = SelectedTag(QualityBox) ?? "1080";
        if (int.TryParse(tag, out var cap))
        {
            App.Settings.Update(settings => settings.StreamQualityCap = cap);
            ShowNotice(cap == 0 ? "Films play in the best picture available." : $"Films play in up to {StreamQuality.Label(cap)}.");
        }
    }

    private void OnSubtitleLanguageChanged(object sender, SelectionChangedEventArgs args)
    {
        if (_loading)
        {
            return;
        }

        var tag = SelectedTag(SubtitleBox) ?? "English";
        App.Settings.Update(settings => settings.PreferredSubtitleLanguage = tag);
    }

    private void OnAnimeAudioChanged(object sender, SelectionChangedEventArgs args)
    {
        if (!_loading)
        {
            App.Settings.Update(settings => settings.AnimeAudioLanguage = SelectedTag(AnimeAudioBox) ?? "");
        }
    }

    private void OnAudioLanguageChanged(object sender, SelectionChangedEventArgs args)
    {
        if (_loading)
        {
            return;
        }

        var tag = SelectedTag(AudioLanguageBox) ?? "English";
        App.Settings.Update(settings => settings.PreferredAudioLanguage = tag);
    }

    private void OnSkipToggled(object sender, RoutedEventArgs args)
    {
        if (!_loading)
        {
            App.Settings.Update(settings => settings.ShowSkipButton = SkipSwitch.IsOn);
        }
    }

    private void OnSubtitlesToggled(object sender, RoutedEventArgs args)
    {
        if (!_loading)
        {
            App.Settings.Update(settings => settings.SubtitlesOn = SubtitlesSwitch.IsOn);
        }
    }

    private void OnSubtitleSizeChanged(object sender, SelectionChangedEventArgs args)
    {
        if (!_loading && double.TryParse(
                SelectedTag(SubtitleSizeBox), System.Globalization.CultureInfo.InvariantCulture, out var scale))
        {
            App.Playback.SetSubtitleScale(scale);
        }
    }

    private void OnHardwareToggled(object sender, RoutedEventArgs args)
    {
        if (!_loading)
        {
            App.Settings.Update(settings => settings.HardwareDecoding = HardwareSwitch.IsOn);
            App.Playback.SetHardwareDecoding(HardwareSwitch.IsOn);
        }
    }

    private async void OnDnsChanged(object sender, SelectionChangedEventArgs args)
    {
        if (_loading || !Enum.TryParse<DnsProvider>(SelectedTag(DnsBox), out var provider))
        {
            return;
        }

        App.Settings.Update(settings => settings.Dns = provider);
        if (provider == DnsProvider.System)
        {
            ShowNotice("Your network's DNS is used from now on.");
            return;
        }

        var works = await Network.Dns.CheckAsync();
        if (App.Settings.Current.Dns != provider)
        {
            return; // Changed again while this one was being tried.
        }

        ShowNotice(
            works
                ? $"{provider} is used from now on."
                : $"{provider} can't be reached right now, so your network's DNS is used until it can.",
            works ? InfoBarSeverity.Success : InfoBarSeverity.Warning);
    }

    private async void OnBackupClick(object sender, RoutedEventArgs args)
    {
        try
        {
            var picker = new Windows.Storage.Pickers.FileSavePicker
            {
                SuggestedFileName = $"OpenStream backup {DateTime.Now:yyyy-MM-dd}",
            };
            picker.FileTypeChoices.Add("OpenStream backup", [".json"]);
            WinRT.Interop.InitializeWithWindow.Initialize(picker, WinRT.Interop.WindowNative.GetWindowHandle(App.Shell));
            if (await picker.PickSaveFileAsync() is { } file)
            {
                // Written directly: a backup that failed must say so.
                await System.IO.File.WriteAllTextAsync(
                    file.Path, System.Text.Json.JsonSerializer.Serialize(App.Library.Export(), JsonFile.Stored));
                ShowNotice("Backup saved.");
            }
        }
        catch (Exception error)
        {
            App.WriteError("backup", error);
            ShowNotice("The backup couldn't be saved there. Try another folder.", InfoBarSeverity.Warning);
        }
    }

    private async void OnRestoreClick(object sender, RoutedEventArgs args)
    {
        try
        {
            var picker = new Windows.Storage.Pickers.FileOpenPicker();
            picker.FileTypeFilter.Add(".json");
            WinRT.Interop.InitializeWithWindow.Initialize(picker, WinRT.Interop.WindowNative.GetWindowHandle(App.Shell));
            if (await picker.PickSingleFileAsync() is not { } file)
            {
                return;
            }

            var backup = LibraryBackup.Parse(await System.IO.File.ReadAllTextAsync(file.Path));
            if (backup is null)
            {
                ShowNotice("That file isn't an OpenStream backup.", InfoBarSeverity.Warning);
                return;
            }

            App.Library.Import(backup);
            ShowNotice("Backup added to your library. Nothing you had was removed.");
        }
        catch (Exception error)
        {
            App.WriteError("restore", error);
            ShowNotice("That file couldn't be read.", InfoBarSeverity.Warning);
        }
    }

    private async void OnAddAddonClick(object sender, RoutedEventArgs args)
    {
        AddAddonButton.IsEnabled = false;
        try
        {
            var addon = await AddonInstaller.ReadAsync(AddonBox.Text);
            if (App.Settings.Current.CustomAddons.Any(item => item.Url.Equals(addon.Url, StringComparison.OrdinalIgnoreCase)))
            {
                ShowNotice("You already have that one.", InfoBarSeverity.Informational);
                return;
            }

            App.Settings.Update(settings => settings.CustomAddons.Add(addon));
            App.Finder.Clear();
            AddonBox.Text = "";
            BuildSources();
            ShowNotice($"{addon.Name} added.");
        }
        catch (InvalidOperationException error)
        {
            ShowNotice(error.Message, InfoBarSeverity.Warning);
        }
        finally
        {
            AddAddonButton.IsEnabled = true;
        }
    }

    private void OnAutoplayToggled(object sender, RoutedEventArgs args)
    {
        if (_loading)
        {
            return;
        }

        App.Settings.Update(settings => settings.AutoplayNext = AutoplaySwitch.IsOn);
    }

    private void OnHistoryToggled(object sender, RoutedEventArgs args)
    {
        if (_loading)
        {
            return;
        }

        App.Settings.Update(settings => settings.SaveHistory = HistorySwitch.IsOn);
        ShowNotice(HistorySwitch.IsOn
            ? "Watch history and resume points are saved on this PC."
            : "Watch history is paused. Existing history stays until you clear it.");
    }

    private void OnContinueToggled(object sender, RoutedEventArgs args)
    {
        if (_loading)
        {
            return;
        }

        App.Settings.Update(settings => settings.ShowContinueWatching = ContinueSwitch.IsOn);
    }

    private void UpdateApiKeyStatus()
    {
        ApiKeyStatus.Text = App.ApiKeySource switch
        {
            "Environment" => "Using the key set for this PC (TMDB_API_KEY).",
            "Credential Manager" => "Using your own key.",
            "Built in" or "local.properties" => "Using the key that comes with OpenStream.",
            _ => "This copy was built without a key. Add your own to see films.",
        };
        RemoveKeyButton.IsEnabled = App.ApiKeySource == "Credential Manager";
        SaveKeyButton.IsEnabled = App.ApiKeySource != "Environment";
    }

    private async void OnSaveKeyClick(object sender, RoutedEventArgs args)
    {
        var key = ApiKeyBox.Password.Trim();
        if (key.Length == 0)
        {
            ShowNotice("Paste a key first.", InfoBarSeverity.Warning);
            return;
        }

        var saved = App.SetApiKey(key);
        ApiKeyBox.Password = "";
        App.Tmdb.ClearCache();
        UpdateApiKeyStatus();
        ShowNotice(saved
            ? "Your key is saved."
            : "Your key works until you close OpenStream. Windows would not save it.", saved ? InfoBarSeverity.Success : InfoBarSeverity.Warning);
        await Task.CompletedTask;
    }

    private void OnRemoveKeyClick(object sender, RoutedEventArgs args)
    {
        App.ClearApiKey();
        App.Tmdb.ClearCache();
        UpdateApiKeyStatus();
        ShowNotice("Your key is removed. OpenStream uses its own again.", InfoBarSeverity.Informational);
    }

    private async void OnGetKeyClick(object sender, RoutedEventArgs args) =>
        await Launcher.LaunchUriAsync(new Uri("https://www.themoviedb.org/settings/api"));

    private void BuildSources()
    {
        _buildingSources = true;
        SourcesPanel.Children.Clear();
        var providers = App.Catalog.ProviderInfos(App.Settings.Current)
            .Where(provider => provider.Available)
            .ToArray();
        if (providers.Length == 0)
        {
            SourcesPanel.Children.Add(new TextBlock
            {
                Text = "No sources are bundled with this build.",
                Style = (Style)Application.Current.Resources["CaptionTextBlockStyle"],
                Margin = new Thickness(16, 14, 16, 14),
            });
            _buildingSources = false;
            return;
        }

        for (var index = 0; index < providers.Length; index++)
        {
            var provider = providers[index];
            var row = new Grid
            {
                Style = (Style)Application.Current.Resources["SettingsRow"],
            };
            row.ColumnDefinitions.Add(new ColumnDefinition { Width = new GridLength(1, GridUnitType.Star) });
            row.ColumnDefinitions.Add(new ColumnDefinition { Width = GridLength.Auto });

            var text = new StackPanel { Spacing = 2, VerticalAlignment = VerticalAlignment.Center };
            text.Children.Add(new TextBlock
            {
                Text = provider.Name,
                Style = (Style)Application.Current.Resources["BodyStrongTextBlockStyle"],
            });
            if (!string.IsNullOrWhiteSpace(provider.Description))
            {
                text.Children.Add(new TextBlock
                {
                    Text = provider.Description,
                    Style = (Style)Application.Current.Resources["CaptionTextBlockStyle"],
                    Foreground = (Microsoft.UI.Xaml.Media.Brush)Application.Current.Resources["TextFillColorSecondaryBrush"],
                    TextWrapping = TextWrapping.Wrap,
                    MaxWidth = 620,
                });
            }

            row.Children.Add(text);

            var toggle = new ToggleSwitch
            {
                Style = (Style)Application.Current.Resources["SettingsToggle"],
                IsOn = provider.Enabled,
                IsEnabled = provider.Available,
                Tag = provider.Id,
                VerticalAlignment = VerticalAlignment.Center,
            };
            toggle.Toggled += OnSourceToggled;
            FrameworkElement control = toggle;
            if (provider.IsCustom)
            {
                var remove = new Button { Content = "Remove", Tag = provider.Id };
                remove.Click += OnRemoveAddonClick;
                control = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 12, Children = { remove, toggle } };
            }

            Grid.SetColumn(control, 1);
            row.Children.Add(control);
            SourcesPanel.Children.Add(row);

            if (index < providers.Length - 1)
            {
                SourcesPanel.Children.Add(new Border
                {
                    Style = (Style)Application.Current.Resources["SettingsDivider"],
                });
            }
        }

        _buildingSources = false;
    }

    private void OnSourceToggled(object sender, RoutedEventArgs args)
    {
        if (_buildingSources || sender is not ToggleSwitch { Tag: string id } toggle)
        {
            return;
        }

        App.Settings.Update(settings =>
        {
            // A source is on by default or not, so both lists have to follow the switch.
            settings.DisabledSources.RemoveAll(item => string.Equals(item, id, StringComparison.OrdinalIgnoreCase));
            settings.EnabledSources.RemoveAll(item => string.Equals(item, id, StringComparison.OrdinalIgnoreCase));
            (toggle.IsOn ? settings.EnabledSources : settings.DisabledSources).Add(id);
        });
        App.Finder.Clear();
    }

    private void OnRemoveAddonClick(object sender, RoutedEventArgs args)
    {
        if (sender is Button { Tag: string id })
        {
            App.Settings.Update(settings => settings.CustomAddons.RemoveAll(item => item.Id == id));
            App.Finder.Clear();
            BuildSources();
        }
    }

    private void OnSettingsSearchChanged(AutoSuggestBox sender, AutoSuggestBoxTextChangedEventArgs args)
    {
        if (args.Reason == AutoSuggestionBoxTextChangeReason.UserInput)
        {
            ApplyFilter();
        }
    }

    private void ApplyFilter()
    {
        if (!_loaded && _sections.Length == 0)
        {
            return;
        }

        var query = SettingsSearch.Text.Trim();
        if (query.Length == 0)
        {
            ShowCategory(SettingsNav.SelectedIndex);
            return;
        }

        var anyVisible = false;
        foreach (var section in _sections)
        {
            var visible = false;
            foreach (var card in section.Children.OfType<Border>())
            {
                var tag = card.Tag as string ?? "";
                var match = tag.Contains(query, StringComparison.OrdinalIgnoreCase);
                card.Visibility = match ? Visibility.Visible : Visibility.Collapsed;
                visible |= match;
            }

            section.Visibility = visible ? Visibility.Visible : Visibility.Collapsed;
            anyVisible |= visible;
        }

        NoResults.Visibility = anyVisible ? Visibility.Collapsed : Visibility.Visible;
    }

    private void OnClearSettingsSearchClick(object sender, RoutedEventArgs args)
    {
        SettingsSearch.Text = "";
        ApplyFilter();
    }

    private async void OnClearHistoryClick(object sender, RoutedEventArgs args)
    {
        if (!await ConfirmAsync("Clear history?", "This removes every play and resume point on this PC. Watch Later is kept.", "Clear"))
        {
            return;
        }

        App.Library.ClearHistory(includeProgress: true);
        ShowNotice("History cleared.");
    }

    private async void OnClearWatchLaterClick(object sender, RoutedEventArgs args)
    {
        if (!await ConfirmAsync("Clear Watch Later?", "This removes every saved title. History is kept.", "Clear"))
        {
            return;
        }

        App.Library.ClearWatchLater();
        ShowNotice("Watch Later cleared.");
    }

    private void OnClearSearchesClick(object sender, RoutedEventArgs args)
    {
        App.Library.ClearSearches();
        ShowNotice("Recent searches cleared.");
    }

    private void OnClearCacheClick(object sender, RoutedEventArgs args)
    {
        App.Tmdb.ClearCache();
        App.Images.Clear();
        Art.Forget();
        ShowNotice("Cleared.");
    }

    private void OnClearDownloadsClick(object sender, RoutedEventArgs args)
    {
        App.Downloads.ClearCompleted();
        ShowNotice("Finished downloads cleared.");
    }

    private void OnOpenDataClick(object sender, RoutedEventArgs args) => OpenFolder(DataPaths.Root);

    private void OnOpenDownloadsClick(object sender, RoutedEventArgs args) => OpenFolder(DataPaths.DownloadsFolder);

    private static void OpenFolder(string path)
    {
        try
        {
            Process.Start(new ProcessStartInfo
            {
                FileName = "explorer.exe",
                Arguments = $"\"{path}\"",
                UseShellExecute = true,
            });
        }
        catch (Exception)
        {
        }
    }

    private async void OnOpenGitHubClick(object sender, RoutedEventArgs args) =>
        await Launcher.LaunchUriAsync(new Uri("https://github.com/Ivorisnoob/openstream-windows"));

    private async void OnOpenTmdbClick(object sender, RoutedEventArgs args) =>
        await Launcher.LaunchUriAsync(new Uri("https://www.themoviedb.org/"));

    private async Task<bool> ConfirmAsync(string title, string message, string primary)
    {
        var dialog = new ContentDialog
        {
            Title = title,
            Content = message,
            PrimaryButtonText = primary,
            CloseButtonText = "Cancel",
            DefaultButton = ContentDialogButton.Close,
            XamlRoot = XamlRoot,
        };
        return await dialog.ShowAsync() == ContentDialogResult.Primary;
    }
}
