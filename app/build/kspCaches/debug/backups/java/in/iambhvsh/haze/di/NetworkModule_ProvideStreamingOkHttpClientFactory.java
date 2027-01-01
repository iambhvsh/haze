package in.iambhvsh.haze.di;

import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Preconditions;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.settings.AppDns;
import javax.annotation.processing.Generated;
import okhttp3.OkHttpClient;

@ScopeMetadata("javax.inject.Singleton")
@QualifierMetadata("javax.inject.Named")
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
public final class NetworkModule_ProvideStreamingOkHttpClientFactory implements Factory<OkHttpClient> {
  private final Provider<AppDns> dnsProvider;

  private NetworkModule_ProvideStreamingOkHttpClientFactory(Provider<AppDns> dnsProvider) {
    this.dnsProvider = dnsProvider;
  }

  @Override
  public OkHttpClient get() {
    return provideStreamingOkHttpClient(dnsProvider.get());
  }

  public static NetworkModule_ProvideStreamingOkHttpClientFactory create(
      Provider<AppDns> dnsProvider) {
    return new NetworkModule_ProvideStreamingOkHttpClientFactory(dnsProvider);
  }

  public static OkHttpClient provideStreamingOkHttpClient(AppDns dns) {
    return Preconditions.checkNotNullFromProvides(NetworkModule.INSTANCE.provideStreamingOkHttpClient(dns));
  }
}
