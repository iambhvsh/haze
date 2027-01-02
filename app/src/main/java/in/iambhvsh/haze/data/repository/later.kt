package `in`.iambhvsh.haze.data.repository

import `in`.iambhvsh.haze.data.local.dao.WatchLaterDao
import `in`.iambhvsh.haze.data.local.entity.WatchLaterEntity
import `in`.iambhvsh.haze.data.settings.AppSettingsStore
import `in`.iambhvsh.haze.domain.repository.WatchLaterRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import javax.inject.Inject

/** Watch Later of the active profile; reads follow profile switches. */
@OptIn(ExperimentalCoroutinesApi::class)
class WatchLaterRepositoryImpl @Inject constructor(
    private val dao: WatchLaterDao,
    private val settings: AppSettingsStore
) : WatchLaterRepository {

    private val profileId: Long get() = settings.activeProfileId.value

    override fun getWatchLaterList(): Flow<List<WatchLaterEntity>> =
        settings.activeProfileId.flatMapLatest { dao.getAllWatchLaterItems(it) }

    override fun isWatchLater(id: Int): Flow<Boolean> =
        settings.activeProfileId.flatMapLatest { dao.isWatchLater(it, id) }

    override suspend fun addToWatchLater(item: WatchLaterEntity) {
        dao.insertWatchLaterItem(item.copy(profileId = profileId))
    }

    override suspend fun removeFromWatchLater(item: WatchLaterEntity) {
        dao.deleteWatchLaterItemById(item.profileId, item.id)
    }

    override suspend fun removeFromWatchLaterById(id: Int) {
        dao.deleteWatchLaterItemById(profileId, id)
    }
}
