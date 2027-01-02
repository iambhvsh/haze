package `in`.iambhvsh.haze.di

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import `in`.iambhvsh.haze.data.local.entity.ProfileEntity
import `in`.iambhvsh.haze.data.repository.ProfileRepository

/** Rebuilds per-profile tables to include `profileId` in primary keys; downloads stay device-wide. */
internal val migration7To8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        val defaultId = ProfileEntity.DEFAULT_ID
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `profiles` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`name` TEXT NOT NULL, `avatar` TEXT NOT NULL, `isKids` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL)"
        )
        seedDefaultProfile(db)

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `watch_later_new` (`id` INTEGER NOT NULL, `title` TEXT NOT NULL, " +
                "`posterPath` TEXT, `mediaType` TEXT NOT NULL, `voteAverage` REAL NOT NULL, `dateAdded` INTEGER NOT NULL, " +
                "`profileId` INTEGER NOT NULL, PRIMARY KEY(`profileId`, `id`))"
        )
        db.execSQL(
            "INSERT INTO `watch_later_new` (`id`, `title`, `posterPath`, `mediaType`, `voteAverage`, `dateAdded`, `profileId`) " +
                "SELECT `id`, `title`, `posterPath`, `mediaType`, `voteAverage`, `dateAdded`, $defaultId FROM `watch_later`"
        )
        db.execSQL("DROP TABLE `watch_later`")
        db.execSQL("ALTER TABLE `watch_later_new` RENAME TO `watch_later`")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `watch_progress_new` (`id` TEXT NOT NULL, `tmdbId` INTEGER NOT NULL, " +
                "`mediaType` TEXT NOT NULL, `season` INTEGER NOT NULL, `episode` INTEGER NOT NULL, `title` TEXT NOT NULL, " +
                "`episodeTitle` TEXT, `posterPath` TEXT, `backdropPath` TEXT, `stillPath` TEXT, `positionMs` INTEGER NOT NULL, " +
                "`durationMs` INTEGER NOT NULL, `completed` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, " +
                "`profileId` INTEGER NOT NULL, PRIMARY KEY(`profileId`, `id`))"
        )
        db.execSQL(
            "INSERT INTO `watch_progress_new` (`id`, `tmdbId`, `mediaType`, `season`, `episode`, `title`, `episodeTitle`, " +
                "`posterPath`, `backdropPath`, `stillPath`, `positionMs`, `durationMs`, `completed`, `updatedAt`, `profileId`) " +
                "SELECT `id`, `tmdbId`, `mediaType`, `season`, `episode`, `title`, `episodeTitle`, `posterPath`, " +
                "`backdropPath`, `stillPath`, `positionMs`, `durationMs`, `completed`, `updatedAt`, $defaultId FROM `watch_progress`"
        )
        db.execSQL("DROP TABLE `watch_progress`")
        db.execSQL("ALTER TABLE `watch_progress_new` RENAME TO `watch_progress`")
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_watch_progress_profileId_mediaType_tmdbId` " +
                "ON `watch_progress` (`profileId`, `mediaType`, `tmdbId`)"
        )

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `hidden_titles_new` (`tmdbId` INTEGER NOT NULL, `mediaType` TEXT NOT NULL, " +
                "`title` TEXT NOT NULL, `hiddenAt` INTEGER NOT NULL, `profileId` INTEGER NOT NULL, " +
                "PRIMARY KEY(`profileId`, `mediaType`, `tmdbId`))"
        )
        db.execSQL(
            "INSERT INTO `hidden_titles_new` (`tmdbId`, `mediaType`, `title`, `hiddenAt`, `profileId`) " +
                "SELECT `tmdbId`, `mediaType`, `title`, `hiddenAt`, $defaultId FROM `hidden_titles`"
        )
        db.execSQL("DROP TABLE `hidden_titles`")
        db.execSQL("ALTER TABLE `hidden_titles_new` RENAME TO `hidden_titles`")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `custom_lists_new` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`name` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `profileId` INTEGER NOT NULL)"
        )
        db.execSQL(
            "INSERT INTO `custom_lists_new` (`id`, `name`, `createdAt`, `updatedAt`, `profileId`) " +
                "SELECT `id`, `name`, `createdAt`, `updatedAt`, $defaultId FROM `custom_lists`"
        )
        db.execSQL("DROP TABLE `custom_lists`")
        db.execSQL("ALTER TABLE `custom_lists_new` RENAME TO `custom_lists`")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_custom_lists_profileId` ON `custom_lists` (`profileId`)")
    }
}

internal val migration8To9 = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `profiles` ADD COLUMN `pinHash` TEXT")
        db.execSQL("ALTER TABLE `profiles` ADD COLUMN `pinSalt` TEXT")
        db.execSQL("ALTER TABLE `downloads` ADD COLUMN `isSmart` INTEGER NOT NULL DEFAULT 0")
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `reminders` (
                `profileId` INTEGER NOT NULL,
                `mediaType` TEXT NOT NULL,
                `tmdbId` INTEGER NOT NULL,
                `title` TEXT NOT NULL,
                `posterPath` TEXT,
                `season` INTEGER,
                `episode` INTEGER,
                `createdAt` INTEGER NOT NULL,
                PRIMARY KEY(`profileId`, `mediaType`, `tmdbId`)
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `title_ratings` (
                `profileId` INTEGER NOT NULL,
                `mediaType` TEXT NOT NULL,
                `tmdbId` INTEGER NOT NULL,
                `rating` INTEGER NOT NULL,
                `title` TEXT NOT NULL DEFAULT '',
                `genreIds` TEXT NOT NULL DEFAULT '',
                `language` TEXT,
                `voteAverage` REAL,
                `updatedAt` INTEGER NOT NULL,
                PRIMARY KEY(`profileId`, `mediaType`, `tmdbId`)
            )
            """.trimIndent()
        )
    }
}

internal val migration9To10 = object : Migration(9, 10) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `local_media` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `uri` TEXT NOT NULL,
                `displayName` TEXT NOT NULL,
                `sizeBytes` INTEGER NOT NULL,
                `durationMs` INTEGER NOT NULL,
                `dateAdded` INTEGER NOT NULL,
                `dateModified` INTEGER NOT NULL,
                `mimeType` TEXT,
                `folderName` TEXT,
                `thumbnailUri` TEXT
            )
            """.trimIndent()
        )
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_local_media_uri` ON `local_media` (`uri`)")
    }
}

internal fun seedDefaultProfile(database: SupportSQLiteDatabase) {
    database.execSQL(
        "INSERT OR IGNORE INTO `profiles` (`id`, `name`, `avatar`, `isKids`, `createdAt`) VALUES (?, ?, ?, 0, ?)",
        arrayOf<Any>(
            ProfileEntity.DEFAULT_ID,
            ProfileRepository.DEFAULT_NAME,
            ProfileRepository.DEFAULT_AVATAR,
            System.currentTimeMillis()
        )
    )
}

internal val ALL_DATABASE_MIGRATIONS = arrayOf(
    migration2To3,
    migration3To4,
    migration4To5,
    migration5To6,
    migration6To7,
    migration7To8,
    migration8To9,
    migration9To10
)
