package `in`.iambhvsh.haze.`data`.local.dao

import `in`.iambhvsh.haze.`data`.local.entity.IdMappingEntity
import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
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
import kotlin.reflect.KClass

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class IdMappingDao_Impl(
  __db: RoomDatabase,
) : IdMappingDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfIdMappingEntity: EntityInsertAdapter<IdMappingEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfIdMappingEntity = object : EntityInsertAdapter<IdMappingEntity>() {
      protected override fun createQuery(): String = "INSERT OR REPLACE INTO `id_mappings` (`cacheKey`,`providerId`,`providerMediaId`,`resolvedAt`) VALUES (?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: IdMappingEntity) {
        statement.bindText(1, entity.cacheKey)
        statement.bindText(2, entity.providerId)
        statement.bindText(3, entity.providerMediaId)
        statement.bindLong(4, entity.resolvedAt)
      }
    }
  }

  public override suspend fun insert(mapping: IdMappingEntity): Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfIdMappingEntity.insert(_connection, mapping)
  }

  public override suspend fun `get`(cacheKey: String): IdMappingEntity? {
    val _sql: String = "SELECT * FROM id_mappings WHERE cacheKey = ? LIMIT 1"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, cacheKey)
        val _columnIndexOfCacheKey: Int = getColumnIndexOrThrow(_stmt, "cacheKey")
        val _columnIndexOfProviderId: Int = getColumnIndexOrThrow(_stmt, "providerId")
        val _columnIndexOfProviderMediaId: Int = getColumnIndexOrThrow(_stmt, "providerMediaId")
        val _columnIndexOfResolvedAt: Int = getColumnIndexOrThrow(_stmt, "resolvedAt")
        val _result: IdMappingEntity?
        if (_stmt.step()) {
          val _tmpCacheKey: String
          _tmpCacheKey = _stmt.getText(_columnIndexOfCacheKey)
          val _tmpProviderId: String
          _tmpProviderId = _stmt.getText(_columnIndexOfProviderId)
          val _tmpProviderMediaId: String
          _tmpProviderMediaId = _stmt.getText(_columnIndexOfProviderMediaId)
          val _tmpResolvedAt: Long
          _tmpResolvedAt = _stmt.getLong(_columnIndexOfResolvedAt)
          _result = IdMappingEntity(_tmpCacheKey,_tmpProviderId,_tmpProviderMediaId,_tmpResolvedAt)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteOlderThan(oldestAllowed: Long) {
    val _sql: String = "DELETE FROM id_mappings WHERE resolvedAt < ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, oldestAllowed)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clear() {
    val _sql: String = "DELETE FROM id_mappings"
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
