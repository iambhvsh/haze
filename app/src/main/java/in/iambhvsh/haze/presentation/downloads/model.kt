package `in`.iambhvsh.haze.presentation.downloads

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.local.entity.DownloadEntity
import `in`.iambhvsh.haze.data.remote.model.SubtitleDto
import `in`.iambhvsh.haze.data.subtitles.SavedSubtitle
import `in`.iambhvsh.haze.data.subtitles.SavedSubtitleRepository
import `in`.iambhvsh.haze.data.subtitles.StreamSubtitleCandidate
import `in`.iambhvsh.haze.domain.repository.StreamingRepository
import `in`.iambhvsh.haze.domain.repository.SubtitleRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds

@HiltViewModel
class DownloadSubtitlesViewModel @Inject constructor(
    private val subtitleRepository: SubtitleRepository,
    private val savedSubtitles: SavedSubtitleRepository,
    private val streamingRepository: StreamingRepository,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(DownloadSubtitlesUiState())
    val uiState: StateFlow<DownloadSubtitlesUiState> = _uiState.asStateFlow()

    private var sessionJob: Job? = null

    /** Request headers (Referer...) the stream's hosts want, by subtitle id. */
    private val streamHeaders = ConcurrentHashMap<String, Map<String, String>>()

    fun open(download: DownloadEntity) {
        if (_uiState.value.download?.downloadId == download.downloadId && sessionJob?.isActive == true) return
        sessionJob?.cancel()
        streamHeaders.clear()
        _uiState.value = DownloadSubtitlesUiState(download = download, isSearching = true)
        sessionJob = viewModelScope.launch {
            launch {
                savedSubtitles.observe(download.mediaType, download.tmdbId, download.season, download.episode)
                    .collect { saved -> _uiState.update { it.copy(saved = saved) } }
            }
            launch { loadStreamSubtitles(download, lookUpIfMissing = true) }
            launch { search(download) }
        }
    }

    /** Re-queries stream sources when no subtitles were recorded at download time. */
    private suspend fun loadStreamSubtitles(download: DownloadEntity, lookUpIfMissing: Boolean) {
        val recorded = savedSubtitles.streamSubtitles(download.mediaType, download.tmdbId, download.season, download.episode)
        addStreamSubtitles(download, recorded)
        if (recorded.isNotEmpty() || !lookUpIfMissing) return

        _uiState.update { if (it.download?.downloadId == download.downloadId) it.copy(isCheckingSource = true) else it }
        val found = mutableListOf<StreamSubtitleCandidate>()
        try {
            withTimeoutOrNull(SOURCE_LOOKUP_TIMEOUT_MS.milliseconds) {
                streamingRepository.resolveServers(download.identity())
                    .onEach { resolution ->
                        val candidates = resolution.servers.flatMap { server ->
                            SavedSubtitleRepository.streamCandidates(server.providerName, server.subtitles, server.headers)
                        }
                        found += candidates
                        addStreamSubtitles(download, candidates)
                    }
                    .first { it.isComplete }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // The sites' results still show; the source lookup is a bonus.
        } finally {
            _uiState.update { if (it.download?.downloadId == download.downloadId) it.copy(isCheckingSource = false) else it }
        }
        try {
            savedSubtitles.rememberStreamSubtitles(
                download.mediaType, download.tmdbId, download.season, download.episode,
                found.distinctBy { it.subtitle.url }
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // Remembering stream subtitles is best-effort.
        }
    }

    private fun addStreamSubtitles(download: DownloadEntity, candidates: List<StreamSubtitleCandidate>) {
        if (candidates.isEmpty()) return
        candidates.forEach { streamHeaders[it.subtitle.id] = it.headers }
        _uiState.update { state ->
            if (state.download?.downloadId != download.downloadId) return@update state
            // The video's own subtitles go first: they are timed for this exact file.
            state.copy(online = (candidates.map { it.subtitle } + state.online).distinctBy { it.url })
        }
    }

    fun close() {
        sessionJob?.cancel()
        sessionJob = null
        _uiState.value = DownloadSubtitlesUiState()
    }

    fun retrySearch() {
        val download = _uiState.value.download ?: return
        _uiState.update { it.copy(isSearching = true, message = null) }
        viewModelScope.launch { search(download) }
        if (!_uiState.value.isCheckingSource && _uiState.value.online.none { it.id.startsWith("stream_") }) {
            viewModelScope.launch { loadStreamSubtitles(download, lookUpIfMissing = true) }
        }
    }

    fun setLanguageFilter(language: String?) = _uiState.update { it.copy(languageFilter = language) }

    fun setHideHearingImpaired(hide: Boolean) = _uiState.update { it.copy(hideHearingImpaired = hide) }

    fun toggle(subtitle: SubtitleDto) = _uiState.update { state ->
        if (subtitle.id in state.savedOriginIds || subtitle.id in state.saving) return@update state
        state.copy(selected = if (subtitle.id in state.selected) state.selected - subtitle.id else state.selected + subtitle.id)
    }

    fun clearSelection() = _uiState.update { it.copy(selected = emptySet()) }

    /** Downloads two at a time to avoid flooding subtitle sites; continues if the sheet closes. */
    fun saveSelected() {
        val state = _uiState.value
        val download = state.download ?: return
        val picked = state.online.filter { it.id in state.selected }
        if (picked.isEmpty()) return
        _uiState.update { it.copy(selected = emptySet(), saving = it.saving + picked.map { s -> s.id }, message = null) }
        viewModelScope.launch {
            picked.chunked(2).forEach { batch ->
                batch.map { subtitle -> launch { saveNow(download, subtitle) } }.joinAll()
            }
        }
    }

    fun searchLanguage(language: String) {
        val download = _uiState.value.download ?: return
        _uiState.update { it.copy(languageFilter = language, searchingLanguages = it.searchingLanguages + language, message = null) }
        viewModelScope.launch {
            val found = try {
                subtitleRepository.searchLanguage(download.identity(), language)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                emptyList()
            }
            _uiState.update { state ->
                if (state.download?.downloadId != download.downloadId) return@update state
                state.copy(
                    online = (state.online + found).distinctBy { it.url },
                    searchingLanguages = state.searchingLanguages - language,
                    message = if (found.isEmpty() && state.online.none { it.language == language }) {
                        context.getString(
                            R.string.sub_no_lang_found,
                            SavedSubtitleRepository.languageName(language)
                        )
                    } else {
                        null
                    }
                )
            }
        }
    }

    private suspend fun saveNow(download: DownloadEntity, subtitle: SubtitleDto) {
        val failure = try {
            savedSubtitles.save(
                download.mediaType, download.tmdbId, download.season, download.episode, subtitle,
                headers = streamHeaders[subtitle.id].orEmpty()
            )
            null
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            error
        }
        _uiState.update { state ->
            if (state.download?.downloadId != download.downloadId) return@update state
            state.copy(
                saving = state.saving - subtitle.id,
                message = failure?.let { error ->
                    context.getString(
                        R.string.misc_could_not_save_detail,
                        subtitle.display ?: context.getString(R.string.misc_a_subtitle),
                        error.message ?: context.getString(R.string.misc_download_failed)
                    )
                } ?: state.message
            )
        }
    }

    fun importFile(uri: Uri) {
        val download = _uiState.value.download ?: return
        _uiState.update { it.copy(isImporting = true, message = null) }
        viewModelScope.launch {
            val message = try {
                val saved = savedSubtitles.import(download.mediaType, download.tmdbId, download.season, download.episode, uri)
                if (saved.language == null) context.getString(R.string.dl_saved_unknown_lang) else null
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                error.message ?: context.getString(R.string.dl_could_not_read_file)
            }
            _uiState.update { it.copy(isImporting = false, message = message) }
        }
    }

    fun delete(saved: SavedSubtitle) {
        val download = _uiState.value.download ?: return
        viewModelScope.launch {
            savedSubtitles.delete(download.mediaType, download.tmdbId, download.season, download.episode, saved.id)
        }
    }

    private suspend fun search(download: DownloadEntity) {
        val found = try {
            subtitleRepository.search(download.identity())
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            emptyList()
        }
        _uiState.update { state ->
            if (state.download?.downloadId != download.downloadId) return@update state
            state.copy(online = (state.online + found).distinctBy { it.url }, isSearching = false)
        }
    }

    private companion object {
        const val SOURCE_LOOKUP_TIMEOUT_MS = 30_000L
    }
}
