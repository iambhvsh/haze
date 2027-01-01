package in.iambhvsh.haze.presentation.stats;

import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.domain.repository.AnimeRepository;
import in.iambhvsh.haze.domain.repository.WatchProgressRepository;
import javax.annotation.processing.Generated;

@ScopeMetadata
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
public final class StatsViewModel_Factory implements Factory<StatsViewModel> {
  private final Provider<WatchProgressRepository> progressRepositoryProvider;

  private final Provider<AnimeRepository> animeRepositoryProvider;

  private StatsViewModel_Factory(Provider<WatchProgressRepository> progressRepositoryProvider,
      Provider<AnimeRepository> animeRepositoryProvider) {
    this.progressRepositoryProvider = progressRepositoryProvider;
    this.animeRepositoryProvider = animeRepositoryProvider;
  }

  @Override
  public StatsViewModel get() {
    return newInstance(progressRepositoryProvider.get(), animeRepositoryProvider.get());
  }

  public static StatsViewModel_Factory create(
      Provider<WatchProgressRepository> progressRepositoryProvider,
      Provider<AnimeRepository> animeRepositoryProvider) {
    return new StatsViewModel_Factory(progressRepositoryProvider, animeRepositoryProvider);
  }

  public static StatsViewModel newInstance(WatchProgressRepository progressRepository,
      AnimeRepository animeRepository) {
    return new StatsViewModel(progressRepository, animeRepository);
  }
}
