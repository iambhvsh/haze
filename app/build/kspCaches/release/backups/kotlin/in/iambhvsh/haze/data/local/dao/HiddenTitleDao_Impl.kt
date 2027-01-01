package `in`.iambhvsh.haze.`data`.local.dao

import `in`.iambhvsh.haze.`data`.local.entity.HiddenTitleEntity
import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import javax.`annotation`.processing.Generated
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
public class HiddenTitleDao_Impl(
  __db: RoomDatabase,
) : HiddenTitleDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfHiddenTitleEntity: EntityInsertAdapter<HiddenTitleEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfHiddenTitleEntity = object : EntityInsertAdapter<HiddenTitleEntity>() {
      protected override fun createQuery(): String = "INSERT OR REPLACE INTO `hidden_titles` (`tmdbId`,`mediaType`,`title`,`hiddenAt`,`profileId`) VALUES (?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: HiddenTitleEntity) {
        statement.bindLong(1, entity.tmdbId.toLong())
        statement.bindText(2, entity.mediaType)
        statement.bindText(3, entity.title)
        statement.bindLong(4, entity.hiddenAt)
        statement.bindLong(5, entity.profileId)
      }
    }
  }

  public override suspend fun insert(title: HiddenTitleEntity): Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfHiddenTitleEntity.insert(_connection, title)
  }

  public override fun observeAll(profileId: Long): Flow<List<HiddenTitleEntity>> {
    val _sql: String = "SELECT * FROM hidden_titles WHERE profileId = ? ORDER BY hiddenAt DESC"
    return createFlow(__db, false, arrayOf("hidden_titles")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, profileId)
        val _columnIndexOfTmdbId: Int = getColumnIndexOrThrow(_stmt, "tmdbId")
        val _columnIndexOfMediaType: Int = getColumnIndexOrThrow(_stmt, "mediaType")
        val _columnIndexOfTitle: Int = getColumnIndexOrThrow(_stmt, "title")
        val _columnIndexOfHiddenAt: Int = getColumnIndexOrThrow(_stmt, "hiddenAt")
        val _columnIndexOfProfileId: Int = getColumnIndexOrThrow(_stmt, "profileId")
        val _result: MutableList<HiddenTitleEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: HiddenTitleEntity
          val _tmpTmdbId: Int
          _tmpTmdbId = _stmt.getLong(_columnIndexOfTmdbId).toInt()
          val _tmpMediaType: String
          _tmpMediaType = _stmt.getText(_columnIndexOfMediaType)
          val _tmpTitle: String
          _tmpTitle = _stmt.getText(_columnIndexOfTitle)
          val _tmpHiddenAt: Long
          _tmpHiddenAt = _stmt.getLong(_columnIndexOfHiddenAt)
          val _tmpProfileId: Long
          _tmpProfileId = _stmt.getLong(_columnIndexOfProfileId)
          _item = HiddenTitleEntity(_tmpTmdbId,_tmpMediaType,_tmpTitle,_tmpHiddenAt,_tmpProfileId)
          _result.add(_item)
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
    val _sql: String = "DELETE FROM hidden_titles WHERE profileId = ? AND mediaType = ? AND tmdbId = ?"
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

  public override suspend fun clear(profileId: Long) {
    val _sql: String = "DELETE FROM hidden_titles WHERE profileId = ?"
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
