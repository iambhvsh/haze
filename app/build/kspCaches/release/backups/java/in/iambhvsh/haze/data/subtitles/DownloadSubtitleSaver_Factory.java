package in.iambhvsh.haze.data.subtitles;

import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.local.dao.DownloadDao;
import in.iambhvsh.haze.data.settings.AppSettingsStore;
import in.iambhvsh.haze.domain.repository.SubtitleRepository;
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
public final class DownloadSubtitleSaver_Factory implements Factory<DownloadSubtitleSaver> {
  private final Provider<SavedSubtitleRepository> savedSubtitlesProvider;

  private final Provider<SubtitleRepository> subtitleRepositoryProvider;

  private final Provider<AppSettingsStore> appSettingsProvider;

  private final Provider<DownloadDao> downloadDaoProvider;

  private DownloadSubtitleSaver_Factory(Provider<SavedSubtitleRepository> savedSubtitlesProvider,
      Provider<SubtitleRepository> subtitleRepositoryProvider,
      Provider<AppSettingsStore> appSettingsProvider, Provider<DownloadDao> downloadDaoProvider) {
    this.savedSubtitlesProvider = savedSubtitlesProvider;
    this.subtitleRepositoryProvider = subtitleRepositoryProvider;
    this.appSettingsProvider = appSettingsProvider;
    this.downloadDaoProvider = downloadDaoProvider;
  }

  @Override
  public DownloadSubtitleSaver get() {
    return newInstance(savedSubtitlesProvider.get(), subtitleRepositoryProvider.get(), appSettingsProvider.get(), downloadDaoProvider.get());
  }

  public static DownloadSubtitleSaver_Factory create(
      Provider<SavedSubtitleRepository> savedSubtitlesProvider,
      Provider<SubtitleRepository> subtitleRepositoryProvider,
      Provider<AppSettingsStore> appSettingsProvider, Provider<DownloadDao> downloadDaoProvider) {
    return new DownloadSubtitleSaver_Factory(savedSubtitlesProvider, subtitleRepositoryProvider, appSettingsProvider, downloadDaoProvider);
  }

  public static DownloadSubtitleSaver newInstance(SavedSubtitleRepository savedSubtitles,
      SubtitleRepository subtitleRepository, AppSettingsStore appSettings,
      DownloadDao downloadDao) {
    return new DownloadSubtitleSaver(savedSubtitles, subtitleRepository, appSettings, downloadDao);
  }
}
