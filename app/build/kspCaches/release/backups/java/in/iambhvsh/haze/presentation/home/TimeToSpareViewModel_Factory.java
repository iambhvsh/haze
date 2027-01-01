package in.iambhvsh.haze.presentation.home;

import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.repository.HiddenTitlesRepository;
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
public final class TimeToSpareViewModel_Factory implements Factory<TimeToSpareViewModel> {
  private final Provider<AnimeRepository> repositoryProvider;

  private final Provider<WatchProgressRepository> progressProvider;

  private final Provider<HiddenTitlesRepository> hiddenProvider;

  private TimeToSpareViewModel_Factory(Provider<AnimeRepository> repositoryProvider,
      Provider<WatchProgressRepository> progressProvider,
      Provider<HiddenTitlesRepository> hiddenProvider) {
    this.repositoryProvider = repositoryProvider;
    this.progressProvider = progressProvider;
    this.hiddenProvider = hiddenProvider;
  }

  @Override
  public TimeToSpareViewModel get() {
    return newInstance(repositoryProvider.get(), progressProvider.get(), hiddenProvider.get());
  }

  public static TimeToSpareViewModel_Factory create(Provider<AnimeRepository> repositoryProvider,
      Provider<WatchProgressRepository> progressProvider,
      Provider<HiddenTitlesRepository> hiddenProvider) {
    return new TimeToSpareViewModel_Factory(repositoryProvider, progressProvider, hiddenProvider);
  }

  public static TimeToSpareViewModel newInstance(AnimeRepository repository,
      WatchProgressRepository progress, HiddenTitlesRepository hidden) {
    return new TimeToSpareViewModel(repository, progress, hidden);
  }
}
