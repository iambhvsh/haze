package in.iambhvsh.haze.data.settings;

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
public final class AppDns_Factory implements Factory<AppDns> {
  private final Provider<AppSettingsStore> settingsProvider;

  private AppDns_Factory(Provider<AppSettingsStore> settingsProvider) {
    this.settingsProvider = settingsProvider;
  }

  @Override
  public AppDns get() {
    return newInstance(settingsProvider.get());
  }

  public static AppDns_Factory create(Provider<AppSettingsStore> settingsProvider) {
    return new AppDns_Factory(settingsProvider);
  }

  public static AppDns newInstance(AppSettingsStore settings) {
    return new AppDns(settings);
  }
}
