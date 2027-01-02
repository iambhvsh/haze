package `in`.iambhvsh.haze.di

import `in`.iambhvsh.haze.data.streaming.StreamProbe
import `in`.iambhvsh.haze.data.streaming.StreamingRepositoryImpl
import `in`.iambhvsh.haze.data.streaming.StreamAvailabilityProbe
import `in`.iambhvsh.haze.domain.repository.StreamingRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * Stream providers are no longer declared here. They are created at runtime by
 * `ExtensionProviderRegistry` from whichever extensions the user installed from the marketplace.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class StreamingBindingsModule {
    @Binds
    abstract fun bindStreamingRepository(implementation: StreamingRepositoryImpl): StreamingRepository

    @Binds
    abstract fun bindStreamAvailabilityProbe(implementation: StreamProbe): StreamAvailabilityProbe
}
