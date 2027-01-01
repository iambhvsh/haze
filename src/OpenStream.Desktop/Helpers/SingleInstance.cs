using System.IO.Pipes;
using System.Runtime.InteropServices;
using System.Security.Cryptography;
using System.Text;
using OpenStream.Core.Services;

namespace OpenStream.Helpers;

/// <summary>Two copies would overwrite each other's library, so a second start hands its files to
/// the first and closes. Copies with different data folders do not affect each other.</summary>
internal static class SingleInstance
{
    private static readonly string Name = "OpenStream-" + Convert.ToHexString(
        SHA256.HashData(Encoding.UTF8.GetBytes(DataPaths.Root.ToUpperInvariant())))[..16];

    // Held for as long as the app runs.
    private static Mutex? _mutex;

    public static bool TryClaim(string[] arguments)
    {
        _mutex = new Mutex(true, Name, out var first);
        if (first)
        {
            return true;
        }

        try
        {
            using var pipe = new NamedPipeClientStream(".", Name, PipeDirection.Out, PipeOptions.CurrentUserOnly);
            pipe.Connect(3000);
            AllowSetForegroundWindow(-1);
            using var writer = new StreamWriter(pipe, new UTF8Encoding(false));
            writer.Write(string.Join('\n', arguments));
        }
        catch (Exception error) when (error is IOException or TimeoutException or UnauthorizedAccessException)
        {
        }

        return false;
    }

    public static void Listen(Action<string[]> received) => new Thread(() =>
    {
        while (true)
        {
            try
            {
                using var pipe = new NamedPipeServerStream(
                    Name, PipeDirection.In, 1, PipeTransmissionMode.Byte, PipeOptions.CurrentUserOnly);
                pipe.WaitForConnection();
                using var reader = new StreamReader(pipe, Encoding.UTF8);
                received(reader.ReadToEnd().Split('\n', StringSplitOptions.RemoveEmptyEntries));
            }
            catch (Exception error)
            {
                App.WriteError("second start", error);
                Thread.Sleep(1000);
            }
        }
    })
    {
        IsBackground = true,
        Name = "second start",
    }.Start();

    [DllImport("user32.dll")]
    private static extern bool AllowSetForegroundWindow(int process);
}
