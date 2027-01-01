package in.iambhvsh.haze.data.repository;

import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.local.dao.ReminderDao;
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
public final class ReminderRepository_Factory implements Factory<ReminderRepository> {
  private final Provider<ReminderDao> daoProvider;

  private final Provider<AppSettingsStore> settingsProvider;

  private ReminderRepository_Factory(Provider<ReminderDao> daoProvider,
      Provider<AppSettingsStore> settingsProvider) {
    this.daoProvider = daoProvider;
    this.settingsProvider = settingsProvider;
  }

  @Override
  public ReminderRepository get() {
    return newInstance(daoProvider.get(), settingsProvider.get());
  }

  public static ReminderRepository_Factory create(Provider<ReminderDao> daoProvider,
      Provider<AppSettingsStore> settingsProvider) {
    return new ReminderRepository_Factory(daoProvider, settingsProvider);
  }

  public static ReminderRepository newInstance(ReminderDao dao, AppSettingsStore settings) {
    return new ReminderRepository(dao, settings);
  }
}
