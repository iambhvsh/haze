package `in`.iambhvsh.haze.domain.repository

import `in`.iambhvsh.haze.data.local.entity.DownloadEntity
import `in`.iambhvsh.haze.domain.model.DownloadTarget
import `in`.iambhvsh.haze.domain.model.VideoServer
import kotlinx.coroutines.flow.Flow

data class SourcePreference(val providerId: String, val qualityRank: Int)

interface DownloadRepository {
    fun getAllDownloads(): Flow<List<DownloadEntity>>

    fun getDownloadByContent(tmdbId: Int, season: Int, episode: Int, mediaType: String): Flow<DownloadEntity?>

    fun getDownloadsForTitle(tmdbId: Int, mediaType: String): Flow<List<DownloadEntity>>

    suspend fun download(server: VideoServer, target: DownloadTarget)

    fun enqueue(targets: List<DownloadTarget>, preference: SourcePreference? = null)

    fun pause(downloadId: String)

    fun resume(downloadId: String)

    fun retry(downloadId: String)

    suspend fun removeDownload(downloadId: String)

    suspend fun getPlaybackUri(downloadId: String): String?

    suspend fun getPlaybackMimeType(downloadId: String): String?

    fun saveFinishedToStorage()
}
