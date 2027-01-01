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
public final class KidsContentFilter_Factory implements Factory<KidsContentFilter> {
  private final Provider<TmdbApi> apiProvider;

  private final Provider<ProfileRepository> profilesProvider;

  private KidsContentFilter_Factory(Provider<TmdbApi> apiProvider,
      Provider<ProfileRepository> profilesProvider) {
    this.apiProvider = apiProvider;
    this.profilesProvider = profilesProvider;
  }

  @Override
  public KidsContentFilter get() {
    return newInstance(apiProvider.get(), profilesProvider.get());
  }

  public static KidsContentFilter_Factory create(Provider<TmdbApi> apiProvider,
      Provider<ProfileRepository> profilesProvider) {
    return new KidsContentFilter_Factory(apiProvider, profilesProvider);
  }

  public static KidsContentFilter newInstance(TmdbApi api, ProfileRepository profiles) {
    return new KidsContentFilter(api, profiles);
  }
}
