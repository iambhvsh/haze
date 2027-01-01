package in.iambhvsh.haze.di;

import android.content.Context;
import androidx.media3.exoplayer.offline.DownloadNotificationHelper;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Preconditions;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;

@ScopeMetadata("javax.inject.Singleton")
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
public final class DownloadModule_ProvideDownloadNotificationHelperFactory implements Factory<DownloadNotificationHelper> {
  private final Provider<Context> contextProvider;

  private DownloadModule_ProvideDownloadNotificationHelperFactory(
      Provider<Context> contextProvider) {
    this.contextProvider = contextProvider;
  }

  @Override
  public DownloadNotificationHelper get() {
    return provideDownloadNotificationHelper(contextProvider.get());
  }

  public static DownloadModule_ProvideDownloadNotificationHelperFactory create(
      Provider<Context> contextProvider) {
    return new DownloadModule_ProvideDownloadNotificationHelperFactory(contextProvider);
  }

  public static DownloadNotificationHelper provideDownloadNotificationHelper(Context context) {
    return Preconditions.checkNotNullFromProvides(DownloadModule.INSTANCE.provideDownloadNotificationHelper(context));
  }
}
