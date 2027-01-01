package in.iambhvsh.haze.data.streaming.anime;

import android.content.Context;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;
import okhttp3.OkHttpClient;

@ScopeMetadata("javax.inject.Singleton")
@QualifierMetadata({
    "dagger.hilt.android.qualifiers.ApplicationContext",
    "javax.inject.Named"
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
public final class CloudflareClearance_Factory implements Factory<CloudflareClearance> {
  private final Provider<Context> contextProvider;

  private final Provider<OkHttpClient> clientProvider;

  private CloudflareClearance_Factory(Provider<Context> contextProvider,
      Provider<OkHttpClient> clientProvider) {
    this.contextProvider = contextProvider;
    this.clientProvider = clientProvider;
  }

  @Override
  public CloudflareClearance get() {
    return newInstance(contextProvider.get(), clientProvider.get());
  }

  public static CloudflareClearance_Factory create(Provider<Context> contextProvider,
      Provider<OkHttpClient> clientProvider) {
    return new CloudflareClearance_Factory(contextProvider, clientProvider);
  }

  public static CloudflareClearance newInstance(Context context, OkHttpClient client) {
    return new CloudflareClearance(context, client);
  }
}
