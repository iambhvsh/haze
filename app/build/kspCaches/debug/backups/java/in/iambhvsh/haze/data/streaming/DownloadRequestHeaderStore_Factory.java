package in.iambhvsh.haze.data.streaming;

import android.content.SharedPreferences;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;
import kotlinx.serialization.json.Json;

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
public final class DownloadRequestHeaderStore_Factory implements Factory<DownloadRequestHeaderStore> {
  private final Provider<SharedPreferences> preferencesProvider;

  private final Provider<Json> jsonProvider;

  private DownloadRequestHeaderStore_Factory(Provider<SharedPreferences> preferencesProvider,
      Provider<Json> jsonProvider) {
    this.preferencesProvider = preferencesProvider;
    this.jsonProvider = jsonProvider;
  }

  @Override
  public DownloadRequestHeaderStore get() {
    return newInstance(preferencesProvider.get(), jsonProvider.get());
  }

  public static DownloadRequestHeaderStore_Factory create(
      Provider<SharedPreferences> preferencesProvider, Provider<Json> jsonProvider) {
    return new DownloadRequestHeaderStore_Factory(preferencesProvider, jsonProvider);
  }

  public static DownloadRequestHeaderStore newInstance(SharedPreferences preferences, Json json) {
    return new DownloadRequestHeaderStore(preferences, json);
  }
}
