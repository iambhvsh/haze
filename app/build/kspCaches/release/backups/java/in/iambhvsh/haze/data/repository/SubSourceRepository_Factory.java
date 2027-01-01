package in.iambhvsh.haze.data.repository;

import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.streaming.IdMappingService;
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
public final class SubSourceRepository_Factory implements Factory<SubSourceRepository> {
  private final Provider<IdMappingService> idMappingServiceProvider;

  private final Provider<OkHttpClient> clientProvider;

  private final Provider<Json> jsonProvider;

  private SubSourceRepository_Factory(Provider<IdMappingService> idMappingServiceProvider,
      Provider<OkHttpClient> clientProvider, Provider<Json> jsonProvider) {
    this.idMappingServiceProvider = idMappingServiceProvider;
    this.clientProvider = clientProvider;
    this.jsonProvider = jsonProvider;
  }

  @Override
  public SubSourceRepository get() {
    return newInstance(idMappingServiceProvider.get(), clientProvider.get(), jsonProvider.get());
  }

  public static SubSourceRepository_Factory create(
      Provider<IdMappingService> idMappingServiceProvider, Provider<OkHttpClient> clientProvider,
      Provider<Json> jsonProvider) {
    return new SubSourceRepository_Factory(idMappingServiceProvider, clientProvider, jsonProvider);
  }

  public static SubSourceRepository newInstance(IdMappingService idMappingService,
      OkHttpClient client, Json json) {
    return new SubSourceRepository(idMappingService, client, json);
  }
}
