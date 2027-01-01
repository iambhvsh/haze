using System.Net.Sockets;

namespace OpenStream.Core.Services;

/// <summary>The way out for everything the app sends. Each HTTP client gives
/// <see cref="ConnectAsync"/> to its handler, and the player goes through <see cref="PlayerProxy"/>,
/// so nothing slips back to the network's own DNS.</summary>
public static class Network
{
    public static AppDns Dns { get; } = new();

    public static async ValueTask<Stream> ConnectAsync(
        SocketsHttpConnectionContext context,
        CancellationToken cancellation) =>
        new NetworkStream(
            await Dns.ConnectAsync(context.DnsEndPoint.Host, context.DnsEndPoint.Port, cancellation).ConfigureAwait(false),
            ownsSocket: true);
}
