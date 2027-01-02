package `in`.iambhvsh.haze.domain.repository

import `in`.iambhvsh.haze.data.local.entity.WatchLaterEntity
import kotlinx.coroutines.flow.Flow

interface WatchLaterRepository {
    fun getWatchLaterList(): Flow<List<WatchLaterEntity>>
    fun isWatchLater(id: Int): Flow<Boolean>
    suspend fun addToWatchLater(item: WatchLaterEntity)
    suspend fun removeFromWatchLater(item: WatchLaterEntity)
    suspend fun removeFromWatchLaterById(id: Int)
}
