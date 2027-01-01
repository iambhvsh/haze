package in.iambhvsh.haze.data.service;

import androidx.media3.exoplayer.offline.DownloadManager;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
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
public final class DownloadBackgroundGate_Factory implements Factory<DownloadBackgroundGate> {
  private final Provider<DownloadManager> downloadManagerProvider;

  private DownloadBackgroundGate_Factory(Provider<DownloadManager> downloadManagerProvider) {
    this.downloadManagerProvider = downloadManagerProvider;
  }

  @Override
  public DownloadBackgroundGate get() {
    return newInstance(downloadManagerProvider.get());
  }

  public static DownloadBackgroundGate_Factory create(
      Provider<DownloadManager> downloadManagerProvider) {
    return new DownloadBackgroundGate_Factory(downloadManagerProvider);
  }

  public static DownloadBackgroundGate newInstance(DownloadManager downloadManager) {
    return new DownloadBackgroundGate(downloadManager);
  }
}
