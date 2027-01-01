using System;
using System.Collections.Generic;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Media.Imaging;

namespace OpenStream.Helpers;

/// <summary>
/// Artwork on an Image: asked for at the size it is drawn, faded in once it arrives, and left
/// transparent over the placeholder when it fails. A recycled row drops a late image that
/// belongs to its previous item.
/// </summary>
public static class Art
{
    public static readonly DependencyProperty SourceProperty = DependencyProperty.RegisterAttached(
        "Source",
        typeof(string),
        typeof(Art),
        new PropertyMetadata(null, OnSourceChanged));

    public static readonly DependencyProperty PixelsProperty = DependencyProperty.RegisterAttached(
        "Pixels",
        typeof(int),
        typeof(Art),
        new PropertyMetadata(160));

    public static string? GetSource(DependencyObject element) => (string?)element.GetValue(SourceProperty);

    public static void SetSource(DependencyObject element, string? value) => element.SetValue(SourceProperty, value);

    public static int GetPixels(DependencyObject element) => (int)element.GetValue(PixelsProperty);

    public static void SetPixels(DependencyObject element, int value) => element.SetValue(PixelsProperty, value);

    private static void OnSourceChanged(DependencyObject element, DependencyPropertyChangedEventArgs args)
    {
        if (element is not Image image)
        {
            return;
        }

        if (args.NewValue is not string address || !Uri.TryCreate(address, UriKind.Absolute, out _))
        {
            image.Source = null;
            return;
        }

        // Seen before: draw it straight away, with no fade.
        if (Ready(address, GetPixels(image)) is { } picture)
        {
            image.OpacityTransition = null;
            image.Opacity = 1;
            image.Source = picture.Bitmap;
            return;
        }

        image.Source = null;
        image.Opacity = 0;
        _ = DownloadAsync(image, address, retry: true);
    }

    private static async Task DownloadAsync(Image image, string address, bool retry)
    {
        var path = await App.Images.GetAsync(address);
        // A recycled row may already want another picture.
        if (path is null || GetSource(image) != address || Ready(address, GetPixels(image)) is not { } picture)
        {
            return;
        }

        image.OpacityTransition = new ScalarTransition { Duration = TimeSpan.FromMilliseconds(180) };
        if (!picture.Opened)
        {
            picture.Bitmap.ImageOpened += (_, _) => Reveal();
            picture.Bitmap.ImageFailed += (_, _) =>
            {
                // The damaged file is gone by now. Fetch it once more.
                if (retry && GetSource(image) == address)
                {
                    _ = DownloadAsync(image, address, retry: false);
                }
            };
        }

        image.Source = picture.Bitmap;
        if (picture.Opened)
        {
            Reveal();
        }

        void Reveal()
        {
            if (GetSource(image) == address)
            {
                image.Opacity = 1;
            }
        }
    }

    // Decoded pictures -------------------------------------------------------

    private const long MemoryLimit = 192L * 1024 * 1024;

    // Only touched on the window's thread. The most recently used is last.
    private static readonly LinkedList<Picture> Recent = new();
    private static readonly Dictionary<(string, int), LinkedListNode<Picture>> Decoded = [];
    private static long _memory;

    private sealed class Picture((string, int) key, BitmapImage bitmap)
    {
        public (string, int) Key => key;

        public BitmapImage Bitmap => bitmap;

        public bool Opened { get; set; }

        public long Bytes { get; set; }
    }

    /// <summary>Lets go of the pictures in memory, for when the saved ones are cleared.</summary>
    public static void Forget()
    {
        Recent.Clear();
        Decoded.Clear();
        _memory = 0;
    }

    /// <summary>The picture, decoded once and shared by every place that shows it. Scrolling back
    /// or returning to a page then has nothing to wait for. Null when it is not saved yet.</summary>
    private static Picture? Ready(string address, int pixels)
    {
        // TMDB's largest backdrop here is 1280 wide. Decoding it any wider only costs memory.
        var width = pixels >= 640 ? 0 : Math.Max(32, pixels);
        var key = (address, width);
        if (Decoded.TryGetValue(key, out var known))
        {
            Recent.Remove(known);
            Recent.AddLast(known);
            return known.Value;
        }

        if (App.Images.Find(address) is not { } path)
        {
            return null;
        }

        var bitmap = new BitmapImage();
        if (width > 0)
        {
            // Logical pixels, so Windows accounts for the display scale.
            bitmap.DecodePixelType = DecodePixelType.Logical;
            bitmap.DecodePixelWidth = width;
        }

        var picture = new Picture(key, bitmap);
        var node = Decoded[key] = Recent.AddLast(picture);
        bitmap.ImageOpened += (_, _) =>
        {
            picture.Opened = true;
            if (node.List is null)
            {
                return;
            }

            picture.Bytes = 4L * bitmap.PixelWidth * bitmap.PixelHeight;
            _memory += picture.Bytes;
            while (_memory > MemoryLimit && Recent.First is { } oldest && oldest != node)
            {
                Drop(oldest);
            }
        };
        bitmap.ImageFailed += (_, _) =>
        {
            Drop(node);
            try
            {
                File.Delete(path);
            }
            catch (Exception error) when (error is IOException or UnauthorizedAccessException)
            {
            }
        };
        bitmap.UriSource = new Uri(path);
        return picture;
    }

    private static void Drop(LinkedListNode<Picture> node)
    {
        if (node.List is null)
        {
            return;
        }

        Recent.Remove(node);
        Decoded.Remove(node.Value.Key);
        _memory -= node.Value.Bytes;
    }
}
