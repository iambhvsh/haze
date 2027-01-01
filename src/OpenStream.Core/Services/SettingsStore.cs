using System.Globalization;
using OpenStream.Core.Models;

namespace OpenStream.Core.Services;

/// <summary>The settings file and the event every open page follows.</summary>
public sealed class SettingsStore
{
    private readonly object _gate = new();
    private AppSettings _current;

    public SettingsStore()
    {
        DataPaths.EnsureCreated();
        _current = JsonFile.Load(DataPaths.SettingsFile, () => new AppSettings());
        Normalize(_current);
        Save();
    }

    public event Action<AppSettings>? Changed;

    public AppSettings Current
    {
        get
        {
            lock (_gate)
            {
                return _current.Clone();
            }
        }
    }

    /// <summary>The region TMDB searches in: the choice, else Windows' region, else US.</summary>
    public string EffectiveRegion
    {
        get
        {
            var chosen = Current.Region;
            if (!string.IsNullOrWhiteSpace(chosen))
            {
                return chosen.Trim().ToUpperInvariant();
            }

            try
            {
                var region = RegionInfo.CurrentRegion.TwoLetterISORegionName;
                if (!string.IsNullOrWhiteSpace(region))
                {
                    return region.ToUpperInvariant();
                }
            }
            catch (Exception)
            {
            }

            return "US";
        }
    }

    public void Update(Action<AppSettings> change)
    {
        AppSettings next;
        lock (_gate)
        {
            next = _current.Clone();
            change(next);
            Normalize(next);
            _current = next;
            JsonFile.Save(DataPaths.SettingsFile, next);
        }

        Changed?.Invoke(next.Clone());
    }

    private void Save()
    {
        lock (_gate)
        {
            JsonFile.Save(DataPaths.SettingsFile, _current);
        }
    }

    private static void Normalize(AppSettings settings)
    {
        settings.Language = string.IsNullOrWhiteSpace(settings.Language) ? "en-US" : settings.Language.Trim();
        settings.Region = settings.Region?.Trim().ToUpperInvariant() ?? "";
        settings.PreferredSubtitleLanguage = string.IsNullOrWhiteSpace(settings.PreferredSubtitleLanguage)
            ? "English"
            : settings.PreferredSubtitleLanguage.Trim();
        settings.PreferredAudioLanguage = settings.PreferredAudioLanguage?.Trim() ?? "";
        settings.StreamQualityCap = settings.StreamQualityCap switch
        {
            < 0 => 0,
            > 2160 => 2160,
            _ => settings.StreamQualityCap,
        };
        settings.Volume = Math.Clamp(settings.Volume, 0, 100);
        settings.VolumeBoost = Math.Clamp(settings.VolumeBoost, 100, 300);
        settings.AnimeAudioLanguage = settings.AnimeAudioLanguage?.Trim() ?? "";
        settings.MetadataCacheHours = Math.Clamp(settings.MetadataCacheHours, 0, 168);
        settings.DisabledSources ??= [];
        settings.EnabledSources ??= [];
        settings.CustomAddons ??= [];
        settings.SubtitleScale = settings.SubtitleScale is >= 0.5 and <= 2.5 ? settings.SubtitleScale : 1;
        settings.Dns = Enum.IsDefined(settings.Dns) ? settings.Dns : DnsProvider.AdGuard;
        settings.StartPage = settings.StartPage switch
        {
            "Home" or "Browse" or "Search" or "Watch Later" or "History" or "Calendar" or "Downloads" or "Settings" => settings.StartPage,
            _ => "Home",
        };
    }
}

