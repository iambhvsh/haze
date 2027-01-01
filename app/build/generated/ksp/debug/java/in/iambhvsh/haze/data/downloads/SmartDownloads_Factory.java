package in.iambhvsh.haze.data.downloads;

import android.content.Context;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.settings.AppSettingsStore;
import in.iambhvsh.haze.domain.repository.AnimeRepository;
import in.iambhvsh.haze.domain.repository.DownloadRepository;
import in.iambhvsh.haze.domain.repository.WatchProgressRepository;
import javax.annotation.processing.Generated;

@ScopeMetadata("javax.inject.Singleton")
@QualifierMetadata("dagger.hilt.android.qualifiers.ApplicationContext")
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
public final class SmartDownloads_Factory implements Factory<SmartDownloads> {
  private final Provider<AppSettingsStore> appSettingsStoreProvider;

  private final Provider<WatchProgressRepository> watchProgressRepositoryProvider;

  private final Provider<DownloadRepository> downloadRepositoryProvider;

  private final Provider<AnimeRepository> animeRepositoryProvider;

  private final Provider<Context> contextProvider;

  private SmartDownloads_Factory(Provider<AppSettingsStore> appSettingsStoreProvider,
      Provider<WatchProgressRepository> watchProgressRepositoryProvider,
      Provider<DownloadRepository> downloadRepositoryProvider,
      Provider<AnimeRepository> animeRepositoryProvider, Provider<Context> contextProvider) {
    this.appSettingsStoreProvider = appSettingsStoreProvider;
    this.watchProgressRepositoryProvider = watchProgressRepositoryProvider;
    this.downloadRepositoryProvider = downloadRepositoryProvider;
    this.animeRepositoryProvider = animeRepositoryProvider;
    this.contextProvider = contextProvider;
  }

  @Override
  public SmartDownloads get() {
    return newInstance(appSettingsStoreProvider.get(), watchProgressRepositoryProvider.get(), downloadRepositoryProvider.get(), animeRepositoryProvider.get(), contextProvider.get());
  }

  public static SmartDownloads_Factory create(Provider<AppSettingsStore> appSettingsStoreProvider,
      Provider<WatchProgressRepository> watchProgressRepositoryProvider,
      Provider<DownloadRepository> downloadRepositoryProvider,
      Provider<AnimeRepository> animeRepositoryProvider, Provider<Context> contextProvider) {
    return new SmartDownloads_Factory(appSettingsStoreProvider, watchProgressRepositoryProvider, downloadRepositoryProvider, animeRepositoryProvider, contextProvider);
  }

  public static SmartDownloads newInstance(AppSettingsStore appSettingsStore,
      WatchProgressRepository watchProgressRepository, DownloadRepository downloadRepository,
      AnimeRepository animeRepository, Context context) {
    return new SmartDownloads(appSettingsStore, watchProgressRepository, downloadRepository, animeRepository, context);
  }
}
