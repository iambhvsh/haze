package in.iambhvsh.haze.data.backup;

import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.local.dao.CustomListDao;
import in.iambhvsh.haze.data.local.dao.HiddenTitleDao;
import in.iambhvsh.haze.data.local.dao.WatchLaterDao;
import in.iambhvsh.haze.data.local.dao.WatchProgressDao;
import in.iambhvsh.haze.data.repository.ProfileRepository;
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
public final class LibraryBackup_Factory implements Factory<LibraryBackup> {
  private final Provider<WatchLaterDao> watchLaterDaoProvider;

  private final Provider<WatchProgressDao> watchProgressDaoProvider;

  private final Provider<HiddenTitleDao> hiddenTitleDaoProvider;

  private final Provider<CustomListDao> customListDaoProvider;

  private final Provider<ProfileRepository> profilesProvider;

  private final Provider<AppSettingsStore> settingsStoreProvider;

  private LibraryBackup_Factory(Provider<WatchLaterDao> watchLaterDaoProvider,
      Provider<WatchProgressDao> watchProgressDaoProvider,
      Provider<HiddenTitleDao> hiddenTitleDaoProvider,
      Provider<CustomListDao> customListDaoProvider, Provider<ProfileRepository> profilesProvider,
      Provider<AppSettingsStore> settingsStoreProvider) {
    this.watchLaterDaoProvider = watchLaterDaoProvider;
    this.watchProgressDaoProvider = watchProgressDaoProvider;
    this.hiddenTitleDaoProvider = hiddenTitleDaoProvider;
    this.customListDaoProvider = customListDaoProvider;
    this.profilesProvider = profilesProvider;
    this.settingsStoreProvider = settingsStoreProvider;
  }

  @Override
  public LibraryBackup get() {
    return newInstance(watchLaterDaoProvider.get(), watchProgressDaoProvider.get(), hiddenTitleDaoProvider.get(), customListDaoProvider.get(), profilesProvider.get(), settingsStoreProvider.get());
  }

  public static LibraryBackup_Factory create(Provider<WatchLaterDao> watchLaterDaoProvider,
      Provider<WatchProgressDao> watchProgressDaoProvider,
      Provider<HiddenTitleDao> hiddenTitleDaoProvider,
      Provider<CustomListDao> customListDaoProvider, Provider<ProfileRepository> profilesProvider,
      Provider<AppSettingsStore> settingsStoreProvider) {
    return new LibraryBackup_Factory(watchLaterDaoProvider, watchProgressDaoProvider, hiddenTitleDaoProvider, customListDaoProvider, profilesProvider, settingsStoreProvider);
  }

  public static LibraryBackup newInstance(WatchLaterDao watchLaterDao,
      WatchProgressDao watchProgressDao, HiddenTitleDao hiddenTitleDao, CustomListDao customListDao,
      ProfileRepository profiles, AppSettingsStore settingsStore) {
    return new LibraryBackup(watchLaterDao, watchProgressDao, hiddenTitleDao, customListDao, profiles, settingsStore);
  }
}
