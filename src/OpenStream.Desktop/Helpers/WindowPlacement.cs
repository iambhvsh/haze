using System;
using System.IO;
using Microsoft.UI.Windowing;
using OpenStream.Core.Services;
using Windows.Graphics;

namespace OpenStream.Helpers;

public sealed class WindowPlacementState
{
    public int X { get; set; }

    public int Y { get; set; }

    public int Width { get; set; } = 1280;

    public int Height { get; set; } = 840;

    public bool Maximized { get; set; }

    /// <summary>The sidebar taken away completely, icons included.</summary>
    public bool SidebarHidden { get; set; }

    /// <summary>Open with its labels, or only the icons. A narrow window always shows only the
    /// icons and does not change this.</summary>
    public bool SidebarOpen { get; set; } = true;
}

/// <summary>Remembers where the window was and how its sidebar was left, and keeps a broken rectangle off screen.</summary>
public static class WindowPlacement
{
    private static readonly string FilePath = Path.Combine(DataPaths.Root, "window.json");

    public static WindowPlacementState Load()
    {
        var state = JsonFile.Load(FilePath, () => new WindowPlacementState());
        if (state.Width < 820 || state.Height < 580 || state.Width > 6000 || state.Height > 4000)
        {
            return new WindowPlacementState
            {
                SidebarHidden = state.SidebarHidden,
                SidebarOpen = state.SidebarOpen,
            };
        }

        return state;
    }

    public static void Apply(AppWindow window, WindowPlacementState state)
    {
        try
        {
            if (state.X is 0 && state.Y is 0)
            {
                var area = DisplayArea.GetFromWindowId(window.Id, DisplayAreaFallback.Primary).WorkArea;
                var width = Math.Min(state.Width, area.Width);
                var height = Math.Min(state.Height, area.Height);
                window.MoveAndResize(new RectInt32(
                    area.X + (area.Width - width) / 2,
                    area.Y + (area.Height - height) / 2,
                    width,
                    height));
                return;
            }

            var display = DisplayArea.GetFromRect(
                new RectInt32(state.X, state.Y, state.Width, state.Height),
                DisplayAreaFallback.Primary);
            var work = display.WorkArea;
            if (state.X + state.Width < work.X + 80 ||
                state.Y + state.Height < work.Y + 80 ||
                state.X > work.X + work.Width - 80 ||
                state.Y > work.Y + work.Height - 80)
            {
                state.X = work.X + 40;
                state.Y = work.Y + 40;
            }

            window.MoveAndResize(new RectInt32(state.X, state.Y, state.Width, state.Height));
        }
        catch (Exception)
        {
            window.Resize(new SizeInt32(1280, 840));
        }
    }

    public static void Save(AppWindow window, WindowPlacementState state)
    {
        try
        {
            if (window.Presenter is OverlappedPresenter presenter &&
                presenter.State == OverlappedPresenterState.Maximized)
            {
                state.Maximized = true;
            }
            else
            {
                state.Maximized = false;
                state.X = window.Position.X;
                state.Y = window.Position.Y;
                state.Width = window.Size.Width;
                state.Height = window.Size.Height;
            }

            JsonFile.Save(FilePath, state);
        }
        catch (Exception)
        {
        }
    }
}

/// <summary>A page that can reload its own data for Ctrl+R.</summary>
public interface IRefreshable
{
    Task RefreshAsync();
}
