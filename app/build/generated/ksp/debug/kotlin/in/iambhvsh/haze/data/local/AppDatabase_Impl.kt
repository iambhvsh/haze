package `in`.iambhvsh.haze.`data`.local

import `in`.iambhvsh.haze.`data`.local.dao.CustomListDao
import `in`.iambhvsh.haze.`data`.local.dao.CustomListDao_Impl
import `in`.iambhvsh.haze.`data`.local.dao.DownloadDao
import `in`.iambhvsh.haze.`data`.local.dao.DownloadDao_Impl
import `in`.iambhvsh.haze.`data`.local.dao.HiddenTitleDao
import `in`.iambhvsh.haze.`data`.local.dao.HiddenTitleDao_Impl
import `in`.iambhvsh.haze.`data`.local.dao.IdMappingDao
import `in`.iambhvsh.haze.`data`.local.dao.IdMappingDao_Impl
import `in`.iambhvsh.haze.`data`.local.dao.LocalMediaDao
import `in`.iambhvsh.haze.`data`.local.dao.LocalMediaDao_Impl
import `in`.iambhvsh.haze.`data`.local.dao.ProfileDao
import `in`.iambhvsh.haze.`data`.local.dao.ProfileDao_Impl
import `in`.iambhvsh.haze.`data`.local.dao.ReminderDao
import `in`.iambhvsh.haze.`data`.local.dao.ReminderDao_Impl
import `in`.iambhvsh.haze.`data`.local.dao.TitleRatingDao
import `in`.iambhvsh.haze.`data`.local.dao.TitleRatingDao_Impl
import `in`.iambhvsh.haze.`data`.local.dao.WatchLaterDao
import `in`.iambhvsh.haze.`data`.local.dao.WatchLaterDao_Impl
import `in`.iambhvsh.haze.`data`.local.dao.WatchProgressDao
import `in`.iambhvsh.haze.`data`.local.dao.WatchProgressDao_Impl
import androidx.room.InvalidationTracker
import androidx.room.RoomOpenDelegate
import androidx.room.migration.AutoMigrationSpec
import androidx.room.migration.Migration
import androidx.room.util.TableInfo
import androidx.room.util.TableInfo.Companion.read
import androidx.room.util.dropFtsSyncTriggers
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import javax.`annotation`.processing.Generated
import kotlin.Lazy
import kotlin.String
import kotlin.Suppress
import kotlin.collections.List
import kotlin.collections.Map
import kotlin.collections.MutableList
import kotlin.collections.MutableMap
import kotlin.collections.MutableSet
import kotlin.collections.Set
import kotlin.collections.mutableListOf
import kotlin.collections.mutableMapOf
import kotlin.collections.mutableSetOf
import kotlin.reflect.KClass

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class AppDatabase_Impl : AppDatabase() {
  private val _watchLaterDao: Lazy<WatchLaterDao> = lazy {
    WatchLaterDao_Impl(this)
  }

  private val _downloadDao: Lazy<DownloadDao> = lazy {
    DownloadDao_Impl(this)
  }

  private val _idMappingDao: Lazy<IdMappingDao> = lazy {
    IdMappingDao_Impl(this)
  }

  private val _watchProgressDao: Lazy<WatchProgressDao> = lazy {
    WatchProgressDao_Impl(this)
  }

  private val _hiddenTitleDao: Lazy<HiddenTitleDao> = lazy {
    HiddenTitleDao_Impl(this)
  }

  private val _customListDao: Lazy<CustomListDao> = lazy {
    CustomListDao_Impl(this)
  }

  private val _profileDao: Lazy<ProfileDao> = lazy {
    ProfileDao_Impl(this)
  }

  private val _reminderDao: Lazy<ReminderDao> = lazy {
    ReminderDao_Impl(this)
  }

  private val _titleRatingDao: Lazy<TitleRatingDao> = lazy {
    TitleRatingDao_Impl(this)
  }

  private val _localMediaDao: Lazy<LocalMediaDao> = lazy {
    LocalMediaDao_Impl(this)
  }

  protected override fun createOpenDelegate(): RoomOpenDelegate {
    val _openDelegate: RoomOpenDelegate = object : RoomOpenDelegate(10, "9ddafbff610c0ed04f993728f93a8279", "9302fb1ec6e0e20a1022738462a859c3") {
      public override fun createAllTables(connection: SQLiteConnection) {
        connection.execSQL("CREATE TABLE IF NOT EXISTS `watch_later` (`id` INTEGER NOT NULL, `title` TEXT NOT NULL, `posterPath` TEXT, `mediaType` TEXT NOT NULL, `voteAverage` REAL NOT NULL, `dateAdded` INTEGER NOT NULL, `profileId` INTEGER NOT NULL, PRIMARY KEY(`profileId`, `id`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `downloads` (`downloadId` TEXT NOT NULL, `tmdbId` INTEGER NOT NULL, `title` TEXT NOT NULL, `posterPath` TEXT, `mediaType` TEXT NOT NULL, `season` INTEGER NOT NULL, `episode` INTEGER NOT NULL, `uri` TEXT NOT NULL, `status` INTEGER NOT NULL, `progress` INTEGER NOT NULL, `downloadedBytes` INTEGER NOT NULL, `totalBytes` INTEGER NOT NULL, `dateAdded` INTEGER NOT NULL, `providerId` TEXT, `serverId` TEXT, `serverName` TEXT, `requestHeadersJson` TEXT, `resolvedAt` INTEGER, `showTitle` TEXT, `episodeTitle` TEXT, `stillPath` TEXT, `year` INTEGER, `errorMessage` TEXT, `isSmart` INTEGER NOT NULL, PRIMARY KEY(`downloadId`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `id_mappings` (`cacheKey` TEXT NOT NULL, `providerId` TEXT NOT NULL, `providerMediaId` TEXT NOT NULL, `resolvedAt` INTEGER NOT NULL, PRIMARY KEY(`cacheKey`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `watch_progress` (`id` TEXT NOT NULL, `tmdbId` INTEGER NOT NULL, `mediaType` TEXT NOT NULL, `season` INTEGER NOT NULL, `episode` INTEGER NOT NULL, `title` TEXT NOT NULL, `episodeTitle` TEXT, `posterPath` TEXT, `backdropPath` TEXT, `stillPath` TEXT, `positionMs` INTEGER NOT NULL, `durationMs` INTEGER NOT NULL, `completed` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `profileId` INTEGER NOT NULL, PRIMARY KEY(`profileId`, `id`))")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_watch_progress_profileId_mediaType_tmdbId` ON `watch_progress` (`profileId`, `mediaType`, `tmdbId`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `hidden_titles` (`tmdbId` INTEGER NOT NULL, `mediaType` TEXT NOT NULL, `title` TEXT NOT NULL, `hiddenAt` INTEGER NOT NULL, `profileId` INTEGER NOT NULL, PRIMARY KEY(`profileId`, `mediaType`, `tmdbId`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `custom_lists` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `profileId` INTEGER NOT NULL)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_custom_lists_profileId` ON `custom_lists` (`profileId`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `custom_list_items` (`listId` INTEGER NOT NULL, `tmdbId` INTEGER NOT NULL, `mediaType` TEXT NOT NULL, `title` TEXT NOT NULL, `posterPath` TEXT, `voteAverage` REAL NOT NULL, `addedAt` INTEGER NOT NULL, PRIMARY KEY(`listId`, `mediaType`, `tmdbId`))")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_custom_list_items_mediaType_tmdbId` ON `custom_list_items` (`mediaType`, `tmdbId`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `profiles` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `avatar` TEXT NOT NULL, `isKids` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `pinHash` TEXT, `pinSalt` TEXT)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `reminders` (`profileId` INTEGER NOT NULL, `mediaType` TEXT NOT NULL, `tmdbId` INTEGER NOT NULL, `title` TEXT NOT NULL, `posterPath` TEXT, `season` INTEGER, `episode` INTEGER, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`profileId`, `mediaType`, `tmdbId`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `title_ratings` (`profileId` INTEGER NOT NULL, `mediaType` TEXT NOT NULL, `tmdbId` INTEGER NOT NULL, `rating` INTEGER NOT NULL, `title` TEXT NOT NULL, `genreIds` TEXT NOT NULL, `language` TEXT, `voteAverage` REAL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`profileId`, `mediaType`, `tmdbId`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `local_media` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uri` TEXT NOT NULL, `displayName` TEXT NOT NULL, `sizeBytes` INTEGER NOT NULL, `durationMs` INTEGER NOT NULL, `dateAdded` INTEGER NOT NULL, `dateModified` INTEGER NOT NULL, `mimeType` TEXT, `folderName` TEXT, `thumbnailUri` TEXT)")
        connection.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_local_media_uri` ON `local_media` (`uri`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
        connection.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '9ddafbff610c0ed04f993728f93a8279')")
      }

      public override fun dropAllTables(connection: SQLiteConnection) {
        connection.execSQL("DROP TABLE IF EXISTS `watch_later`")
        connection.execSQL("DROP TABLE IF EXISTS `downloads`")
        connection.execSQL("DROP TABLE IF EXISTS `id_mappings`")
        connection.execSQL("DROP TABLE IF EXISTS `watch_progress`")
        connection.execSQL("DROP TABLE IF EXISTS `hidden_titles`")
        connection.execSQL("DROP TABLE IF EXISTS `custom_lists`")
        connection.execSQL("DROP TABLE IF EXISTS `custom_list_items`")
        connection.execSQL("DROP TABLE IF EXISTS `profiles`")
        connection.execSQL("DROP TABLE IF EXISTS `reminders`")
        connection.execSQL("DROP TABLE IF EXISTS `title_ratings`")
        connection.execSQL("DROP TABLE IF EXISTS `local_media`")
      }

      public override fun onCreate(connection: SQLiteConnection) {
      }

      public override fun onOpen(connection: SQLiteConnection) {
        internalInitInvalidationTracker(connection)
      }

      public override fun onPreMigrate(connection: SQLiteConnection) {
        dropFtsSyncTriggers(connection)
      }

      public override fun onPostMigrate(connection: SQLiteConnection) {
      }

      public override fun onValidateSchema(connection: SQLiteConnection): RoomOpenDelegate.ValidationResult {
        val _columnsWatchLater: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsWatchLater.put("id", TableInfo.Column("id", "INTEGER", true, 2, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsWatchLater.put("title", TableInfo.Column("title", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsWatchLater.put("posterPath", TableInfo.Column("posterPath", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsWatchLater.put("mediaType", TableInfo.Column("mediaType", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsWatchLater.put("voteAverage", TableInfo.Column("voteAverage", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsWatchLater.put("dateAdded", TableInfo.Column("dateAdded", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsWatchLater.put("profileId", TableInfo.Column("profileId", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysWatchLater: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesWatchLater: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoWatchLater: TableInfo = TableInfo("watch_later", _columnsWatchLater, _foreignKeysWatchLater, _indicesWatchLater)
        val _existingWatchLater: TableInfo = read(connection, "watch_later")
        if (!_infoWatchLater.equals(_existingWatchLater)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |watch_later(in.iambhvsh.haze.data.local.entity.WatchLaterEntity).
              | Expected:
              |""".trimMargin() + _infoWatchLater + """
              |
              | Found:
              |""".trimMargin() + _existingWatchLater)
        }
        val _columnsDownloads: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsDownloads.put("downloadId", TableInfo.Column("downloadId", "TEXT", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsDownloads.put("tmdbId", TableInfo.Column("tmdbId", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsDownloads.put("title", TableInfo.Column("title", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsDownloads.put("posterPath", TableInfo.Column("posterPath", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsDownloads.put("mediaType", TableInfo.Column("mediaType", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsDownloads.put("season", TableInfo.Column("season", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsDownloads.put("episode", TableInfo.Column("episode", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsDownloads.put("uri", TableInfo.Column("uri", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsDownloads.put("status", TableInfo.Column("status", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsDownloads.put("progress", TableInfo.Column("progress", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsDownloads.put("downloadedBytes", TableInfo.Column("downloadedBytes", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsDownloads.put("totalBytes", TableInfo.Column("totalBytes", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsDownloads.put("dateAdded", TableInfo.Column("dateAdded", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsDownloads.put("providerId", TableInfo.Column("providerId", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsDownloads.put("serverId", TableInfo.Column("serverId", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsDownloads.put("serverName", TableInfo.Column("serverName", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsDownloads.put("requestHeadersJson", TableInfo.Column("requestHeadersJson", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsDownloads.put("resolvedAt", TableInfo.Column("resolvedAt", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsDownloads.put("showTitle", TableInfo.Column("showTitle", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsDownloads.put("episodeTitle", TableInfo.Column("episodeTitle", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsDownloads.put("stillPath", TableInfo.Column("stillPath", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsDownloads.put("year", TableInfo.Column("year", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsDownloads.put("errorMessage", TableInfo.Column("errorMessage", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsDownloads.put("isSmart", TableInfo.Column("isSmart", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysDownloads: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesDownloads: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoDownloads: TableInfo = TableInfo("downloads", _columnsDownloads, _foreignKeysDownloads, _indicesDownloads)
        val _existingDownloads: TableInfo = read(connection, "downloads")
        if (!_infoDownloads.equals(_existingDownloads)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |downloads(in.iambhvsh.haze.data.local.entity.DownloadEntity).
              | Expected:
              |""".trimMargin() + _infoDownloads + """
              |
              | Found:
              |""".trimMargin() + _existingDownloads)
        }
        val _columnsIdMappings: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsIdMappings.put("cacheKey", TableInfo.Column("cacheKey", "TEXT", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsIdMappings.put("providerId", TableInfo.Column("providerId", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsIdMappings.put("providerMediaId", TableInfo.Column("providerMediaId", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsIdMappings.put("resolvedAt", TableInfo.Column("resolvedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysIdMappings: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesIdMappings: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoIdMappings: TableInfo = TableInfo("id_mappings", _columnsIdMappings, _foreignKeysIdMappings, _indicesIdMappings)
        val _existingIdMappings: TableInfo = read(connection, "id_mappings")
        if (!_infoIdMappings.equals(_existingIdMappings)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |id_mappings(in.iambhvsh.haze.data.local.entity.IdMappingEntity).
              | Expected:
              |""".trimMargin() + _infoIdMappings + """
              |
              | Found:
              |""".trimMargin() + _existingIdMappings)
        }
        val _columnsWatchProgress: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsWatchProgress.put("id", TableInfo.Column("id", "TEXT", true, 2, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsWatchProgress.put("tmdbId", TableInfo.Column("tmdbId", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsWatchProgress.put("mediaType", TableInfo.Column("mediaType", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsWatchProgress.put("season", TableInfo.Column("season", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsWatchProgress.put("episode", TableInfo.Column("episode", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsWatchProgress.put("title", TableInfo.Column("title", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsWatchProgress.put("episodeTitle", TableInfo.Column("episodeTitle", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsWatchProgress.put("posterPath", TableInfo.Column("posterPath", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsWatchProgress.put("backdropPath", TableInfo.Column("backdropPath", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsWatchProgress.put("stillPath", TableInfo.Column("stillPath", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsWatchProgress.put("positionMs", TableInfo.Column("positionMs", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsWatchProgress.put("durationMs", TableInfo.Column("durationMs", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsWatchProgress.put("completed", TableInfo.Column("completed", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsWatchProgress.put("updatedAt", TableInfo.Column("updatedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsWatchProgress.put("profileId", TableInfo.Column("profileId", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysWatchProgress: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesWatchProgress: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesWatchProgress.add(TableInfo.Index("index_watch_progress_profileId_mediaType_tmdbId", false, listOf("profileId", "mediaType", "tmdbId"), listOf("ASC", "ASC", "ASC")))
        val _infoWatchProgress: TableInfo = TableInfo("watch_progress", _columnsWatchProgress, _foreignKeysWatchProgress, _indicesWatchProgress)
        val _existingWatchProgress: TableInfo = read(connection, "watch_progress")
        if (!_infoWatchProgress.equals(_existingWatchProgress)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |watch_progress(in.iambhvsh.haze.data.local.entity.WatchProgressEntity).
              | Expected:
              |""".trimMargin() + _infoWatchProgress + """
              |
              | Found:
              |""".trimMargin() + _existingWatchProgress)
        }
        val _columnsHiddenTitles: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsHiddenTitles.put("tmdbId", TableInfo.Column("tmdbId", "INTEGER", true, 3, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsHiddenTitles.put("mediaType", TableInfo.Column("mediaType", "TEXT", true, 2, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsHiddenTitles.put("title", TableInfo.Column("title", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsHiddenTitles.put("hiddenAt", TableInfo.Column("hiddenAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsHiddenTitles.put("profileId", TableInfo.Column("profileId", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysHiddenTitles: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesHiddenTitles: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoHiddenTitles: TableInfo = TableInfo("hidden_titles", _columnsHiddenTitles, _foreignKeysHiddenTitles, _indicesHiddenTitles)
        val _existingHiddenTitles: TableInfo = read(connection, "hidden_titles")
        if (!_infoHiddenTitles.equals(_existingHiddenTitles)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |hidden_titles(in.iambhvsh.haze.data.local.entity.HiddenTitleEntity).
              | Expected:
              |""".trimMargin() + _infoHiddenTitles + """
              |
              | Found:
              |""".trimMargin() + _existingHiddenTitles)
        }
        val _columnsCustomLists: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsCustomLists.put("id", TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsCustomLists.put("name", TableInfo.Column("name", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsCustomLists.put("createdAt", TableInfo.Column("createdAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsCustomLists.put("updatedAt", TableInfo.Column("updatedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsCustomLists.put("profileId", TableInfo.Column("profileId", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysCustomLists: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesCustomLists: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesCustomLists.add(TableInfo.Index("index_custom_lists_profileId", false, listOf("profileId"), listOf("ASC")))
        val _infoCustomLists: TableInfo = TableInfo("custom_lists", _columnsCustomLists, _foreignKeysCustomLists, _indicesCustomLists)
        val _existingCustomLists: TableInfo = read(connection, "custom_lists")
        if (!_infoCustomLists.equals(_existingCustomLists)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |custom_lists(in.iambhvsh.haze.data.local.entity.CustomListEntity).
              | Expected:
              |""".trimMargin() + _infoCustomLists + """
              |
              | Found:
              |""".trimMargin() + _existingCustomLists)
        }
        val _columnsCustomListItems: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsCustomListItems.put("listId", TableInfo.Column("listId", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsCustomListItems.put("tmdbId", TableInfo.Column("tmdbId", "INTEGER", true, 3, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsCustomListItems.put("mediaType", TableInfo.Column("mediaType", "TEXT", true, 2, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsCustomListItems.put("title", TableInfo.Column("title", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsCustomListItems.put("posterPath", TableInfo.Column("posterPath", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsCustomListItems.put("voteAverage", TableInfo.Column("voteAverage", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsCustomListItems.put("addedAt", TableInfo.Column("addedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysCustomListItems: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesCustomListItems: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesCustomListItems.add(TableInfo.Index("index_custom_list_items_mediaType_tmdbId", false, listOf("mediaType", "tmdbId"), listOf("ASC", "ASC")))
        val _infoCustomListItems: TableInfo = TableInfo("custom_list_items", _columnsCustomListItems, _foreignKeysCustomListItems, _indicesCustomListItems)
        val _existingCustomListItems: TableInfo = read(connection, "custom_list_items")
        if (!_infoCustomListItems.equals(_existingCustomListItems)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |custom_list_items(in.iambhvsh.haze.data.local.entity.CustomListItemEntity).
              | Expected:
              |""".trimMargin() + _infoCustomListItems + """
              |
              | Found:
              |""".trimMargin() + _existingCustomListItems)
        }
        val _columnsProfiles: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsProfiles.put("id", TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsProfiles.put("name", TableInfo.Column("name", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsProfiles.put("avatar", TableInfo.Column("avatar", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsProfiles.put("isKids", TableInfo.Column("isKids", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsProfiles.put("createdAt", TableInfo.Column("createdAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsProfiles.put("pinHash", TableInfo.Column("pinHash", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsProfiles.put("pinSalt", TableInfo.Column("pinSalt", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysProfiles: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesProfiles: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoProfiles: TableInfo = TableInfo("profiles", _columnsProfiles, _foreignKeysProfiles, _indicesProfiles)
        val _existingProfiles: TableInfo = read(connection, "profiles")
        if (!_infoProfiles.equals(_existingProfiles)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |profiles(in.iambhvsh.haze.data.local.entity.ProfileEntity).
              | Expected:
              |""".trimMargin() + _infoProfiles + """
              |
              | Found:
              |""".trimMargin() + _existingProfiles)
        }
        val _columnsReminders: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsReminders.put("profileId", TableInfo.Column("profileId", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsReminders.put("mediaType", TableInfo.Column("mediaType", "TEXT", true, 2, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsReminders.put("tmdbId", TableInfo.Column("tmdbId", "INTEGER", true, 3, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsReminders.put("title", TableInfo.Column("title", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsReminders.put("posterPath", TableInfo.Column("posterPath", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsReminders.put("season", TableInfo.Column("season", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsReminders.put("episode", TableInfo.Column("episode", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsReminders.put("createdAt", TableInfo.Column("createdAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysReminders: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesReminders: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoReminders: TableInfo = TableInfo("reminders", _columnsReminders, _foreignKeysReminders, _indicesReminders)
        val _existingReminders: TableInfo = read(connection, "reminders")
        if (!_infoReminders.equals(_existingReminders)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |reminders(in.iambhvsh.haze.data.local.entity.ReminderEntity).
              | Expected:
              |""".trimMargin() + _infoReminders + """
              |
              | Found:
              |""".trimMargin() + _existingReminders)
        }
        val _columnsTitleRatings: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsTitleRatings.put("profileId", TableInfo.Column("profileId", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsTitleRatings.put("mediaType", TableInfo.Column("mediaType", "TEXT", true, 2, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsTitleRatings.put("tmdbId", TableInfo.Column("tmdbId", "INTEGER", true, 3, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsTitleRatings.put("rating", TableInfo.Column("rating", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsTitleRatings.put("title", TableInfo.Column("title", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsTitleRatings.put("genreIds", TableInfo.Column("genreIds", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsTitleRatings.put("language", TableInfo.Column("language", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsTitleRatings.put("voteAverage", TableInfo.Column("voteAverage", "REAL", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsTitleRatings.put("updatedAt", TableInfo.Column("updatedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysTitleRatings: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesTitleRatings: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoTitleRatings: TableInfo = TableInfo("title_ratings", _columnsTitleRatings, _foreignKeysTitleRatings, _indicesTitleRatings)
        val _existingTitleRatings: TableInfo = read(connection, "title_ratings")
        if (!_infoTitleRatings.equals(_existingTitleRatings)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |title_ratings(in.iambhvsh.haze.data.local.entity.TitleRatingEntity).
              | Expected:
              |""".trimMargin() + _infoTitleRatings + """
              |
              | Found:
              |""".trimMargin() + _existingTitleRatings)
        }
        val _columnsLocalMedia: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsLocalMedia.put("id", TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsLocalMedia.put("uri", TableInfo.Column("uri", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsLocalMedia.put("displayName", TableInfo.Column("displayName", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsLocalMedia.put("sizeBytes", TableInfo.Column("sizeBytes", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsLocalMedia.put("durationMs", TableInfo.Column("durationMs", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsLocalMedia.put("dateAdded", TableInfo.Column("dateAdded", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsLocalMedia.put("dateModified", TableInfo.Column("dateModified", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsLocalMedia.put("mimeType", TableInfo.Column("mimeType", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsLocalMedia.put("folderName", TableInfo.Column("folderName", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsLocalMedia.put("thumbnailUri", TableInfo.Column("thumbnailUri", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysLocalMedia: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesLocalMedia: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesLocalMedia.add(TableInfo.Index("index_local_media_uri", true, listOf("uri"), listOf("ASC")))
        val _infoLocalMedia: TableInfo = TableInfo("local_media", _columnsLocalMedia, _foreignKeysLocalMedia, _indicesLocalMedia)
        val _existingLocalMedia: TableInfo = read(connection, "local_media")
        if (!_infoLocalMedia.equals(_existingLocalMedia)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |local_media(in.iambhvsh.haze.data.local.entity.LocalMediaEntity).
              | Expected:
              |""".trimMargin() + _infoLocalMedia + """
              |
              | Found:
              |""".trimMargin() + _existingLocalMedia)
        }
        return RoomOpenDelegate.ValidationResult(true, null)
      }
    }
    return _openDelegate
  }

  protected override fun createInvalidationTracker(): InvalidationTracker {
    val _shadowTablesMap: MutableMap<String, String> = mutableMapOf()
    val _viewTables: MutableMap<String, Set<String>> = mutableMapOf()
    return InvalidationTracker(this, _shadowTablesMap, _viewTables, "watch_later", "downloads", "id_mappings", "watch_progress", "hidden_titles", "custom_lists", "custom_list_items", "profiles", "reminders", "title_ratings", "local_media")
  }

  public override fun clearAllTables() {
    super.performClear(false, "watch_later", "downloads", "id_mappings", "watch_progress", "hidden_titles", "custom_lists", "custom_list_items", "profiles", "reminders", "title_ratings", "local_media")
  }

  protected override fun getRequiredTypeConverterClasses(): Map<KClass<*>, List<KClass<*>>> {
    val _typeConvertersMap: MutableMap<KClass<*>, List<KClass<*>>> = mutableMapOf()
    _typeConvertersMap.put(WatchLaterDao::class, WatchLaterDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(DownloadDao::class, DownloadDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(IdMappingDao::class, IdMappingDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(WatchProgressDao::class, WatchProgressDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(HiddenTitleDao::class, HiddenTitleDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(CustomListDao::class, CustomListDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(ProfileDao::class, ProfileDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(ReminderDao::class, ReminderDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(TitleRatingDao::class, TitleRatingDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(LocalMediaDao::class, LocalMediaDao_Impl.getRequiredConverters())
    return _typeConvertersMap
  }

  public override fun getRequiredAutoMigrationSpecClasses(): Set<KClass<out AutoMigrationSpec>> {
    val _autoMigrationSpecsSet: MutableSet<KClass<out AutoMigrationSpec>> = mutableSetOf()
    return _autoMigrationSpecsSet
  }

  public override fun createAutoMigrations(autoMigrationSpecs: Map<KClass<out AutoMigrationSpec>, AutoMigrationSpec>): List<Migration> {
    val _autoMigrations: MutableList<Migration> = mutableListOf()
    return _autoMigrations
  }

  public override fun watchLaterDao(): WatchLaterDao = _watchLaterDao.value

  public override fun downloadDao(): DownloadDao = _downloadDao.value

  public override fun idMappingDao(): IdMappingDao = _idMappingDao.value

  public override fun watchProgressDao(): WatchProgressDao = _watchProgressDao.value

  public override fun hiddenTitleDao(): HiddenTitleDao = _hiddenTitleDao.value

  public override fun customListDao(): CustomListDao = _customListDao.value

  public override fun profileDao(): ProfileDao = _profileDao.value

  public override fun reminderDao(): ReminderDao = _reminderDao.value

  public override fun ratingDao(): TitleRatingDao = _titleRatingDao.value

  public override fun localMediaDao(): LocalMediaDao = _localMediaDao.value
}
