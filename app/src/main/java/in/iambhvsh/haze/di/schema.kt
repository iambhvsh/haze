package `in`.iambhvsh.haze.di

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

internal val migration2To3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS id_mappings (
                cacheKey TEXT NOT NULL PRIMARY KEY,
                providerId TEXT NOT NULL,
                providerMediaId TEXT NOT NULL,
                resolvedAt INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("ALTER TABLE downloads ADD COLUMN providerId TEXT")
        db.execSQL("ALTER TABLE downloads ADD COLUMN serverId TEXT")
        db.execSQL("ALTER TABLE downloads ADD COLUMN serverName TEXT")
        db.execSQL("ALTER TABLE downloads ADD COLUMN requestHeadersJson TEXT")
        db.execSQL("ALTER TABLE downloads ADD COLUMN resolvedAt INTEGER")
    }
}

internal val migration3To4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `watch_progress` (
                `id` TEXT NOT NULL,
                `tmdbId` INTEGER NOT NULL,
                `mediaType` TEXT NOT NULL,
                `season` INTEGER NOT NULL,
                `episode` INTEGER NOT NULL,
                `title` TEXT NOT NULL,
                `episodeTitle` TEXT,
                `posterPath` TEXT,
                `backdropPath` TEXT,
                `stillPath` TEXT,
                `positionMs` INTEGER NOT NULL,
                `durationMs` INTEGER NOT NULL,
                `completed` INTEGER NOT NULL,
                `updatedAt` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_watch_progress_mediaType_tmdbId` " +
                "ON `watch_progress` (`mediaType`, `tmdbId`)"
        )
    }
}

internal val migration4To5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE downloads ADD COLUMN showTitle TEXT")
        db.execSQL("ALTER TABLE downloads ADD COLUMN episodeTitle TEXT")
        db.execSQL("ALTER TABLE downloads ADD COLUMN stillPath TEXT")
        db.execSQL("ALTER TABLE downloads ADD COLUMN year INTEGER")
        db.execSQL("ALTER TABLE downloads ADD COLUMN errorMessage TEXT")
    }
}

internal val migration5To6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `hidden_titles` (
                `tmdbId` INTEGER NOT NULL,
                `mediaType` TEXT NOT NULL,
                `title` TEXT NOT NULL,
                `hiddenAt` INTEGER NOT NULL,
                PRIMARY KEY(`mediaType`, `tmdbId`)
            )
            """.trimIndent()
        )
    }
}

internal val migration6To7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `custom_lists` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `name` TEXT NOT NULL,
                `createdAt` INTEGER NOT NULL,
                `updatedAt` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `custom_list_items` (
                `listId` INTEGER NOT NULL,
                `tmdbId` INTEGER NOT NULL,
                `mediaType` TEXT NOT NULL,
                `title` TEXT NOT NULL,
                `posterPath` TEXT,
                `voteAverage` REAL NOT NULL,
                `addedAt` INTEGER NOT NULL,
                PRIMARY KEY(`listId`, `mediaType`, `tmdbId`)
            )
            """.trimIndent()
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_custom_list_items_mediaType_tmdbId` " +
                "ON `custom_list_items` (`mediaType`, `tmdbId`)"
        )
    }
}
