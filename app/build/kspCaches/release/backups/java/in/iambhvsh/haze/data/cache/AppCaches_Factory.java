package in.iambhvsh.haze.data.cache;

import android.content.Context;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.streaming.IdMappingService;
import in.iambhvsh.haze.domain.repository.AnimeRepository;
import in.iambhvsh.haze.domain.repository.StreamingRepository;
import javax.annotation.processing.Generated;
import okhttp3.Cache;

@ScopeMetadata("javax.inject.Singleton")
@QualifierMetadata({
    "dagger.hilt.android.qualifiers.ApplicationContext",
    "in.iambhvsh.haze.di.PlaybackBuffer"
})
@DaggerGenerated
@Generated(
    value = "dagger.internal.codegen.ComponentProcessor",
    comments = "https://dagger.dev"
)
@SuppressWarnings({
    "unchecked",
    "rawtypes",
    "KotlinInternal",
    "KotlinInternalInJava",
    "cast",
    "deprecation",
    "nullness:initialization.field.uninitialized"
})
public final class AppCaches_Factory implements Factory<AppCaches> {
  private final Provider<Context> contextProvider;

  private final Provider<Cache> metadataCacheProvider;

  private final Provider<androidx.media3.datasource.cache.Cache> playbackBufferProvider;

  private final Provider<AnimeRepository> animeRepositoryProvider;

  private final Provider<StreamingRepository> streamingRepositoryProvider;

  private final Provider<IdMappingService> idMappingServiceProvider;

  private AppCaches_Factory(Provider<Context> contextProvider,
      Provider<Cache> metadataCacheProvider,
      Provider<androidx.media3.datasource.cache.Cache> playbackBufferProvider,
      Provider<AnimeRepository> animeRepositoryProvider,
      Provider<StreamingRepository> streamingRepositoryProvider,
      Provider<IdMappingService> idMappingServiceProvider) {
    this.contextProvider = contextProvider;
    this.metadataCacheProvider = metadataCacheProvider;
    this.playbackBufferProvider = playbackBufferProvider;
    this.animeRepositoryProvider = animeRepositoryProvider;
    this.streamingRepositoryProvider = streamingRepositoryProvider;
    this.idMappingServiceProvider = idMappingServiceProvider;
  }

  @Override
  public AppCaches get() {
    return newInstance(contextProvider.get(), metadataCacheProvider.get(), playbackBufferProvider.get(), animeRepositoryProvider.get(), streamingRepositoryProvider.get(), idMappingServiceProvider.get());
  }

  public static AppCaches_Factory create(Provider<Context> contextProvider,
      Provider<Cache> metadataCacheProvider,
      Provider<androidx.media3.datasource.cache.Cache> playbackBufferProvider,
      Provider<AnimeRepository> animeRepositoryProvider,
      Provider<StreamingRepository> streamingRepositoryProvider,
      Provider<IdMappingService> idMappingServiceProvider) {
    return new AppCaches_Factory(contextProvider, metadataCacheProvider, playbackBufferProvider, animeRepositoryProvider, streamingRepositoryProvider, idMappingServiceProvider);
  }

  public static AppCaches newInstance(Context context, Cache metadataCache,
      androidx.media3.datasource.cache.Cache playbackBuffer, AnimeRepository animeRepository,
      StreamingRepository streamingRepository, IdMappingService idMappingService) {
    return new AppCaches(context, metadataCache, playbackBuffer, animeRepository, streamingRepository, idMappingService);
  }
}
