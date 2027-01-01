package in.iambhvsh.haze.di;

import android.content.Context;
import androidx.media3.database.DatabaseProvider;
import androidx.media3.datasource.cache.Cache;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Preconditions;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.settings.AppSettingsStore;
import javax.annotation.processing.Generated;

@ScopeMetadata("javax.inject.Singleton")
@QualifierMetadata({
    "in.iambhvsh.haze.di.PlaybackBuffer",
    "dagger.hilt.android.qualifiers.ApplicationContext"
})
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
public final class DownloadModule_ProvidePlaybackBufferFactory implements Factory<Cache> {
  private final Provider<Context> contextProvider;

  private final Provider<DatabaseProvider> databaseProvider;

  private final Provider<AppSettingsStore> settingsProvider;

  private DownloadModule_ProvidePlaybackBufferFactory(Provider<Context> contextProvider,
      Provider<DatabaseProvider> databaseProvider, Provider<AppSettingsStore> settingsProvider) {
    this.contextProvider = contextProvider;
    this.databaseProvider = databaseProvider;
    this.settingsProvider = settingsProvider;
  }

  @Override
  public Cache get() {
    return providePlaybackBuffer(contextProvider.get(), databaseProvider.get(), settingsProvider.get());
  }

  public static DownloadModule_ProvidePlaybackBufferFactory create(
      Provider<Context> contextProvider, Provider<DatabaseProvider> databaseProvider,
      Provider<AppSettingsStore> settingsProvider) {
    return new DownloadModule_ProvidePlaybackBufferFactory(contextProvider, databaseProvider, settingsProvider);
  }

  public static Cache providePlaybackBuffer(Context context, DatabaseProvider database,
      AppSettingsStore settings) {
    return Preconditions.checkNotNullFromProvides(DownloadModule.INSTANCE.providePlaybackBuffer(context, database, settings));
  }
}
