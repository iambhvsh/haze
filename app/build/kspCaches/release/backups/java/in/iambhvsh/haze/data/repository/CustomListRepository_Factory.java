package in.iambhvsh.haze.data.repository;

import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.local.dao.CustomListDao;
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
public final class CustomListRepository_Factory implements Factory<CustomListRepository> {
  private final Provider<CustomListDao> daoProvider;

  private final Provider<AppSettingsStore> settingsProvider;

  private CustomListRepository_Factory(Provider<CustomListDao> daoProvider,
      Provider<AppSettingsStore> settingsProvider) {
    this.daoProvider = daoProvider;
    this.settingsProvider = settingsProvider;
  }

  @Override
  public CustomListRepository get() {
    return newInstance(daoProvider.get(), settingsProvider.get());
  }

  public static CustomListRepository_Factory create(Provider<CustomListDao> daoProvider,
      Provider<AppSettingsStore> settingsProvider) {
    return new CustomListRepository_Factory(daoProvider, settingsProvider);
  }

  public static CustomListRepository newInstance(CustomListDao dao, AppSettingsStore settings) {
    return new CustomListRepository(dao, settings);
  }
}
