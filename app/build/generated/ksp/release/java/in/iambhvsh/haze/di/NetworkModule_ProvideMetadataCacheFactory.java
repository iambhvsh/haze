package in.iambhvsh.haze.di;

import android.content.Context;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Preconditions;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.settings.AppSettingsStore;
import javax.annotation.processing.Generated;
import okhttp3.Cache;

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
public final class NetworkModule_ProvideMetadataCacheFactory implements Factory<Cache> {
  private final Provider<Context> contextProvider;

  private final Provider<AppSettingsStore> settingsProvider;

  private NetworkModule_ProvideMetadataCacheFactory(Provider<Context> contextProvider,
      Provider<AppSettingsStore> settingsProvider) {
    this.contextProvider = contextProvider;
    this.settingsProvider = settingsProvider;
  }

  @Override
  public Cache get() {
    return provideMetadataCache(contextProvider.get(), settingsProvider.get());
  }

  public static NetworkModule_ProvideMetadataCacheFactory create(Provider<Context> contextProvider,
      Provider<AppSettingsStore> settingsProvider) {
    return new NetworkModule_ProvideMetadataCacheFactory(contextProvider, settingsProvider);
  }

  public static Cache provideMetadataCache(Context context, AppSettingsStore settings) {
    return Preconditions.checkNotNullFromProvides(NetworkModule.INSTANCE.provideMetadataCache(context, settings));
  }
}
