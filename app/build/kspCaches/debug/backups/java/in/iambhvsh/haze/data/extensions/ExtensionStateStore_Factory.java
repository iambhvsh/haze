package in.iambhvsh.haze.data.extensions;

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
public final class ExtensionStateStore_Factory implements Factory<ExtensionStateStore> {
  private final Provider<SharedPreferences> preferencesProvider;

  private ExtensionStateStore_Factory(Provider<SharedPreferences> preferencesProvider) {
    this.preferencesProvider = preferencesProvider;
  }

  @Override
  public ExtensionStateStore get() {
    return newInstance(preferencesProvider.get());
  }

  public static ExtensionStateStore_Factory create(
      Provider<SharedPreferences> preferencesProvider) {
    return new ExtensionStateStore_Factory(preferencesProvider);
  }

  public static ExtensionStateStore newInstance(SharedPreferences preferences) {
    return new ExtensionStateStore(preferences);
  }
}
