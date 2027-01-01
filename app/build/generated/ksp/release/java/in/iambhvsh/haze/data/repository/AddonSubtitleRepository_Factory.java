package in.iambhvsh.haze.data.repository;

import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.streaming.IdMappingService;
import in.iambhvsh.haze.domain.repository.ExtensionRepository;
import javax.annotation.processing.Generated;
import kotlinx.serialization.json.Json;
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
public final class AddonSubtitleRepository_Factory implements Factory<AddonSubtitleRepository> {
  private final Provider<ExtensionRepository> extensionsProvider;

  private final Provider<IdMappingService> idMappingServiceProvider;

  private final Provider<OkHttpClient> streamingClientProvider;

  private final Provider<Json> jsonProvider;

  private AddonSubtitleRepository_Factory(Provider<ExtensionRepository> extensionsProvider,
      Provider<IdMappingService> idMappingServiceProvider,
      Provider<OkHttpClient> streamingClientProvider, Provider<Json> jsonProvider) {
    this.extensionsProvider = extensionsProvider;
    this.idMappingServiceProvider = idMappingServiceProvider;
    this.streamingClientProvider = streamingClientProvider;
    this.jsonProvider = jsonProvider;
  }

  @Override
  public AddonSubtitleRepository get() {
    return newInstance(extensionsProvider.get(), idMappingServiceProvider.get(), streamingClientProvider.get(), jsonProvider.get());
  }

  public static AddonSubtitleRepository_Factory create(
      Provider<ExtensionRepository> extensionsProvider,
      Provider<IdMappingService> idMappingServiceProvider,
      Provider<OkHttpClient> streamingClientProvider, Provider<Json> jsonProvider) {
    return new AddonSubtitleRepository_Factory(extensionsProvider, idMappingServiceProvider, streamingClientProvider, jsonProvider);
  }

  public static AddonSubtitleRepository newInstance(ExtensionRepository extensions,
      IdMappingService idMappingService, OkHttpClient streamingClient, Json json) {
    return new AddonSubtitleRepository(extensions, idMappingService, streamingClient, json);
  }
}
