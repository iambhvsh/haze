package in.iambhvsh.haze.presentation.widget;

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
public final class ContinueWatchingWidget_MembersInjector implements MembersInjector<ContinueWatchingWidget> {
  private final Provider<ContinueWatchingWidgetUpdater> updaterProvider;

  private ContinueWatchingWidget_MembersInjector(
      Provider<ContinueWatchingWidgetUpdater> updaterProvider) {
    this.updaterProvider = updaterProvider;
  }

  @Override
  public void injectMembers(ContinueWatchingWidget instance) {
    injectUpdater(instance, updaterProvider.get());
  }

  public static MembersInjector<ContinueWatchingWidget> create(
      Provider<ContinueWatchingWidgetUpdater> updaterProvider) {
    return new ContinueWatchingWidget_MembersInjector(updaterProvider);
  }

  @InjectedFieldSignature("in.iambhvsh.haze.presentation.widget.ContinueWatchingWidget.updater")
  public static void injectUpdater(ContinueWatchingWidget instance,
      ContinueWatchingWidgetUpdater updater) {
    instance.updater = updater;
  }
}
