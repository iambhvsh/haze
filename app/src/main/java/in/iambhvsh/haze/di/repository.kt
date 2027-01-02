package `in`.iambhvsh.haze.di

import `in`.iambhvsh.haze.data.repository.AnimeRepositoryImpl
import `in`.iambhvsh.haze.data.repository.DownloadRepositoryImpl
import `in`.iambhvsh.haze.data.repository.WatchLaterRepositoryImpl
import `in`.iambhvsh.haze.data.repository.WatchProgressRepositoryImpl
import `in`.iambhvsh.haze.data.repository.CombinedSubtitleRepository
import `in`.iambhvsh.haze.domain.repository.SubtitleRepository
import `in`.iambhvsh.haze.data.extensions.ExtensionRepositoryImpl
import `in`.iambhvsh.haze.domain.repository.AnimeRepository
import `in`.iambhvsh.haze.domain.repository.DownloadRepository
import `in`.iambhvsh.haze.domain.repository.ExtensionRepository
import `in`.iambhvsh.haze.domain.repository.WatchLaterRepository
import `in`.iambhvsh.haze.domain.repository.WatchProgressRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    abstract fun bindAnimeRepository(
        animeRepositoryImpl: AnimeRepositoryImpl
    ): AnimeRepository

    @Binds
    abstract fun bindWatchLaterRepository(
        watchLaterRepositoryImpl: WatchLaterRepositoryImpl
    ): WatchLaterRepository

    @Binds
    abstract fun bindDownloadRepository(
        downloadRepositoryImpl: DownloadRepositoryImpl
    ): DownloadRepository

    @Binds
    abstract fun bindExtensionRepository(
        extensionRepositoryImpl: ExtensionRepositoryImpl
    ): ExtensionRepository

    @Binds
    abstract fun bindWatchProgressRepository(
        watchProgressRepositoryImpl: WatchProgressRepositoryImpl
    ): WatchProgressRepository

    @Binds
    abstract fun bindSubtitleRepository(
        combinedSubtitleRepository: CombinedSubtitleRepository
    ): SubtitleRepository
}
