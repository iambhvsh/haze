package in.iambhvsh.haze.data.repository;

import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.local.dao.WatchLaterDao;
import in.iambhvsh.haze.data.settings.AppSettingsStore;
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
public final class WatchLaterRepositoryImpl_Factory implements Factory<WatchLaterRepositoryImpl> {
  private final Provider<WatchLaterDao> daoProvider;

  private final Provider<AppSettingsStore> settingsProvider;

  private WatchLaterRepositoryImpl_Factory(Provider<WatchLaterDao> daoProvider,
      Provider<AppSettingsStore> settingsProvider) {
    this.daoProvider = daoProvider;
    this.settingsProvider = settingsProvider;
  }

  @Override
  public WatchLaterRepositoryImpl get() {
    return newInstance(daoProvider.get(), settingsProvider.get());
  }

  public static WatchLaterRepositoryImpl_Factory create(Provider<WatchLaterDao> daoProvider,
      Provider<AppSettingsStore> settingsProvider) {
    return new WatchLaterRepositoryImpl_Factory(daoProvider, settingsProvider);
  }

  public static WatchLaterRepositoryImpl newInstance(WatchLaterDao dao, AppSettingsStore settings) {
    return new WatchLaterRepositoryImpl(dao, settings);
  }
}
