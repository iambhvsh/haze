package in.iambhvsh.haze.di;

import androidx.media3.database.DatabaseProvider;
import androidx.media3.datasource.cache.Cache;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Preconditions;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.downloads.DownloadStorage;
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
public final class DownloadModule_ProvideDownloadCacheFactory implements Factory<Cache> {
  private final Provider<DownloadStorage> storageProvider;

  private final Provider<DatabaseProvider> databaseProvider;

  private DownloadModule_ProvideDownloadCacheFactory(Provider<DownloadStorage> storageProvider,
      Provider<DatabaseProvider> databaseProvider) {
    this.storageProvider = storageProvider;
    this.databaseProvider = databaseProvider;
  }

  @Override
  public Cache get() {
    return provideDownloadCache(storageProvider.get(), databaseProvider.get());
  }

  public static DownloadModule_ProvideDownloadCacheFactory create(
      Provider<DownloadStorage> storageProvider, Provider<DatabaseProvider> databaseProvider) {
    return new DownloadModule_ProvideDownloadCacheFactory(storageProvider, databaseProvider);
  }

  public static Cache provideDownloadCache(DownloadStorage storage,
      DatabaseProvider databaseProvider) {
    return Preconditions.checkNotNullFromProvides(DownloadModule.INSTANCE.provideDownloadCache(storage, databaseProvider));
  }
}
