using System;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using Windows.Foundation;

namespace OpenStream.Controls;

/// <summary>Lays its children out side by side and carries on underneath when the line is full.
/// WinUI has no panel that does this for children of different widths.</summary>
public sealed partial class WrapRow : Panel
{
    public double Spacing { get; set; } = 8;

    protected override Size MeasureOverride(Size availableSize)
    {
        foreach (var child in Children)
        {
            child.Measure(new Size(availableSize.Width, double.PositiveInfinity));
        }

        return Flow(availableSize.Width, null);
    }

    protected override Size ArrangeOverride(Size finalSize)
    {
        Flow(finalSize.Width, (child, place) => child.Arrange(place));
        return finalSize;
    }

    private Size Flow(double width, Action<UIElement, Rect>? place)
    {
        double x = 0, y = 0, line = 0, widest = 0;
        foreach (var child in Children)
        {
            var size = child.DesiredSize;

            // Half a pixel of slack, so rounding between the two passes can't move a child.
            if (x > 0 && x + size.Width > width + 0.5)
            {
                x = 0;
                y += line + Spacing;
                line = 0;
            }

            place?.Invoke(child, new Rect(x, y, size.Width, size.Height));
            widest = Math.Max(widest, x + size.Width);
            x += size.Width + Spacing;
            line = Math.Max(line, size.Height);
        }

        return new Size(widest, y + line);
    }
}
