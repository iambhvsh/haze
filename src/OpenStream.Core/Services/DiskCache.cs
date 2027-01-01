using System.Security.Cryptography;
using System.Text;

namespace OpenStream.Core.Services;

/// <summary>A folder of files named by a hash of their key. The file's own time is its age. A
/// cache never fails loudly: a problem reading it is a miss.</summary>
public sealed class DiskCache
{
    private readonly string _folder;

    public DiskCache(string folder)
    {
        _folder = folder;
    }

    public string PathOf(string key) =>
        Path.Combine(_folder, Convert.ToHexString(SHA256.HashData(Encoding.UTF8.GetBytes(key)))[..40]);

    public async Task<(string Text, DateTimeOffset Fetched)?> ReadTextAsync(string key, CancellationToken cancellation)
    {
        var path = PathOf(key);
        try
        {
            return File.Exists(path)
                ? (await File.ReadAllTextAsync(path, cancellation), new DateTimeOffset(File.GetLastWriteTimeUtc(path), TimeSpan.Zero))
                : null;
        }
        catch (Exception error) when (error is IOException or UnauthorizedAccessException)
        {
            return null;
        }
    }

    public async Task WriteAsync(string key, byte[] bytes)
    {
        var path = PathOf(key);
        var temporary = path + "." + Guid.NewGuid().ToString("N")[..8] + ".tmp";
        try
        {
            Directory.CreateDirectory(_folder);
            await File.WriteAllBytesAsync(temporary, bytes);
            File.Move(temporary, path, true);
        }
        catch (Exception error) when (error is IOException or UnauthorizedAccessException)
        {
            TryDelete(temporary);
        }
    }

    public static void Touch(string path)
    {
        try
        {
            File.SetLastWriteTimeUtc(path, DateTime.UtcNow);
        }
        catch (Exception error) when (error is IOException or UnauthorizedAccessException)
        {
        }
    }

    public void Clear() => Trim(TimeSpan.Zero, 0);

    /// <summary>Drops files past the age limit, then the oldest until the folder fits.</summary>
    public void Trim(TimeSpan maxAge, long maxBytes)
    {
        try
        {
            if (!Directory.Exists(_folder))
            {
                return;
            }

            long total = 0;
            foreach (var file in new DirectoryInfo(_folder).EnumerateFiles().OrderByDescending(item => item.LastWriteTimeUtc).ToArray())
            {
                total += file.Length;
                if (total > maxBytes || DateTime.UtcNow - file.LastWriteTimeUtc > maxAge)
                {
                    TryDelete(file.FullName);
                }
            }
        }
        catch (Exception error) when (error is IOException or UnauthorizedAccessException)
        {
        }
    }

    private static void TryDelete(string path)
    {
        try
        {
            File.Delete(path);
        }
        catch (Exception error) when (error is IOException or UnauthorizedAccessException)
        {
        }
    }
}
