package in.iambhvsh.haze.data.repository;

import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.local.dao.HiddenTitleDao;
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
public final class HiddenTitlesRepository_Factory implements Factory<HiddenTitlesRepository> {
  private final Provider<HiddenTitleDao> daoProvider;

  private final Provider<AppSettingsStore> settingsProvider;

  private HiddenTitlesRepository_Factory(Provider<HiddenTitleDao> daoProvider,
      Provider<AppSettingsStore> settingsProvider) {
    this.daoProvider = daoProvider;
    this.settingsProvider = settingsProvider;
  }

  @Override
  public HiddenTitlesRepository get() {
    return newInstance(daoProvider.get(), settingsProvider.get());
  }

  public static HiddenTitlesRepository_Factory create(Provider<HiddenTitleDao> daoProvider,
      Provider<AppSettingsStore> settingsProvider) {
    return new HiddenTitlesRepository_Factory(daoProvider, settingsProvider);
  }

  public static HiddenTitlesRepository newInstance(HiddenTitleDao dao, AppSettingsStore settings) {
    return new HiddenTitlesRepository(dao, settings);
  }
}
