using OpenStream.Core.Models;
using Microsoft.UI.Xaml;

namespace OpenStream.Helpers;

/// <summary>The chosen theme, applied to the shell and remembered for the next launch.</summary>
public static class ShellChrome
{
    public static void ApplyTheme()
    {
        if (App.Shell?.Content is FrameworkElement content)
        {
            content.RequestedTheme = App.Settings.Current.Theme switch
            {
                AppTheme.Light => ElementTheme.Light,
                AppTheme.Dark => ElementTheme.Dark,
                _ => ElementTheme.Default,
            };
        }
    }
}
