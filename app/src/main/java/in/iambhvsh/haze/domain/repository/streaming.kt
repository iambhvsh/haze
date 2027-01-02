package `in`.iambhvsh.haze.domain.repository

import `in`.iambhvsh.haze.domain.model.MediaIdentity
import `in`.iambhvsh.haze.domain.model.ServerResolution
import `in`.iambhvsh.haze.domain.model.VideoServer
import kotlinx.coroutines.flow.Flow

interface StreamingRepository {
    fun resolveServers(
        identity: MediaIdentity,
        includeFallbacks: Boolean = false,
        preferLastWorking: Boolean = false
    ): Flow<ServerResolution>
    suspend fun getServers(identity: MediaIdentity): List<VideoServer>
    suspend fun refreshServer(server: VideoServer): Result<VideoServer>
    fun rememberServer(identity: MediaIdentity, server: VideoServer)
    fun getRememberedServerId(identity: MediaIdentity): String?

    fun forgetResolvedServers(identity: MediaIdentity)

    fun clearResolvedServers()

    fun rememberWorkingSource(identity: MediaIdentity, server: VideoServer)
}
