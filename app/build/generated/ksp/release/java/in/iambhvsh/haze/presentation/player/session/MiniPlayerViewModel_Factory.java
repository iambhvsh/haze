package in.iambhvsh.haze.presentation.player.session;

import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;

@ScopeMetadata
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
public final class MiniPlayerViewModel_Factory implements Factory<MiniPlayerViewModel> {
  private final Provider<PlaybackSession> sessionProvider;

  private final Provider<PlaybackHandoff> handoffProvider;

  private MiniPlayerViewModel_Factory(Provider<PlaybackSession> sessionProvider,
      Provider<PlaybackHandoff> handoffProvider) {
    this.sessionProvider = sessionProvider;
    this.handoffProvider = handoffProvider;
  }

  @Override
  public MiniPlayerViewModel get() {
    return newInstance(sessionProvider.get(), handoffProvider.get());
  }

  public static MiniPlayerViewModel_Factory create(Provider<PlaybackSession> sessionProvider,
      Provider<PlaybackHandoff> handoffProvider) {
    return new MiniPlayerViewModel_Factory(sessionProvider, handoffProvider);
  }

  public static MiniPlayerViewModel newInstance(PlaybackSession session, PlaybackHandoff handoff) {
    return new MiniPlayerViewModel(session, handoff);
  }
}
