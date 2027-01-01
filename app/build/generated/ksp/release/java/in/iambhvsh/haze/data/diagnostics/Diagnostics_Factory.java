package in.iambhvsh.haze.data.diagnostics;

import android.content.Context;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.settings.AppSettingsStore;
import javax.annotation.processing.Generated;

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
public final class Diagnostics_Factory implements Factory<Diagnostics> {
  private final Provider<Context> contextProvider;

  private final Provider<AppSettingsStore> settingsProvider;

  private Diagnostics_Factory(Provider<Context> contextProvider,
      Provider<AppSettingsStore> settingsProvider) {
    this.contextProvider = contextProvider;
    this.settingsProvider = settingsProvider;
  }

  @Override
  public Diagnostics get() {
    return newInstance(contextProvider.get(), settingsProvider.get());
  }

  public static Diagnostics_Factory create(Provider<Context> contextProvider,
      Provider<AppSettingsStore> settingsProvider) {
    return new Diagnostics_Factory(contextProvider, settingsProvider);
  }

  public static Diagnostics newInstance(Context context, AppSettingsStore settings) {
    return new Diagnostics(context, settings);
  }
}
