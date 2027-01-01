package `in`.iambhvsh.haze.`data`.local.dao

import `in`.iambhvsh.haze.`data`.local.entity.CustomListEntity
import `in`.iambhvsh.haze.`data`.local.entity.CustomListItemEntity
import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performInTransactionSuspending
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
public class CustomListDao_Impl(
  __db: RoomDatabase,
) : CustomListDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfCustomListEntity: EntityInsertAdapter<CustomListEntity>

  private val __insertAdapterOfCustomListItemEntity: EntityInsertAdapter<CustomListItemEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfCustomListEntity = object : EntityInsertAdapter<CustomListEntity>() {
      protected override fun createQuery(): String = "INSERT OR ABORT INTO `custom_lists` (`id`,`name`,`createdAt`,`updatedAt`,`profileId`) VALUES (nullif(?, 0),?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: CustomListEntity) {
        statement.bindLong(1, entity.id)
        statement.bindText(2, entity.name)
        statement.bindLong(3, entity.createdAt)
        statement.bindLong(4, entity.updatedAt)
        statement.bindLong(5, entity.profileId)
      }
    }
    this.__insertAdapterOfCustomListItemEntity = object : EntityInsertAdapter<CustomListItemEntity>() {
      protected override fun createQuery(): String = "INSERT OR IGNORE INTO `custom_list_items` (`listId`,`tmdbId`,`mediaType`,`title`,`posterPath`,`voteAverage`,`addedAt`) VALUES (?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: CustomListItemEntity) {
        statement.bindLong(1, entity.listId)
        statement.bindLong(2, entity.tmdbId.toLong())
        statement.bindText(3, entity.mediaType)
        statement.bindText(4, entity.title)
        val _tmpPosterPath: String? = entity.posterPath
        if (_tmpPosterPath == null) {
          statement.bindNull(5)
        } else {
          statement.bindText(5, _tmpPosterPath)
        }
        statement.bindDouble(6, entity.voteAverage)
        statement.bindLong(7, entity.addedAt)
      }
    }
  }

  public override suspend fun insertList(list: CustomListEntity): Long = performSuspending(__db, false, true) { _connection ->
    val _result: Long = __insertAdapterOfCustomListEntity.insertAndReturnId(_connection, list)
    _result
  }

  public override suspend fun insertItem(item: CustomListItemEntity): Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfCustomListItemEntity.insert(_connection, item)
  }

  public override suspend fun deleteList(listId: Long): Unit = performInTransactionSuspending(__db) {
    super@CustomListDao_Impl.deleteList(listId)
  }

  public override suspend fun addItem(item: CustomListItemEntity): Unit = performInTransactionSuspending(__db) {
    super@CustomListDao_Impl.addItem(item)
  }

  public override fun observeSummaries(profileId: Long): Flow<List<CustomListSummary>> {
    val _sql: String = """
        |
        |        SELECT l.id, l.name, l.updatedAt,
        |            (SELECT COUNT(*) FROM custom_list_items i WHERE i.listId = l.id) AS itemCount,
        |            (SELECT GROUP_CONCAT(posterPath, '|') FROM (
        |                SELECT posterPath FROM custom_list_items i2
        |                WHERE i2.listId = l.id AND i2.posterPath IS NOT NULL
        |                ORDER BY i2.addedAt DESC LIMIT 4
        |            )) AS posters
        |        FROM custom_lists l
        |        WHERE l.profileId = ?
        |        ORDER BY l.updatedAt DESC
        |        
        """.trimMargin()
    return createFlow(__db, false, arrayOf("custom_list_items", "custom_lists")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, profileId)
        val _columnIndexOfId: Int = 0
        val _columnIndexOfName: Int = 1
        val _columnIndexOfUpdatedAt: Int = 2
        val _columnIndexOfItemCount: Int = 3
        val _columnIndexOfPosters: Int = 4
        val _result: MutableList<CustomListSummary> = mutableListOf()
        while (_stmt.step()) {
          val _item: CustomListSummary
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpName: String
          _tmpName = _stmt.getText(_columnIndexOfName)
          val _tmpUpdatedAt: Long
          _tmpUpdatedAt = _stmt.getLong(_columnIndexOfUpdatedAt)
          val _tmpItemCount: Int
          _tmpItemCount = _stmt.getLong(_columnIndexOfItemCount).toInt()
          val _tmpPosters: String?
          if (_stmt.isNull(_columnIndexOfPosters)) {
            _tmpPosters = null
          } else {
            _tmpPosters = _stmt.getText(_columnIndexOfPosters)
          }
          _item = CustomListSummary(_tmpId,_tmpName,_tmpUpdatedAt,_tmpItemCount,_tmpPosters)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeList(listId: Long): Flow<CustomListEntity?> {
    val _sql: String = "SELECT * FROM custom_lists WHERE id = ?"
    return createFlow(__db, false, arrayOf("custom_lists")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, listId)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfName: Int = getColumnIndexOrThrow(_stmt, "name")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _columnIndexOfUpdatedAt: Int = getColumnIndexOrThrow(_stmt, "updatedAt")
        val _columnIndexOfProfileId: Int = getColumnIndexOrThrow(_stmt, "profileId")
        val _result: CustomListEntity?
        if (_stmt.step()) {
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpName: String
          _tmpName = _stmt.getText(_columnIndexOfName)
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          val _tmpUpdatedAt: Long
          _tmpUpdatedAt = _stmt.getLong(_columnIndexOfUpdatedAt)
          val _tmpProfileId: Long
          _tmpProfileId = _stmt.getLong(_columnIndexOfProfileId)
          _result = CustomListEntity(_tmpId,_tmpName,_tmpCreatedAt,_tmpUpdatedAt,_tmpProfileId)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun allLists(profileId: Long): List<CustomListEntity> {
    val _sql: String = "SELECT * FROM custom_lists WHERE profileId = ? ORDER BY updatedAt DESC"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, profileId)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfName: Int = getColumnIndexOrThrow(_stmt, "name")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _columnIndexOfUpdatedAt: Int = getColumnIndexOrThrow(_stmt, "updatedAt")
        val _columnIndexOfProfileId: Int = getColumnIndexOrThrow(_stmt, "profileId")
        val _result: MutableList<CustomListEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: CustomListEntity
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpName: String
          _tmpName = _stmt.getText(_columnIndexOfName)
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          val _tmpUpdatedAt: Long
          _tmpUpdatedAt = _stmt.getLong(_columnIndexOfUpdatedAt)
          val _tmpProfileId: Long
          _tmpProfileId = _stmt.getLong(_columnIndexOfProfileId)
          _item = CustomListEntity(_tmpId,_tmpName,_tmpCreatedAt,_tmpUpdatedAt,_tmpProfileId)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeItems(listId: Long): Flow<List<CustomListItemEntity>> {
    val _sql: String = "SELECT * FROM custom_list_items WHERE listId = ? ORDER BY addedAt DESC"
    return createFlow(__db, false, arrayOf("custom_list_items")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, listId)
        val _columnIndexOfListId: Int = getColumnIndexOrThrow(_stmt, "listId")
        val _columnIndexOfTmdbId: Int = getColumnIndexOrThrow(_stmt, "tmdbId")
        val _columnIndexOfMediaType: Int = getColumnIndexOrThrow(_stmt, "mediaType")
        val _columnIndexOfTitle: Int = getColumnIndexOrThrow(_stmt, "title")
        val _columnIndexOfPosterPath: Int = getColumnIndexOrThrow(_stmt, "posterPath")
        val _columnIndexOfVoteAverage: Int = getColumnIndexOrThrow(_stmt, "voteAverage")
        val _columnIndexOfAddedAt: Int = getColumnIndexOrThrow(_stmt, "addedAt")
        val _result: MutableList<CustomListItemEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: CustomListItemEntity
          val _tmpListId: Long
          _tmpListId = _stmt.getLong(_columnIndexOfListId)
          val _tmpTmdbId: Int
          _tmpTmdbId = _stmt.getLong(_columnIndexOfTmdbId).toInt()
          val _tmpMediaType: String
          _tmpMediaType = _stmt.getText(_columnIndexOfMediaType)
          val _tmpTitle: String
          _tmpTitle = _stmt.getText(_columnIndexOfTitle)
          val _tmpPosterPath: String?
          if (_stmt.isNull(_columnIndexOfPosterPath)) {
            _tmpPosterPath = null
          } else {
            _tmpPosterPath = _stmt.getText(_columnIndexOfPosterPath)
          }
          val _tmpVoteAverage: Double
          _tmpVoteAverage = _stmt.getDouble(_columnIndexOfVoteAverage)
          val _tmpAddedAt: Long
          _tmpAddedAt = _stmt.getLong(_columnIndexOfAddedAt)
          _item = CustomListItemEntity(_tmpListId,_tmpTmdbId,_tmpMediaType,_tmpTitle,_tmpPosterPath,_tmpVoteAverage,_tmpAddedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun allItems(profileId: Long): List<CustomListItemEntity> {
    val _sql: String = "SELECT i.* FROM custom_list_items i JOIN custom_lists l ON l.id = i.listId WHERE l.profileId = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, profileId)
        val _columnIndexOfListId: Int = getColumnIndexOrThrow(_stmt, "listId")
        val _columnIndexOfTmdbId: Int = getColumnIndexOrThrow(_stmt, "tmdbId")
        val _columnIndexOfMediaType: Int = getColumnIndexOrThrow(_stmt, "mediaType")
        val _columnIndexOfTitle: Int = getColumnIndexOrThrow(_stmt, "title")
        val _columnIndexOfPosterPath: Int = getColumnIndexOrThrow(_stmt, "posterPath")
        val _columnIndexOfVoteAverage: Int = getColumnIndexOrThrow(_stmt, "voteAverage")
        val _columnIndexOfAddedAt: Int = getColumnIndexOrThrow(_stmt, "addedAt")
        val _result: MutableList<CustomListItemEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: CustomListItemEntity
          val _tmpListId: Long
          _tmpListId = _stmt.getLong(_columnIndexOfListId)
          val _tmpTmdbId: Int
          _tmpTmdbId = _stmt.getLong(_columnIndexOfTmdbId).toInt()
          val _tmpMediaType: String
          _tmpMediaType = _stmt.getText(_columnIndexOfMediaType)
          val _tmpTitle: String
          _tmpTitle = _stmt.getText(_columnIndexOfTitle)
          val _tmpPosterPath: String?
          if (_stmt.isNull(_columnIndexOfPosterPath)) {
            _tmpPosterPath = null
          } else {
            _tmpPosterPath = _stmt.getText(_columnIndexOfPosterPath)
          }
          val _tmpVoteAverage: Double
          _tmpVoteAverage = _stmt.getDouble(_columnIndexOfVoteAverage)
          val _tmpAddedAt: Long
          _tmpAddedAt = _stmt.getLong(_columnIndexOfAddedAt)
          _item = CustomListItemEntity(_tmpListId,_tmpTmdbId,_tmpMediaType,_tmpTitle,_tmpPosterPath,_tmpVoteAverage,_tmpAddedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeListIdsFor(
    profileId: Long,
    mediaType: String,
    tmdbId: Int,
  ): Flow<List<Long>> {
    val _sql: String = "SELECT i.listId FROM custom_list_items i JOIN custom_lists l ON l.id = i.listId WHERE l.profileId = ? AND i.mediaType = ? AND i.tmdbId = ?"
    return createFlow(__db, false, arrayOf("custom_list_items", "custom_lists")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, profileId)
        _argIndex = 2
        _stmt.bindText(_argIndex, mediaType)
        _argIndex = 3
        _stmt.bindLong(_argIndex, tmdbId.toLong())
        val _result: MutableList<Long> = mutableListOf()
        while (_stmt.step()) {
          val _item: Long
          _item = _stmt.getLong(0)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun findByName(profileId: Long, name: String): Long? {
    val _sql: String = "SELECT id FROM custom_lists WHERE profileId = ? AND name = ? COLLATE NOCASE LIMIT 1"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, profileId)
        _argIndex = 2
        _stmt.bindText(_argIndex, name)
        val _result: Long?
        if (_stmt.step()) {
          if (_stmt.isNull(0)) {
            _result = null
          } else {
            _result = _stmt.getLong(0)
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

  public override suspend fun rename(
    listId: Long,
    name: String,
    now: Long,
  ) {
    val _sql: String = "UPDATE custom_lists SET name = ?, updatedAt = ? WHERE id = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, name)
        _argIndex = 2
        _stmt.bindLong(_argIndex, now)
        _argIndex = 3
        _stmt.bindLong(_argIndex, listId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun touch(listId: Long, now: Long) {
    val _sql: String = "UPDATE custom_lists SET updatedAt = ? WHERE id = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, now)
        _argIndex = 2
        _stmt.bindLong(_argIndex, listId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteListRow(listId: Long) {
    val _sql: String = "DELETE FROM custom_lists WHERE id = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, listId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteItemsOf(listId: Long) {
    val _sql: String = "DELETE FROM custom_list_items WHERE listId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, listId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun removeItem(
    listId: Long,
    mediaType: String,
    tmdbId: Int,
  ) {
    val _sql: String = "DELETE FROM custom_list_items WHERE listId = ? AND mediaType = ? AND tmdbId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, listId)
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

  public companion object {
    public fun getRequiredConverters(): List<KClass<*>> = emptyList()
  }
}
