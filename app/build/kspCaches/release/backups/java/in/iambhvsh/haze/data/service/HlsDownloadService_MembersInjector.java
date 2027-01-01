package in.iambhvsh.haze.data.service;

import androidx.media3.exoplayer.offline.DownloadManager;
import androidx.media3.exoplayer.offline.DownloadNotificationHelper;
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
public final class HlsDownloadService_MembersInjector implements MembersInjector<HlsDownloadService> {
  private final Provider<DownloadManager> media3DownloadManagerProvider;

  private final Provider<DownloadNotificationHelper> notificationHelperProvider;

  private final Provider<DownloadBackgroundGate> backgroundGateProvider;

  private HlsDownloadService_MembersInjector(
      Provider<DownloadManager> media3DownloadManagerProvider,
      Provider<DownloadNotificationHelper> notificationHelperProvider,
      Provider<DownloadBackgroundGate> backgroundGateProvider) {
    this.media3DownloadManagerProvider = media3DownloadManagerProvider;
    this.notificationHelperProvider = notificationHelperProvider;
    this.backgroundGateProvider = backgroundGateProvider;
  }

  @Override
  public void injectMembers(HlsDownloadService instance) {
    injectMedia3DownloadManager(instance, media3DownloadManagerProvider.get());
    injectNotificationHelper(instance, notificationHelperProvider.get());
    injectBackgroundGate(instance, backgroundGateProvider.get());
  }

  public static MembersInjector<HlsDownloadService> create(
      Provider<DownloadManager> media3DownloadManagerProvider,
      Provider<DownloadNotificationHelper> notificationHelperProvider,
      Provider<DownloadBackgroundGate> backgroundGateProvider) {
    return new HlsDownloadService_MembersInjector(media3DownloadManagerProvider, notificationHelperProvider, backgroundGateProvider);
  }

  @InjectedFieldSignature("in.iambhvsh.haze.data.service.HlsDownloadService.media3DownloadManager")
  public static void injectMedia3DownloadManager(HlsDownloadService instance,
      DownloadManager media3DownloadManager) {
    instance.media3DownloadManager = media3DownloadManager;
  }

  @InjectedFieldSignature("in.iambhvsh.haze.data.service.HlsDownloadService.notificationHelper")
  public static void injectNotificationHelper(HlsDownloadService instance,
      DownloadNotificationHelper notificationHelper) {
    instance.notificationHelper = notificationHelper;
  }

  @InjectedFieldSignature("in.iambhvsh.haze.data.service.HlsDownloadService.backgroundGate")
  public static void injectBackgroundGate(HlsDownloadService instance,
      DownloadBackgroundGate backgroundGate) {
    instance.backgroundGate = backgroundGate;
  }
}
