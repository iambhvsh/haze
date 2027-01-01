package `in`.iambhvsh.haze.`data`.local.dao

import `in`.iambhvsh.haze.`data`.local.entity.DownloadEntity
import androidx.room.EntityDeleteOrUpdateAdapter
import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import javax.`annotation`.processing.Generated
import kotlin.Boolean
import kotlin.Int
import kotlin.Long
import kotlin.String
import kotlin.Suppress
import kotlin.Unit
import kotlin.collections.List
import kotlin.collections.MutableList
import kotlin.collections.mutableListOf
import kotlin.reflect.KClass
import kotlinx.coroutines.flow.Flow

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class DownloadDao_Impl(
  __db: RoomDatabase,
) : DownloadDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfDownloadEntity: EntityInsertAdapter<DownloadEntity>

  private val __deleteAdapterOfDownloadEntity: EntityDeleteOrUpdateAdapter<DownloadEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfDownloadEntity = object : EntityInsertAdapter<DownloadEntity>() {
      protected override fun createQuery(): String = "INSERT OR REPLACE INTO `downloads` (`downloadId`,`tmdbId`,`title`,`posterPath`,`mediaType`,`season`,`episode`,`uri`,`status`,`progress`,`downloadedBytes`,`totalBytes`,`dateAdded`,`providerId`,`serverId`,`serverName`,`requestHeadersJson`,`resolvedAt`,`showTitle`,`episodeTitle`,`stillPath`,`year`,`errorMessage`,`isSmart`) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: DownloadEntity) {
        statement.bindText(1, entity.downloadId)
        statement.bindLong(2, entity.tmdbId.toLong())
        statement.bindText(3, entity.title)
        val _tmpPosterPath: String? = entity.posterPath
        if (_tmpPosterPath == null) {
          statement.bindNull(4)
        } else {
          statement.bindText(4, _tmpPosterPath)
        }
        statement.bindText(5, entity.mediaType)
        statement.bindLong(6, entity.season.toLong())
        statement.bindLong(7, entity.episode.toLong())
        statement.bindText(8, entity.uri)
        statement.bindLong(9, entity.status.toLong())
        statement.bindLong(10, entity.progress.toLong())
        statement.bindLong(11, entity.downloadedBytes)
        statement.bindLong(12, entity.totalBytes)
        statement.bindLong(13, entity.dateAdded)
        val _tmpProviderId: String? = entity.providerId
        if (_tmpProviderId == null) {
          statement.bindNull(14)
        } else {
          statement.bindText(14, _tmpProviderId)
        }
        val _tmpServerId: String? = entity.serverId
        if (_tmpServerId == null) {
          statement.bindNull(15)
        } else {
          statement.bindText(15, _tmpServerId)
        }
        val _tmpServerName: String? = entity.serverName
        if (_tmpServerName == null) {
          statement.bindNull(16)
        } else {
          statement.bindText(16, _tmpServerName)
        }
        val _tmpRequestHeadersJson: String? = entity.requestHeadersJson
        if (_tmpRequestHeadersJson == null) {
          statement.bindNull(17)
        } else {
          statement.bindText(17, _tmpRequestHeadersJson)
        }
        val _tmpResolvedAt: Long? = entity.resolvedAt
        if (_tmpResolvedAt == null) {
          statement.bindNull(18)
        } else {
          statement.bindLong(18, _tmpResolvedAt)
        }
        val _tmpShowTitle: String? = entity.showTitle
        if (_tmpShowTitle == null) {
          statement.bindNull(19)
        } else {
          statement.bindText(19, _tmpShowTitle)
        }
        val _tmpEpisodeTitle: String? = entity.episodeTitle
        if (_tmpEpisodeTitle == null) {
          statement.bindNull(20)
        } else {
          statement.bindText(20, _tmpEpisodeTitle)
        }
        val _tmpStillPath: String? = entity.stillPath
        if (_tmpStillPath == null) {
          statement.bindNull(21)
        } else {
          statement.bindText(21, _tmpStillPath)
        }
        val _tmpYear: Int? = entity.year
        if (_tmpYear == null) {
          statement.bindNull(22)
        } else {
          statement.bindLong(22, _tmpYear.toLong())
        }
        val _tmpErrorMessage: String? = entity.errorMessage
        if (_tmpErrorMessage == null) {
          statement.bindNull(23)
        } else {
          statement.bindText(23, _tmpErrorMessage)
        }
        val _tmp: Int = if (entity.isSmart) 1 else 0
        statement.bindLong(24, _tmp.toLong())
      }
    }
    this.__deleteAdapterOfDownloadEntity = object : EntityDeleteOrUpdateAdapter<DownloadEntity>() {
      protected override fun createQuery(): String = "DELETE FROM `downloads` WHERE `downloadId` = ?"

      protected override fun bind(statement: SQLiteStatement, entity: DownloadEntity) {
        statement.bindText(1, entity.downloadId)
      }
    }
  }

  public override suspend fun insertDownload(item: DownloadEntity): Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfDownloadEntity.insert(_connection, item)
  }

  public override suspend fun deleteDownload(item: DownloadEntity): Unit = performSuspending(__db, false, true) { _connection ->
    __deleteAdapterOfDownloadEntity.handle(_connection, item)
  }

  public override fun getAllDownloads(): Flow<List<DownloadEntity>> {
    val _sql: String = "SELECT * FROM downloads ORDER BY dateAdded DESC"
    return createFlow(__db, false, arrayOf("downloads")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfDownloadId: Int = getColumnIndexOrThrow(_stmt, "downloadId")
        val _columnIndexOfTmdbId: Int = getColumnIndexOrThrow(_stmt, "tmdbId")
        val _columnIndexOfTitle: Int = getColumnIndexOrThrow(_stmt, "title")
        val _columnIndexOfPosterPath: Int = getColumnIndexOrThrow(_stmt, "posterPath")
        val _columnIndexOfMediaType: Int = getColumnIndexOrThrow(_stmt, "mediaType")
        val _columnIndexOfSeason: Int = getColumnIndexOrThrow(_stmt, "season")
        val _columnIndexOfEpisode: Int = getColumnIndexOrThrow(_stmt, "episode")
        val _columnIndexOfUri: Int = getColumnIndexOrThrow(_stmt, "uri")
        val _columnIndexOfStatus: Int = getColumnIndexOrThrow(_stmt, "status")
        val _columnIndexOfProgress: Int = getColumnIndexOrThrow(_stmt, "progress")
        val _columnIndexOfDownloadedBytes: Int = getColumnIndexOrThrow(_stmt, "downloadedBytes")
        val _columnIndexOfTotalBytes: Int = getColumnIndexOrThrow(_stmt, "totalBytes")
        val _columnIndexOfDateAdded: Int = getColumnIndexOrThrow(_stmt, "dateAdded")
        val _columnIndexOfProviderId: Int = getColumnIndexOrThrow(_stmt, "providerId")
        val _columnIndexOfServerId: Int = getColumnIndexOrThrow(_stmt, "serverId")
        val _columnIndexOfServerName: Int = getColumnIndexOrThrow(_stmt, "serverName")
        val _columnIndexOfRequestHeadersJson: Int = getColumnIndexOrThrow(_stmt, "requestHeadersJson")
        val _columnIndexOfResolvedAt: Int = getColumnIndexOrThrow(_stmt, "resolvedAt")
        val _columnIndexOfShowTitle: Int = getColumnIndexOrThrow(_stmt, "showTitle")
        val _columnIndexOfEpisodeTitle: Int = getColumnIndexOrThrow(_stmt, "episodeTitle")
        val _columnIndexOfStillPath: Int = getColumnIndexOrThrow(_stmt, "stillPath")
        val _columnIndexOfYear: Int = getColumnIndexOrThrow(_stmt, "year")
        val _columnIndexOfErrorMessage: Int = getColumnIndexOrThrow(_stmt, "errorMessage")
        val _columnIndexOfIsSmart: Int = getColumnIndexOrThrow(_stmt, "isSmart")
        val _result: MutableList<DownloadEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: DownloadEntity
          val _tmpDownloadId: String
          _tmpDownloadId = _stmt.getText(_columnIndexOfDownloadId)
          val _tmpTmdbId: Int
          _tmpTmdbId = _stmt.getLong(_columnIndexOfTmdbId).toInt()
          val _tmpTitle: String
          _tmpTitle = _stmt.getText(_columnIndexOfTitle)
          val _tmpPosterPath: String?
          if (_stmt.isNull(_columnIndexOfPosterPath)) {
            _tmpPosterPath = null
          } else {
            _tmpPosterPath = _stmt.getText(_columnIndexOfPosterPath)
          }
          val _tmpMediaType: String
          _tmpMediaType = _stmt.getText(_columnIndexOfMediaType)
          val _tmpSeason: Int
          _tmpSeason = _stmt.getLong(_columnIndexOfSeason).toInt()
          val _tmpEpisode: Int
          _tmpEpisode = _stmt.getLong(_columnIndexOfEpisode).toInt()
          val _tmpUri: String
          _tmpUri = _stmt.getText(_columnIndexOfUri)
          val _tmpStatus: Int
          _tmpStatus = _stmt.getLong(_columnIndexOfStatus).toInt()
          val _tmpProgress: Int
          _tmpProgress = _stmt.getLong(_columnIndexOfProgress).toInt()
          val _tmpDownloadedBytes: Long
          _tmpDownloadedBytes = _stmt.getLong(_columnIndexOfDownloadedBytes)
          val _tmpTotalBytes: Long
          _tmpTotalBytes = _stmt.getLong(_columnIndexOfTotalBytes)
          val _tmpDateAdded: Long
          _tmpDateAdded = _stmt.getLong(_columnIndexOfDateAdded)
          val _tmpProviderId: String?
          if (_stmt.isNull(_columnIndexOfProviderId)) {
            _tmpProviderId = null
          } else {
            _tmpProviderId = _stmt.getText(_columnIndexOfProviderId)
          }
          val _tmpServerId: String?
          if (_stmt.isNull(_columnIndexOfServerId)) {
            _tmpServerId = null
          } else {
            _tmpServerId = _stmt.getText(_columnIndexOfServerId)
          }
          val _tmpServerName: String?
          if (_stmt.isNull(_columnIndexOfServerName)) {
            _tmpServerName = null
          } else {
            _tmpServerName = _stmt.getText(_columnIndexOfServerName)
          }
          val _tmpRequestHeadersJson: String?
          if (_stmt.isNull(_columnIndexOfRequestHeadersJson)) {
            _tmpRequestHeadersJson = null
          } else {
            _tmpRequestHeadersJson = _stmt.getText(_columnIndexOfRequestHeadersJson)
          }
          val _tmpResolvedAt: Long?
          if (_stmt.isNull(_columnIndexOfResolvedAt)) {
            _tmpResolvedAt = null
          } else {
            _tmpResolvedAt = _stmt.getLong(_columnIndexOfResolvedAt)
          }
          val _tmpShowTitle: String?
          if (_stmt.isNull(_columnIndexOfShowTitle)) {
            _tmpShowTitle = null
          } else {
            _tmpShowTitle = _stmt.getText(_columnIndexOfShowTitle)
          }
          val _tmpEpisodeTitle: String?
          if (_stmt.isNull(_columnIndexOfEpisodeTitle)) {
            _tmpEpisodeTitle = null
          } else {
            _tmpEpisodeTitle = _stmt.getText(_columnIndexOfEpisodeTitle)
          }
          val _tmpStillPath: String?
          if (_stmt.isNull(_columnIndexOfStillPath)) {
            _tmpStillPath = null
          } else {
            _tmpStillPath = _stmt.getText(_columnIndexOfStillPath)
          }
          val _tmpYear: Int?
          if (_stmt.isNull(_columnIndexOfYear)) {
            _tmpYear = null
          } else {
            _tmpYear = _stmt.getLong(_columnIndexOfYear).toInt()
          }
          val _tmpErrorMessage: String?
          if (_stmt.isNull(_columnIndexOfErrorMessage)) {
            _tmpErrorMessage = null
          } else {
            _tmpErrorMessage = _stmt.getText(_columnIndexOfErrorMessage)
          }
          val _tmpIsSmart: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsSmart).toInt()
          _tmpIsSmart = _tmp != 0
          _item = DownloadEntity(_tmpDownloadId,_tmpTmdbId,_tmpTitle,_tmpPosterPath,_tmpMediaType,_tmpSeason,_tmpEpisode,_tmpUri,_tmpStatus,_tmpProgress,_tmpDownloadedBytes,_tmpTotalBytes,_tmpDateAdded,_tmpProviderId,_tmpServerId,_tmpServerName,_tmpRequestHeadersJson,_tmpResolvedAt,_tmpShowTitle,_tmpEpisodeTitle,_tmpStillPath,_tmpYear,_tmpErrorMessage,_tmpIsSmart)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getDownloadById(downloadId: String): DownloadEntity? {
    val _sql: String = "SELECT * FROM downloads WHERE downloadId = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, downloadId)
        val _columnIndexOfDownloadId: Int = getColumnIndexOrThrow(_stmt, "downloadId")
        val _columnIndexOfTmdbId: Int = getColumnIndexOrThrow(_stmt, "tmdbId")
        val _columnIndexOfTitle: Int = getColumnIndexOrThrow(_stmt, "title")
        val _columnIndexOfPosterPath: Int = getColumnIndexOrThrow(_stmt, "posterPath")
        val _columnIndexOfMediaType: Int = getColumnIndexOrThrow(_stmt, "mediaType")
        val _columnIndexOfSeason: Int = getColumnIndexOrThrow(_stmt, "season")
        val _columnIndexOfEpisode: Int = getColumnIndexOrThrow(_stmt, "episode")
        val _columnIndexOfUri: Int = getColumnIndexOrThrow(_stmt, "uri")
        val _columnIndexOfStatus: Int = getColumnIndexOrThrow(_stmt, "status")
        val _columnIndexOfProgress: Int = getColumnIndexOrThrow(_stmt, "progress")
        val _columnIndexOfDownloadedBytes: Int = getColumnIndexOrThrow(_stmt, "downloadedBytes")
        val _columnIndexOfTotalBytes: Int = getColumnIndexOrThrow(_stmt, "totalBytes")
        val _columnIndexOfDateAdded: Int = getColumnIndexOrThrow(_stmt, "dateAdded")
        val _columnIndexOfProviderId: Int = getColumnIndexOrThrow(_stmt, "providerId")
        val _columnIndexOfServerId: Int = getColumnIndexOrThrow(_stmt, "serverId")
        val _columnIndexOfServerName: Int = getColumnIndexOrThrow(_stmt, "serverName")
        val _columnIndexOfRequestHeadersJson: Int = getColumnIndexOrThrow(_stmt, "requestHeadersJson")
        val _columnIndexOfResolvedAt: Int = getColumnIndexOrThrow(_stmt, "resolvedAt")
        val _columnIndexOfShowTitle: Int = getColumnIndexOrThrow(_stmt, "showTitle")
        val _columnIndexOfEpisodeTitle: Int = getColumnIndexOrThrow(_stmt, "episodeTitle")
        val _columnIndexOfStillPath: Int = getColumnIndexOrThrow(_stmt, "stillPath")
        val _columnIndexOfYear: Int = getColumnIndexOrThrow(_stmt, "year")
        val _columnIndexOfErrorMessage: Int = getColumnIndexOrThrow(_stmt, "errorMessage")
        val _columnIndexOfIsSmart: Int = getColumnIndexOrThrow(_stmt, "isSmart")
        val _result: DownloadEntity?
        if (_stmt.step()) {
          val _tmpDownloadId: String
          _tmpDownloadId = _stmt.getText(_columnIndexOfDownloadId)
          val _tmpTmdbId: Int
          _tmpTmdbId = _stmt.getLong(_columnIndexOfTmdbId).toInt()
          val _tmpTitle: String
          _tmpTitle = _stmt.getText(_columnIndexOfTitle)
          val _tmpPosterPath: String?
          if (_stmt.isNull(_columnIndexOfPosterPath)) {
            _tmpPosterPath = null
          } else {
            _tmpPosterPath = _stmt.getText(_columnIndexOfPosterPath)
          }
          val _tmpMediaType: String
          _tmpMediaType = _stmt.getText(_columnIndexOfMediaType)
          val _tmpSeason: Int
          _tmpSeason = _stmt.getLong(_columnIndexOfSeason).toInt()
          val _tmpEpisode: Int
          _tmpEpisode = _stmt.getLong(_columnIndexOfEpisode).toInt()
          val _tmpUri: String
          _tmpUri = _stmt.getText(_columnIndexOfUri)
          val _tmpStatus: Int
          _tmpStatus = _stmt.getLong(_columnIndexOfStatus).toInt()
          val _tmpProgress: Int
          _tmpProgress = _stmt.getLong(_columnIndexOfProgress).toInt()
          val _tmpDownloadedBytes: Long
          _tmpDownloadedBytes = _stmt.getLong(_columnIndexOfDownloadedBytes)
          val _tmpTotalBytes: Long
          _tmpTotalBytes = _stmt.getLong(_columnIndexOfTotalBytes)
          val _tmpDateAdded: Long
          _tmpDateAdded = _stmt.getLong(_columnIndexOfDateAdded)
          val _tmpProviderId: String?
          if (_stmt.isNull(_columnIndexOfProviderId)) {
            _tmpProviderId = null
          } else {
            _tmpProviderId = _stmt.getText(_columnIndexOfProviderId)
          }
          val _tmpServerId: String?
          if (_stmt.isNull(_columnIndexOfServerId)) {
            _tmpServerId = null
          } else {
            _tmpServerId = _stmt.getText(_columnIndexOfServerId)
          }
          val _tmpServerName: String?
          if (_stmt.isNull(_columnIndexOfServerName)) {
            _tmpServerName = null
          } else {
            _tmpServerName = _stmt.getText(_columnIndexOfServerName)
          }
          val _tmpRequestHeadersJson: String?
          if (_stmt.isNull(_columnIndexOfRequestHeadersJson)) {
            _tmpRequestHeadersJson = null
          } else {
            _tmpRequestHeadersJson = _stmt.getText(_columnIndexOfRequestHeadersJson)
          }
          val _tmpResolvedAt: Long?
          if (_stmt.isNull(_columnIndexOfResolvedAt)) {
            _tmpResolvedAt = null
          } else {
            _tmpResolvedAt = _stmt.getLong(_columnIndexOfResolvedAt)
          }
          val _tmpShowTitle: String?
          if (_stmt.isNull(_columnIndexOfShowTitle)) {
            _tmpShowTitle = null
          } else {
            _tmpShowTitle = _stmt.getText(_columnIndexOfShowTitle)
          }
          val _tmpEpisodeTitle: String?
          if (_stmt.isNull(_columnIndexOfEpisodeTitle)) {
            _tmpEpisodeTitle = null
          } else {
            _tmpEpisodeTitle = _stmt.getText(_columnIndexOfEpisodeTitle)
          }
          val _tmpStillPath: String?
          if (_stmt.isNull(_columnIndexOfStillPath)) {
            _tmpStillPath = null
          } else {
            _tmpStillPath = _stmt.getText(_columnIndexOfStillPath)
          }
          val _tmpYear: Int?
          if (_stmt.isNull(_columnIndexOfYear)) {
            _tmpYear = null
          } else {
            _tmpYear = _stmt.getLong(_columnIndexOfYear).toInt()
          }
          val _tmpErrorMessage: String?
          if (_stmt.isNull(_columnIndexOfErrorMessage)) {
            _tmpErrorMessage = null
          } else {
            _tmpErrorMessage = _stmt.getText(_columnIndexOfErrorMessage)
          }
          val _tmpIsSmart: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsSmart).toInt()
          _tmpIsSmart = _tmp != 0
          _result = DownloadEntity(_tmpDownloadId,_tmpTmdbId,_tmpTitle,_tmpPosterPath,_tmpMediaType,_tmpSeason,_tmpEpisode,_tmpUri,_tmpStatus,_tmpProgress,_tmpDownloadedBytes,_tmpTotalBytes,_tmpDateAdded,_tmpProviderId,_tmpServerId,_tmpServerName,_tmpRequestHeadersJson,_tmpResolvedAt,_tmpShowTitle,_tmpEpisodeTitle,_tmpStillPath,_tmpYear,_tmpErrorMessage,_tmpIsSmart)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun getDownloadsForTitle(tmdbId: Int, mediaType: String): Flow<List<DownloadEntity>> {
    val _sql: String = "SELECT * FROM downloads WHERE tmdbId = ? AND mediaType = ?"
    return createFlow(__db, false, arrayOf("downloads")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, tmdbId.toLong())
        _argIndex = 2
        _stmt.bindText(_argIndex, mediaType)
        val _columnIndexOfDownloadId: Int = getColumnIndexOrThrow(_stmt, "downloadId")
        val _columnIndexOfTmdbId: Int = getColumnIndexOrThrow(_stmt, "tmdbId")
        val _columnIndexOfTitle: Int = getColumnIndexOrThrow(_stmt, "title")
        val _columnIndexOfPosterPath: Int = getColumnIndexOrThrow(_stmt, "posterPath")
        val _columnIndexOfMediaType: Int = getColumnIndexOrThrow(_stmt, "mediaType")
        val _columnIndexOfSeason: Int = getColumnIndexOrThrow(_stmt, "season")
        val _columnIndexOfEpisode: Int = getColumnIndexOrThrow(_stmt, "episode")
        val _columnIndexOfUri: Int = getColumnIndexOrThrow(_stmt, "uri")
        val _columnIndexOfStatus: Int = getColumnIndexOrThrow(_stmt, "status")
        val _columnIndexOfProgress: Int = getColumnIndexOrThrow(_stmt, "progress")
        val _columnIndexOfDownloadedBytes: Int = getColumnIndexOrThrow(_stmt, "downloadedBytes")
        val _columnIndexOfTotalBytes: Int = getColumnIndexOrThrow(_stmt, "totalBytes")
        val _columnIndexOfDateAdded: Int = getColumnIndexOrThrow(_stmt, "dateAdded")
        val _columnIndexOfProviderId: Int = getColumnIndexOrThrow(_stmt, "providerId")
        val _columnIndexOfServerId: Int = getColumnIndexOrThrow(_stmt, "serverId")
        val _columnIndexOfServerName: Int = getColumnIndexOrThrow(_stmt, "serverName")
        val _columnIndexOfRequestHeadersJson: Int = getColumnIndexOrThrow(_stmt, "requestHeadersJson")
        val _columnIndexOfResolvedAt: Int = getColumnIndexOrThrow(_stmt, "resolvedAt")
        val _columnIndexOfShowTitle: Int = getColumnIndexOrThrow(_stmt, "showTitle")
        val _columnIndexOfEpisodeTitle: Int = getColumnIndexOrThrow(_stmt, "episodeTitle")
        val _columnIndexOfStillPath: Int = getColumnIndexOrThrow(_stmt, "stillPath")
        val _columnIndexOfYear: Int = getColumnIndexOrThrow(_stmt, "year")
        val _columnIndexOfErrorMessage: Int = getColumnIndexOrThrow(_stmt, "errorMessage")
        val _columnIndexOfIsSmart: Int = getColumnIndexOrThrow(_stmt, "isSmart")
        val _result: MutableList<DownloadEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: DownloadEntity
          val _tmpDownloadId: String
          _tmpDownloadId = _stmt.getText(_columnIndexOfDownloadId)
          val _tmpTmdbId: Int
          _tmpTmdbId = _stmt.getLong(_columnIndexOfTmdbId).toInt()
          val _tmpTitle: String
          _tmpTitle = _stmt.getText(_columnIndexOfTitle)
          val _tmpPosterPath: String?
          if (_stmt.isNull(_columnIndexOfPosterPath)) {
            _tmpPosterPath = null
          } else {
            _tmpPosterPath = _stmt.getText(_columnIndexOfPosterPath)
          }
          val _tmpMediaType: String
          _tmpMediaType = _stmt.getText(_columnIndexOfMediaType)
          val _tmpSeason: Int
          _tmpSeason = _stmt.getLong(_columnIndexOfSeason).toInt()
          val _tmpEpisode: Int
          _tmpEpisode = _stmt.getLong(_columnIndexOfEpisode).toInt()
          val _tmpUri: String
          _tmpUri = _stmt.getText(_columnIndexOfUri)
          val _tmpStatus: Int
          _tmpStatus = _stmt.getLong(_columnIndexOfStatus).toInt()
          val _tmpProgress: Int
          _tmpProgress = _stmt.getLong(_columnIndexOfProgress).toInt()
          val _tmpDownloadedBytes: Long
          _tmpDownloadedBytes = _stmt.getLong(_columnIndexOfDownloadedBytes)
          val _tmpTotalBytes: Long
          _tmpTotalBytes = _stmt.getLong(_columnIndexOfTotalBytes)
          val _tmpDateAdded: Long
          _tmpDateAdded = _stmt.getLong(_columnIndexOfDateAdded)
          val _tmpProviderId: String?
          if (_stmt.isNull(_columnIndexOfProviderId)) {
            _tmpProviderId = null
          } else {
            _tmpProviderId = _stmt.getText(_columnIndexOfProviderId)
          }
          val _tmpServerId: String?
          if (_stmt.isNull(_columnIndexOfServerId)) {
            _tmpServerId = null
          } else {
            _tmpServerId = _stmt.getText(_columnIndexOfServerId)
          }
          val _tmpServerName: String?
          if (_stmt.isNull(_columnIndexOfServerName)) {
            _tmpServerName = null
          } else {
            _tmpServerName = _stmt.getText(_columnIndexOfServerName)
          }
          val _tmpRequestHeadersJson: String?
          if (_stmt.isNull(_columnIndexOfRequestHeadersJson)) {
            _tmpRequestHeadersJson = null
          } else {
            _tmpRequestHeadersJson = _stmt.getText(_columnIndexOfRequestHeadersJson)
          }
          val _tmpResolvedAt: Long?
          if (_stmt.isNull(_columnIndexOfResolvedAt)) {
            _tmpResolvedAt = null
          } else {
            _tmpResolvedAt = _stmt.getLong(_columnIndexOfResolvedAt)
          }
          val _tmpShowTitle: String?
          if (_stmt.isNull(_columnIndexOfShowTitle)) {
            _tmpShowTitle = null
          } else {
            _tmpShowTitle = _stmt.getText(_columnIndexOfShowTitle)
          }
          val _tmpEpisodeTitle: String?
          if (_stmt.isNull(_columnIndexOfEpisodeTitle)) {
            _tmpEpisodeTitle = null
          } else {
            _tmpEpisodeTitle = _stmt.getText(_columnIndexOfEpisodeTitle)
          }
          val _tmpStillPath: String?
          if (_stmt.isNull(_columnIndexOfStillPath)) {
            _tmpStillPath = null
          } else {
            _tmpStillPath = _stmt.getText(_columnIndexOfStillPath)
          }
          val _tmpYear: Int?
          if (_stmt.isNull(_columnIndexOfYear)) {
            _tmpYear = null
          } else {
            _tmpYear = _stmt.getLong(_columnIndexOfYear).toInt()
          }
          val _tmpErrorMessage: String?
          if (_stmt.isNull(_columnIndexOfErrorMessage)) {
            _tmpErrorMessage = null
          } else {
            _tmpErrorMessage = _stmt.getText(_columnIndexOfErrorMessage)
          }
          val _tmpIsSmart: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsSmart).toInt()
          _tmpIsSmart = _tmp != 0
          _item = DownloadEntity(_tmpDownloadId,_tmpTmdbId,_tmpTitle,_tmpPosterPath,_tmpMediaType,_tmpSeason,_tmpEpisode,_tmpUri,_tmpStatus,_tmpProgress,_tmpDownloadedBytes,_tmpTotalBytes,_tmpDateAdded,_tmpProviderId,_tmpServerId,_tmpServerName,_tmpRequestHeadersJson,_tmpResolvedAt,_tmpShowTitle,_tmpEpisodeTitle,_tmpStillPath,_tmpYear,_tmpErrorMessage,_tmpIsSmart)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun getDownloadByContent(
    tmdbId: Int,
    season: Int,
    episode: Int,
    mediaType: String,
  ): Flow<DownloadEntity?> {
    val _sql: String = "SELECT * FROM downloads WHERE tmdbId = ? AND season = ? AND episode = ? AND mediaType = ? LIMIT 1"
    return createFlow(__db, false, arrayOf("downloads")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, tmdbId.toLong())
        _argIndex = 2
        _stmt.bindLong(_argIndex, season.toLong())
        _argIndex = 3
        _stmt.bindLong(_argIndex, episode.toLong())
        _argIndex = 4
        _stmt.bindText(_argIndex, mediaType)
        val _columnIndexOfDownloadId: Int = getColumnIndexOrThrow(_stmt, "downloadId")
        val _columnIndexOfTmdbId: Int = getColumnIndexOrThrow(_stmt, "tmdbId")
        val _columnIndexOfTitle: Int = getColumnIndexOrThrow(_stmt, "title")
        val _columnIndexOfPosterPath: Int = getColumnIndexOrThrow(_stmt, "posterPath")
        val _columnIndexOfMediaType: Int = getColumnIndexOrThrow(_stmt, "mediaType")
        val _columnIndexOfSeason: Int = getColumnIndexOrThrow(_stmt, "season")
        val _columnIndexOfEpisode: Int = getColumnIndexOrThrow(_stmt, "episode")
        val _columnIndexOfUri: Int = getColumnIndexOrThrow(_stmt, "uri")
        val _columnIndexOfStatus: Int = getColumnIndexOrThrow(_stmt, "status")
        val _columnIndexOfProgress: Int = getColumnIndexOrThrow(_stmt, "progress")
        val _columnIndexOfDownloadedBytes: Int = getColumnIndexOrThrow(_stmt, "downloadedBytes")
        val _columnIndexOfTotalBytes: Int = getColumnIndexOrThrow(_stmt, "totalBytes")
        val _columnIndexOfDateAdded: Int = getColumnIndexOrThrow(_stmt, "dateAdded")
        val _columnIndexOfProviderId: Int = getColumnIndexOrThrow(_stmt, "providerId")
        val _columnIndexOfServerId: Int = getColumnIndexOrThrow(_stmt, "serverId")
        val _columnIndexOfServerName: Int = getColumnIndexOrThrow(_stmt, "serverName")
        val _columnIndexOfRequestHeadersJson: Int = getColumnIndexOrThrow(_stmt, "requestHeadersJson")
        val _columnIndexOfResolvedAt: Int = getColumnIndexOrThrow(_stmt, "resolvedAt")
        val _columnIndexOfShowTitle: Int = getColumnIndexOrThrow(_stmt, "showTitle")
        val _columnIndexOfEpisodeTitle: Int = getColumnIndexOrThrow(_stmt, "episodeTitle")
        val _columnIndexOfStillPath: Int = getColumnIndexOrThrow(_stmt, "stillPath")
        val _columnIndexOfYear: Int = getColumnIndexOrThrow(_stmt, "year")
        val _columnIndexOfErrorMessage: Int = getColumnIndexOrThrow(_stmt, "errorMessage")
        val _columnIndexOfIsSmart: Int = getColumnIndexOrThrow(_stmt, "isSmart")
        val _result: DownloadEntity?
        if (_stmt.step()) {
          val _tmpDownloadId: String
          _tmpDownloadId = _stmt.getText(_columnIndexOfDownloadId)
          val _tmpTmdbId: Int
          _tmpTmdbId = _stmt.getLong(_columnIndexOfTmdbId).toInt()
          val _tmpTitle: String
          _tmpTitle = _stmt.getText(_columnIndexOfTitle)
          val _tmpPosterPath: String?
          if (_stmt.isNull(_columnIndexOfPosterPath)) {
            _tmpPosterPath = null
          } else {
            _tmpPosterPath = _stmt.getText(_columnIndexOfPosterPath)
          }
          val _tmpMediaType: String
          _tmpMediaType = _stmt.getText(_columnIndexOfMediaType)
          val _tmpSeason: Int
          _tmpSeason = _stmt.getLong(_columnIndexOfSeason).toInt()
          val _tmpEpisode: Int
          _tmpEpisode = _stmt.getLong(_columnIndexOfEpisode).toInt()
          val _tmpUri: String
          _tmpUri = _stmt.getText(_columnIndexOfUri)
          val _tmpStatus: Int
          _tmpStatus = _stmt.getLong(_columnIndexOfStatus).toInt()
          val _tmpProgress: Int
          _tmpProgress = _stmt.getLong(_columnIndexOfProgress).toInt()
          val _tmpDownloadedBytes: Long
          _tmpDownloadedBytes = _stmt.getLong(_columnIndexOfDownloadedBytes)
          val _tmpTotalBytes: Long
          _tmpTotalBytes = _stmt.getLong(_columnIndexOfTotalBytes)
          val _tmpDateAdded: Long
          _tmpDateAdded = _stmt.getLong(_columnIndexOfDateAdded)
          val _tmpProviderId: String?
          if (_stmt.isNull(_columnIndexOfProviderId)) {
            _tmpProviderId = null
          } else {
            _tmpProviderId = _stmt.getText(_columnIndexOfProviderId)
          }
          val _tmpServerId: String?
          if (_stmt.isNull(_columnIndexOfServerId)) {
            _tmpServerId = null
          } else {
            _tmpServerId = _stmt.getText(_columnIndexOfServerId)
          }
          val _tmpServerName: String?
          if (_stmt.isNull(_columnIndexOfServerName)) {
            _tmpServerName = null
          } else {
            _tmpServerName = _stmt.getText(_columnIndexOfServerName)
          }
          val _tmpRequestHeadersJson: String?
          if (_stmt.isNull(_columnIndexOfRequestHeadersJson)) {
            _tmpRequestHeadersJson = null
          } else {
            _tmpRequestHeadersJson = _stmt.getText(_columnIndexOfRequestHeadersJson)
          }
          val _tmpResolvedAt: Long?
          if (_stmt.isNull(_columnIndexOfResolvedAt)) {
            _tmpResolvedAt = null
          } else {
            _tmpResolvedAt = _stmt.getLong(_columnIndexOfResolvedAt)
          }
          val _tmpShowTitle: String?
          if (_stmt.isNull(_columnIndexOfShowTitle)) {
            _tmpShowTitle = null
          } else {
            _tmpShowTitle = _stmt.getText(_columnIndexOfShowTitle)
          }
          val _tmpEpisodeTitle: String?
          if (_stmt.isNull(_columnIndexOfEpisodeTitle)) {
            _tmpEpisodeTitle = null
          } else {
            _tmpEpisodeTitle = _stmt.getText(_columnIndexOfEpisodeTitle)
          }
          val _tmpStillPath: String?
          if (_stmt.isNull(_columnIndexOfStillPath)) {
            _tmpStillPath = null
          } else {
            _tmpStillPath = _stmt.getText(_columnIndexOfStillPath)
          }
          val _tmpYear: Int?
          if (_stmt.isNull(_columnIndexOfYear)) {
            _tmpYear = null
          } else {
            _tmpYear = _stmt.getLong(_columnIndexOfYear).toInt()
          }
          val _tmpErrorMessage: String?
          if (_stmt.isNull(_columnIndexOfErrorMessage)) {
            _tmpErrorMessage = null
          } else {
            _tmpErrorMessage = _stmt.getText(_columnIndexOfErrorMessage)
          }
          val _tmpIsSmart: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsSmart).toInt()
          _tmpIsSmart = _tmp != 0
          _result = DownloadEntity(_tmpDownloadId,_tmpTmdbId,_tmpTitle,_tmpPosterPath,_tmpMediaType,_tmpSeason,_tmpEpisode,_tmpUri,_tmpStatus,_tmpProgress,_tmpDownloadedBytes,_tmpTotalBytes,_tmpDateAdded,_tmpProviderId,_tmpServerId,_tmpServerName,_tmpRequestHeadersJson,_tmpResolvedAt,_tmpShowTitle,_tmpEpisodeTitle,_tmpStillPath,_tmpYear,_tmpErrorMessage,_tmpIsSmart)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteDownloadById(downloadId: String) {
    val _sql: String = "DELETE FROM downloads WHERE downloadId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, downloadId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun updateProgress(
    downloadId: String,
    status: Int,
    progress: Int,
    downloadedBytes: Long,
    totalBytes: Long,
    errorMessage: String?,
  ) {
    val _sql: String = "UPDATE downloads SET status = ?, progress = ?, downloadedBytes = ?, totalBytes = ?, errorMessage = ? WHERE downloadId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, status.toLong())
        _argIndex = 2
        _stmt.bindLong(_argIndex, progress.toLong())
        _argIndex = 3
        _stmt.bindLong(_argIndex, downloadedBytes)
        _argIndex = 4
        _stmt.bindLong(_argIndex, totalBytes)
        _argIndex = 5
        if (errorMessage == null) {
          _stmt.bindNull(_argIndex)
        } else {
          _stmt.bindText(_argIndex, errorMessage)
        }
        _argIndex = 6
        _stmt.bindText(_argIndex, downloadId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun updateUri(downloadId: String, uri: String) {
    val _sql: String = "UPDATE downloads SET uri = ? WHERE downloadId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, uri)
        _argIndex = 2
        _stmt.bindText(_argIndex, downloadId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public companion object {
    public fun getRequiredConverters(): List<KClass<*>> = emptyList()
  }
}
