package in.iambhvsh.haze.presentation.profiles;

import android.content.Context;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.images.ProfilePhotos;
import in.iambhvsh.haze.data.repository.ProfileRepository;
import in.iambhvsh.haze.data.settings.AppSettingsStore;
import in.iambhvsh.haze.presentation.player.session.PlaybackSession;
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
public final class ProfilesViewModel_Factory implements Factory<ProfilesViewModel> {
  private final Provider<ProfileRepository> repositoryProvider;

  private final Provider<PlaybackSession> playbackSessionProvider;

  private final Provider<AppSettingsStore> settingsProvider;

  private final Provider<ProfilePhotos> photosProvider;

  private final Provider<Context> contextProvider;

  private ProfilesViewModel_Factory(Provider<ProfileRepository> repositoryProvider,
      Provider<PlaybackSession> playbackSessionProvider,
      Provider<AppSettingsStore> settingsProvider, Provider<ProfilePhotos> photosProvider,
      Provider<Context> contextProvider) {
    this.repositoryProvider = repositoryProvider;
    this.playbackSessionProvider = playbackSessionProvider;
    this.settingsProvider = settingsProvider;
    this.photosProvider = photosProvider;
    this.contextProvider = contextProvider;
  }

  @Override
  public ProfilesViewModel get() {
    return newInstance(repositoryProvider.get(), playbackSessionProvider.get(), settingsProvider.get(), photosProvider.get(), contextProvider.get());
  }

  public static ProfilesViewModel_Factory create(Provider<ProfileRepository> repositoryProvider,
      Provider<PlaybackSession> playbackSessionProvider,
      Provider<AppSettingsStore> settingsProvider, Provider<ProfilePhotos> photosProvider,
      Provider<Context> contextProvider) {
    return new ProfilesViewModel_Factory(repositoryProvider, playbackSessionProvider, settingsProvider, photosProvider, contextProvider);
  }

  public static ProfilesViewModel newInstance(ProfileRepository repository,
      PlaybackSession playbackSession, AppSettingsStore settings, ProfilePhotos photos,
      Context context) {
    return new ProfilesViewModel(repository, playbackSession, settings, photos, context);
  }
}
