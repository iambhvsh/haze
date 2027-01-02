package `in`.iambhvsh.haze.data.streaming

import `in`.iambhvsh.haze.domain.model.VideoServer

/**
 * Allows only `http`/`https` URLs with a host (LAN addresses permitted).
 * Blocks `file:`, `content:`, `asset:`, and `data:` so untrusted sources cannot read app-private
 * files via Media3 DefaultDataSource or expose them over the Cast proxy.
 */
fun String.isRemoteMediaUrl(): Boolean {
    val trimmed = trim()
    val schemeEnd = trimmed.indexOf("://")
    if (schemeEnd <= 0) return false
    val scheme = trimmed.substring(0, schemeEnd).lowercase()
    if (scheme != "http" && scheme != "https") return false
    val authority = trimmed.substring(schemeEnd + 3)
        .substringBefore('/')
        .substringBefore('?')
        .substringBefore('#')
        .substringAfterLast('@')
    val host = if (authority.startsWith('[')) authority.substringAfter('[').substringBefore(']') else authority.substringBefore(':')
    return host.isNotBlank()
}

internal fun List<VideoServer>.withRemoteUrlsOnly(): List<VideoServer> = mapNotNull { server ->
    if (!server.url.isRemoteMediaUrl()) return@mapNotNull null
    if (server.subtitles.all { it.url.isRemoteMediaUrl() }) server
    else server.copy(subtitles = server.subtitles.filter { it.url.isRemoteMediaUrl() })
}
