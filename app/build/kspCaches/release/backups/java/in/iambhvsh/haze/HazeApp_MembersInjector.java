package in.iambhvsh.haze;

import dagger.MembersInjector;
import dagger.internal.DaggerGenerated;
import dagger.internal.InjectedFieldSignature;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import in.iambhvsh.haze.data.downloads.SmartDownloads;
import in.iambhvsh.haze.data.downloads.WatchedDownloadCleaner;
import in.iambhvsh.haze.data.settings.AppDns;
import in.iambhvsh.haze.data.settings.AppSettingsStore;
import in.iambhvsh.haze.presentation.widget.ContinueWatchingWidgetUpdater;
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
public final class HazeApp_MembersInjector implements MembersInjector<HazeApp> {
  private final Provider<AppDns> appDnsProvider;

  private final Provider<AppSettingsStore> appSettingsStoreProvider;

  private final Provider<SmartDownloads> smartDownloadsProvider;

  private final Provider<WatchedDownloadCleaner> watchedDownloadCleanerProvider;

  private final Provider<ContinueWatchingWidgetUpdater> continueWatchingWidgetProvider;

  private HazeApp_MembersInjector(Provider<AppDns> appDnsProvider,
      Provider<AppSettingsStore> appSettingsStoreProvider,
      Provider<SmartDownloads> smartDownloadsProvider,
      Provider<WatchedDownloadCleaner> watchedDownloadCleanerProvider,
      Provider<ContinueWatchingWidgetUpdater> continueWatchingWidgetProvider) {
    this.appDnsProvider = appDnsProvider;
    this.appSettingsStoreProvider = appSettingsStoreProvider;
    this.smartDownloadsProvider = smartDownloadsProvider;
    this.watchedDownloadCleanerProvider = watchedDownloadCleanerProvider;
    this.continueWatchingWidgetProvider = continueWatchingWidgetProvider;
  }

  @Override
  public void injectMembers(HazeApp instance) {
    injectAppDns(instance, appDnsProvider.get());
    injectAppSettingsStore(instance, appSettingsStoreProvider.get());
    injectSmartDownloads(instance, smartDownloadsProvider.get());
    injectWatchedDownloadCleaner(instance, watchedDownloadCleanerProvider.get());
    injectContinueWatchingWidget(instance, continueWatchingWidgetProvider.get());
  }

  public static MembersInjector<HazeApp> create(Provider<AppDns> appDnsProvider,
      Provider<AppSettingsStore> appSettingsStoreProvider,
      Provider<SmartDownloads> smartDownloadsProvider,
      Provider<WatchedDownloadCleaner> watchedDownloadCleanerProvider,
      Provider<ContinueWatchingWidgetUpdater> continueWatchingWidgetProvider) {
    return new HazeApp_MembersInjector(appDnsProvider, appSettingsStoreProvider, smartDownloadsProvider, watchedDownloadCleanerProvider, continueWatchingWidgetProvider);
  }

  @InjectedFieldSignature("in.iambhvsh.haze.HazeApp.appDns")
  public static void injectAppDns(HazeApp instance, AppDns appDns) {
    instance.appDns = appDns;
  }

  @InjectedFieldSignature("in.iambhvsh.haze.HazeApp.appSettingsStore")
  public static void injectAppSettingsStore(HazeApp instance, AppSettingsStore appSettingsStore) {
    instance.appSettingsStore = appSettingsStore;
  }

  @InjectedFieldSignature("in.iambhvsh.haze.HazeApp.smartDownloads")
  public static void injectSmartDownloads(HazeApp instance, SmartDownloads smartDownloads) {
    instance.smartDownloads = smartDownloads;
  }

  @InjectedFieldSignature("in.iambhvsh.haze.HazeApp.watchedDownloadCleaner")
  public static void injectWatchedDownloadCleaner(HazeApp instance,
      WatchedDownloadCleaner watchedDownloadCleaner) {
    instance.watchedDownloadCleaner = watchedDownloadCleaner;
  }

  @InjectedFieldSignature("in.iambhvsh.haze.HazeApp.continueWatchingWidget")
  public static void injectContinueWatchingWidget(HazeApp instance,
      ContinueWatchingWidgetUpdater continueWatchingWidget) {
    instance.continueWatchingWidget = continueWatchingWidget;
  }
}
