package in.iambhvsh.haze.data.downloads;

import android.content.Context;
import android.content.SharedPreferences;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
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
public final class DownloadStorage_Factory implements Factory<DownloadStorage> {
  private final Provider<Context> contextProvider;

  private final Provider<SharedPreferences> prefsProvider;

  private DownloadStorage_Factory(Provider<Context> contextProvider,
      Provider<SharedPreferences> prefsProvider) {
    this.contextProvider = contextProvider;
    this.prefsProvider = prefsProvider;
  }

  @Override
  public DownloadStorage get() {
    return newInstance(contextProvider.get(), prefsProvider.get());
  }

  public static DownloadStorage_Factory create(Provider<Context> contextProvider,
      Provider<SharedPreferences> prefsProvider) {
    return new DownloadStorage_Factory(contextProvider, prefsProvider);
  }

  public static DownloadStorage newInstance(Context context, SharedPreferences prefs) {
    return new DownloadStorage(context, prefs);
  }
}
