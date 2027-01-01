package in.iambhvsh.haze.data.streaming.hosters;

import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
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
public final class HosterExtractors_Factory implements Factory<HosterExtractors> {
  private final Provider<OkHttpClient> clientProvider;

  private final Provider<Json> jsonProvider;

  private HosterExtractors_Factory(Provider<OkHttpClient> clientProvider,
      Provider<Json> jsonProvider) {
    this.clientProvider = clientProvider;
    this.jsonProvider = jsonProvider;
  }

  @Override
  public HosterExtractors get() {
    return newInstance(clientProvider.get(), jsonProvider.get());
  }

  public static HosterExtractors_Factory create(Provider<OkHttpClient> clientProvider,
      Provider<Json> jsonProvider) {
    return new HosterExtractors_Factory(clientProvider, jsonProvider);
  }

  public static HosterExtractors newInstance(OkHttpClient client, Json json) {
    return new HosterExtractors(client, json);
  }
}
