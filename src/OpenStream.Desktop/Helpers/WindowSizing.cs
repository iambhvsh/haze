using System;
using System.Runtime.InteropServices;

namespace OpenStream.Helpers;

/// <summary>Stops the window being dragged smaller than the shell can lay out. WinUI has no
/// minimum-size API, so WM_GETMINMAXINFO is answered through a small window-proc subclass.
/// Pages still reflow on their own; this is the floor under that.</summary>
internal static class WindowSizing
{
    private const uint WM_GETMINMAXINFO = 0x0024;
    private const int GWLP_WNDPROC = -4;

    [StructLayout(LayoutKind.Sequential)]
    private struct POINT
    {
        public int X;
        public int Y;
    }

    [StructLayout(LayoutKind.Sequential)]
    private struct MINMAXINFO
    {
        public POINT Reserved;
        public POINT MaxSize;
        public POINT MaxPosition;
        public POINT MinTrackSize;
        public POINT MaxTrackSize;
    }

    private delegate nint WindowProc(nint hwnd, uint msg, nint wParam, nint lParam);

    [DllImport("user32.dll", EntryPoint = "SetWindowLongPtrW", SetLastError = true)]
    private static extern nint SetWindowLongPtr(nint hWnd, int nIndex, nint dwNewLong);

    [DllImport("user32.dll", EntryPoint = "CallWindowProcW")]
    private static extern nint CallWindowProc(nint previous, nint hWnd, uint msg, nint wParam, nint lParam);

    [DllImport("user32.dll")]
    private static extern uint GetDpiForWindow(nint hwnd);

    // The delegate and the previous proc have to outlive the call: Windows holds the pointer.
    private static WindowProc? _proc;
    private static nint _previous;
    private static int _minWidth;
    private static int _minHeight;

    /// <summary>The small always-on-top window may go below the usual minimum.</summary>
    public static bool Relaxed { get; set; }

    /// <summary>The smallest the window may be dragged, in device-independent pixels.</summary>
    public static void Apply(nint hwnd, int minWidthDip, int minHeightDip)
    {
        if (hwnd == 0)
        {
            return;
        }

        _minWidth = minWidthDip;
        _minHeight = minHeightDip;
        _proc = OnMessage;
        _previous = SetWindowLongPtr(hwnd, GWLP_WNDPROC, Marshal.GetFunctionPointerForDelegate(_proc));
    }

    private static nint OnMessage(nint hwnd, uint msg, nint wParam, nint lParam)
    {
        if (msg == WM_GETMINMAXINFO && !Relaxed)
        {
            var scale = GetDpiForWindow(hwnd) / 96.0;
            var info = Marshal.PtrToStructure<MINMAXINFO>(lParam);
            info.MinTrackSize.X = (int)Math.Ceiling(_minWidth * scale);
            info.MinTrackSize.Y = (int)Math.Ceiling(_minHeight * scale);
            Marshal.StructureToPtr(info, lParam, false);
            return 0;
        }

        return CallWindowProc(_previous, hwnd, msg, wParam, lParam);
    }
}
