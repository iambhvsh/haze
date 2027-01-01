package in.iambhvsh.haze.data.downloads;

import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.settings.AppSettingsStore;
import in.iambhvsh.haze.domain.repository.DownloadRepository;
import in.iambhvsh.haze.domain.repository.WatchProgressRepository;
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
public final class WatchedDownloadCleaner_Factory implements Factory<WatchedDownloadCleaner> {
  private final Provider<AppSettingsStore> appSettingsStoreProvider;

  private final Provider<WatchProgressRepository> watchProgressRepositoryProvider;

  private final Provider<DownloadRepository> downloadRepositoryProvider;

  private WatchedDownloadCleaner_Factory(Provider<AppSettingsStore> appSettingsStoreProvider,
      Provider<WatchProgressRepository> watchProgressRepositoryProvider,
      Provider<DownloadRepository> downloadRepositoryProvider) {
    this.appSettingsStoreProvider = appSettingsStoreProvider;
    this.watchProgressRepositoryProvider = watchProgressRepositoryProvider;
    this.downloadRepositoryProvider = downloadRepositoryProvider;
  }

  @Override
  public WatchedDownloadCleaner get() {
    return newInstance(appSettingsStoreProvider.get(), watchProgressRepositoryProvider.get(), downloadRepositoryProvider.get());
  }

  public static WatchedDownloadCleaner_Factory create(
      Provider<AppSettingsStore> appSettingsStoreProvider,
      Provider<WatchProgressRepository> watchProgressRepositoryProvider,
      Provider<DownloadRepository> downloadRepositoryProvider) {
    return new WatchedDownloadCleaner_Factory(appSettingsStoreProvider, watchProgressRepositoryProvider, downloadRepositoryProvider);
  }

  public static WatchedDownloadCleaner newInstance(AppSettingsStore appSettingsStore,
      WatchProgressRepository watchProgressRepository, DownloadRepository downloadRepository) {
    return new WatchedDownloadCleaner(appSettingsStore, watchProgressRepository, downloadRepository);
  }
}
