package in.iambhvsh.haze.data.streaming;

import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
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
public final class StreamProbe_Factory implements Factory<StreamProbe> {
  private final Provider<OkHttpClient> clientProvider;

  private StreamProbe_Factory(Provider<OkHttpClient> clientProvider) {
    this.clientProvider = clientProvider;
  }

  @Override
  public StreamProbe get() {
    return newInstance(clientProvider.get());
  }

  public static StreamProbe_Factory create(Provider<OkHttpClient> clientProvider) {
    return new StreamProbe_Factory(clientProvider);
  }

  public static StreamProbe newInstance(OkHttpClient client) {
    return new StreamProbe(client);
  }
}
