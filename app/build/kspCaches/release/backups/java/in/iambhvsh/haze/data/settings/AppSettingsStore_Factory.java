package in.iambhvsh.haze.data.settings;

import android.content.SharedPreferences;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;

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
public final class AppSettingsStore_Factory implements Factory<AppSettingsStore> {
  private final Provider<SharedPreferences> prefsProvider;

  private AppSettingsStore_Factory(Provider<SharedPreferences> prefsProvider) {
    this.prefsProvider = prefsProvider;
  }

  @Override
  public AppSettingsStore get() {
    return newInstance(prefsProvider.get());
  }

  public static AppSettingsStore_Factory create(Provider<SharedPreferences> prefsProvider) {
    return new AppSettingsStore_Factory(prefsProvider);
  }

  public static AppSettingsStore newInstance(SharedPreferences prefs) {
    return new AppSettingsStore(prefs);
  }
}
