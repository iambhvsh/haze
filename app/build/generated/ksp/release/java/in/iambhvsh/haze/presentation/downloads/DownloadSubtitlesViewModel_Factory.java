package in.iambhvsh.haze.presentation.downloads;

import android.content.Context;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.subtitles.SavedSubtitleRepository;
import in.iambhvsh.haze.domain.repository.StreamingRepository;
import in.iambhvsh.haze.domain.repository.SubtitleRepository;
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
public final class DownloadSubtitlesViewModel_Factory implements Factory<DownloadSubtitlesViewModel> {
  private final Provider<SubtitleRepository> subtitleRepositoryProvider;

  private final Provider<SavedSubtitleRepository> savedSubtitlesProvider;

  private final Provider<StreamingRepository> streamingRepositoryProvider;

  private final Provider<Context> contextProvider;

  private DownloadSubtitlesViewModel_Factory(
      Provider<SubtitleRepository> subtitleRepositoryProvider,
      Provider<SavedSubtitleRepository> savedSubtitlesProvider,
      Provider<StreamingRepository> streamingRepositoryProvider,
      Provider<Context> contextProvider) {
    this.subtitleRepositoryProvider = subtitleRepositoryProvider;
    this.savedSubtitlesProvider = savedSubtitlesProvider;
    this.streamingRepositoryProvider = streamingRepositoryProvider;
    this.contextProvider = contextProvider;
  }

  @Override
  public DownloadSubtitlesViewModel get() {
    return newInstance(subtitleRepositoryProvider.get(), savedSubtitlesProvider.get(), streamingRepositoryProvider.get(), contextProvider.get());
  }

  public static DownloadSubtitlesViewModel_Factory create(
      Provider<SubtitleRepository> subtitleRepositoryProvider,
      Provider<SavedSubtitleRepository> savedSubtitlesProvider,
      Provider<StreamingRepository> streamingRepositoryProvider,
      Provider<Context> contextProvider) {
    return new DownloadSubtitlesViewModel_Factory(subtitleRepositoryProvider, savedSubtitlesProvider, streamingRepositoryProvider, contextProvider);
  }

  public static DownloadSubtitlesViewModel newInstance(SubtitleRepository subtitleRepository,
      SavedSubtitleRepository savedSubtitles, StreamingRepository streamingRepository,
      Context context) {
    return new DownloadSubtitlesViewModel(subtitleRepository, savedSubtitles, streamingRepository, context);
  }
}
