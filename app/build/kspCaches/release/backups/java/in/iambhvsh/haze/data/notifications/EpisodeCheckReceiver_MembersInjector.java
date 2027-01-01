package in.iambhvsh.haze.data.notifications;

import dagger.MembersInjector;
import dagger.internal.DaggerGenerated;
import dagger.internal.InjectedFieldSignature;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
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
public final class EpisodeCheckReceiver_MembersInjector implements MembersInjector<EpisodeCheckReceiver> {
  private final Provider<EpisodeNotifier> notifierProvider;

  private EpisodeCheckReceiver_MembersInjector(Provider<EpisodeNotifier> notifierProvider) {
    this.notifierProvider = notifierProvider;
  }

  @Override
  public void injectMembers(EpisodeCheckReceiver instance) {
    injectNotifier(instance, notifierProvider.get());
  }

  public static MembersInjector<EpisodeCheckReceiver> create(
      Provider<EpisodeNotifier> notifierProvider) {
    return new EpisodeCheckReceiver_MembersInjector(notifierProvider);
  }

  @InjectedFieldSignature("in.iambhvsh.haze.data.notifications.EpisodeCheckReceiver.notifier")
  public static void injectNotifier(EpisodeCheckReceiver instance, EpisodeNotifier notifier) {
    instance.notifier = notifier;
  }
}
