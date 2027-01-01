package in.iambhvsh.haze.data.repository;

import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.images.ProfilePhotos;
import in.iambhvsh.haze.data.local.dao.ProfileDao;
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
public final class ProfileRepository_Factory implements Factory<ProfileRepository> {
  private final Provider<ProfileDao> daoProvider;

  private final Provider<AppSettingsStore> settingsProvider;

  private final Provider<ProfilePhotos> photosProvider;

  private ProfileRepository_Factory(Provider<ProfileDao> daoProvider,
      Provider<AppSettingsStore> settingsProvider, Provider<ProfilePhotos> photosProvider) {
    this.daoProvider = daoProvider;
    this.settingsProvider = settingsProvider;
    this.photosProvider = photosProvider;
  }

  @Override
  public ProfileRepository get() {
    return newInstance(daoProvider.get(), settingsProvider.get(), photosProvider.get());
  }

  public static ProfileRepository_Factory create(Provider<ProfileDao> daoProvider,
      Provider<AppSettingsStore> settingsProvider, Provider<ProfilePhotos> photosProvider) {
    return new ProfileRepository_Factory(daoProvider, settingsProvider, photosProvider);
  }

  public static ProfileRepository newInstance(ProfileDao dao, AppSettingsStore settings,
      ProfilePhotos photos) {
    return new ProfileRepository(dao, settings, photos);
  }
}
