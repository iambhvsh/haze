package in.iambhvsh.haze;

import dagger.MembersInjector;
import dagger.internal.DaggerGenerated;
import dagger.internal.InjectedFieldSignature;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import in.iambhvsh.haze.data.settings.AppSettingsStore;
import in.iambhvsh.haze.presentation.player.session.PlaybackSession;
import javax.annotation.processing.Generated;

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
public final class MainActivity_MembersInjector implements MembersInjector<MainActivity> {
  private final Provider<AppSettingsStore> appSettingsProvider;

  private final Provider<PlaybackSession> playbackSessionProvider;

  private MainActivity_MembersInjector(Provider<AppSettingsStore> appSettingsProvider,
      Provider<PlaybackSession> playbackSessionProvider) {
    this.appSettingsProvider = appSettingsProvider;
    this.playbackSessionProvider = playbackSessionProvider;
  }

  @Override
  public void injectMembers(MainActivity instance) {
    injectAppSettings(instance, appSettingsProvider.get());
    injectPlaybackSession(instance, playbackSessionProvider.get());
  }

  public static MembersInjector<MainActivity> create(Provider<AppSettingsStore> appSettingsProvider,
      Provider<PlaybackSession> playbackSessionProvider) {
    return new MainActivity_MembersInjector(appSettingsProvider, playbackSessionProvider);
  }

  @InjectedFieldSignature("in.iambhvsh.haze.MainActivity.appSettings")
  public static void injectAppSettings(MainActivity instance, AppSettingsStore appSettings) {
    instance.appSettings = appSettings;
  }

  @InjectedFieldSignature("in.iambhvsh.haze.MainActivity.playbackSession")
  public static void injectPlaybackSession(MainActivity instance, PlaybackSession playbackSession) {
    instance.playbackSession = playbackSession;
  }
}
