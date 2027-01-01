package in.iambhvsh.haze.di;

import android.content.Context;
import androidx.media3.database.DatabaseProvider;
import androidx.media3.datasource.DataSource;
import androidx.media3.datasource.cache.Cache;
import androidx.media3.exoplayer.offline.DownloadManager;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Preconditions;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.settings.AppSettingsStore;
import java.util.concurrent.Executor;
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
public final class DownloadModule_ProvideMedia3DownloadManagerFactory implements Factory<DownloadManager> {
  private final Provider<Context> contextProvider;

  private final Provider<DatabaseProvider> databaseProvider;

  private final Provider<Cache> cacheProvider;

  private final Provider<DataSource.Factory> dataSourceFactoryProvider;

  private final Provider<Executor> executorProvider;

  private final Provider<AppSettingsStore> settingsProvider;

  private DownloadModule_ProvideMedia3DownloadManagerFactory(Provider<Context> contextProvider,
      Provider<DatabaseProvider> databaseProvider, Provider<Cache> cacheProvider,
      Provider<DataSource.Factory> dataSourceFactoryProvider, Provider<Executor> executorProvider,
      Provider<AppSettingsStore> settingsProvider) {
    this.contextProvider = contextProvider;
    this.databaseProvider = databaseProvider;
    this.cacheProvider = cacheProvider;
    this.dataSourceFactoryProvider = dataSourceFactoryProvider;
    this.executorProvider = executorProvider;
    this.settingsProvider = settingsProvider;
  }

  @Override
  public DownloadManager get() {
    return provideMedia3DownloadManager(contextProvider.get(), databaseProvider.get(), cacheProvider.get(), dataSourceFactoryProvider.get(), executorProvider.get(), settingsProvider.get());
  }

  public static DownloadModule_ProvideMedia3DownloadManagerFactory create(
      Provider<Context> contextProvider, Provider<DatabaseProvider> databaseProvider,
      Provider<Cache> cacheProvider, Provider<DataSource.Factory> dataSourceFactoryProvider,
      Provider<Executor> executorProvider, Provider<AppSettingsStore> settingsProvider) {
    return new DownloadModule_ProvideMedia3DownloadManagerFactory(contextProvider, databaseProvider, cacheProvider, dataSourceFactoryProvider, executorProvider, settingsProvider);
  }

  public static DownloadManager provideMedia3DownloadManager(Context context,
      DatabaseProvider databaseProvider, Cache cache, DataSource.Factory dataSourceFactory,
      Executor executor, AppSettingsStore settings) {
    return Preconditions.checkNotNullFromProvides(DownloadModule.INSTANCE.provideMedia3DownloadManager(context, databaseProvider, cache, dataSourceFactory, executor, settings));
  }
}
