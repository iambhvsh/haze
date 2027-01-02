package `in`.iambhvsh.haze.presentation.player

import android.content.Context
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.domain.model.StreamQuality
import `in`.iambhvsh.haze.domain.model.VideoServer

fun VideoServer.sourceQualityLabel(): String {
    val adaptive = streamType == "HLS" || streamType == "DASH"
    return when {
        quality == StreamQuality.UNKNOWN && adaptive -> "Adaptive"
        quality == StreamQuality.UNKNOWN -> "Quality unknown"
        adaptive -> "Up to ${quality.label}"
        else -> quality.label
    }
}

fun VideoServer.sourceQualityLabel(context: Context): String {
    val adaptive = streamType == "HLS" || streamType == "DASH"
    return when {
        quality == StreamQuality.UNKNOWN && adaptive -> context.getString(R.string.src_adaptive)
        quality == StreamQuality.UNKNOWN -> context.getString(R.string.player_quality_unknown)
        adaptive -> context.getString(R.string.src_up_to_quality, quality.label)
        else -> quality.label
    }
}

fun VideoServer.sourceSummary(): String = buildList {
    add(sourceQualityLabel())
    if (audio.label.isNotBlank()) add(audio.label)
    add(streamType)
}.joinToString(" · ")

fun VideoServer.sourceSummary(context: Context): String = buildList {
    add(sourceQualityLabel(context))
    val audioLabel = audio.labelRes?.let { context.getString(it) } ?: audio.label
    if (audioLabel.isNotBlank()) add(audioLabel)
    add(streamType)
}.joinToString(" · ")

fun VideoServer.repoLabel(context: Context): String? {
    val source = origin ?: return null
    return if (source.isOfficial) {
        context.getString(R.string.src_repo_official)
    } else {
        source.repoName.takeIf { it.isNotBlank() }
    }
}

fun VideoServer.sourceDetails(context: Context): String =
    listOf(sourceOrigin(context), sourceSummary(context)).filter { it.isNotBlank() }.joinToString(" · ")

fun VideoServer.sourceOrigin(context: Context): String = buildList {
    add(providerName)
    origin?.extensionName
        ?.takeIf { extension ->
            extension.isNotBlank() &&
                !extension.equals(providerName, ignoreCase = true) &&
                !extension.equals(name, ignoreCase = true)
        }
        ?.let(::add)
    repoLabel(context)?.let(::add)
}.filter { it.isNotBlank() }.joinToString(" · ")
