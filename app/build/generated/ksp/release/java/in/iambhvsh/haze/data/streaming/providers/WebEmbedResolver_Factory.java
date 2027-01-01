package in.iambhvsh.haze.data.streaming.providers;

import android.content.Context;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.streaming.hosters.HosterExtractors;
import javax.annotation.processing.Generated;
import kotlinx.serialization.json.Json;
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
public final class WebEmbedResolver_Factory implements Factory<WebEmbedResolver> {
  private final Provider<Context> contextProvider;

  private final Provider<Json> jsonProvider;

  private final Provider<HosterExtractors> hostersProvider;

  private final Provider<OkHttpClient> clientProvider;

  private WebEmbedResolver_Factory(Provider<Context> contextProvider, Provider<Json> jsonProvider,
      Provider<HosterExtractors> hostersProvider, Provider<OkHttpClient> clientProvider) {
    this.contextProvider = contextProvider;
    this.jsonProvider = jsonProvider;
    this.hostersProvider = hostersProvider;
    this.clientProvider = clientProvider;
  }

  @Override
  public WebEmbedResolver get() {
    return newInstance(contextProvider.get(), jsonProvider.get(), hostersProvider.get(), clientProvider.get());
  }

  public static WebEmbedResolver_Factory create(Provider<Context> contextProvider,
      Provider<Json> jsonProvider, Provider<HosterExtractors> hostersProvider,
      Provider<OkHttpClient> clientProvider) {
    return new WebEmbedResolver_Factory(contextProvider, jsonProvider, hostersProvider, clientProvider);
  }

  public static WebEmbedResolver newInstance(Context context, Json json, HosterExtractors hosters,
      OkHttpClient client) {
    return new WebEmbedResolver(context, json, hosters, client);
  }
}
