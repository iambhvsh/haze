package in.iambhvsh.haze.data.extensions;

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
    "javax.inject.Named",
    "dagger.hilt.android.qualifiers.ApplicationContext"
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
public final class ExtensionRepoClient_Factory implements Factory<ExtensionRepoClient> {
  private final Provider<OkHttpClient> clientProvider;

  private final Provider<ExtensionIndexParser> parserProvider;

  private final Provider<Context> contextProvider;

  private ExtensionRepoClient_Factory(Provider<OkHttpClient> clientProvider,
      Provider<ExtensionIndexParser> parserProvider, Provider<Context> contextProvider) {
    this.clientProvider = clientProvider;
    this.parserProvider = parserProvider;
    this.contextProvider = contextProvider;
  }

  @Override
  public ExtensionRepoClient get() {
    return newInstance(clientProvider.get(), parserProvider.get(), contextProvider.get());
  }

  public static ExtensionRepoClient_Factory create(Provider<OkHttpClient> clientProvider,
      Provider<ExtensionIndexParser> parserProvider, Provider<Context> contextProvider) {
    return new ExtensionRepoClient_Factory(clientProvider, parserProvider, contextProvider);
  }

  public static ExtensionRepoClient newInstance(OkHttpClient client, ExtensionIndexParser parser,
      Context context) {
    return new ExtensionRepoClient(client, parser, context);
  }
}
