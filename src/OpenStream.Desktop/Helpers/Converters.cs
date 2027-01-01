using System;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Data;

namespace OpenStream.Helpers;

/// <summary>true shows, false collapses; "invert" swaps them.</summary>
public sealed class BoolToVisibilityConverter : IValueConverter
{
    public object Convert(object value, Type targetType, object parameter, string language)
    {
        var visible = value is true;
        if (string.Equals(parameter as string, "invert", StringComparison.OrdinalIgnoreCase))
        {
            visible = !visible;
        }

        return visible ? Visibility.Visible : Visibility.Collapsed;
    }

    public object ConvertBack(object value, Type targetType, object parameter, string language) =>
        value is Visibility.Visible;
}

/// <summary>A non-empty string shows; an empty one collapses.</summary>
public sealed class StringToVisibilityConverter : IValueConverter
{
    public object Convert(object value, Type targetType, object parameter, string language)
    {
        var visible = value is string text && !string.IsNullOrWhiteSpace(text);
        if (string.Equals(parameter as string, "invert", StringComparison.OrdinalIgnoreCase))
        {
            visible = !visible;
        }

        return visible ? Visibility.Visible : Visibility.Collapsed;
    }

    public object ConvertBack(object value, Type targetType, object parameter, string language) =>
        value is Visibility.Visible ? "" : "";
}

/// <summary>Seconds to 12:34, or 1:02:03 once there is an hour.</summary>
public sealed class SecondsTextConverter : IValueConverter
{
    public object Convert(object value, Type targetType, object parameter, string language)
    {
        var seconds = value switch
        {
            double number => number,
            float number => number,
            int number => number,
            long number => number,
            _ => 0,
        };

        return Format.Time(seconds);
    }

    public object ConvertBack(object value, Type targetType, object parameter, string language) => 0d;
}

/// <summary>Seconds left to "23m left".</summary>
public sealed class RemainingTextConverter : IValueConverter
{
    public object Convert(object value, Type targetType, object parameter, string language) =>
        value switch
        {
            Core.Models.WatchProgress { IsUpNext: true } => "Next episode",
            Core.Models.WatchProgress progress => Format.Remaining(progress.RemainingSeconds),
            _ => "",
        };

    public object ConvertBack(object value, Type targetType, object parameter, string language) => 0d;
}

/// <summary>A moment to "just now", "Yesterday" or a date.</summary>
public sealed class TimeAgoConverter : IValueConverter
{
    public object Convert(object value, Type targetType, object parameter, string language) =>
        value is DateTimeOffset moment ? Format.TimeAgo(moment) : "";

    public object ConvertBack(object value, Type targetType, object parameter, string language) =>
        DateTimeOffset.MinValue;
}

/// <summary>0..1 to a percentage for a plain TextBlock.</summary>
public sealed class FractionTextConverter : IValueConverter
{
    public object Convert(object value, Type targetType, object parameter, string language)
    {
        var fraction = value switch
        {
            double number => number,
            float number => number,
            _ => 0,
        };
        return $"{Math.Clamp(fraction, 0, 1) * 100:0}%";
    }

    public object ConvertBack(object value, Type targetType, object parameter, string language) => 0d;
}
