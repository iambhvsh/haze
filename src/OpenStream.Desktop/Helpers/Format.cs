using System;
using System.Globalization;

namespace OpenStream.Helpers;

public static class Format
{
    /// <summary>Seconds to 12:34, or 1:02:03 once the length needs an hour.</summary>
    public static string Time(double seconds)
    {
        if (double.IsNaN(seconds) || double.IsInfinity(seconds) || seconds <= 0)
        {
            return "0:00";
        }

        var total = (int)Math.Floor(seconds);
        var hours = total / 3600;
        var minutes = total % 3600 / 60;
        var rest = total % 60;
        return hours > 0
            ? $"{hours}:{minutes:00}:{rest:00}"
            : $"{minutes}:{rest:00}";
    }

    /// <summary>"23m left" for a film that still has a way to go.</summary>
    public static string Remaining(double seconds)
    {
        if (seconds <= 0)
        {
            return "Finished";
        }

        if (seconds < 60)
        {
            return "Less than a minute left";
        }

        var minutes = (int)Math.Round(seconds / 60);
        if (minutes < 60)
        {
            return $"{minutes}m left";
        }

        var hours = minutes / 60;
        var rest = minutes % 60;
        return rest == 0 ? $"{hours}h left" : $"{hours}h {rest}m left";
    }

    public static string TimeAgo(DateTimeOffset moment)
    {
        var local = moment.ToLocalTime();
        var now = DateTimeOffset.Now;
        var delta = now - local;
        if (delta < TimeSpan.FromMinutes(1))
        {
            return "just now";
        }

        if (delta < TimeSpan.FromHours(1))
        {
            return $"{(int)delta.TotalMinutes} min ago";
        }

        if (local.Date == now.Date)
        {
            return $"{(int)delta.TotalHours} h ago";
        }

        if (local.Date == now.Date.AddDays(-1))
        {
            return "Yesterday";
        }

        if (delta < TimeSpan.FromDays(7))
        {
            return local.ToString("dddd", CultureInfo.CurrentCulture);
        }

        return local.ToString("d MMM yyyy", CultureInfo.CurrentCulture);
    }

    public static string Date(DateTimeOffset moment) =>
        moment.ToLocalTime().ToString("d MMM yyyy", CultureInfo.CurrentCulture);

    public static string Date(DateOnly? date) =>
        date?.ToString("d MMM yyyy", CultureInfo.CurrentCulture) ?? "";

    public static string Count(int value, string singular, string? plural = null) =>
        value == 1 ? $"1 {singular}" : $"{value} {plural ?? singular + "s"}";

    public static string Runtime(double seconds) => Time(seconds);
}
