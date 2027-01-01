package in.iambhvsh.haze.data.images;

import android.content.Context;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.settings.AppSettingsStore;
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
public final class ArtworkPrefetcher_Factory implements Factory<ArtworkPrefetcher> {
  private final Provider<Context> contextProvider;

  private final Provider<AppSettingsStore> settingsProvider;

  private ArtworkPrefetcher_Factory(Provider<Context> contextProvider,
      Provider<AppSettingsStore> settingsProvider) {
    this.contextProvider = contextProvider;
    this.settingsProvider = settingsProvider;
  }

  @Override
  public ArtworkPrefetcher get() {
    return newInstance(contextProvider.get(), settingsProvider.get());
  }

  public static ArtworkPrefetcher_Factory create(Provider<Context> contextProvider,
      Provider<AppSettingsStore> settingsProvider) {
    return new ArtworkPrefetcher_Factory(contextProvider, settingsProvider);
  }

  public static ArtworkPrefetcher newInstance(Context context, AppSettingsStore settings) {
    return new ArtworkPrefetcher(context, settings);
  }
}
