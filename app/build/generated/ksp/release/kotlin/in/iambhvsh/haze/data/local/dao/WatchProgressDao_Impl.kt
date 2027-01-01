package `in`.iambhvsh.haze.`data`.local.dao

import `in`.iambhvsh.haze.`data`.local.entity.WatchProgressEntity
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
public class WatchProgressDao_Impl(
  __db: RoomDatabase,
) : WatchProgressDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfWatchProgressEntity: EntityInsertAdapter<WatchProgressEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfWatchProgressEntity = object : EntityInsertAdapter<WatchProgressEntity>() {
      protected override fun createQuery(): String = "INSERT OR REPLACE INTO `watch_progress` (`id`,`tmdbId`,`mediaType`,`season`,`episode`,`title`,`episodeTitle`,`posterPath`,`backdropPath`,`stillPath`,`positionMs`,`durationMs`,`completed`,`updatedAt`,`profileId`) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: WatchProgressEntity) {
        statement.bindText(1, entity.id)
        statement.bindLong(2, entity.tmdbId.toLong())
        statement.bindText(3, entity.mediaType)
        statement.bindLong(4, entity.season.toLong())
        statement.bindLong(5, entity.episode.toLong())
        statement.bindText(6, entity.title)
        val _tmpEpisodeTitle: String? = entity.episodeTitle
        if (_tmpEpisodeTitle == null) {
          statement.bindNull(7)
        } else {
          statement.bindText(7, _tmpEpisodeTitle)
        }
        val _tmpPosterPath: String? = entity.posterPath
        if (_tmpPosterPath == null) {
          statement.bindNull(8)
        } else {
          statement.bindText(8, _tmpPosterPath)
        }
        val _tmpBackdropPath: String? = entity.backdropPath
        if (_tmpBackdropPath == null) {
          statement.bindNull(9)
        } else {
          statement.bindText(9, _tmpBackdropPath)
        }
        val _tmpStillPath: String? = entity.stillPath
        if (_tmpStillPath == null) {
          statement.bindNull(10)
        } else {
          statement.bindText(10, _tmpStillPath)
        }
        statement.bindLong(11, entity.positionMs)
        statement.bindLong(12, entity.durationMs)
        val _tmp: Int = if (entity.completed) 1 else 0
        statement.bindLong(13, _tmp.toLong())
        statement.bindLong(14, entity.updatedAt)
        statement.bindLong(15, entity.profileId)
      }
    }
  }

  public override suspend fun upsert(progress: WatchProgressEntity): Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfWatchProgressEntity.insert(_connection, progress)
  }

  public override suspend fun `get`(profileId: Long, id: String): WatchProgressEntity? {
    val _sql: String = "SELECT * FROM watch_progress WHERE profileId = ? AND id = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, profileId)
        _argIndex = 2
        _stmt.bindText(_argIndex, id)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfTmdbId: Int = getColumnIndexOrThrow(_stmt, "tmdbId")
        val _columnIndexOfMediaType: Int = getColumnIndexOrThrow(_stmt, "mediaType")
        val _columnIndexOfSeason: Int = getColumnIndexOrThrow(_stmt, "season")
        val _columnIndexOfEpisode: Int = getColumnIndexOrThrow(_stmt, "episode")
        val _columnIndexOfTitle: Int = getColumnIndexOrThrow(_stmt, "title")
        val _columnIndexOfEpisodeTitle: Int = getColumnIndexOrThrow(_stmt, "episodeTitle")
        val _columnIndexOfPosterPath: Int = getColumnIndexOrThrow(_stmt, "posterPath")
        val _columnIndexOfBackdropPath: Int = getColumnIndexOrThrow(_stmt, "backdropPath")
        val _columnIndexOfStillPath: Int = getColumnIndexOrThrow(_stmt, "stillPath")
        val _columnIndexOfPositionMs: Int = getColumnIndexOrThrow(_stmt, "positionMs")
        val _columnIndexOfDurationMs: Int = getColumnIndexOrThrow(_stmt, "durationMs")
        val _columnIndexOfCompleted: Int = getColumnIndexOrThrow(_stmt, "completed")
        val _columnIndexOfUpdatedAt: Int = getColumnIndexOrThrow(_stmt, "updatedAt")
        val _columnIndexOfProfileId: Int = getColumnIndexOrThrow(_stmt, "profileId")
        val _result: WatchProgressEntity?
        if (_stmt.step()) {
          val _tmpId: String
          _tmpId = _stmt.getText(_columnIndexOfId)
          val _tmpTmdbId: Int
          _tmpTmdbId = _stmt.getLong(_columnIndexOfTmdbId).toInt()
          val _tmpMediaType: String
          _tmpMediaType = _stmt.getText(_columnIndexOfMediaType)
          val _tmpSeason: Int
          _tmpSeason = _stmt.getLong(_columnIndexOfSeason).toInt()
          val _tmpEpisode: Int
          _tmpEpisode = _stmt.getLong(_columnIndexOfEpisode).toInt()
          val _tmpTitle: String
          _tmpTitle = _stmt.getText(_columnIndexOfTitle)
          val _tmpEpisodeTitle: String?
          if (_stmt.isNull(_columnIndexOfEpisodeTitle)) {
            _tmpEpisodeTitle = null
          } else {
            _tmpEpisodeTitle = _stmt.getText(_columnIndexOfEpisodeTitle)
          }
          val _tmpPosterPath: String?
          if (_stmt.isNull(_columnIndexOfPosterPath)) {
            _tmpPosterPath = null
          } else {
            _tmpPosterPath = _stmt.getText(_columnIndexOfPosterPath)
          }
          val _tmpBackdropPath: String?
          if (_stmt.isNull(_columnIndexOfBackdropPath)) {
            _tmpBackdropPath = null
          } else {
            _tmpBackdropPath = _stmt.getText(_columnIndexOfBackdropPath)
          }
          val _tmpStillPath: String?
          if (_stmt.isNull(_columnIndexOfStillPath)) {
            _tmpStillPath = null
          } else {
            _tmpStillPath = _stmt.getText(_columnIndexOfStillPath)
          }
          val _tmpPositionMs: Long
          _tmpPositionMs = _stmt.getLong(_columnIndexOfPositionMs)
          val _tmpDurationMs: Long
          _tmpDurationMs = _stmt.getLong(_columnIndexOfDurationMs)
          val _tmpCompleted: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfCompleted).toInt()
          _tmpCompleted = _tmp != 0
          val _tmpUpdatedAt: Long
          _tmpUpdatedAt = _stmt.getLong(_columnIndexOfUpdatedAt)
          val _tmpProfileId: Long
          _tmpProfileId = _stmt.getLong(_columnIndexOfProfileId)
          _result = WatchProgressEntity(_tmpId,_tmpTmdbId,_tmpMediaType,_tmpSeason,_tmpEpisode,_tmpTitle,_tmpEpisodeTitle,_tmpPosterPath,_tmpBackdropPath,_tmpStillPath,_tmpPositionMs,_tmpDurationMs,_tmpCompleted,_tmpUpdatedAt,_tmpProfileId)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeContinueWatching(profileId: Long, limit: Int): Flow<List<WatchProgressEntity>> {
    val _sql: String = """
        |
        |        SELECT * FROM watch_progress AS p
        |        WHERE p.profileId = ?
        |          AND p.completed = 0
        |          AND p.updatedAt = (
        |              SELECT MAX(q.updatedAt) FROM watch_progress AS q
        |              WHERE q.profileId = p.profileId AND q.tmdbId = p.tmdbId AND q.mediaType = p.mediaType
        |          )
        |        ORDER BY p.updatedAt DESC
        |        LIMIT ?
        |        
        """.trimMargin()
    return createFlow(__db, false, arrayOf("watch_progress")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, profileId)
        _argIndex = 2
        _stmt.bindLong(_argIndex, limit.toLong())
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfTmdbId: Int = getColumnIndexOrThrow(_stmt, "tmdbId")
        val _columnIndexOfMediaType: Int = getColumnIndexOrThrow(_stmt, "mediaType")
        val _columnIndexOfSeason: Int = getColumnIndexOrThrow(_stmt, "season")
        val _columnIndexOfEpisode: Int = getColumnIndexOrThrow(_stmt, "episode")
        val _columnIndexOfTitle: Int = getColumnIndexOrThrow(_stmt, "title")
        val _columnIndexOfEpisodeTitle: Int = getColumnIndexOrThrow(_stmt, "episodeTitle")
        val _columnIndexOfPosterPath: Int = getColumnIndexOrThrow(_stmt, "posterPath")
        val _columnIndexOfBackdropPath: Int = getColumnIndexOrThrow(_stmt, "backdropPath")
        val _columnIndexOfStillPath: Int = getColumnIndexOrThrow(_stmt, "stillPath")
        val _columnIndexOfPositionMs: Int = getColumnIndexOrThrow(_stmt, "positionMs")
        val _columnIndexOfDurationMs: Int = getColumnIndexOrThrow(_stmt, "durationMs")
        val _columnIndexOfCompleted: Int = getColumnIndexOrThrow(_stmt, "completed")
        val _columnIndexOfUpdatedAt: Int = getColumnIndexOrThrow(_stmt, "updatedAt")
        val _columnIndexOfProfileId: Int = getColumnIndexOrThrow(_stmt, "profileId")
        val _result: MutableList<WatchProgressEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: WatchProgressEntity
          val _tmpId: String
          _tmpId = _stmt.getText(_columnIndexOfId)
          val _tmpTmdbId: Int
          _tmpTmdbId = _stmt.getLong(_columnIndexOfTmdbId).toInt()
          val _tmpMediaType: String
          _tmpMediaType = _stmt.getText(_columnIndexOfMediaType)
          val _tmpSeason: Int
          _tmpSeason = _stmt.getLong(_columnIndexOfSeason).toInt()
          val _tmpEpisode: Int
          _tmpEpisode = _stmt.getLong(_columnIndexOfEpisode).toInt()
          val _tmpTitle: String
          _tmpTitle = _stmt.getText(_columnIndexOfTitle)
          val _tmpEpisodeTitle: String?
          if (_stmt.isNull(_columnIndexOfEpisodeTitle)) {
            _tmpEpisodeTitle = null
          } else {
            _tmpEpisodeTitle = _stmt.getText(_columnIndexOfEpisodeTitle)
          }
          val _tmpPosterPath: String?
          if (_stmt.isNull(_columnIndexOfPosterPath)) {
            _tmpPosterPath = null
          } else {
            _tmpPosterPath = _stmt.getText(_columnIndexOfPosterPath)
          }
          val _tmpBackdropPath: String?
          if (_stmt.isNull(_columnIndexOfBackdropPath)) {
            _tmpBackdropPath = null
          } else {
            _tmpBackdropPath = _stmt.getText(_columnIndexOfBackdropPath)
          }
          val _tmpStillPath: String?
          if (_stmt.isNull(_columnIndexOfStillPath)) {
            _tmpStillPath = null
          } else {
            _tmpStillPath = _stmt.getText(_columnIndexOfStillPath)
          }
          val _tmpPositionMs: Long
          _tmpPositionMs = _stmt.getLong(_columnIndexOfPositionMs)
          val _tmpDurationMs: Long
          _tmpDurationMs = _stmt.getLong(_columnIndexOfDurationMs)
          val _tmpCompleted: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfCompleted).toInt()
          _tmpCompleted = _tmp != 0
          val _tmpUpdatedAt: Long
          _tmpUpdatedAt = _stmt.getLong(_columnIndexOfUpdatedAt)
          val _tmpProfileId: Long
          _tmpProfileId = _stmt.getLong(_columnIndexOfProfileId)
          _item = WatchProgressEntity(_tmpId,_tmpTmdbId,_tmpMediaType,_tmpSeason,_tmpEpisode,_tmpTitle,_tmpEpisodeTitle,_tmpPosterPath,_tmpBackdropPath,_tmpStillPath,_tmpPositionMs,_tmpDurationMs,_tmpCompleted,_tmpUpdatedAt,_tmpProfileId)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeAll(profileId: Long): Flow<List<WatchProgressEntity>> {
    val _sql: String = "SELECT * FROM watch_progress WHERE profileId = ? ORDER BY updatedAt DESC"
    return createFlow(__db, false, arrayOf("watch_progress")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, profileId)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfTmdbId: Int = getColumnIndexOrThrow(_stmt, "tmdbId")
        val _columnIndexOfMediaType: Int = getColumnIndexOrThrow(_stmt, "mediaType")
        val _columnIndexOfSeason: Int = getColumnIndexOrThrow(_stmt, "season")
        val _columnIndexOfEpisode: Int = getColumnIndexOrThrow(_stmt, "episode")
        val _columnIndexOfTitle: Int = getColumnIndexOrThrow(_stmt, "title")
        val _columnIndexOfEpisodeTitle: Int = getColumnIndexOrThrow(_stmt, "episodeTitle")
        val _columnIndexOfPosterPath: Int = getColumnIndexOrThrow(_stmt, "posterPath")
        val _columnIndexOfBackdropPath: Int = getColumnIndexOrThrow(_stmt, "backdropPath")
        val _columnIndexOfStillPath: Int = getColumnIndexOrThrow(_stmt, "stillPath")
        val _columnIndexOfPositionMs: Int = getColumnIndexOrThrow(_stmt, "positionMs")
        val _columnIndexOfDurationMs: Int = getColumnIndexOrThrow(_stmt, "durationMs")
        val _columnIndexOfCompleted: Int = getColumnIndexOrThrow(_stmt, "completed")
        val _columnIndexOfUpdatedAt: Int = getColumnIndexOrThrow(_stmt, "updatedAt")
        val _columnIndexOfProfileId: Int = getColumnIndexOrThrow(_stmt, "profileId")
        val _result: MutableList<WatchProgressEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: WatchProgressEntity
          val _tmpId: String
          _tmpId = _stmt.getText(_columnIndexOfId)
          val _tmpTmdbId: Int
          _tmpTmdbId = _stmt.getLong(_columnIndexOfTmdbId).toInt()
          val _tmpMediaType: String
          _tmpMediaType = _stmt.getText(_columnIndexOfMediaType)
          val _tmpSeason: Int
          _tmpSeason = _stmt.getLong(_columnIndexOfSeason).toInt()
          val _tmpEpisode: Int
          _tmpEpisode = _stmt.getLong(_columnIndexOfEpisode).toInt()
          val _tmpTitle: String
          _tmpTitle = _stmt.getText(_columnIndexOfTitle)
          val _tmpEpisodeTitle: String?
          if (_stmt.isNull(_columnIndexOfEpisodeTitle)) {
            _tmpEpisodeTitle = null
          } else {
            _tmpEpisodeTitle = _stmt.getText(_columnIndexOfEpisodeTitle)
          }
          val _tmpPosterPath: String?
          if (_stmt.isNull(_columnIndexOfPosterPath)) {
            _tmpPosterPath = null
          } else {
            _tmpPosterPath = _stmt.getText(_columnIndexOfPosterPath)
          }
          val _tmpBackdropPath: String?
          if (_stmt.isNull(_columnIndexOfBackdropPath)) {
            _tmpBackdropPath = null
          } else {
            _tmpBackdropPath = _stmt.getText(_columnIndexOfBackdropPath)
          }
          val _tmpStillPath: String?
          if (_stmt.isNull(_columnIndexOfStillPath)) {
            _tmpStillPath = null
          } else {
            _tmpStillPath = _stmt.getText(_columnIndexOfStillPath)
          }
          val _tmpPositionMs: Long
          _tmpPositionMs = _stmt.getLong(_columnIndexOfPositionMs)
          val _tmpDurationMs: Long
          _tmpDurationMs = _stmt.getLong(_columnIndexOfDurationMs)
          val _tmpCompleted: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfCompleted).toInt()
          _tmpCompleted = _tmp != 0
          val _tmpUpdatedAt: Long
          _tmpUpdatedAt = _stmt.getLong(_columnIndexOfUpdatedAt)
          val _tmpProfileId: Long
          _tmpProfileId = _stmt.getLong(_columnIndexOfProfileId)
          _item = WatchProgressEntity(_tmpId,_tmpTmdbId,_tmpMediaType,_tmpSeason,_tmpEpisode,_tmpTitle,_tmpEpisodeTitle,_tmpPosterPath,_tmpBackdropPath,_tmpStillPath,_tmpPositionMs,_tmpDurationMs,_tmpCompleted,_tmpUpdatedAt,_tmpProfileId)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeForTitle(
    profileId: Long,
    mediaType: String,
    tmdbId: Int,
  ): Flow<List<WatchProgressEntity>> {
    val _sql: String = "SELECT * FROM watch_progress WHERE profileId = ? AND mediaType = ? AND tmdbId = ? ORDER BY updatedAt DESC"
    return createFlow(__db, false, arrayOf("watch_progress")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, profileId)
        _argIndex = 2
        _stmt.bindText(_argIndex, mediaType)
        _argIndex = 3
        _stmt.bindLong(_argIndex, tmdbId.toLong())
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfTmdbId: Int = getColumnIndexOrThrow(_stmt, "tmdbId")
        val _columnIndexOfMediaType: Int = getColumnIndexOrThrow(_stmt, "mediaType")
        val _columnIndexOfSeason: Int = getColumnIndexOrThrow(_stmt, "season")
        val _columnIndexOfEpisode: Int = getColumnIndexOrThrow(_stmt, "episode")
        val _columnIndexOfTitle: Int = getColumnIndexOrThrow(_stmt, "title")
        val _columnIndexOfEpisodeTitle: Int = getColumnIndexOrThrow(_stmt, "episodeTitle")
        val _columnIndexOfPosterPath: Int = getColumnIndexOrThrow(_stmt, "posterPath")
        val _columnIndexOfBackdropPath: Int = getColumnIndexOrThrow(_stmt, "backdropPath")
        val _columnIndexOfStillPath: Int = getColumnIndexOrThrow(_stmt, "stillPath")
        val _columnIndexOfPositionMs: Int = getColumnIndexOrThrow(_stmt, "positionMs")
        val _columnIndexOfDurationMs: Int = getColumnIndexOrThrow(_stmt, "durationMs")
        val _columnIndexOfCompleted: Int = getColumnIndexOrThrow(_stmt, "completed")
        val _columnIndexOfUpdatedAt: Int = getColumnIndexOrThrow(_stmt, "updatedAt")
        val _columnIndexOfProfileId: Int = getColumnIndexOrThrow(_stmt, "profileId")
        val _result: MutableList<WatchProgressEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: WatchProgressEntity
          val _tmpId: String
          _tmpId = _stmt.getText(_columnIndexOfId)
          val _tmpTmdbId: Int
          _tmpTmdbId = _stmt.getLong(_columnIndexOfTmdbId).toInt()
          val _tmpMediaType: String
          _tmpMediaType = _stmt.getText(_columnIndexOfMediaType)
          val _tmpSeason: Int
          _tmpSeason = _stmt.getLong(_columnIndexOfSeason).toInt()
          val _tmpEpisode: Int
          _tmpEpisode = _stmt.getLong(_columnIndexOfEpisode).toInt()
          val _tmpTitle: String
          _tmpTitle = _stmt.getText(_columnIndexOfTitle)
          val _tmpEpisodeTitle: String?
          if (_stmt.isNull(_columnIndexOfEpisodeTitle)) {
            _tmpEpisodeTitle = null
          } else {
            _tmpEpisodeTitle = _stmt.getText(_columnIndexOfEpisodeTitle)
          }
          val _tmpPosterPath: String?
          if (_stmt.isNull(_columnIndexOfPosterPath)) {
            _tmpPosterPath = null
          } else {
            _tmpPosterPath = _stmt.getText(_columnIndexOfPosterPath)
          }
          val _tmpBackdropPath: String?
          if (_stmt.isNull(_columnIndexOfBackdropPath)) {
            _tmpBackdropPath = null
          } else {
            _tmpBackdropPath = _stmt.getText(_columnIndexOfBackdropPath)
          }
          val _tmpStillPath: String?
          if (_stmt.isNull(_columnIndexOfStillPath)) {
            _tmpStillPath = null
          } else {
            _tmpStillPath = _stmt.getText(_columnIndexOfStillPath)
          }
          val _tmpPositionMs: Long
          _tmpPositionMs = _stmt.getLong(_columnIndexOfPositionMs)
          val _tmpDurationMs: Long
          _tmpDurationMs = _stmt.getLong(_columnIndexOfDurationMs)
          val _tmpCompleted: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfCompleted).toInt()
          _tmpCompleted = _tmp != 0
          val _tmpUpdatedAt: Long
          _tmpUpdatedAt = _stmt.getLong(_columnIndexOfUpdatedAt)
          val _tmpProfileId: Long
          _tmpProfileId = _stmt.getLong(_columnIndexOfProfileId)
          _item = WatchProgressEntity(_tmpId,_tmpTmdbId,_tmpMediaType,_tmpSeason,_tmpEpisode,_tmpTitle,_tmpEpisodeTitle,_tmpPosterPath,_tmpBackdropPath,_tmpStillPath,_tmpPositionMs,_tmpDurationMs,_tmpCompleted,_tmpUpdatedAt,_tmpProfileId)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteUnfinished(
    profileId: Long,
    mediaType: String,
    tmdbId: Int,
  ) {
    val _sql: String = "DELETE FROM watch_progress WHERE profileId = ? AND mediaType = ? AND tmdbId = ? AND completed = 0"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, profileId)
        _argIndex = 2
        _stmt.bindText(_argIndex, mediaType)
        _argIndex = 3
        _stmt.bindLong(_argIndex, tmdbId.toLong())
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteForTitle(
    profileId: Long,
    mediaType: String,
    tmdbId: Int,
  ) {
    val _sql: String = "DELETE FROM watch_progress WHERE profileId = ? AND mediaType = ? AND tmdbId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, profileId)
        _argIndex = 2
        _stmt.bindText(_argIndex, mediaType)
        _argIndex = 3
        _stmt.bindLong(_argIndex, tmdbId.toLong())
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun delete(profileId: Long, id: String) {
    val _sql: String = "DELETE FROM watch_progress WHERE profileId = ? AND id = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, profileId)
        _argIndex = 2
        _stmt.bindText(_argIndex, id)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clear(profileId: Long) {
    val _sql: String = "DELETE FROM watch_progress WHERE profileId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, profileId)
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
