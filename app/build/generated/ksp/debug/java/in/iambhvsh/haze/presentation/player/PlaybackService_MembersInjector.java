package in.iambhvsh.haze.presentation.player;

import dagger.MembersInjector;
import dagger.internal.DaggerGenerated;
import dagger.internal.InjectedFieldSignature;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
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
public final class PlaybackService_MembersInjector implements MembersInjector<PlaybackService> {
  private final Provider<PlaybackSession> playbackSessionProvider;

  private PlaybackService_MembersInjector(Provider<PlaybackSession> playbackSessionProvider) {
    this.playbackSessionProvider = playbackSessionProvider;
  }

  @Override
  public void injectMembers(PlaybackService instance) {
    injectPlaybackSession(instance, playbackSessionProvider.get());
  }

  public static MembersInjector<PlaybackService> create(
      Provider<PlaybackSession> playbackSessionProvider) {
    return new PlaybackService_MembersInjector(playbackSessionProvider);
  }

  @InjectedFieldSignature("in.iambhvsh.haze.presentation.player.PlaybackService.playbackSession")
  public static void injectPlaybackSession(PlaybackService instance,
      PlaybackSession playbackSession) {
    instance.playbackSession = playbackSession;
  }
}
