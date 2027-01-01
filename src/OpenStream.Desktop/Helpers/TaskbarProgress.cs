using System.Runtime.InteropServices;

namespace OpenStream.Helpers;

/// <summary>Download progress on the app's taskbar button.</summary>
internal sealed class TaskbarProgress
{
    private readonly nint _window;
    private readonly ITaskbarList3? _taskbar;
    private int _shown = -1;

    public TaskbarProgress(nint window)
    {
        _window = window;
        try
        {
            _taskbar = (ITaskbarList3)new TaskbarList();
            _taskbar.HrInit();
        }
        catch (Exception error) when (error is COMException or InvalidCastException)
        {
        }
    }

    /// <summary>A share from 0 to 1, or null for no bar.</summary>
    public void Show(double? share)
    {
        var step = share is { } value ? (int)(value * 100) : -1;
        if (step == _shown || _taskbar is null)
        {
            return;
        }

        _shown = step;
        _taskbar.SetProgressState(_window, step < 0 ? 0 : 2);
        if (step >= 0)
        {
            _taskbar.SetProgressValue(_window, (ulong)step, 100);
        }
    }

    [ComImport, Guid("56FDF344-FD6D-11d0-958A-006097C9A090")]
    private class TaskbarList;

    [ComImport, Guid("ea1afb91-9e28-4b86-90e9-9e9f8a5eefaf"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
    private interface ITaskbarList3
    {
        void HrInit();
        void AddTab(nint window);
        void DeleteTab(nint window);
        void ActivateTab(nint window);
        void SetActiveAlt(nint window);
        void MarkFullscreenWindow(nint window, [MarshalAs(UnmanagedType.Bool)] bool fullScreen);
        void SetProgressValue(nint window, ulong completed, ulong total);
        void SetProgressState(nint window, int state);
    }
}
