package in.iambhvsh.haze.data.streaming;

import android.content.SharedPreferences;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.playback.StreamDataGuard;
import in.iambhvsh.haze.data.settings.AppSettingsStore;
import javax.annotation.processing.Generated;
import okhttp3.OkHttpClient;

@ScopeMetadata("javax.inject.Singleton")
@QualifierMetadata("javax.inject.Named")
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
public final class StreamingRepositoryImpl_Factory implements Factory<StreamingRepositoryImpl> {
  private final Provider<ExtensionProviderRegistry> providerRegistryProvider;

  private final Provider<IdMappingService> idMappingServiceProvider;

  private final Provider<OkHttpClient> clientProvider;

  private final Provider<SharedPreferences> preferencesProvider;

  private final Provider<AppSettingsStore> appSettingsProvider;

  private final Provider<ResolvedStreamCache> streamCacheProvider;

  private final Provider<StreamDataGuard> dataGuardProvider;

  private StreamingRepositoryImpl_Factory(
      Provider<ExtensionProviderRegistry> providerRegistryProvider,
      Provider<IdMappingService> idMappingServiceProvider, Provider<OkHttpClient> clientProvider,
      Provider<SharedPreferences> preferencesProvider,
      Provider<AppSettingsStore> appSettingsProvider,
      Provider<ResolvedStreamCache> streamCacheProvider,
      Provider<StreamDataGuard> dataGuardProvider) {
    this.providerRegistryProvider = providerRegistryProvider;
    this.idMappingServiceProvider = idMappingServiceProvider;
    this.clientProvider = clientProvider;
    this.preferencesProvider = preferencesProvider;
    this.appSettingsProvider = appSettingsProvider;
    this.streamCacheProvider = streamCacheProvider;
    this.dataGuardProvider = dataGuardProvider;
  }

  @Override
  public StreamingRepositoryImpl get() {
    return newInstance(providerRegistryProvider.get(), idMappingServiceProvider.get(), clientProvider.get(), preferencesProvider.get(), appSettingsProvider.get(), streamCacheProvider.get(), dataGuardProvider.get());
  }

  public static StreamingRepositoryImpl_Factory create(
      Provider<ExtensionProviderRegistry> providerRegistryProvider,
      Provider<IdMappingService> idMappingServiceProvider, Provider<OkHttpClient> clientProvider,
      Provider<SharedPreferences> preferencesProvider,
      Provider<AppSettingsStore> appSettingsProvider,
      Provider<ResolvedStreamCache> streamCacheProvider,
      Provider<StreamDataGuard> dataGuardProvider) {
    return new StreamingRepositoryImpl_Factory(providerRegistryProvider, idMappingServiceProvider, clientProvider, preferencesProvider, appSettingsProvider, streamCacheProvider, dataGuardProvider);
  }

  public static StreamingRepositoryImpl newInstance(ExtensionProviderRegistry providerRegistry,
      IdMappingService idMappingService, OkHttpClient client, SharedPreferences preferences,
      AppSettingsStore appSettings, ResolvedStreamCache streamCache, StreamDataGuard dataGuard) {
    return new StreamingRepositoryImpl(providerRegistry, idMappingService, client, preferences, appSettings, streamCache, dataGuard);
  }
}
