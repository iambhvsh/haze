using System.Runtime.InteropServices;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using WinRT;

namespace OpenStream.Playback;

/// <summary>
/// Where the picture is drawn. The player renders into a swap chain and this hands it to XAML, so
/// controls sit on top of the video like on any other element.
/// </summary>
public sealed unsafe class VideoSurface : Grid
{
    private static readonly Guid NativePanel = new("63aad0b8-7c24-40ff-85a8-640d944cc325");
    private static readonly Guid SwapChain2 = new("a8be2ac4-199f-4946-b331-79599fb98de7");

    private readonly SwapChainPanel _panel = new();
    private nint _swapChain;

    public VideoSurface()
    {
        Children.Add(_panel);
        _panel.SizeChanged += (_, _) => Resized?.Invoke(this);
        _panel.CompositionScaleChanged += (_, _) =>
        {
            ApplyScale();
            Resized?.Invoke(this);
        };
    }

    public event Action<VideoSurface>? Resized;

    /// <summary>Fill the space and crop, for the small picture in the player bar.</summary>
    public bool Fill { get; set; }

    /// <summary>The size in real pixels, never zero.</summary>
    public (int Width, int Height) PixelSize => (
        Math.Max(16, (int)Math.Round(_panel.ActualWidth * _panel.CompositionScaleX)),
        Math.Max(16, (int)Math.Round(_panel.ActualHeight * _panel.CompositionScaleY)));

    /// <summary>Shows the swap chain, or nothing for zero. The panel keeps its own reference.</summary>
    internal void Show(nint swapChain)
    {
        if (_swapChain == swapChain)
        {
            return;
        }

        var panel = ((IWinRTObject)_panel).NativeObject.ThisPtr;
        Marshal.ThrowExceptionForHR(Marshal.QueryInterface(panel, in NativePanel, out var native));
        try
        {
            var setSwapChain = (delegate* unmanaged[Stdcall]<nint, nint, int>)(*(nint**)native)[3];
            Marshal.ThrowExceptionForHR(setSwapChain(native, swapChain));
            _swapChain = swapChain;
        }
        finally
        {
            Marshal.Release(native);
        }

        ApplyScale();
    }

    /// <summary>The picture is rendered in real pixels while XAML lays out in scaled ones, so
    /// the swap chain has to be shrunk by the display scale or it would draw too large.</summary>
    private void ApplyScale()
    {
        if (_swapChain == 0 || Marshal.QueryInterface(_swapChain, in SwapChain2, out var chain) < 0)
        {
            return;
        }

        try
        {
            var matrix = stackalloc float[6] { 1 / _panel.CompositionScaleX, 0, 0, 1 / _panel.CompositionScaleY, 0, 0 };
            var setMatrix = (delegate* unmanaged[Stdcall]<nint, float*, int>)(*(nint**)chain)[34];
            _ = setMatrix(chain, matrix);
        }
        finally
        {
            Marshal.Release(chain);
        }
    }
}
