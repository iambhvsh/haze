package in.iambhvsh.haze.presentation.home;

import android.content.Context;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.images.ArtworkPrefetcher;
import in.iambhvsh.haze.data.repository.CustomListRepository;
import in.iambhvsh.haze.data.repository.HiddenTitlesRepository;
import in.iambhvsh.haze.data.repository.ProfileRepository;
import in.iambhvsh.haze.data.repository.TitleArtRepository;
import in.iambhvsh.haze.data.repository.TitleRatingRepository;
import in.iambhvsh.haze.data.settings.AppSettingsStore;
import in.iambhvsh.haze.domain.repository.AnimeRepository;
import in.iambhvsh.haze.domain.repository.WatchLaterRepository;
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
public final class HomeViewModel_Factory implements Factory<HomeViewModel> {
  private final Provider<AnimeRepository> repositoryProvider;

  private final Provider<WatchProgressRepository> watchProgressRepositoryProvider;

  private final Provider<HiddenTitlesRepository> hiddenTitlesRepositoryProvider;

  private final Provider<ProfileRepository> profileRepositoryProvider;

  private final Provider<TitleRatingRepository> ratingRepositoryProvider;

  private final Provider<CustomListRepository> listRepositoryProvider;

  private final Provider<WatchLaterRepository> watchLaterRepositoryProvider;

  private final Provider<ArtworkPrefetcher> artworkPrefetcherProvider;

  private final Provider<AppSettingsStore> appSettingsStoreProvider;

  private final Provider<TitleArtRepository> titleArtProvider;

  private final Provider<Context> contextProvider;

  private HomeViewModel_Factory(Provider<AnimeRepository> repositoryProvider,
      Provider<WatchProgressRepository> watchProgressRepositoryProvider,
      Provider<HiddenTitlesRepository> hiddenTitlesRepositoryProvider,
      Provider<ProfileRepository> profileRepositoryProvider,
      Provider<TitleRatingRepository> ratingRepositoryProvider,
      Provider<CustomListRepository> listRepositoryProvider,
      Provider<WatchLaterRepository> watchLaterRepositoryProvider,
      Provider<ArtworkPrefetcher> artworkPrefetcherProvider,
      Provider<AppSettingsStore> appSettingsStoreProvider,
      Provider<TitleArtRepository> titleArtProvider, Provider<Context> contextProvider) {
    this.repositoryProvider = repositoryProvider;
    this.watchProgressRepositoryProvider = watchProgressRepositoryProvider;
    this.hiddenTitlesRepositoryProvider = hiddenTitlesRepositoryProvider;
    this.profileRepositoryProvider = profileRepositoryProvider;
    this.ratingRepositoryProvider = ratingRepositoryProvider;
    this.listRepositoryProvider = listRepositoryProvider;
    this.watchLaterRepositoryProvider = watchLaterRepositoryProvider;
    this.artworkPrefetcherProvider = artworkPrefetcherProvider;
    this.appSettingsStoreProvider = appSettingsStoreProvider;
    this.titleArtProvider = titleArtProvider;
    this.contextProvider = contextProvider;
  }

  @Override
  public HomeViewModel get() {
    return newInstance(repositoryProvider.get(), watchProgressRepositoryProvider.get(), hiddenTitlesRepositoryProvider.get(), profileRepositoryProvider.get(), ratingRepositoryProvider.get(), listRepositoryProvider.get(), watchLaterRepositoryProvider.get(), artworkPrefetcherProvider.get(), appSettingsStoreProvider.get(), titleArtProvider.get(), contextProvider.get());
  }

  public static HomeViewModel_Factory create(Provider<AnimeRepository> repositoryProvider,
      Provider<WatchProgressRepository> watchProgressRepositoryProvider,
      Provider<HiddenTitlesRepository> hiddenTitlesRepositoryProvider,
      Provider<ProfileRepository> profileRepositoryProvider,
      Provider<TitleRatingRepository> ratingRepositoryProvider,
      Provider<CustomListRepository> listRepositoryProvider,
      Provider<WatchLaterRepository> watchLaterRepositoryProvider,
      Provider<ArtworkPrefetcher> artworkPrefetcherProvider,
      Provider<AppSettingsStore> appSettingsStoreProvider,
      Provider<TitleArtRepository> titleArtProvider, Provider<Context> contextProvider) {
    return new HomeViewModel_Factory(repositoryProvider, watchProgressRepositoryProvider, hiddenTitlesRepositoryProvider, profileRepositoryProvider, ratingRepositoryProvider, listRepositoryProvider, watchLaterRepositoryProvider, artworkPrefetcherProvider, appSettingsStoreProvider, titleArtProvider, contextProvider);
  }

  public static HomeViewModel newInstance(AnimeRepository repository,
      WatchProgressRepository watchProgressRepository,
      HiddenTitlesRepository hiddenTitlesRepository, ProfileRepository profileRepository,
      TitleRatingRepository ratingRepository, CustomListRepository listRepository,
      WatchLaterRepository watchLaterRepository, ArtworkPrefetcher artworkPrefetcher,
      AppSettingsStore appSettingsStore, TitleArtRepository titleArt, Context context) {
    return new HomeViewModel(repository, watchProgressRepository, hiddenTitlesRepository, profileRepository, ratingRepository, listRepository, watchLaterRepository, artworkPrefetcher, appSettingsStore, titleArt, context);
  }
}
