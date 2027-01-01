package in.iambhvsh.haze.data.notifications;

import dagger.MembersInjector;
import dagger.internal.DaggerGenerated;
import dagger.internal.InjectedFieldSignature;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import in.iambhvsh.haze.data.settings.AppSettingsStore;
import javax.annotation.processing.Generated;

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
public final class BootReceiver_MembersInjector implements MembersInjector<BootReceiver> {
  private final Provider<AppSettingsStore> settingsProvider;

  private BootReceiver_MembersInjector(Provider<AppSettingsStore> settingsProvider) {
    this.settingsProvider = settingsProvider;
  }

  @Override
  public void injectMembers(BootReceiver instance) {
    injectSettings(instance, settingsProvider.get());
  }

  public static MembersInjector<BootReceiver> create(Provider<AppSettingsStore> settingsProvider) {
    return new BootReceiver_MembersInjector(settingsProvider);
  }

  @InjectedFieldSignature("in.iambhvsh.haze.data.notifications.BootReceiver.settings")
  public static void injectSettings(BootReceiver instance, AppSettingsStore settings) {
    instance.settings = settings;
  }
}
