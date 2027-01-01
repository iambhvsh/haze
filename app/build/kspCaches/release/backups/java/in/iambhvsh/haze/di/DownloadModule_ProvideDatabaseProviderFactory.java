package in.iambhvsh.haze.di;

import android.content.Context;
import androidx.media3.database.DatabaseProvider;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Preconditions;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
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
public final class DownloadModule_ProvideDatabaseProviderFactory implements Factory<DatabaseProvider> {
  private final Provider<Context> contextProvider;

  private DownloadModule_ProvideDatabaseProviderFactory(Provider<Context> contextProvider) {
    this.contextProvider = contextProvider;
  }

  @Override
  public DatabaseProvider get() {
    return provideDatabaseProvider(contextProvider.get());
  }

  public static DownloadModule_ProvideDatabaseProviderFactory create(
      Provider<Context> contextProvider) {
    return new DownloadModule_ProvideDatabaseProviderFactory(contextProvider);
  }

  public static DatabaseProvider provideDatabaseProvider(Context context) {
    return Preconditions.checkNotNullFromProvides(DownloadModule.INSTANCE.provideDatabaseProvider(context));
  }
}
