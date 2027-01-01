package in.iambhvsh.haze.data.repository;

import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.domain.repository.AnimeRepository;
import in.iambhvsh.haze.domain.repository.WatchLaterRepository;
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
public final class UpcomingRepository_Factory implements Factory<UpcomingRepository> {
  private final Provider<AnimeRepository> animeRepositoryProvider;

  private final Provider<WatchLaterRepository> watchLaterRepositoryProvider;

  private final Provider<WatchProgressRepository> watchProgressRepositoryProvider;

  private UpcomingRepository_Factory(Provider<AnimeRepository> animeRepositoryProvider,
      Provider<WatchLaterRepository> watchLaterRepositoryProvider,
      Provider<WatchProgressRepository> watchProgressRepositoryProvider) {
    this.animeRepositoryProvider = animeRepositoryProvider;
    this.watchLaterRepositoryProvider = watchLaterRepositoryProvider;
    this.watchProgressRepositoryProvider = watchProgressRepositoryProvider;
  }

  @Override
  public UpcomingRepository get() {
    return newInstance(animeRepositoryProvider.get(), watchLaterRepositoryProvider.get(), watchProgressRepositoryProvider.get());
  }

  public static UpcomingRepository_Factory create(Provider<AnimeRepository> animeRepositoryProvider,
      Provider<WatchLaterRepository> watchLaterRepositoryProvider,
      Provider<WatchProgressRepository> watchProgressRepositoryProvider) {
    return new UpcomingRepository_Factory(animeRepositoryProvider, watchLaterRepositoryProvider, watchProgressRepositoryProvider);
  }

  public static UpcomingRepository newInstance(AnimeRepository animeRepository,
      WatchLaterRepository watchLaterRepository, WatchProgressRepository watchProgressRepository) {
    return new UpcomingRepository(animeRepository, watchLaterRepository, watchProgressRepository);
  }
}
