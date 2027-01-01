package in.iambhvsh.haze.presentation.player;

import android.content.Context;
import android.content.SharedPreferences;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.images.ArtworkPrefetcher;
import in.iambhvsh.haze.data.playback.StreamDataGuard;
import in.iambhvsh.haze.data.remote.TmdbApi;
import in.iambhvsh.haze.data.repository.CustomListRepository;
import in.iambhvsh.haze.data.repository.LocalMediaRepository;
import in.iambhvsh.haze.data.repository.SkipTimesRepository;
import in.iambhvsh.haze.data.settings.AppSettingsStore;
import in.iambhvsh.haze.data.settings.PlayerPreferences;
import in.iambhvsh.haze.data.streaming.DeadStreamLinks;
import in.iambhvsh.haze.data.streaming.StreamProbe;
import in.iambhvsh.haze.data.subtitles.SavedSubtitleRepository;
import in.iambhvsh.haze.data.subtitles.SubtitleFetcher;
import in.iambhvsh.haze.domain.repository.AnimeRepository;
import in.iambhvsh.haze.domain.repository.DownloadRepository;
import in.iambhvsh.haze.domain.repository.StreamingRepository;
import in.iambhvsh.haze.domain.repository.SubtitleRepository;
import in.iambhvsh.haze.domain.repository.WatchLaterRepository;
import in.iambhvsh.haze.domain.repository.WatchProgressRepository;
import in.iambhvsh.haze.presentation.player.session.PlaybackHandoff;
import in.iambhvsh.haze.presentation.player.session.PlaybackSession;
import javax.annotation.processing.Generated;
import kotlinx.serialization.json.Json;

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
public final class PlayerViewModel_Factory implements Factory<PlayerViewModel> {
  private final Provider<TmdbApi> tmdbApiProvider;

  private final Provider<SubtitleRepository> subtitleRepositoryProvider;

  private final Provider<AnimeRepository> animeRepositoryProvider;

  private final Provider<StreamingRepository> streamingRepositoryProvider;

  private final Provider<DownloadRepository> downloadRepositoryProvider;

  private final Provider<WatchProgressRepository> watchProgressRepositoryProvider;

  private final Provider<WatchLaterRepository> watchLaterRepositoryProvider;

  private final Provider<CustomListRepository> listRepositoryProvider;

  private final Provider<SharedPreferences> sharedPreferencesProvider;

  private final Provider<PlayerPreferences> playerPreferencesProvider;

  private final Provider<Json> jsonProvider;

  private final Provider<PlaybackSession> playbackSessionProvider;

  private final Provider<AppSettingsStore> appSettingsStoreProvider;

  private final Provider<SkipTimesRepository> skipTimesRepositoryProvider;

  private final Provider<SubtitleFetcher> subtitleFetcherProvider;

  private final Provider<SavedSubtitleRepository> savedSubtitleRepositoryProvider;

  private final Provider<ArtworkPrefetcher> artworkPrefetcherProvider;

  private final Provider<Context> contextProvider;

  private final Provider<StreamDataGuard> streamDataGuardProvider;

  private final Provider<LocalMediaRepository> localMediaRepositoryProvider;

  private final Provider<StreamProbe> streamProbeProvider;

  private final Provider<DeadStreamLinks> deadLinksProvider;

  private final Provider<PlaybackHandoff> handoffProvider;

  private PlayerViewModel_Factory(Provider<TmdbApi> tmdbApiProvider,
      Provider<SubtitleRepository> subtitleRepositoryProvider,
      Provider<AnimeRepository> animeRepositoryProvider,
      Provider<StreamingRepository> streamingRepositoryProvider,
      Provider<DownloadRepository> downloadRepositoryProvider,
      Provider<WatchProgressRepository> watchProgressRepositoryProvider,
      Provider<WatchLaterRepository> watchLaterRepositoryProvider,
      Provider<CustomListRepository> listRepositoryProvider,
      Provider<SharedPreferences> sharedPreferencesProvider,
      Provider<PlayerPreferences> playerPreferencesProvider, Provider<Json> jsonProvider,
      Provider<PlaybackSession> playbackSessionProvider,
      Provider<AppSettingsStore> appSettingsStoreProvider,
      Provider<SkipTimesRepository> skipTimesRepositoryProvider,
      Provider<SubtitleFetcher> subtitleFetcherProvider,
      Provider<SavedSubtitleRepository> savedSubtitleRepositoryProvider,
      Provider<ArtworkPrefetcher> artworkPrefetcherProvider, Provider<Context> contextProvider,
      Provider<StreamDataGuard> streamDataGuardProvider,
      Provider<LocalMediaRepository> localMediaRepositoryProvider,
      Provider<StreamProbe> streamProbeProvider, Provider<DeadStreamLinks> deadLinksProvider,
      Provider<PlaybackHandoff> handoffProvider) {
    this.tmdbApiProvider = tmdbApiProvider;
    this.subtitleRepositoryProvider = subtitleRepositoryProvider;
    this.animeRepositoryProvider = animeRepositoryProvider;
    this.streamingRepositoryProvider = streamingRepositoryProvider;
    this.downloadRepositoryProvider = downloadRepositoryProvider;
    this.watchProgressRepositoryProvider = watchProgressRepositoryProvider;
    this.watchLaterRepositoryProvider = watchLaterRepositoryProvider;
    this.listRepositoryProvider = listRepositoryProvider;
    this.sharedPreferencesProvider = sharedPreferencesProvider;
    this.playerPreferencesProvider = playerPreferencesProvider;
    this.jsonProvider = jsonProvider;
    this.playbackSessionProvider = playbackSessionProvider;
    this.appSettingsStoreProvider = appSettingsStoreProvider;
    this.skipTimesRepositoryProvider = skipTimesRepositoryProvider;
    this.subtitleFetcherProvider = subtitleFetcherProvider;
    this.savedSubtitleRepositoryProvider = savedSubtitleRepositoryProvider;
    this.artworkPrefetcherProvider = artworkPrefetcherProvider;
    this.contextProvider = contextProvider;
    this.streamDataGuardProvider = streamDataGuardProvider;
    this.localMediaRepositoryProvider = localMediaRepositoryProvider;
    this.streamProbeProvider = streamProbeProvider;
    this.deadLinksProvider = deadLinksProvider;
    this.handoffProvider = handoffProvider;
  }

  @Override
  public PlayerViewModel get() {
    return newInstance(tmdbApiProvider.get(), subtitleRepositoryProvider.get(), animeRepositoryProvider.get(), streamingRepositoryProvider.get(), downloadRepositoryProvider.get(), watchProgressRepositoryProvider.get(), watchLaterRepositoryProvider.get(), listRepositoryProvider.get(), sharedPreferencesProvider.get(), playerPreferencesProvider.get(), jsonProvider.get(), playbackSessionProvider.get(), appSettingsStoreProvider.get(), skipTimesRepositoryProvider.get(), subtitleFetcherProvider.get(), savedSubtitleRepositoryProvider.get(), artworkPrefetcherProvider.get(), contextProvider.get(), streamDataGuardProvider.get(), localMediaRepositoryProvider.get(), streamProbeProvider.get(), deadLinksProvider.get(), handoffProvider.get());
  }

  public static PlayerViewModel_Factory create(Provider<TmdbApi> tmdbApiProvider,
      Provider<SubtitleRepository> subtitleRepositoryProvider,
      Provider<AnimeRepository> animeRepositoryProvider,
      Provider<StreamingRepository> streamingRepositoryProvider,
      Provider<DownloadRepository> downloadRepositoryProvider,
      Provider<WatchProgressRepository> watchProgressRepositoryProvider,
      Provider<WatchLaterRepository> watchLaterRepositoryProvider,
      Provider<CustomListRepository> listRepositoryProvider,
      Provider<SharedPreferences> sharedPreferencesProvider,
      Provider<PlayerPreferences> playerPreferencesProvider, Provider<Json> jsonProvider,
      Provider<PlaybackSession> playbackSessionProvider,
      Provider<AppSettingsStore> appSettingsStoreProvider,
      Provider<SkipTimesRepository> skipTimesRepositoryProvider,
      Provider<SubtitleFetcher> subtitleFetcherProvider,
      Provider<SavedSubtitleRepository> savedSubtitleRepositoryProvider,
      Provider<ArtworkPrefetcher> artworkPrefetcherProvider, Provider<Context> contextProvider,
      Provider<StreamDataGuard> streamDataGuardProvider,
      Provider<LocalMediaRepository> localMediaRepositoryProvider,
      Provider<StreamProbe> streamProbeProvider, Provider<DeadStreamLinks> deadLinksProvider,
      Provider<PlaybackHandoff> handoffProvider) {
    return new PlayerViewModel_Factory(tmdbApiProvider, subtitleRepositoryProvider, animeRepositoryProvider, streamingRepositoryProvider, downloadRepositoryProvider, watchProgressRepositoryProvider, watchLaterRepositoryProvider, listRepositoryProvider, sharedPreferencesProvider, playerPreferencesProvider, jsonProvider, playbackSessionProvider, appSettingsStoreProvider, skipTimesRepositoryProvider, subtitleFetcherProvider, savedSubtitleRepositoryProvider, artworkPrefetcherProvider, contextProvider, streamDataGuardProvider, localMediaRepositoryProvider, streamProbeProvider, deadLinksProvider, handoffProvider);
  }

  public static PlayerViewModel newInstance(TmdbApi tmdbApi, SubtitleRepository subtitleRepository,
      AnimeRepository animeRepository, StreamingRepository streamingRepository,
      DownloadRepository downloadRepository, WatchProgressRepository watchProgressRepository,
      WatchLaterRepository watchLaterRepository, CustomListRepository listRepository,
      SharedPreferences sharedPreferences, PlayerPreferences playerPreferences, Json json,
      PlaybackSession playbackSession, AppSettingsStore appSettingsStore,
      SkipTimesRepository skipTimesRepository, SubtitleFetcher subtitleFetcher,
      SavedSubtitleRepository savedSubtitleRepository, ArtworkPrefetcher artworkPrefetcher,
      Context context, StreamDataGuard streamDataGuard, LocalMediaRepository localMediaRepository,
      StreamProbe streamProbe, DeadStreamLinks deadLinks, PlaybackHandoff handoff) {
    return new PlayerViewModel(tmdbApi, subtitleRepository, animeRepository, streamingRepository, downloadRepository, watchProgressRepository, watchLaterRepository, listRepository, sharedPreferences, playerPreferences, json, playbackSession, appSettingsStore, skipTimesRepository, subtitleFetcher, savedSubtitleRepository, artworkPrefetcher, context, streamDataGuard, localMediaRepository, streamProbe, deadLinks, handoff);
  }
}
