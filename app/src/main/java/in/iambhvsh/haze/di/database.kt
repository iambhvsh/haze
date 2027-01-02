package `in`.iambhvsh.haze.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import `in`.iambhvsh.haze.data.local.AppDatabase
import `in`.iambhvsh.haze.data.local.dao.CustomListDao
import `in`.iambhvsh.haze.data.local.dao.DownloadDao
import `in`.iambhvsh.haze.data.local.dao.HiddenTitleDao
import `in`.iambhvsh.haze.data.local.dao.IdMappingDao
import `in`.iambhvsh.haze.data.local.dao.LocalMediaDao
import `in`.iambhvsh.haze.data.local.dao.ProfileDao
import `in`.iambhvsh.haze.data.local.dao.ReminderDao
import `in`.iambhvsh.haze.data.local.dao.TitleRatingDao
import `in`.iambhvsh.haze.data.local.dao.WatchLaterDao
import `in`.iambhvsh.haze.data.local.dao.WatchProgressDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "open_stream_db"
        )
            .addMigrations(*ALL_DATABASE_MIGRATIONS)
            .addCallback(object : RoomDatabase.Callback() {
                override fun onCreate(db: SupportSQLiteDatabase) = seedDefaultProfile(db)
            })
            .fallbackToDestructiveMigration(dropAllTables = false)
            .build()
    }

    @Provides
    fun provideWatchLaterDao(database: AppDatabase): WatchLaterDao = database.watchLaterDao()

    @Provides
    fun provideDownloadDao(database: AppDatabase): DownloadDao = database.downloadDao()

    @Provides
    fun provideIdMappingDao(database: AppDatabase): IdMappingDao = database.idMappingDao()

    @Provides
    fun provideHiddenTitleDao(database: AppDatabase): HiddenTitleDao = database.hiddenTitleDao()

    @Provides
    fun provideProfileDao(database: AppDatabase): ProfileDao = database.profileDao()

    @Provides
    fun provideCustomListDao(database: AppDatabase): CustomListDao = database.customListDao()

    @Provides
    fun provideWatchProgressDao(database: AppDatabase): WatchProgressDao = database.watchProgressDao()

    @Provides
    fun provideReminderDao(database: AppDatabase): ReminderDao = database.reminderDao()

    @Provides
    fun provideTitleRatingDao(database: AppDatabase): TitleRatingDao = database.ratingDao()

    @Provides
    fun provideLocalMediaDao(database: AppDatabase): LocalMediaDao = database.localMediaDao()
}
