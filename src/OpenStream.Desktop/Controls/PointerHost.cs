using System;
using Microsoft.UI.Input;
using Microsoft.UI.Xaml.Controls;

namespace OpenStream.Controls;

/// <summary>
/// A Grid that can hide the mouse pointer while it is over it. WinUI sets the pointer per element
/// and has no "none" shape, so this uses a transparent one that the build adds to OpenStream.exe
/// (OpenStreamAddBlankCursor in the project file).
/// </summary>
public sealed partial class PointerHost : Grid
{
    private const string BlankCursorName = "OPENSTREAM_BLANK";

    private static readonly Lazy<InputCursor?> Blank = new(LoadBlank);

    public bool IsPointerHidden
    {
        get => ProtectedCursor is not null;
        set => ProtectedCursor = value ? Blank.Value : null;
    }

    private static InputCursor? LoadBlank()
    {
        var exe = Environment.ProcessPath ?? "OpenStream.exe";
        Exception? problem = null;
        foreach (var make in new Func<InputCursor>[]
                 {
                     () => InputDesktopNamedResourceCursor.CreateFromModule(exe, BlankCursorName),
                     () => InputDesktopNamedResourceCursor.CreateFromModule(System.IO.Path.GetFileName(exe), BlankCursorName),
                     () => InputDesktopNamedResourceCursor.Create(BlankCursorName),
                 })
        {
            try
            {
                return make();
            }
            catch (Exception error)
            {
                problem = error;
            }
        }

        // The pointer simply stays, but the log says why.
        App.WriteError("hidden pointer", problem);
        return null;
    }
}
