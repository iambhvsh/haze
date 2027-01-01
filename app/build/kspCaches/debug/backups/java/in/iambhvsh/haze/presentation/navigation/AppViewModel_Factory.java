package in.iambhvsh.haze.presentation.navigation;

import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.network.NetworkMonitor;
import in.iambhvsh.haze.data.settings.AppSettingsStore;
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
public final class AppViewModel_Factory implements Factory<AppViewModel> {
  private final Provider<NetworkMonitor> networkMonitorProvider;

  private final Provider<AppSettingsStore> appSettingsStoreProvider;

  private final Provider<WatchProgressRepository> watchProgressRepositoryProvider;

  private AppViewModel_Factory(Provider<NetworkMonitor> networkMonitorProvider,
      Provider<AppSettingsStore> appSettingsStoreProvider,
      Provider<WatchProgressRepository> watchProgressRepositoryProvider) {
    this.networkMonitorProvider = networkMonitorProvider;
    this.appSettingsStoreProvider = appSettingsStoreProvider;
    this.watchProgressRepositoryProvider = watchProgressRepositoryProvider;
  }

  @Override
  public AppViewModel get() {
    return newInstance(networkMonitorProvider.get(), appSettingsStoreProvider.get(), watchProgressRepositoryProvider.get());
  }

  public static AppViewModel_Factory create(Provider<NetworkMonitor> networkMonitorProvider,
      Provider<AppSettingsStore> appSettingsStoreProvider,
      Provider<WatchProgressRepository> watchProgressRepositoryProvider) {
    return new AppViewModel_Factory(networkMonitorProvider, appSettingsStoreProvider, watchProgressRepositoryProvider);
  }

  public static AppViewModel newInstance(NetworkMonitor networkMonitor,
      AppSettingsStore appSettingsStore, WatchProgressRepository watchProgressRepository) {
    return new AppViewModel(networkMonitor, appSettingsStore, watchProgressRepository);
  }
}
