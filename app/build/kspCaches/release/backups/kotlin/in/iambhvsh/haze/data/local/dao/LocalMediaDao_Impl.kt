package `in`.iambhvsh.haze.`data`.local.dao

import `in`.iambhvsh.haze.`data`.local.entity.LocalMediaEntity
import androidx.room.EntityDeleteOrUpdateAdapter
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
public class LocalMediaDao_Impl(
  __db: RoomDatabase,
) : LocalMediaDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfLocalMediaEntity: EntityInsertAdapter<LocalMediaEntity>

  private val __updateAdapterOfLocalMediaEntity: EntityDeleteOrUpdateAdapter<LocalMediaEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfLocalMediaEntity = object : EntityInsertAdapter<LocalMediaEntity>() {
      protected override fun createQuery(): String = "INSERT OR REPLACE INTO `local_media` (`id`,`uri`,`displayName`,`sizeBytes`,`durationMs`,`dateAdded`,`dateModified`,`mimeType`,`folderName`,`thumbnailUri`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: LocalMediaEntity) {
        statement.bindLong(1, entity.id)
        statement.bindText(2, entity.uri)
        statement.bindText(3, entity.displayName)
        statement.bindLong(4, entity.sizeBytes)
        statement.bindLong(5, entity.durationMs)
        statement.bindLong(6, entity.dateAdded)
        statement.bindLong(7, entity.dateModified)
        val _tmpMimeType: String? = entity.mimeType
        if (_tmpMimeType == null) {
          statement.bindNull(8)
        } else {
          statement.bindText(8, _tmpMimeType)
        }
        val _tmpFolderName: String? = entity.folderName
        if (_tmpFolderName == null) {
          statement.bindNull(9)
        } else {
          statement.bindText(9, _tmpFolderName)
        }
        val _tmpThumbnailUri: String? = entity.thumbnailUri
        if (_tmpThumbnailUri == null) {
          statement.bindNull(10)
        } else {
          statement.bindText(10, _tmpThumbnailUri)
        }
      }
    }
    this.__updateAdapterOfLocalMediaEntity = object : EntityDeleteOrUpdateAdapter<LocalMediaEntity>() {
      protected override fun createQuery(): String = "UPDATE OR ABORT `local_media` SET `id` = ?,`uri` = ?,`displayName` = ?,`sizeBytes` = ?,`durationMs` = ?,`dateAdded` = ?,`dateModified` = ?,`mimeType` = ?,`folderName` = ?,`thumbnailUri` = ? WHERE `id` = ?"

      protected override fun bind(statement: SQLiteStatement, entity: LocalMediaEntity) {
        statement.bindLong(1, entity.id)
        statement.bindText(2, entity.uri)
        statement.bindText(3, entity.displayName)
        statement.bindLong(4, entity.sizeBytes)
        statement.bindLong(5, entity.durationMs)
        statement.bindLong(6, entity.dateAdded)
        statement.bindLong(7, entity.dateModified)
        val _tmpMimeType: String? = entity.mimeType
        if (_tmpMimeType == null) {
          statement.bindNull(8)
        } else {
          statement.bindText(8, _tmpMimeType)
        }
        val _tmpFolderName: String? = entity.folderName
        if (_tmpFolderName == null) {
          statement.bindNull(9)
        } else {
          statement.bindText(9, _tmpFolderName)
        }
        val _tmpThumbnailUri: String? = entity.thumbnailUri
        if (_tmpThumbnailUri == null) {
          statement.bindNull(10)
        } else {
          statement.bindText(10, _tmpThumbnailUri)
        }
        statement.bindLong(11, entity.id)
      }
    }
  }

  public override suspend fun insert(entity: LocalMediaEntity): Long = performSuspending(__db, false, true) { _connection ->
    val _result: Long = __insertAdapterOfLocalMediaEntity.insertAndReturnId(_connection, entity)
    _result
  }

  public override suspend fun insertAll(entities: List<LocalMediaEntity>): List<Long> = performSuspending(__db, false, true) { _connection ->
    val _result: List<Long> = __insertAdapterOfLocalMediaEntity.insertAndReturnIdsList(_connection, entities)
    _result
  }

  public override suspend fun update(entity: LocalMediaEntity): Unit = performSuspending(__db, false, true) { _connection ->
    __updateAdapterOfLocalMediaEntity.handle(_connection, entity)
  }

  public override fun getAllLocalMedia(): Flow<List<LocalMediaEntity>> {
    val _sql: String = "SELECT * FROM local_media ORDER BY dateAdded DESC"
    return createFlow(__db, false, arrayOf("local_media")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfUri: Int = getColumnIndexOrThrow(_stmt, "uri")
        val _columnIndexOfDisplayName: Int = getColumnIndexOrThrow(_stmt, "displayName")
        val _columnIndexOfSizeBytes: Int = getColumnIndexOrThrow(_stmt, "sizeBytes")
        val _columnIndexOfDurationMs: Int = getColumnIndexOrThrow(_stmt, "durationMs")
        val _columnIndexOfDateAdded: Int = getColumnIndexOrThrow(_stmt, "dateAdded")
        val _columnIndexOfDateModified: Int = getColumnIndexOrThrow(_stmt, "dateModified")
        val _columnIndexOfMimeType: Int = getColumnIndexOrThrow(_stmt, "mimeType")
        val _columnIndexOfFolderName: Int = getColumnIndexOrThrow(_stmt, "folderName")
        val _columnIndexOfThumbnailUri: Int = getColumnIndexOrThrow(_stmt, "thumbnailUri")
        val _result: MutableList<LocalMediaEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: LocalMediaEntity
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpUri: String
          _tmpUri = _stmt.getText(_columnIndexOfUri)
          val _tmpDisplayName: String
          _tmpDisplayName = _stmt.getText(_columnIndexOfDisplayName)
          val _tmpSizeBytes: Long
          _tmpSizeBytes = _stmt.getLong(_columnIndexOfSizeBytes)
          val _tmpDurationMs: Long
          _tmpDurationMs = _stmt.getLong(_columnIndexOfDurationMs)
          val _tmpDateAdded: Long
          _tmpDateAdded = _stmt.getLong(_columnIndexOfDateAdded)
          val _tmpDateModified: Long
          _tmpDateModified = _stmt.getLong(_columnIndexOfDateModified)
          val _tmpMimeType: String?
          if (_stmt.isNull(_columnIndexOfMimeType)) {
            _tmpMimeType = null
          } else {
            _tmpMimeType = _stmt.getText(_columnIndexOfMimeType)
          }
          val _tmpFolderName: String?
          if (_stmt.isNull(_columnIndexOfFolderName)) {
            _tmpFolderName = null
          } else {
            _tmpFolderName = _stmt.getText(_columnIndexOfFolderName)
          }
          val _tmpThumbnailUri: String?
          if (_stmt.isNull(_columnIndexOfThumbnailUri)) {
            _tmpThumbnailUri = null
          } else {
            _tmpThumbnailUri = _stmt.getText(_columnIndexOfThumbnailUri)
          }
          _item = LocalMediaEntity(_tmpId,_tmpUri,_tmpDisplayName,_tmpSizeBytes,_tmpDurationMs,_tmpDateAdded,_tmpDateModified,_tmpMimeType,_tmpFolderName,_tmpThumbnailUri)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getLocalMediaById(id: Long): LocalMediaEntity? {
    val _sql: String = "SELECT * FROM local_media WHERE id = ? LIMIT 1"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, id)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfUri: Int = getColumnIndexOrThrow(_stmt, "uri")
        val _columnIndexOfDisplayName: Int = getColumnIndexOrThrow(_stmt, "displayName")
        val _columnIndexOfSizeBytes: Int = getColumnIndexOrThrow(_stmt, "sizeBytes")
        val _columnIndexOfDurationMs: Int = getColumnIndexOrThrow(_stmt, "durationMs")
        val _columnIndexOfDateAdded: Int = getColumnIndexOrThrow(_stmt, "dateAdded")
        val _columnIndexOfDateModified: Int = getColumnIndexOrThrow(_stmt, "dateModified")
        val _columnIndexOfMimeType: Int = getColumnIndexOrThrow(_stmt, "mimeType")
        val _columnIndexOfFolderName: Int = getColumnIndexOrThrow(_stmt, "folderName")
        val _columnIndexOfThumbnailUri: Int = getColumnIndexOrThrow(_stmt, "thumbnailUri")
        val _result: LocalMediaEntity?
        if (_stmt.step()) {
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpUri: String
          _tmpUri = _stmt.getText(_columnIndexOfUri)
          val _tmpDisplayName: String
          _tmpDisplayName = _stmt.getText(_columnIndexOfDisplayName)
          val _tmpSizeBytes: Long
          _tmpSizeBytes = _stmt.getLong(_columnIndexOfSizeBytes)
          val _tmpDurationMs: Long
          _tmpDurationMs = _stmt.getLong(_columnIndexOfDurationMs)
          val _tmpDateAdded: Long
          _tmpDateAdded = _stmt.getLong(_columnIndexOfDateAdded)
          val _tmpDateModified: Long
          _tmpDateModified = _stmt.getLong(_columnIndexOfDateModified)
          val _tmpMimeType: String?
          if (_stmt.isNull(_columnIndexOfMimeType)) {
            _tmpMimeType = null
          } else {
            _tmpMimeType = _stmt.getText(_columnIndexOfMimeType)
          }
          val _tmpFolderName: String?
          if (_stmt.isNull(_columnIndexOfFolderName)) {
            _tmpFolderName = null
          } else {
            _tmpFolderName = _stmt.getText(_columnIndexOfFolderName)
          }
          val _tmpThumbnailUri: String?
          if (_stmt.isNull(_columnIndexOfThumbnailUri)) {
            _tmpThumbnailUri = null
          } else {
            _tmpThumbnailUri = _stmt.getText(_columnIndexOfThumbnailUri)
          }
          _result = LocalMediaEntity(_tmpId,_tmpUri,_tmpDisplayName,_tmpSizeBytes,_tmpDurationMs,_tmpDateAdded,_tmpDateModified,_tmpMimeType,_tmpFolderName,_tmpThumbnailUri)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getLocalMediaByUri(uri: String): LocalMediaEntity? {
    val _sql: String = "SELECT * FROM local_media WHERE uri = ? LIMIT 1"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, uri)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfUri: Int = getColumnIndexOrThrow(_stmt, "uri")
        val _columnIndexOfDisplayName: Int = getColumnIndexOrThrow(_stmt, "displayName")
        val _columnIndexOfSizeBytes: Int = getColumnIndexOrThrow(_stmt, "sizeBytes")
        val _columnIndexOfDurationMs: Int = getColumnIndexOrThrow(_stmt, "durationMs")
        val _columnIndexOfDateAdded: Int = getColumnIndexOrThrow(_stmt, "dateAdded")
        val _columnIndexOfDateModified: Int = getColumnIndexOrThrow(_stmt, "dateModified")
        val _columnIndexOfMimeType: Int = getColumnIndexOrThrow(_stmt, "mimeType")
        val _columnIndexOfFolderName: Int = getColumnIndexOrThrow(_stmt, "folderName")
        val _columnIndexOfThumbnailUri: Int = getColumnIndexOrThrow(_stmt, "thumbnailUri")
        val _result: LocalMediaEntity?
        if (_stmt.step()) {
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpUri: String
          _tmpUri = _stmt.getText(_columnIndexOfUri)
          val _tmpDisplayName: String
          _tmpDisplayName = _stmt.getText(_columnIndexOfDisplayName)
          val _tmpSizeBytes: Long
          _tmpSizeBytes = _stmt.getLong(_columnIndexOfSizeBytes)
          val _tmpDurationMs: Long
          _tmpDurationMs = _stmt.getLong(_columnIndexOfDurationMs)
          val _tmpDateAdded: Long
          _tmpDateAdded = _stmt.getLong(_columnIndexOfDateAdded)
          val _tmpDateModified: Long
          _tmpDateModified = _stmt.getLong(_columnIndexOfDateModified)
          val _tmpMimeType: String?
          if (_stmt.isNull(_columnIndexOfMimeType)) {
            _tmpMimeType = null
          } else {
            _tmpMimeType = _stmt.getText(_columnIndexOfMimeType)
          }
          val _tmpFolderName: String?
          if (_stmt.isNull(_columnIndexOfFolderName)) {
            _tmpFolderName = null
          } else {
            _tmpFolderName = _stmt.getText(_columnIndexOfFolderName)
          }
          val _tmpThumbnailUri: String?
          if (_stmt.isNull(_columnIndexOfThumbnailUri)) {
            _tmpThumbnailUri = null
          } else {
            _tmpThumbnailUri = _stmt.getText(_columnIndexOfThumbnailUri)
          }
          _result = LocalMediaEntity(_tmpId,_tmpUri,_tmpDisplayName,_tmpSizeBytes,_tmpDurationMs,_tmpDateAdded,_tmpDateModified,_tmpMimeType,_tmpFolderName,_tmpThumbnailUri)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteById(id: Long) {
    val _sql: String = "DELETE FROM local_media WHERE id = ?"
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

  public override suspend fun deleteByUri(uri: String) {
    val _sql: String = "DELETE FROM local_media WHERE uri = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, uri)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteAll() {
    val _sql: String = "DELETE FROM local_media"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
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
