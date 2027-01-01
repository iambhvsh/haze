package in.iambhvsh.haze.di;

import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Preconditions;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.remote.TmdbApi;
import javax.annotation.processing.Generated;
import okhttp3.OkHttpClient;
import retrofit2.Retrofit;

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
public final class NetworkModule_ProvideFreshTmdbApiFactory implements Factory<TmdbApi> {
  private final Provider<Retrofit> retrofitProvider;

  private final Provider<OkHttpClient> okHttpClientProvider;

  private NetworkModule_ProvideFreshTmdbApiFactory(Provider<Retrofit> retrofitProvider,
      Provider<OkHttpClient> okHttpClientProvider) {
    this.retrofitProvider = retrofitProvider;
    this.okHttpClientProvider = okHttpClientProvider;
  }

  @Override
  public TmdbApi get() {
    return provideFreshTmdbApi(retrofitProvider.get(), okHttpClientProvider.get());
  }

  public static NetworkModule_ProvideFreshTmdbApiFactory create(Provider<Retrofit> retrofitProvider,
      Provider<OkHttpClient> okHttpClientProvider) {
    return new NetworkModule_ProvideFreshTmdbApiFactory(retrofitProvider, okHttpClientProvider);
  }

  public static TmdbApi provideFreshTmdbApi(Retrofit retrofit, OkHttpClient okHttpClient) {
    return Preconditions.checkNotNullFromProvides(NetworkModule.INSTANCE.provideFreshTmdbApi(retrofit, okHttpClient));
  }
}
