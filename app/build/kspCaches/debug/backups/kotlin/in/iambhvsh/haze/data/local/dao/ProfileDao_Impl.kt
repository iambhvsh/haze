package `in`.iambhvsh.haze.`data`.local.dao

import `in`.iambhvsh.haze.`data`.local.entity.ProfileEntity
import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performInTransactionSuspending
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
public class ProfileDao_Impl(
  __db: RoomDatabase,
) : ProfileDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfProfileEntity: EntityInsertAdapter<ProfileEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfProfileEntity = object : EntityInsertAdapter<ProfileEntity>() {
      protected override fun createQuery(): String = "INSERT OR ABORT INTO `profiles` (`id`,`name`,`avatar`,`isKids`,`createdAt`,`pinHash`,`pinSalt`) VALUES (nullif(?, 0),?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: ProfileEntity) {
        statement.bindLong(1, entity.id)
        statement.bindText(2, entity.name)
        statement.bindText(3, entity.avatar)
        val _tmp: Int = if (entity.isKids) 1 else 0
        statement.bindLong(4, _tmp.toLong())
        statement.bindLong(5, entity.createdAt)
        val _tmpPinHash: String? = entity.pinHash
        if (_tmpPinHash == null) {
          statement.bindNull(6)
        } else {
          statement.bindText(6, _tmpPinHash)
        }
        val _tmpPinSalt: String? = entity.pinSalt
        if (_tmpPinSalt == null) {
          statement.bindNull(7)
        } else {
          statement.bindText(7, _tmpPinSalt)
        }
      }
    }
  }

  public override suspend fun insert(profile: ProfileEntity): Long = performSuspending(__db, false, true) { _connection ->
    val _result: Long = __insertAdapterOfProfileEntity.insertAndReturnId(_connection, profile)
    _result
  }

  public override suspend fun deleteWithData(id: Long): Unit = performInTransactionSuspending(__db) {
    super@ProfileDao_Impl.deleteWithData(id)
  }

  public override fun observeAll(): Flow<List<ProfileEntity>> {
    val _sql: String = "SELECT * FROM profiles ORDER BY createdAt, id"
    return createFlow(__db, false, arrayOf("profiles")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfName: Int = getColumnIndexOrThrow(_stmt, "name")
        val _columnIndexOfAvatar: Int = getColumnIndexOrThrow(_stmt, "avatar")
        val _columnIndexOfIsKids: Int = getColumnIndexOrThrow(_stmt, "isKids")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _columnIndexOfPinHash: Int = getColumnIndexOrThrow(_stmt, "pinHash")
        val _columnIndexOfPinSalt: Int = getColumnIndexOrThrow(_stmt, "pinSalt")
        val _result: MutableList<ProfileEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: ProfileEntity
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpName: String
          _tmpName = _stmt.getText(_columnIndexOfName)
          val _tmpAvatar: String
          _tmpAvatar = _stmt.getText(_columnIndexOfAvatar)
          val _tmpIsKids: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsKids).toInt()
          _tmpIsKids = _tmp != 0
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          val _tmpPinHash: String?
          if (_stmt.isNull(_columnIndexOfPinHash)) {
            _tmpPinHash = null
          } else {
            _tmpPinHash = _stmt.getText(_columnIndexOfPinHash)
          }
          val _tmpPinSalt: String?
          if (_stmt.isNull(_columnIndexOfPinSalt)) {
            _tmpPinSalt = null
          } else {
            _tmpPinSalt = _stmt.getText(_columnIndexOfPinSalt)
          }
          _item = ProfileEntity(_tmpId,_tmpName,_tmpAvatar,_tmpIsKids,_tmpCreatedAt,_tmpPinHash,_tmpPinSalt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun all(): List<ProfileEntity> {
    val _sql: String = "SELECT * FROM profiles ORDER BY createdAt, id"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfName: Int = getColumnIndexOrThrow(_stmt, "name")
        val _columnIndexOfAvatar: Int = getColumnIndexOrThrow(_stmt, "avatar")
        val _columnIndexOfIsKids: Int = getColumnIndexOrThrow(_stmt, "isKids")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _columnIndexOfPinHash: Int = getColumnIndexOrThrow(_stmt, "pinHash")
        val _columnIndexOfPinSalt: Int = getColumnIndexOrThrow(_stmt, "pinSalt")
        val _result: MutableList<ProfileEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: ProfileEntity
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpName: String
          _tmpName = _stmt.getText(_columnIndexOfName)
          val _tmpAvatar: String
          _tmpAvatar = _stmt.getText(_columnIndexOfAvatar)
          val _tmpIsKids: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsKids).toInt()
          _tmpIsKids = _tmp != 0
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          val _tmpPinHash: String?
          if (_stmt.isNull(_columnIndexOfPinHash)) {
            _tmpPinHash = null
          } else {
            _tmpPinHash = _stmt.getText(_columnIndexOfPinHash)
          }
          val _tmpPinSalt: String?
          if (_stmt.isNull(_columnIndexOfPinSalt)) {
            _tmpPinSalt = null
          } else {
            _tmpPinSalt = _stmt.getText(_columnIndexOfPinSalt)
          }
          _item = ProfileEntity(_tmpId,_tmpName,_tmpAvatar,_tmpIsKids,_tmpCreatedAt,_tmpPinHash,_tmpPinSalt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun `get`(id: Long): ProfileEntity? {
    val _sql: String = "SELECT * FROM profiles WHERE id = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, id)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfName: Int = getColumnIndexOrThrow(_stmt, "name")
        val _columnIndexOfAvatar: Int = getColumnIndexOrThrow(_stmt, "avatar")
        val _columnIndexOfIsKids: Int = getColumnIndexOrThrow(_stmt, "isKids")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _columnIndexOfPinHash: Int = getColumnIndexOrThrow(_stmt, "pinHash")
        val _columnIndexOfPinSalt: Int = getColumnIndexOrThrow(_stmt, "pinSalt")
        val _result: ProfileEntity?
        if (_stmt.step()) {
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpName: String
          _tmpName = _stmt.getText(_columnIndexOfName)
          val _tmpAvatar: String
          _tmpAvatar = _stmt.getText(_columnIndexOfAvatar)
          val _tmpIsKids: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsKids).toInt()
          _tmpIsKids = _tmp != 0
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          val _tmpPinHash: String?
          if (_stmt.isNull(_columnIndexOfPinHash)) {
            _tmpPinHash = null
          } else {
            _tmpPinHash = _stmt.getText(_columnIndexOfPinHash)
          }
          val _tmpPinSalt: String?
          if (_stmt.isNull(_columnIndexOfPinSalt)) {
            _tmpPinSalt = null
          } else {
            _tmpPinSalt = _stmt.getText(_columnIndexOfPinSalt)
          }
          _result = ProfileEntity(_tmpId,_tmpName,_tmpAvatar,_tmpIsKids,_tmpCreatedAt,_tmpPinHash,_tmpPinSalt)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun findByName(name: String): Long? {
    val _sql: String = "SELECT id FROM profiles WHERE name = ? COLLATE NOCASE LIMIT 1"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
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

  public override suspend fun update(
    id: Long,
    name: String,
    avatar: String,
    isKids: Boolean,
  ) {
    val _sql: String = "UPDATE profiles SET name = ?, avatar = ?, isKids = ? WHERE id = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, name)
        _argIndex = 2
        _stmt.bindText(_argIndex, avatar)
        _argIndex = 3
        val _tmp: Int = if (isKids) 1 else 0
        _stmt.bindLong(_argIndex, _tmp.toLong())
        _argIndex = 4
        _stmt.bindLong(_argIndex, id)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun setPin(
    id: Long,
    hash: String,
    salt: String,
  ) {
    val _sql: String = "UPDATE profiles SET pinHash = ?, pinSalt = ? WHERE id = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, hash)
        _argIndex = 2
        _stmt.bindText(_argIndex, salt)
        _argIndex = 3
        _stmt.bindLong(_argIndex, id)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clearPin(id: Long) {
    val _sql: String = "UPDATE profiles SET pinHash = NULL, pinSalt = NULL WHERE id = ?"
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

  public override suspend fun deleteRow(id: Long) {
    val _sql: String = "DELETE FROM profiles WHERE id = ?"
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

  public override suspend fun deleteWatchLater(id: Long) {
    val _sql: String = "DELETE FROM watch_later WHERE profileId = ?"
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

  public override suspend fun deleteProgress(id: Long) {
    val _sql: String = "DELETE FROM watch_progress WHERE profileId = ?"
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

  public override suspend fun deleteHidden(id: Long) {
    val _sql: String = "DELETE FROM hidden_titles WHERE profileId = ?"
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

  public override suspend fun deleteListItems(id: Long) {
    val _sql: String = "DELETE FROM custom_list_items WHERE listId IN (SELECT id FROM custom_lists WHERE profileId = ?)"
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

  public override suspend fun deleteLists(id: Long) {
    val _sql: String = "DELETE FROM custom_lists WHERE profileId = ?"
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

  public override suspend fun deleteReminders(id: Long) {
    val _sql: String = "DELETE FROM reminders WHERE profileId = ?"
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

  public override suspend fun deleteRatings(id: Long) {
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
