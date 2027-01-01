using System.Runtime.CompilerServices;
using System.Runtime.InteropServices;
using System.Text;
using OpenStream.Core.Services;

namespace OpenStream.Playback;

/// <summary>
/// A thin wrapper over libmpv. Commands are queued, so a slow stream can never freeze the window,
/// and every event is raised on libmpv's own thread.
/// </summary>
internal sealed unsafe class MpvPlayer : IDisposable
{
    private const string Library = "libmpv-2.dll";

    private readonly nint _handle;
    private readonly Thread _events;
    private volatile bool _closing;
    private string? _path;

    public MpvPlayer(IReadOnlyDictionary<string, string> options)
    {
        _handle = mpv_create();
        if (_handle == 0)
        {
            throw new InvalidOperationException("The player could not start.");
        }

        foreach (var (name, value) in options)
        {
            // An option a future build renames is not worth failing over.
            _ = mpv_set_option_string(_handle, Utf8(name), Utf8(value));
        }

        var error = mpv_initialize(_handle);
        if (error < 0)
        {
            mpv_terminate_destroy(_handle);
            throw new InvalidOperationException("The player could not start: " + ErrorText(error));
        }

        _events = new Thread(Run) { IsBackground = true, Name = "mpv events" };
    }

    public event Action<string, object?>? PropertyChanged;

    public event Action<string>? FileLoaded;

    public event Action<string?, MpvEnd, string>? FileEnded;

    public event Action? VideoChanged;

    public event Action? PlaybackRestarted;

    public void Start(IEnumerable<(string Name, MpvFormat Format)> observed)
    {
        foreach (var (name, format) in observed)
        {
            _ = mpv_observe_property(_handle, 0, Utf8(name), (int)format);
        }

        _events.Start();
    }

    /// <summary>Lets the player open "osfile://name" through <paramref name="open"/>.</summary>
    public void ServeFiles(Func<string, RemoteFile.Reader?> open)
    {
        _open = GCHandle.Alloc(open);
        _ = mpv_stream_cb_add_ro(_handle, Utf8("osfile"), GCHandle.ToIntPtr(_open), &OpenFile);
    }

    private GCHandle _open;

    private static RemoteFile.Reader Reader(nint cookie) => (RemoteFile.Reader)GCHandle.FromIntPtr(cookie).Target!;

    // Called by the player on its own threads. An exception must never cross back into it.
    [UnmanagedCallersOnly(CallConvs = [typeof(CallConvCdecl)])]
    private static int OpenFile(nint data, nint address, StreamCallbacks* callbacks)
    {
        try
        {
            var open = (Func<string, RemoteFile.Reader?>)GCHandle.FromIntPtr(data).Target!;
            if (open(Marshal.PtrToStringUTF8(address) ?? "") is not { } reader)
            {
                return -13;
            }

            callbacks->Cookie = GCHandle.ToIntPtr(GCHandle.Alloc(reader));
            callbacks->Read = &ReadFile;
            callbacks->Seek = &SeekFile;
            callbacks->Size = &SizeFile;
            callbacks->Close = &CloseFile;
            callbacks->Cancel = &CancelFile;
            return 0;
        }
        catch (Exception)
        {
            return -13;
        }
    }

    [UnmanagedCallersOnly(CallConvs = [typeof(CallConvCdecl)])]
    private static long ReadFile(nint cookie, byte* buffer, ulong size)
    {
        try
        {
            return Reader(cookie).Read(new Span<byte>(buffer, (int)Math.Min(size, int.MaxValue)));
        }
        catch (Exception)
        {
            return -1;
        }
    }

    [UnmanagedCallersOnly(CallConvs = [typeof(CallConvCdecl)])]
    private static long SeekFile(nint cookie, long position) => Reader(cookie).Seek(position) ? position : -12;

    [UnmanagedCallersOnly(CallConvs = [typeof(CallConvCdecl)])]
    private static long SizeFile(nint cookie) => Reader(cookie).Length;

    [UnmanagedCallersOnly(CallConvs = [typeof(CallConvCdecl)])]
    private static void CancelFile(nint cookie)
    {
        try
        {
            Reader(cookie).Cancel();
        }
        catch (Exception)
        {
        }
    }

    [UnmanagedCallersOnly(CallConvs = [typeof(CallConvCdecl)])]
    private static void CloseFile(nint cookie)
    {
        try
        {
            Reader(cookie).Dispose();
        }
        catch (Exception)
        {
        }

        GCHandle.FromIntPtr(cookie).Free();
    }

    public void Command(params string[] args)
    {
        if (_closing)
        {
            return;
        }

        var pointers = new nint[args.Length + 1];
        try
        {
            for (var index = 0; index < args.Length; index++)
            {
                pointers[index] = Marshal.StringToCoTaskMemUTF8(args[index]);
            }

            fixed (nint* list = pointers)
            {
                _ = mpv_command_async(_handle, 0, list);
            }
        }
        finally
        {
            foreach (var pointer in pointers)
            {
                Marshal.FreeCoTaskMem(pointer);
            }
        }
    }

    public void Set(string property, string value) => Command("set", property, value);

    /// <summary>Waits for the player's core. Only call it from the event thread.</summary>
    public string? Get(string property)
    {
        var text = mpv_get_property_string(_handle, Utf8(property));
        if (text == 0)
        {
            return null;
        }

        var value = Marshal.PtrToStringUTF8(text);
        mpv_free(text);
        return value;
    }

    private void Run()
    {
        while (!_closing)
        {
            var next = (Event*)mpv_wait_event(_handle, 1);
            try
            {
                switch (next->Id)
                {
                    case 1:
                        return;
                    case 6:
                        _path = Get("path");
                        break;
                    case 7:
                        var end = (EndFile*)next->Data;
                        FileEnded?.Invoke(_path, (MpvEnd)end->Reason, end->Error < 0 ? ErrorText(end->Error) : "");
                        break;
                    case 8:
                        FileLoaded?.Invoke(_path ?? "");
                        break;
                    case 17:
                        VideoChanged?.Invoke();
                        break;
                    case 21:
                        PlaybackRestarted?.Invoke();
                        break;
                    case 22:
                        var property = (Property*)next->Data;
                        PropertyChanged?.Invoke(Marshal.PtrToStringUTF8(property->Name) ?? "", Read(property));
                        break;
                }
            }
            catch (Exception error)
            {
                App.WriteError("player event", error);
            }
        }
    }

    private static object? Read(Property* property) => property->Data == 0 ? null : (MpvFormat)property->Format switch
    {
        MpvFormat.Text => Marshal.PtrToStringUTF8(*(nint*)property->Data),
        MpvFormat.Flag => *(int*)property->Data != 0,
        MpvFormat.Whole => *(long*)property->Data,
        MpvFormat.Number => *(double*)property->Data,
        _ => null,
    };

    private static string ErrorText(int error) => Marshal.PtrToStringUTF8(mpv_error_string(error)) ?? "";

    private static byte[] Utf8(string value) => Encoding.UTF8.GetBytes(value + "\0");

    public void Dispose()
    {
        if (_closing)
        {
            return;
        }

        _closing = true;
        mpv_wakeup(_handle);
        if (_events.IsAlive)
        {
            _events.Join(2000);
        }

        mpv_terminate_destroy(_handle);
        if (_open.IsAllocated)
        {
            _open.Free();
        }
    }

    [StructLayout(LayoutKind.Sequential)]
    private struct Event
    {
        public int Id;
        public int Error;
        public ulong Reply;
        public nint Data;
    }

    [StructLayout(LayoutKind.Sequential)]
    private struct EndFile
    {
        public int Reason;
        public int Error;
    }

    [StructLayout(LayoutKind.Sequential)]
    private struct Property
    {
        public nint Name;
        public int Format;
        public nint Data;
    }

    [StructLayout(LayoutKind.Sequential)]
    private struct StreamCallbacks
    {
        public nint Cookie;
        public delegate* unmanaged[Cdecl]<nint, byte*, ulong, long> Read;
        public delegate* unmanaged[Cdecl]<nint, long, long> Seek;
        public delegate* unmanaged[Cdecl]<nint, long> Size;
        public delegate* unmanaged[Cdecl]<nint, void> Close;
        public delegate* unmanaged[Cdecl]<nint, void> Cancel;
    }

    [DllImport(Library)] private static extern int mpv_stream_cb_add_ro(
        nint handle, byte[] protocol, nint data, delegate* unmanaged[Cdecl]<nint, nint, StreamCallbacks*, int> open);
    [DllImport(Library)] private static extern nint mpv_create();
    [DllImport(Library)] private static extern int mpv_initialize(nint handle);
    [DllImport(Library)] private static extern void mpv_terminate_destroy(nint handle);
    [DllImport(Library)] private static extern void mpv_wakeup(nint handle);
    [DllImport(Library)] private static extern int mpv_set_option_string(nint handle, byte[] name, byte[] value);
    [DllImport(Library)] private static extern int mpv_command_async(nint handle, ulong reply, nint* args);
    [DllImport(Library)] private static extern nint mpv_get_property_string(nint handle, byte[] name);
    [DllImport(Library)] private static extern int mpv_observe_property(nint handle, ulong reply, byte[] name, int format);
    [DllImport(Library)] private static extern nint mpv_wait_event(nint handle, double timeout);
    [DllImport(Library)] private static extern nint mpv_error_string(int error);
    [DllImport(Library)] private static extern void mpv_free(nint data);
}

internal enum MpvFormat
{
    Text = 1,
    Flag = 3,
    Whole = 4,
    Number = 5,
}

internal enum MpvEnd
{
    Finished = 0,
    Stopped = 2,
    Quit = 3,
    Failed = 4,
    Redirected = 5,
}
