package in.iambhvsh.haze.data.repository;

import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.remote.TmdbApi;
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
public final class TitleArtRepository_Factory implements Factory<TitleArtRepository> {
  private final Provider<TmdbApi> apiProvider;

  private TitleArtRepository_Factory(Provider<TmdbApi> apiProvider) {
    this.apiProvider = apiProvider;
  }

  @Override
  public TitleArtRepository get() {
    return newInstance(apiProvider.get());
  }

  public static TitleArtRepository_Factory create(Provider<TmdbApi> apiProvider) {
    return new TitleArtRepository_Factory(apiProvider);
  }

  public static TitleArtRepository newInstance(TmdbApi api) {
    return new TitleArtRepository(api);
  }
}
