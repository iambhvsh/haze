package `in`.iambhvsh.haze.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import `in`.iambhvsh.haze.data.local.dao.CustomListDao
import `in`.iambhvsh.haze.data.local.dao.DownloadDao
import `in`.iambhvsh.haze.data.local.dao.HiddenTitleDao
import `in`.iambhvsh.haze.data.local.dao.ReminderDao
import `in`.iambhvsh.haze.data.local.dao.TitleRatingDao
import `in`.iambhvsh.haze.data.local.dao.WatchLaterDao
import `in`.iambhvsh.haze.data.local.dao.IdMappingDao
import `in`.iambhvsh.haze.data.local.dao.LocalMediaDao
import `in`.iambhvsh.haze.data.local.dao.ProfileDao
import `in`.iambhvsh.haze.data.local.dao.WatchProgressDao
import `in`.iambhvsh.haze.data.local.entity.CustomListEntity
import `in`.iambhvsh.haze.data.local.entity.CustomListItemEntity
import `in`.iambhvsh.haze.data.local.entity.DownloadEntity
import `in`.iambhvsh.haze.data.local.entity.HiddenTitleEntity
import `in`.iambhvsh.haze.data.local.entity.IdMappingEntity
import `in`.iambhvsh.haze.data.local.entity.LocalMediaEntity
import `in`.iambhvsh.haze.data.local.entity.ProfileEntity
import `in`.iambhvsh.haze.data.local.entity.ReminderEntity
import `in`.iambhvsh.haze.data.local.entity.TitleRatingEntity
import `in`.iambhvsh.haze.data.local.entity.WatchLaterEntity
import `in`.iambhvsh.haze.data.local.entity.WatchProgressEntity

@Database(
    entities = [
        WatchLaterEntity::class,
        DownloadEntity::class,
        IdMappingEntity::class,
        WatchProgressEntity::class,
        HiddenTitleEntity::class,
        CustomListEntity::class,
        CustomListItemEntity::class,
        ProfileEntity::class,
        ReminderEntity::class,
        TitleRatingEntity::class,
        LocalMediaEntity::class
    ],
    version = 10,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun watchLaterDao(): WatchLaterDao
    abstract fun downloadDao(): DownloadDao
    abstract fun idMappingDao(): IdMappingDao
    abstract fun watchProgressDao(): WatchProgressDao
    abstract fun hiddenTitleDao(): HiddenTitleDao
    abstract fun customListDao(): CustomListDao
    abstract fun profileDao(): ProfileDao
    abstract fun reminderDao(): ReminderDao
    abstract fun ratingDao(): TitleRatingDao
    abstract fun localMediaDao(): LocalMediaDao
}
