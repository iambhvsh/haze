package in.iambhvsh.haze.data.streaming.anime;

import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.remote.TmdbApi;
import javax.annotation.processing.Generated;
import kotlinx.serialization.json.Json;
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
public final class AnimeEpisodeMapper_Factory implements Factory<AnimeEpisodeMapper> {
  private final Provider<OkHttpClient> clientProvider;

  private final Provider<TmdbApi> tmdbApiProvider;

  private final Provider<Json> jsonProvider;

  private AnimeEpisodeMapper_Factory(Provider<OkHttpClient> clientProvider,
      Provider<TmdbApi> tmdbApiProvider, Provider<Json> jsonProvider) {
    this.clientProvider = clientProvider;
    this.tmdbApiProvider = tmdbApiProvider;
    this.jsonProvider = jsonProvider;
  }

  @Override
  public AnimeEpisodeMapper get() {
    return newInstance(clientProvider.get(), tmdbApiProvider.get(), jsonProvider.get());
  }

  public static AnimeEpisodeMapper_Factory create(Provider<OkHttpClient> clientProvider,
      Provider<TmdbApi> tmdbApiProvider, Provider<Json> jsonProvider) {
    return new AnimeEpisodeMapper_Factory(clientProvider, tmdbApiProvider, jsonProvider);
  }

  public static AnimeEpisodeMapper newInstance(OkHttpClient client, TmdbApi tmdbApi, Json json) {
    return new AnimeEpisodeMapper(client, tmdbApi, json);
  }
}
