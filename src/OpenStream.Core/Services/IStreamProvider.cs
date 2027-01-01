using OpenStream.Core.Models;

namespace OpenStream.Core.Services;

/// <summary>One place streams can come from.</summary>
public interface IStreamProvider
{
    string Id { get; }

    string DisplayName { get; }

    int Priority { get; }

    Task<IReadOnlyList<StreamSource>> ResolveAsync(MediaIdentity identity, CancellationToken cancellation);
}

public sealed class StreamResolveException : Exception
{
    public StreamResolveException(string message, Exception? inner = null) : base(message, inner)
    {
    }
}
