using System;
using System.IO;

namespace OpenStream.Helpers;

/// <summary>
/// Reads the Android repo's local.properties while the desktop build lives inside that repo.
/// It is a development convenience only; a published build has no file to find.
/// </summary>
public static class LocalProperties
{
    public static string? Read(string name)
    {
        try
        {
            var directory = new DirectoryInfo(AppContext.BaseDirectory);
            for (var level = 0; level < 10 && directory is not null; level++)
            {
                var file = Path.Combine(directory.FullName, "local.properties");
                if (File.Exists(file))
                {
                    foreach (var line in File.ReadAllLines(file))
                    {
                        var trimmed = line.Trim();
                        if (trimmed.Length == 0 || trimmed.StartsWith("#", StringComparison.Ordinal))
                        {
                            continue;
                        }

                        var separator = trimmed.IndexOf('=');
                        if (separator <= 0)
                        {
                            continue;
                        }

                        var key = trimmed[..separator].Trim();
                        if (string.Equals(key, name, StringComparison.Ordinal))
                        {
                            var value = trimmed[(separator + 1)..].Trim();
                            if (value.Length >= 2 && value[0] == '"' && value[^1] == '"')
                            {
                                value = value[1..^1];
                            }

                            return value;
                        }
                    }
                }

                directory = directory.Parent;
            }
        }
        catch (Exception)
        {
        }

        return null;
    }
}
