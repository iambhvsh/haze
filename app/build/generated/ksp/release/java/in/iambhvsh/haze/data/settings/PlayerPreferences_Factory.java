package in.iambhvsh.haze.data.settings;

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
public final class PlayerPreferences_Factory implements Factory<PlayerPreferences> {
  private final Provider<SharedPreferences> prefsProvider;

  private final Provider<Json> jsonProvider;

  private PlayerPreferences_Factory(Provider<SharedPreferences> prefsProvider,
      Provider<Json> jsonProvider) {
    this.prefsProvider = prefsProvider;
    this.jsonProvider = jsonProvider;
  }

  @Override
  public PlayerPreferences get() {
    return newInstance(prefsProvider.get(), jsonProvider.get());
  }

  public static PlayerPreferences_Factory create(Provider<SharedPreferences> prefsProvider,
      Provider<Json> jsonProvider) {
    return new PlayerPreferences_Factory(prefsProvider, jsonProvider);
  }

  public static PlayerPreferences newInstance(SharedPreferences prefs, Json json) {
    return new PlayerPreferences(prefs, json);
  }
}
