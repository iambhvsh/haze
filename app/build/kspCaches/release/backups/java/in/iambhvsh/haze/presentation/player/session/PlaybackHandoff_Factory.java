package in.iambhvsh.haze.presentation.player.session;

import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.streaming.DeadStreamLinks;
import in.iambhvsh.haze.data.streaming.StreamProbe;
import in.iambhvsh.haze.domain.repository.StreamingRepository;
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
public final class PlaybackHandoff_Factory implements Factory<PlaybackHandoff> {
  private final Provider<PlaybackSession> sessionProvider;

  private final Provider<StreamingRepository> streamingRepositoryProvider;

  private final Provider<StreamProbe> probeProvider;

  private final Provider<DeadStreamLinks> deadLinksProvider;

  private PlaybackHandoff_Factory(Provider<PlaybackSession> sessionProvider,
      Provider<StreamingRepository> streamingRepositoryProvider,
      Provider<StreamProbe> probeProvider, Provider<DeadStreamLinks> deadLinksProvider) {
    this.sessionProvider = sessionProvider;
    this.streamingRepositoryProvider = streamingRepositoryProvider;
    this.probeProvider = probeProvider;
    this.deadLinksProvider = deadLinksProvider;
  }

  @Override
  public PlaybackHandoff get() {
    return newInstance(sessionProvider.get(), streamingRepositoryProvider.get(), probeProvider.get(), deadLinksProvider.get());
  }

  public static PlaybackHandoff_Factory create(Provider<PlaybackSession> sessionProvider,
      Provider<StreamingRepository> streamingRepositoryProvider,
      Provider<StreamProbe> probeProvider, Provider<DeadStreamLinks> deadLinksProvider) {
    return new PlaybackHandoff_Factory(sessionProvider, streamingRepositoryProvider, probeProvider, deadLinksProvider);
  }

  public static PlaybackHandoff newInstance(PlaybackSession session,
      StreamingRepository streamingRepository, StreamProbe probe, DeadStreamLinks deadLinks) {
    return new PlaybackHandoff(session, streamingRepository, probe, deadLinks);
  }
}
