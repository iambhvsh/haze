using System;
using System.Collections.Generic;
using System.Diagnostics;
using System.Linq;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using OpenStream.Controls;
using OpenStream.Core.Models;
using OpenStream.Core.Services;
using OpenStream.Helpers;
using OpenStream.Playback;

namespace OpenStream.Pages;

public sealed partial class DownloadsPage : Page
{
    private List<DownloadEntry> _entries = [];

    public DownloadsPage()
    {
        InitializeComponent();
    }

    private void OnPageLoaded(object sender, RoutedEventArgs args)
    {
        App.Downloads.Changed -= OnDownloadsChanged;
        App.Downloads.Changed += OnDownloadsChanged;
        Refresh();
    }

    private void OnPageUnloaded(object sender, RoutedEventArgs args)
    {
        App.Downloads.Changed -= OnDownloadsChanged;
    }

    private void OnDownloadsChanged() => DispatcherQueue.TryEnqueue(Refresh);

    private void Refresh()
    {
        var latest = App.Downloads.Downloads;
        var sameRows = latest.Count == _entries.Count &&
                       latest.Zip(_entries, (left, right) => left.Id == right.Id).All(match => match);

        if (sameRows)
        {
            foreach (var entry in _entries)
            {
                entry.NotifyAll();
            }
        }
        else
        {
            _entries = latest.ToList();
            DownloadList.ItemsSource = _entries;
        }

        var completed = _entries.Where(entry => entry.State == DownloadState.Completed).ToArray();
        var totalBytes = completed.Sum(entry => entry.TotalBytes);
        DownloadList.Visibility = _entries.Count > 0 ? Visibility.Visible : Visibility.Collapsed;
        EmptyHost.Visibility = _entries.Count == 0 ? Visibility.Visible : Visibility.Collapsed;
        ClearCompletedButton.Visibility = completed.Length > 0 ? Visibility.Visible : Visibility.Collapsed;

        Subtitle.Text = _entries.Count switch
        {
            0 => "Films and episodes kept on this PC.",
            _ when completed.Length == 0 =>
                $"{_entries.Count} {(_entries.Count == 1 ? "item" : "items")}  \u00B7  not finished yet",
            _ => $"{_entries.Count} {(_entries.Count == 1 ? "item" : "items")}  \u00B7  {DownloadEntry.FormatBytes(totalBytes)} ready offline",
        };

        if (_entries.Count == 0)
        {
            EmptyState.ShowEmpty(
                "No downloads yet",
                "Open a title and press Download to keep it on this PC and watch it without internet.",
                "\uE896",
                "Browse Home",
                () => Navigator.Go(typeof(HomePage)));
        }
    }

    private void OnDownloadActionClick(object sender, RoutedEventArgs args)
    {
        if (sender is not FrameworkElement { DataContext: DownloadEntry entry })
        {
            return;
        }

        switch (entry.State)
        {
            case DownloadState.Completed:
                Navigator.OpenWatch(PlaybackRequest.FromDownload(entry));
                break;
            case DownloadState.Downloading:
                App.Downloads.Pause(entry.Id);
                break;
            case DownloadState.Paused:
            case DownloadState.Failed:
                App.Downloads.Resume(entry.Id);
                break;
            case DownloadState.Queued:
                App.Shell?.Note("This download is waiting for its turn.");
                break;
        }
    }

    private void OnDownloadRemoveClick(object sender, RoutedEventArgs args)
    {
        if (sender is not FrameworkElement { DataContext: DownloadEntry entry })
        {
            return;
        }

        App.Downloads.Remove(entry.Id);
        App.Shell?.Note($"Removed \u201C{entry.Title}\u201D from downloads.");
    }

    private void OnClearCompletedClick(object sender, RoutedEventArgs args)
    {
        App.Downloads.ClearCompleted();
        App.Shell?.Note("Finished downloads cleared.");
    }

    private async void OnOpenVideoClick(object sender, RoutedEventArgs args)
    {
        if (App.Shell is { } shell)
        {
            await shell.PickFileAsync();
        }
    }

    private void OnOpenFolderClick(object sender, RoutedEventArgs args)
    {
        try
        {
            Process.Start(new ProcessStartInfo
            {
                FileName = "explorer.exe",
                Arguments = $"\"{DataPaths.DownloadsFolder}\"",
                UseShellExecute = true,
            });
        }
        catch (Exception error)
        {
            App.Shell?.Note(ErrorText.Describe(error), InfoBarSeverity.Warning, "Downloads");
        }
    }
}

