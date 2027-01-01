package in.iambhvsh.haze.data.repository;

import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.local.dao.WatchProgressDao;
import in.iambhvsh.haze.data.settings.AppSettingsStore;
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
public final class WatchProgressRepositoryImpl_Factory implements Factory<WatchProgressRepositoryImpl> {
  private final Provider<WatchProgressDao> daoProvider;

  private final Provider<AppSettingsStore> settingsProvider;

  private WatchProgressRepositoryImpl_Factory(Provider<WatchProgressDao> daoProvider,
      Provider<AppSettingsStore> settingsProvider) {
    this.daoProvider = daoProvider;
    this.settingsProvider = settingsProvider;
  }

  @Override
  public WatchProgressRepositoryImpl get() {
    return newInstance(daoProvider.get(), settingsProvider.get());
  }

  public static WatchProgressRepositoryImpl_Factory create(Provider<WatchProgressDao> daoProvider,
      Provider<AppSettingsStore> settingsProvider) {
    return new WatchProgressRepositoryImpl_Factory(daoProvider, settingsProvider);
  }

  public static WatchProgressRepositoryImpl newInstance(WatchProgressDao dao,
      AppSettingsStore settings) {
    return new WatchProgressRepositoryImpl(dao, settings);
  }
}
