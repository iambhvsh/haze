package in.iambhvsh.haze.presentation.welcome;

import android.content.Context;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.images.ProfilePhotos;
import in.iambhvsh.haze.data.repository.ProfileRepository;
import in.iambhvsh.haze.data.settings.AppSettingsStore;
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
public final class WelcomeViewModel_Factory implements Factory<WelcomeViewModel> {
  private final Provider<Context> contextProvider;

  private final Provider<ProfileRepository> profilesProvider;

  private final Provider<ProfilePhotos> photosProvider;

  private final Provider<AppSettingsStore> settingsProvider;

  private WelcomeViewModel_Factory(Provider<Context> contextProvider,
      Provider<ProfileRepository> profilesProvider, Provider<ProfilePhotos> photosProvider,
      Provider<AppSettingsStore> settingsProvider) {
    this.contextProvider = contextProvider;
    this.profilesProvider = profilesProvider;
    this.photosProvider = photosProvider;
    this.settingsProvider = settingsProvider;
  }

  @Override
  public WelcomeViewModel get() {
    return newInstance(contextProvider.get(), profilesProvider.get(), photosProvider.get(), settingsProvider.get());
  }

  public static WelcomeViewModel_Factory create(Provider<Context> contextProvider,
      Provider<ProfileRepository> profilesProvider, Provider<ProfilePhotos> photosProvider,
      Provider<AppSettingsStore> settingsProvider) {
    return new WelcomeViewModel_Factory(contextProvider, profilesProvider, photosProvider, settingsProvider);
  }

  public static WelcomeViewModel newInstance(Context context, ProfileRepository profiles,
      ProfilePhotos photos, AppSettingsStore settings) {
    return new WelcomeViewModel(context, profiles, photos, settings);
  }
}
