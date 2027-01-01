package `in`.iambhvsh.haze.`data`.local.dao

import `in`.iambhvsh.haze.`data`.local.entity.WatchLaterEntity
import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import javax.`annotation`.processing.Generated
import kotlin.Boolean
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
public class WatchLaterDao_Impl(
  __db: RoomDatabase,
) : WatchLaterDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfWatchLaterEntity: EntityInsertAdapter<WatchLaterEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfWatchLaterEntity = object : EntityInsertAdapter<WatchLaterEntity>() {
      protected override fun createQuery(): String = "INSERT OR REPLACE INTO `watch_later` (`id`,`title`,`posterPath`,`mediaType`,`voteAverage`,`dateAdded`,`profileId`) VALUES (?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: WatchLaterEntity) {
        statement.bindLong(1, entity.id.toLong())
        statement.bindText(2, entity.title)
        val _tmpPosterPath: String? = entity.posterPath
        if (_tmpPosterPath == null) {
          statement.bindNull(3)
        } else {
          statement.bindText(3, _tmpPosterPath)
        }
        statement.bindText(4, entity.mediaType)
        statement.bindDouble(5, entity.voteAverage)
        statement.bindLong(6, entity.dateAdded)
        statement.bindLong(7, entity.profileId)
      }
    }
  }

  public override suspend fun insertWatchLaterItem(item: WatchLaterEntity): Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfWatchLaterEntity.insert(_connection, item)
  }

  public override fun getAllWatchLaterItems(profileId: Long): Flow<List<WatchLaterEntity>> {
    val _sql: String = "SELECT * FROM watch_later WHERE profileId = ? ORDER BY dateAdded DESC"
    return createFlow(__db, false, arrayOf("watch_later")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, profileId)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfTitle: Int = getColumnIndexOrThrow(_stmt, "title")
        val _columnIndexOfPosterPath: Int = getColumnIndexOrThrow(_stmt, "posterPath")
        val _columnIndexOfMediaType: Int = getColumnIndexOrThrow(_stmt, "mediaType")
        val _columnIndexOfVoteAverage: Int = getColumnIndexOrThrow(_stmt, "voteAverage")
        val _columnIndexOfDateAdded: Int = getColumnIndexOrThrow(_stmt, "dateAdded")
        val _columnIndexOfProfileId: Int = getColumnIndexOrThrow(_stmt, "profileId")
        val _result: MutableList<WatchLaterEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: WatchLaterEntity
          val _tmpId: Int
          _tmpId = _stmt.getLong(_columnIndexOfId).toInt()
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
          val _tmpVoteAverage: Double
          _tmpVoteAverage = _stmt.getDouble(_columnIndexOfVoteAverage)
          val _tmpDateAdded: Long
          _tmpDateAdded = _stmt.getLong(_columnIndexOfDateAdded)
          val _tmpProfileId: Long
          _tmpProfileId = _stmt.getLong(_columnIndexOfProfileId)
          _item = WatchLaterEntity(_tmpId,_tmpTitle,_tmpPosterPath,_tmpMediaType,_tmpVoteAverage,_tmpDateAdded,_tmpProfileId)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun isWatchLater(profileId: Long, id: Int): Flow<Boolean> {
    val _sql: String = "SELECT EXISTS(SELECT 1 FROM watch_later WHERE profileId = ? AND id = ?)"
    return createFlow(__db, false, arrayOf("watch_later")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, profileId)
        _argIndex = 2
        _stmt.bindLong(_argIndex, id.toLong())
        val _result: Boolean
        if (_stmt.step()) {
          val _tmp: Int
          _tmp = _stmt.getLong(0).toInt()
          _result = _tmp != 0
        } else {
          _result = false
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteWatchLaterItemById(profileId: Long, id: Int) {
    val _sql: String = "DELETE FROM watch_later WHERE profileId = ? AND id = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, profileId)
        _argIndex = 2
        _stmt.bindLong(_argIndex, id.toLong())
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
