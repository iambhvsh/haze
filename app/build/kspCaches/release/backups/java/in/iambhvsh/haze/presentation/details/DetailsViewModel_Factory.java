package in.iambhvsh.haze.presentation.details;

import android.content.Context;
import androidx.lifecycle.SavedStateHandle;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.images.ArtworkPrefetcher;
import in.iambhvsh.haze.data.repository.CustomListRepository;
import in.iambhvsh.haze.data.repository.ReminderRepository;
import in.iambhvsh.haze.data.repository.TitleArtRepository;
import in.iambhvsh.haze.data.repository.TitleRatingRepository;
import in.iambhvsh.haze.data.settings.AppSettingsStore;
import in.iambhvsh.haze.domain.repository.AnimeRepository;
import in.iambhvsh.haze.domain.repository.DownloadRepository;
import in.iambhvsh.haze.domain.repository.StreamingRepository;
import in.iambhvsh.haze.domain.repository.WatchLaterRepository;
import in.iambhvsh.haze.domain.repository.WatchProgressRepository;
import in.iambhvsh.haze.presentation.player.session.PlaybackSession;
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
public final class DetailsViewModel_Factory implements Factory<DetailsViewModel> {
  private final Provider<AnimeRepository> repositoryProvider;

  private final Provider<WatchLaterRepository> watchLaterRepositoryProvider;

  private final Provider<DownloadRepository> downloadRepositoryProvider;

  private final Provider<StreamingRepository> streamingRepositoryProvider;

  private final Provider<WatchProgressRepository> watchProgressRepositoryProvider;

  private final Provider<CustomListRepository> listRepositoryProvider;

  private final Provider<ReminderRepository> reminderRepositoryProvider;

  private final Provider<TitleRatingRepository> ratingRepositoryProvider;

  private final Provider<AppSettingsStore> settingsProvider;

  private final Provider<ArtworkPrefetcher> artworkPrefetcherProvider;

  private final Provider<PlaybackSession> playbackSessionProvider;

  private final Provider<TitleArtRepository> titleArtRepositoryProvider;

  private final Provider<Context> contextProvider;

  private final Provider<SavedStateHandle> savedStateHandleProvider;

  private DetailsViewModel_Factory(Provider<AnimeRepository> repositoryProvider,
      Provider<WatchLaterRepository> watchLaterRepositoryProvider,
      Provider<DownloadRepository> downloadRepositoryProvider,
      Provider<StreamingRepository> streamingRepositoryProvider,
      Provider<WatchProgressRepository> watchProgressRepositoryProvider,
      Provider<CustomListRepository> listRepositoryProvider,
      Provider<ReminderRepository> reminderRepositoryProvider,
      Provider<TitleRatingRepository> ratingRepositoryProvider,
      Provider<AppSettingsStore> settingsProvider,
      Provider<ArtworkPrefetcher> artworkPrefetcherProvider,
      Provider<PlaybackSession> playbackSessionProvider,
      Provider<TitleArtRepository> titleArtRepositoryProvider, Provider<Context> contextProvider,
      Provider<SavedStateHandle> savedStateHandleProvider) {
    this.repositoryProvider = repositoryProvider;
    this.watchLaterRepositoryProvider = watchLaterRepositoryProvider;
    this.downloadRepositoryProvider = downloadRepositoryProvider;
    this.streamingRepositoryProvider = streamingRepositoryProvider;
    this.watchProgressRepositoryProvider = watchProgressRepositoryProvider;
    this.listRepositoryProvider = listRepositoryProvider;
    this.reminderRepositoryProvider = reminderRepositoryProvider;
    this.ratingRepositoryProvider = ratingRepositoryProvider;
    this.settingsProvider = settingsProvider;
    this.artworkPrefetcherProvider = artworkPrefetcherProvider;
    this.playbackSessionProvider = playbackSessionProvider;
    this.titleArtRepositoryProvider = titleArtRepositoryProvider;
    this.contextProvider = contextProvider;
    this.savedStateHandleProvider = savedStateHandleProvider;
  }

  @Override
  public DetailsViewModel get() {
    return newInstance(repositoryProvider.get(), watchLaterRepositoryProvider.get(), downloadRepositoryProvider.get(), streamingRepositoryProvider.get(), watchProgressRepositoryProvider.get(), listRepositoryProvider.get(), reminderRepositoryProvider.get(), ratingRepositoryProvider.get(), settingsProvider.get(), artworkPrefetcherProvider.get(), playbackSessionProvider.get(), titleArtRepositoryProvider.get(), contextProvider.get(), savedStateHandleProvider.get());
  }

  public static DetailsViewModel_Factory create(Provider<AnimeRepository> repositoryProvider,
      Provider<WatchLaterRepository> watchLaterRepositoryProvider,
      Provider<DownloadRepository> downloadRepositoryProvider,
      Provider<StreamingRepository> streamingRepositoryProvider,
      Provider<WatchProgressRepository> watchProgressRepositoryProvider,
      Provider<CustomListRepository> listRepositoryProvider,
      Provider<ReminderRepository> reminderRepositoryProvider,
      Provider<TitleRatingRepository> ratingRepositoryProvider,
      Provider<AppSettingsStore> settingsProvider,
      Provider<ArtworkPrefetcher> artworkPrefetcherProvider,
      Provider<PlaybackSession> playbackSessionProvider,
      Provider<TitleArtRepository> titleArtRepositoryProvider, Provider<Context> contextProvider,
      Provider<SavedStateHandle> savedStateHandleProvider) {
    return new DetailsViewModel_Factory(repositoryProvider, watchLaterRepositoryProvider, downloadRepositoryProvider, streamingRepositoryProvider, watchProgressRepositoryProvider, listRepositoryProvider, reminderRepositoryProvider, ratingRepositoryProvider, settingsProvider, artworkPrefetcherProvider, playbackSessionProvider, titleArtRepositoryProvider, contextProvider, savedStateHandleProvider);
  }

  public static DetailsViewModel newInstance(AnimeRepository repository,
      WatchLaterRepository watchLaterRepository, DownloadRepository downloadRepository,
      StreamingRepository streamingRepository, WatchProgressRepository watchProgressRepository,
      CustomListRepository listRepository, ReminderRepository reminderRepository,
      TitleRatingRepository ratingRepository, AppSettingsStore settings,
      ArtworkPrefetcher artworkPrefetcher, PlaybackSession playbackSession,
      TitleArtRepository titleArtRepository, Context context, SavedStateHandle savedStateHandle) {
    return new DetailsViewModel(repository, watchLaterRepository, downloadRepository, streamingRepository, watchProgressRepository, listRepository, reminderRepository, ratingRepository, settings, artworkPrefetcher, playbackSession, titleArtRepository, context, savedStateHandle);
  }
}
