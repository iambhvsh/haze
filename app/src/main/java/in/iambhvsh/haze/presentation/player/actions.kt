package `in`.iambhvsh.haze.presentation.player

import androidx.lifecycle.viewModelScope
import `in`.iambhvsh.haze.data.local.entity.DownloadEntity
import `in`.iambhvsh.haze.data.remote.model.SubtitleDto
import `in`.iambhvsh.haze.data.streaming.ServerChoice
import `in`.iambhvsh.haze.domain.model.VideoServer
import `in`.iambhvsh.haze.domain.model.WatchProgress
import `in`.iambhvsh.haze.presentation.player.components.settings.SUBTITLES_OFF
import `in`.iambhvsh.haze.presentation.player.session.CastAudioOption
import `in`.iambhvsh.haze.presentation.player.session.CastSubtitleOption
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

internal fun PlayerViewModel.selectCastSubtitleImpl(option: CastSubtitleOption?) {
    playbackSession.selectCastSubtitle(option?.id)
    when {
        option == null -> setPreferredSubtitleLanguage(SUBTITLES_OFF)
        option.language != null -> setPreferredSubtitleLanguage(option.language)
    }
}

internal fun PlayerViewModel.selectCastAudioImpl(option: CastAudioOption) {
    playbackSession.selectCastAudio(option.id)
    option.language?.let(::setPreferredAudioLanguage)
}

internal fun PlayerViewModel.lighterServerImpl(): VideoServer? = _activeServer.value?.let { current ->
    ServerChoice.lighter(
        current,
        availableServers().filterNot { it.id in failedServerIds || deadLinks.isDead(it.url) }
    )
}

internal fun PlayerViewModel.onPlaybackReadyImpl() {
    playbackStarted = true
    val identity = currentIdentity ?: return
    val server = _activeServer.value ?: return
    streamingRepository.rememberServer(identity, server)
    streamingRepository.rememberWorkingSource(identity, server)
}

internal fun PlayerViewModel.retryResolutionImpl() {
    val identity = currentIdentity ?: return
    failedServerIds.clear()
    automaticFailovers = 0
    backupSourcesSearched = true
    _activeServer.value = null
    startResolution(identity, includeFallbacks = true)
}

@OptIn(ExperimentalCoroutinesApi::class)
internal fun PlayerViewModel.buildEpisodeProgress(): StateFlow<Map<Pair<Int, Int>, WatchProgress>> = _title
    .flatMapLatest { title ->
        title?.let { (type, id) ->
            watchProgressRepository.progressForTitle(type, id)
                .map { rows -> rows.associateBy { it.season to it.episode } }
        } ?: flowOf(emptyMap())
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

@OptIn(ExperimentalCoroutinesApi::class)
internal fun PlayerViewModel.buildIsSaved(): StateFlow<Boolean> = _title
    .flatMapLatest { title -> title?.let { watchLaterRepository.isWatchLater(it.second) } ?: flowOf(false) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

@OptIn(ExperimentalCoroutinesApi::class)
internal fun PlayerViewModel.buildMemberOf(): StateFlow<Set<Long>> = _title
    .flatMapLatest { title -> title?.let { (type, id) -> listRepository.listIdsFor(type, id) } ?: flowOf(emptySet()) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

internal fun PlayerViewModel.buildRemoteSubtitles(): StateFlow<List<SubtitleDto>> =
    combine(_savedSubtitles, _onlineSubtitles) { (saved, savedFrom), online ->
        buildList { addAll(saved); addAll(online.filterNot { it.id in savedFrom }) }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

@OptIn(ExperimentalCoroutinesApi::class)
internal fun PlayerViewModel.buildCurrentDownload(): StateFlow<DownloadEntity?> =
    combine(_mediaDetails, _currentEpisode, _mediaType) { details, episode, type ->
        Triple(details, episode, type)
    }.flatMapLatest { (details, episode, type) ->
        if (details == null || (type == "tv" && episode == null)) flowOf(null)
        else downloadRepository.getDownloadByContent(
            tmdbId = details.id,
            season = if (type == "movie") 1 else episode?.seasonNumber ?: 1,
            episode = if (type == "movie") 1 else episode?.episodeNumber ?: 1,
            mediaType = type
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
