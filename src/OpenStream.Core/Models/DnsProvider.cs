namespace OpenStream.Core.Models;

/// <summary>
/// Who turns a site's name into an address, as on Android. Some internet providers answer wrongly
/// for TMDB, so the default asks AdGuard over an encrypted connection instead of the network. Its
/// unfiltered server is used, because a filtering one could block a source.
/// </summary>
public enum DnsProvider
{
    AdGuard,
    Cloudflare,
    Google,

    /// <summary>Whatever Windows is set to use.</summary>
    System,
}
