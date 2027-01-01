package `in`.iambhvsh.haze.`data`.local.dao

import `in`.iambhvsh.haze.`data`.local.entity.TitleRatingEntity
import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import javax.`annotation`.processing.Generated
import kotlin.Double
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
public class TitleRatingDao_Impl(
  __db: RoomDatabase,
) : TitleRatingDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfTitleRatingEntity: EntityInsertAdapter<TitleRatingEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfTitleRatingEntity = object : EntityInsertAdapter<TitleRatingEntity>() {
      protected override fun createQuery(): String = "INSERT OR REPLACE INTO `title_ratings` (`profileId`,`mediaType`,`tmdbId`,`rating`,`title`,`genreIds`,`language`,`voteAverage`,`updatedAt`) VALUES (?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: TitleRatingEntity) {
        statement.bindLong(1, entity.profileId)
        statement.bindText(2, entity.mediaType)
        statement.bindLong(3, entity.tmdbId.toLong())
        statement.bindLong(4, entity.rating.toLong())
        statement.bindText(5, entity.title)
        statement.bindText(6, entity.genreIds)
        val _tmpLanguage: String? = entity.language
        if (_tmpLanguage == null) {
          statement.bindNull(7)
        } else {
          statement.bindText(7, _tmpLanguage)
        }
        val _tmpVoteAverage: Double? = entity.voteAverage
        if (_tmpVoteAverage == null) {
          statement.bindNull(8)
        } else {
          statement.bindDouble(8, _tmpVoteAverage)
        }
        statement.bindLong(9, entity.updatedAt)
      }
    }
  }

  public override suspend fun upsert(item: TitleRatingEntity): Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfTitleRatingEntity.insert(_connection, item)
  }

  public override fun observe(profileId: Long): Flow<List<TitleRatingEntity>> {
    val _sql: String = "SELECT * FROM title_ratings WHERE profileId = ?"
    return createFlow(__db, false, arrayOf("title_ratings")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, profileId)
        val _columnIndexOfProfileId: Int = getColumnIndexOrThrow(_stmt, "profileId")
        val _columnIndexOfMediaType: Int = getColumnIndexOrThrow(_stmt, "mediaType")
        val _columnIndexOfTmdbId: Int = getColumnIndexOrThrow(_stmt, "tmdbId")
        val _columnIndexOfRating: Int = getColumnIndexOrThrow(_stmt, "rating")
        val _columnIndexOfTitle: Int = getColumnIndexOrThrow(_stmt, "title")
        val _columnIndexOfGenreIds: Int = getColumnIndexOrThrow(_stmt, "genreIds")
        val _columnIndexOfLanguage: Int = getColumnIndexOrThrow(_stmt, "language")
        val _columnIndexOfVoteAverage: Int = getColumnIndexOrThrow(_stmt, "voteAverage")
        val _columnIndexOfUpdatedAt: Int = getColumnIndexOrThrow(_stmt, "updatedAt")
        val _result: MutableList<TitleRatingEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: TitleRatingEntity
          val _tmpProfileId: Long
          _tmpProfileId = _stmt.getLong(_columnIndexOfProfileId)
          val _tmpMediaType: String
          _tmpMediaType = _stmt.getText(_columnIndexOfMediaType)
          val _tmpTmdbId: Int
          _tmpTmdbId = _stmt.getLong(_columnIndexOfTmdbId).toInt()
          val _tmpRating: Int
          _tmpRating = _stmt.getLong(_columnIndexOfRating).toInt()
          val _tmpTitle: String
          _tmpTitle = _stmt.getText(_columnIndexOfTitle)
          val _tmpGenreIds: String
          _tmpGenreIds = _stmt.getText(_columnIndexOfGenreIds)
          val _tmpLanguage: String?
          if (_stmt.isNull(_columnIndexOfLanguage)) {
            _tmpLanguage = null
          } else {
            _tmpLanguage = _stmt.getText(_columnIndexOfLanguage)
          }
          val _tmpVoteAverage: Double?
          if (_stmt.isNull(_columnIndexOfVoteAverage)) {
            _tmpVoteAverage = null
          } else {
            _tmpVoteAverage = _stmt.getDouble(_columnIndexOfVoteAverage)
          }
          val _tmpUpdatedAt: Long
          _tmpUpdatedAt = _stmt.getLong(_columnIndexOfUpdatedAt)
          _item = TitleRatingEntity(_tmpProfileId,_tmpMediaType,_tmpTmdbId,_tmpRating,_tmpTitle,_tmpGenreIds,_tmpLanguage,_tmpVoteAverage,_tmpUpdatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun all(profileId: Long): List<TitleRatingEntity> {
    val _sql: String = "SELECT * FROM title_ratings WHERE profileId = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, profileId)
        val _columnIndexOfProfileId: Int = getColumnIndexOrThrow(_stmt, "profileId")
        val _columnIndexOfMediaType: Int = getColumnIndexOrThrow(_stmt, "mediaType")
        val _columnIndexOfTmdbId: Int = getColumnIndexOrThrow(_stmt, "tmdbId")
        val _columnIndexOfRating: Int = getColumnIndexOrThrow(_stmt, "rating")
        val _columnIndexOfTitle: Int = getColumnIndexOrThrow(_stmt, "title")
        val _columnIndexOfGenreIds: Int = getColumnIndexOrThrow(_stmt, "genreIds")
        val _columnIndexOfLanguage: Int = getColumnIndexOrThrow(_stmt, "language")
        val _columnIndexOfVoteAverage: Int = getColumnIndexOrThrow(_stmt, "voteAverage")
        val _columnIndexOfUpdatedAt: Int = getColumnIndexOrThrow(_stmt, "updatedAt")
        val _result: MutableList<TitleRatingEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: TitleRatingEntity
          val _tmpProfileId: Long
          _tmpProfileId = _stmt.getLong(_columnIndexOfProfileId)
          val _tmpMediaType: String
          _tmpMediaType = _stmt.getText(_columnIndexOfMediaType)
          val _tmpTmdbId: Int
          _tmpTmdbId = _stmt.getLong(_columnIndexOfTmdbId).toInt()
          val _tmpRating: Int
          _tmpRating = _stmt.getLong(_columnIndexOfRating).toInt()
          val _tmpTitle: String
          _tmpTitle = _stmt.getText(_columnIndexOfTitle)
          val _tmpGenreIds: String
          _tmpGenreIds = _stmt.getText(_columnIndexOfGenreIds)
          val _tmpLanguage: String?
          if (_stmt.isNull(_columnIndexOfLanguage)) {
            _tmpLanguage = null
          } else {
            _tmpLanguage = _stmt.getText(_columnIndexOfLanguage)
          }
          val _tmpVoteAverage: Double?
          if (_stmt.isNull(_columnIndexOfVoteAverage)) {
            _tmpVoteAverage = null
          } else {
            _tmpVoteAverage = _stmt.getDouble(_columnIndexOfVoteAverage)
          }
          val _tmpUpdatedAt: Long
          _tmpUpdatedAt = _stmt.getLong(_columnIndexOfUpdatedAt)
          _item = TitleRatingEntity(_tmpProfileId,_tmpMediaType,_tmpTmdbId,_tmpRating,_tmpTitle,_tmpGenreIds,_tmpLanguage,_tmpVoteAverage,_tmpUpdatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeRating(
    profileId: Long,
    mediaType: String,
    tmdbId: Int,
  ): Flow<Int?> {
    val _sql: String = "SELECT rating FROM title_ratings WHERE profileId = ? AND mediaType = ? AND tmdbId = ?"
    return createFlow(__db, false, arrayOf("title_ratings")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, profileId)
        _argIndex = 2
        _stmt.bindText(_argIndex, mediaType)
        _argIndex = 3
        _stmt.bindLong(_argIndex, tmdbId.toLong())
        val _result: Int?
        if (_stmt.step()) {
          if (_stmt.isNull(0)) {
            _result = null
          } else {
            _result = _stmt.getLong(0).toInt()
          }
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun delete(
    profileId: Long,
    mediaType: String,
    tmdbId: Int,
  ) {
    val _sql: String = "DELETE FROM title_ratings WHERE profileId = ? AND mediaType = ? AND tmdbId = ?"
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

  public override suspend fun deleteForProfile(id: Long) {
    val _sql: String = "DELETE FROM title_ratings WHERE profileId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, id)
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
