package in.iambhvsh.haze.presentation.watch_history;

import android.content.Context;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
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
public final class WatchHistoryViewModel_Factory implements Factory<WatchHistoryViewModel> {
  private final Provider<WatchProgressRepository> repositoryProvider;

  private final Provider<Context> contextProvider;

  private WatchHistoryViewModel_Factory(Provider<WatchProgressRepository> repositoryProvider,
      Provider<Context> contextProvider) {
    this.repositoryProvider = repositoryProvider;
    this.contextProvider = contextProvider;
  }

  @Override
  public WatchHistoryViewModel get() {
    return newInstance(repositoryProvider.get(), contextProvider.get());
  }

  public static WatchHistoryViewModel_Factory create(
      Provider<WatchProgressRepository> repositoryProvider, Provider<Context> contextProvider) {
    return new WatchHistoryViewModel_Factory(repositoryProvider, contextProvider);
  }

  public static WatchHistoryViewModel newInstance(WatchProgressRepository repository,
      Context context) {
    return new WatchHistoryViewModel(repository, context);
  }
}
