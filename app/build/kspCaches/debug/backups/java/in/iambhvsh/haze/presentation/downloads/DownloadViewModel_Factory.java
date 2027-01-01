package in.iambhvsh.haze.presentation.downloads;

import android.content.Context;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.downloads.DownloadStorage;
import in.iambhvsh.haze.data.downloads.DownloadStorageExporter;
import in.iambhvsh.haze.data.repository.LocalMediaRepository;
import in.iambhvsh.haze.data.subtitles.SavedSubtitleRepository;
import in.iambhvsh.haze.domain.repository.DownloadRepository;
import in.iambhvsh.haze.domain.repository.WatchProgressRepository;
import javax.annotation.processing.Generated;

@ScopeMetadata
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
public final class DownloadViewModel_Factory implements Factory<DownloadViewModel> {
  private final Provider<Context> contextProvider;

  private final Provider<DownloadRepository> repositoryProvider;

  private final Provider<LocalMediaRepository> localMediaRepositoryProvider;

  private final Provider<DownloadStorageExporter> storageExporterProvider;

  private final Provider<DownloadStorage> downloadStorageProvider;

  private final Provider<SavedSubtitleRepository> savedSubtitlesProvider;

  private final Provider<WatchProgressRepository> watchProgressProvider;

  private DownloadViewModel_Factory(Provider<Context> contextProvider,
      Provider<DownloadRepository> repositoryProvider,
      Provider<LocalMediaRepository> localMediaRepositoryProvider,
      Provider<DownloadStorageExporter> storageExporterProvider,
      Provider<DownloadStorage> downloadStorageProvider,
      Provider<SavedSubtitleRepository> savedSubtitlesProvider,
      Provider<WatchProgressRepository> watchProgressProvider) {
    this.contextProvider = contextProvider;
    this.repositoryProvider = repositoryProvider;
    this.localMediaRepositoryProvider = localMediaRepositoryProvider;
    this.storageExporterProvider = storageExporterProvider;
    this.downloadStorageProvider = downloadStorageProvider;
    this.savedSubtitlesProvider = savedSubtitlesProvider;
    this.watchProgressProvider = watchProgressProvider;
  }

  @Override
  public DownloadViewModel get() {
    return newInstance(contextProvider.get(), repositoryProvider.get(), localMediaRepositoryProvider.get(), storageExporterProvider.get(), downloadStorageProvider.get(), savedSubtitlesProvider.get(), watchProgressProvider.get());
  }

  public static DownloadViewModel_Factory create(Provider<Context> contextProvider,
      Provider<DownloadRepository> repositoryProvider,
      Provider<LocalMediaRepository> localMediaRepositoryProvider,
      Provider<DownloadStorageExporter> storageExporterProvider,
      Provider<DownloadStorage> downloadStorageProvider,
      Provider<SavedSubtitleRepository> savedSubtitlesProvider,
      Provider<WatchProgressRepository> watchProgressProvider) {
    return new DownloadViewModel_Factory(contextProvider, repositoryProvider, localMediaRepositoryProvider, storageExporterProvider, downloadStorageProvider, savedSubtitlesProvider, watchProgressProvider);
  }

  public static DownloadViewModel newInstance(Context context, DownloadRepository repository,
      LocalMediaRepository localMediaRepository, DownloadStorageExporter storageExporter,
      DownloadStorage downloadStorage, SavedSubtitleRepository savedSubtitles,
      WatchProgressRepository watchProgress) {
    return new DownloadViewModel(context, repository, localMediaRepository, storageExporter, downloadStorage, savedSubtitles, watchProgress);
  }
}
