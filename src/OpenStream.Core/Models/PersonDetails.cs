using OpenStream.Core.Services;

namespace OpenStream.Core.Models;

/// <summary>A person page: who they are and the titles they are known for.</summary>
public sealed record PersonDetails
{
    public int Id { get; init; }

    public string Name { get; init; } = "";

    public string? Biography { get; init; }

    public string? Birthday { get; init; }

    public string? Deathday { get; init; }

    public string? PlaceOfBirth { get; init; }

    public string? KnownForDepartment { get; init; }

    public string? ProfilePath { get; init; }

    public string? ProfileUrl => TmdbImage.Profile(ProfilePath, 342);

    public IReadOnlyList<PersonCredit> Credits { get; init; } = [];

    public string? LifetimeText
    {
        get
        {
            if (string.IsNullOrWhiteSpace(Birthday))
            {
                return null;
            }

            return string.IsNullOrWhiteSpace(Deathday)
                ? $"Born {Birthday}"
                : $"Born {Birthday}  \u00B7  Died {Deathday}";
        }
    }
}

public sealed record PersonCredit(MediaItem Media, string? Character);

