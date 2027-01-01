package in.iambhvsh.haze.di;

import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Preconditions;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.remote.GithubApi;
import in.iambhvsh.haze.data.settings.AppDns;
import javax.annotation.processing.Generated;
import kotlinx.serialization.json.Json;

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
public final class NetworkModule_ProvideGithubApiFactory implements Factory<GithubApi> {
  private final Provider<Json> jsonProvider;

  private final Provider<AppDns> dnsProvider;

  private NetworkModule_ProvideGithubApiFactory(Provider<Json> jsonProvider,
      Provider<AppDns> dnsProvider) {
    this.jsonProvider = jsonProvider;
    this.dnsProvider = dnsProvider;
  }

  @Override
  public GithubApi get() {
    return provideGithubApi(jsonProvider.get(), dnsProvider.get());
  }

  public static NetworkModule_ProvideGithubApiFactory create(Provider<Json> jsonProvider,
      Provider<AppDns> dnsProvider) {
    return new NetworkModule_ProvideGithubApiFactory(jsonProvider, dnsProvider);
  }

  public static GithubApi provideGithubApi(Json json, AppDns dns) {
    return Preconditions.checkNotNullFromProvides(NetworkModule.INSTANCE.provideGithubApi(json, dns));
  }
}
