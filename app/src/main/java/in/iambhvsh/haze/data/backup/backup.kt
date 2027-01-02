package `in`.iambhvsh.haze.data.backup

import androidx.annotation.StringRes
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.local.dao.CustomListDao
import `in`.iambhvsh.haze.data.local.dao.HiddenTitleDao
import `in`.iambhvsh.haze.data.local.dao.WatchLaterDao
import `in`.iambhvsh.haze.data.local.dao.WatchProgressDao
import `in`.iambhvsh.haze.data.local.entity.CustomListEntity
import `in`.iambhvsh.haze.data.repository.ProfileRepository
import `in`.iambhvsh.haze.data.settings.AppSettingsStore
import `in`.iambhvsh.haze.domain.model.ProfilePicture
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.io.OutputStream
import javax.inject.Inject
import javax.inject.Singleton

data class RestoreSummary(
    val watchLater: Int,
    val progress: Int,
    val hidden: Int,
    val settingsRestored: Boolean,
    val lists: Int = 0,
    val profiles: Int = 0
)

class BackupFormatException(@StringRes val resId: Int) : Exception()

/** JSON backup/restore that merges by name and keeps the newer progress row. Excludes downloads and photos. */
@Singleton
class LibraryBackup @Inject constructor(
    private val watchLaterDao: WatchLaterDao,
    private val watchProgressDao: WatchProgressDao,
    private val hiddenTitleDao: HiddenTitleDao,
    private val customListDao: CustomListDao,
    private val profiles: ProfileRepository,
    private val settingsStore: AppSettingsStore
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun export(output: OutputStream) {
        val backup = BackupFile(
            exportedAt = System.currentTimeMillis(),
            profiles = profiles.all().map { profile ->
                BackupProfile(
                    name = profile.name,
                    avatar = ProfilePicture.withoutPhoto(profile.avatar),
                    isKids = profile.isKids,
                    library = libraryOf(profile.id)
                )
            },
            settings = settingsStore.current.toBackup()
        )
        output.bufferedWriter().use { it.write(json.encodeToString(BackupFile.serializer(), backup)) }
    }

    private suspend fun libraryOf(profileId: Long) = BackupLibrary(
        watchLater = watchLaterDao.getAllWatchLaterItems(profileId).first().map { it.toBackup() },
        progress = watchProgressDao.observeAll(profileId).first().map { it.toBackup() },
        hidden = hiddenTitleDao.observeAll(profileId).first().map { it.toBackup() },
        lists = customListDao.allItems(profileId).groupBy { it.listId }.let { itemsByList ->
            customListDao.allLists(profileId).map { list ->
                BackupList(
                    name = list.name,
                    createdAt = list.createdAt,
                    items = itemsByList[list.id].orEmpty().map { it.toBackup() }
                )
            }
        }
    )

    suspend fun restore(input: InputStream): RestoreSummary {
        val text = input.bufferedReader().use { it.readText() }
        val backup = runCatching { json.decodeFromString(BackupFile.serializer(), text) }
            .getOrElse { throw BackupFormatException(R.string.st_not_backup) }
        if (backup.app != APP_ID) throw BackupFormatException(R.string.st_not_backup)
        if (backup.version > VERSION) throw BackupFormatException(R.string.st_backup_newer)

        var total = MergeCounts()
        backup.profiles.forEach { profile ->
            val profileId = profiles.findOrCreate(profile.name, ProfilePicture.withoutPhoto(profile.avatar), profile.isKids)
            total += restoreLibrary(profile.library, profileId)
        }
        // Version 1 kept one library at the top level: it belongs to whoever is restoring.
        val legacy = BackupLibrary(backup.watchLater, backup.progress, backup.hidden, backup.lists)
        if (!legacy.isEmpty()) total += restoreLibrary(legacy, settingsStore.activeProfileId.value)
        backup.settings?.let { saved -> settingsStore.update { saved.applyTo(it) } }

        return RestoreSummary(
            watchLater = total.watchLater,
            progress = total.progress,
            hidden = total.hidden,
            settingsRestored = backup.settings != null,
            lists = total.lists,
            profiles = backup.profiles.size
        )
    }

    private suspend fun restoreLibrary(library: BackupLibrary, profileId: Long): MergeCounts {
        library.watchLater.forEach { watchLaterDao.insertWatchLaterItem(it.toEntity(profileId)) }
        var progressAdded = 0
        library.progress.forEach { row ->
            val existing = watchProgressDao.get(profileId, row.id)
            if (existing == null || existing.updatedAt < row.updatedAt) {
                watchProgressDao.upsert(row.toEntity(profileId))
                progressAdded++
            }
        }
        library.hidden.forEach { hiddenTitleDao.insert(it.toEntity(profileId)) }
        library.lists.forEach { list ->
            val listId = customListDao.findByName(profileId, list.name)
                ?: customListDao.insertList(CustomListEntity(name = list.name, createdAt = list.createdAt, profileId = profileId))
            list.items.forEach { customListDao.addItem(it.toEntity(listId)) }
        }
        return MergeCounts(library.watchLater.size, progressAdded, library.hidden.size, library.lists.size)
    }

    private data class MergeCounts(val watchLater: Int = 0, val progress: Int = 0, val hidden: Int = 0, val lists: Int = 0) {
        operator fun plus(other: MergeCounts) = MergeCounts(
            watchLater + other.watchLater,
            progress + other.progress,
            hidden + other.hidden,
            lists + other.lists
        )
    }

    companion object {
        const val APP_ID = "openstream"
        const val VERSION = 2
        const val MIME_TYPE = "application/json"
    }
}
