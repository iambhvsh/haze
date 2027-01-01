package in.iambhvsh.haze.presentation.watch_later;

import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.repository.CustomListRepository;
import in.iambhvsh.haze.domain.repository.WatchLaterRepository;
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
public final class WatchLaterViewModel_Factory implements Factory<WatchLaterViewModel> {
  private final Provider<WatchLaterRepository> repositoryProvider;

  private final Provider<WatchProgressRepository> progressRepositoryProvider;

  private final Provider<CustomListRepository> listRepositoryProvider;

  private WatchLaterViewModel_Factory(Provider<WatchLaterRepository> repositoryProvider,
      Provider<WatchProgressRepository> progressRepositoryProvider,
      Provider<CustomListRepository> listRepositoryProvider) {
    this.repositoryProvider = repositoryProvider;
    this.progressRepositoryProvider = progressRepositoryProvider;
    this.listRepositoryProvider = listRepositoryProvider;
  }

  @Override
  public WatchLaterViewModel get() {
    return newInstance(repositoryProvider.get(), progressRepositoryProvider.get(), listRepositoryProvider.get());
  }

  public static WatchLaterViewModel_Factory create(
      Provider<WatchLaterRepository> repositoryProvider,
      Provider<WatchProgressRepository> progressRepositoryProvider,
      Provider<CustomListRepository> listRepositoryProvider) {
    return new WatchLaterViewModel_Factory(repositoryProvider, progressRepositoryProvider, listRepositoryProvider);
  }

  public static WatchLaterViewModel newInstance(WatchLaterRepository repository,
      WatchProgressRepository progressRepository, CustomListRepository listRepository) {
    return new WatchLaterViewModel(repository, progressRepository, listRepository);
  }
}
