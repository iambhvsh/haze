package in.iambhvsh.haze.di;

import androidx.media3.datasource.DataSource;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Preconditions;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.streaming.DownloadRequestHeaderStore;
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
public final class DownloadModule_ProvideDataSourceFactoryFactory implements Factory<DataSource.Factory> {
  private final Provider<DownloadRequestHeaderStore> headerStoreProvider;

  private DownloadModule_ProvideDataSourceFactoryFactory(
      Provider<DownloadRequestHeaderStore> headerStoreProvider) {
    this.headerStoreProvider = headerStoreProvider;
  }

  @Override
  public DataSource.Factory get() {
    return provideDataSourceFactory(headerStoreProvider.get());
  }

  public static DownloadModule_ProvideDataSourceFactoryFactory create(
      Provider<DownloadRequestHeaderStore> headerStoreProvider) {
    return new DownloadModule_ProvideDataSourceFactoryFactory(headerStoreProvider);
  }

  public static DataSource.Factory provideDataSourceFactory(
      DownloadRequestHeaderStore headerStore) {
    return Preconditions.checkNotNullFromProvides(DownloadModule.INSTANCE.provideDataSourceFactory(headerStore));
  }
}
