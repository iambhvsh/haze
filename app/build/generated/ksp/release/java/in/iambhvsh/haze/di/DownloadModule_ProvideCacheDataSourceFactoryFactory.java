package in.iambhvsh.haze.di;

import androidx.media3.datasource.DataSource;
import androidx.media3.datasource.cache.Cache;
import androidx.media3.datasource.cache.CacheDataSource;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Preconditions;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;

@ScopeMetadata("javax.inject.Singleton")
@QualifierMetadata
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
public final class DownloadModule_ProvideCacheDataSourceFactoryFactory implements Factory<CacheDataSource.Factory> {
  private final Provider<Cache> cacheProvider;

  private final Provider<DataSource.Factory> dataSourceFactoryProvider;

  private DownloadModule_ProvideCacheDataSourceFactoryFactory(Provider<Cache> cacheProvider,
      Provider<DataSource.Factory> dataSourceFactoryProvider) {
    this.cacheProvider = cacheProvider;
    this.dataSourceFactoryProvider = dataSourceFactoryProvider;
  }

  @Override
  public CacheDataSource.Factory get() {
    return provideCacheDataSourceFactory(cacheProvider.get(), dataSourceFactoryProvider.get());
  }

  public static DownloadModule_ProvideCacheDataSourceFactoryFactory create(
      Provider<Cache> cacheProvider, Provider<DataSource.Factory> dataSourceFactoryProvider) {
    return new DownloadModule_ProvideCacheDataSourceFactoryFactory(cacheProvider, dataSourceFactoryProvider);
  }

  public static CacheDataSource.Factory provideCacheDataSourceFactory(Cache cache,
      DataSource.Factory dataSourceFactory) {
    return Preconditions.checkNotNullFromProvides(DownloadModule.INSTANCE.provideCacheDataSourceFactory(cache, dataSourceFactory));
  }
}
