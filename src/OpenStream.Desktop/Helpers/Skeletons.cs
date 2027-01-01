using System;
using Microsoft.UI.Composition;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Hosting;
using Microsoft.UI.Xaml.Media;

namespace OpenStream.Helpers;

/// <summary>
/// Loading placeholders in the shape of the layout that replaces them: redacted blocks, never
/// spinners. They breathe slowly while waiting; with Windows animations off they hold still.
/// </summary>
public static class Skeletons
{
    private static Brush Fill => (Brush)Application.Current.Resources["SubtleFillColorSecondaryBrush"];

    public static Border Block(double width, double height, double radius = 6) => new()
    {
        Width = width,
        Height = height,
        CornerRadius = new CornerRadius(radius),
        Background = Fill,
        HorizontalAlignment = HorizontalAlignment.Left,
    };

    public static Border Line(double width, double height, double radius = 4) => new()
    {
        Width = width,
        Height = height,
        CornerRadius = new CornerRadius(radius),
        Background = Fill,
        HorizontalAlignment = HorizontalAlignment.Left,
    };

    /// <summary>A hero and the first shelves, in the page's own rhythm.</summary>
    public static StackPanel Home()
    {
        var panel = new StackPanel { Spacing = 28 };
        panel.Children.Add(Block(1160, 360, 16));
        for (var shelf = 0; shelf < 4; shelf++)
        {
            var block = new StackPanel { Spacing = 12 };
            block.Children.Add(Line(180 + shelf * 30 % 120, 20));
            block.Children.Add(PosterRow(6, 156, 234));
            panel.Children.Add(block);
        }

        return Breathe(panel);
    }

    public static StackPanel PosterGrid(int rows = 2, int columns = 6, double width = 156)
    {
        var panel = new StackPanel { Spacing = 20 };
        for (var row = 0; row < rows; row++)
        {
            panel.Children.Add(PosterRow(columns, width, width * 1.5));
        }

        return Breathe(panel);
    }

    public static StackPanel Details()
    {
        var panel = new StackPanel { Spacing = 24 };
        panel.Children.Add(Block(1160, 360, 16));
        var header = new StackPanel { Spacing = 10 };
        header.Children.Add(Line(420, 34));
        header.Children.Add(Line(280, 14));
        header.Children.Add(Line(520, 12));
        var buttons = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 8, Margin = new Thickness(0, 8, 0, 0) };
        buttons.Children.Add(Block(120, 36, 6));
        buttons.Children.Add(Block(120, 36, 6));
        buttons.Children.Add(Block(36, 36, 6));
        header.Children.Add(buttons);
        panel.Children.Add(header);
        panel.Children.Add(Rows(4));
        return Breathe(panel);
    }

    public static StackPanel Rows(int count, bool thumbs = true)
    {
        var panel = new StackPanel { Spacing = 0 };
        var random = new Random(7);
        for (var i = 0; i < count; i++)
        {
            var row = new Grid { Height = 84, ColumnSpacing = 14, Padding = new Thickness(4, 6, 4, 6) };
            if (thumbs)
            {
                row.ColumnDefinitions.Add(new ColumnDefinition { Width = new GridLength(144) });
            }

            row.ColumnDefinitions.Add(new ColumnDefinition { Width = new GridLength(1, GridUnitType.Star) });
            row.ColumnDefinitions.Add(new ColumnDefinition { Width = new GridLength(50) });
            var column = 0;
            if (thumbs)
            {
                var thumb = Block(144, 81, 6);
                thumb.VerticalAlignment = VerticalAlignment.Center;
                Grid.SetColumn(thumb, column++);
                row.Children.Add(thumb);
            }

            var lines = new StackPanel { Spacing = 8, VerticalAlignment = VerticalAlignment.Center };
            lines.Children.Add(Block(160 + random.Next(200), 14));
            lines.Children.Add(Block(90 + random.Next(120), 11));
            Grid.SetColumn(lines, column++);
            row.Children.Add(lines);
            var time = Block(36, 11);
            time.VerticalAlignment = VerticalAlignment.Center;
            time.HorizontalAlignment = HorizontalAlignment.Right;
            Grid.SetColumn(time, column);
            row.Children.Add(time);
            panel.Children.Add(row);
        }

        return Breathe(panel);
    }

    private static StackPanel PosterRow(int count, double width, double height)
    {
        var row = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 16 };
        for (var card = 0; card < count; card++)
        {
            var block = new StackPanel { Spacing = 8, Width = width };
            block.Children.Add(Block(width, height, 10));
            block.Children.Add(Block(width * 0.82, 12));
            block.Children.Add(Block(width * 0.48, 10));
            row.Children.Add(block);
        }

        return row;
    }

    /// <summary>A slow opacity pulse, unless Windows has animations turned off.</summary>
    public static T Breathe<T>(T element) where T : UIElement
    {
        if (!new Windows.UI.ViewManagement.UISettings().AnimationsEnabled)
        {
            return element;
        }

        var visual = ElementCompositionPreview.GetElementVisual(element);
        var compositor = visual.Compositor;
        var pulse = compositor.CreateScalarKeyFrameAnimation();
        pulse.InsertKeyFrame(0f, 1f);
        pulse.InsertKeyFrame(0.5f, 0.45f);
        pulse.InsertKeyFrame(1f, 1f);
        pulse.Duration = TimeSpan.FromMilliseconds(1600);
        pulse.IterationBehavior = AnimationIterationBehavior.Forever;
        visual.StartAnimation("Opacity", pulse);
        return element;
    }
}
