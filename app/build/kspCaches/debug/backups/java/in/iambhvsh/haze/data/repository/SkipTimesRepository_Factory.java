package in.iambhvsh.haze.data.repository;

import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.streaming.anime.AnimeEpisodeMapper;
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
public final class SkipTimesRepository_Factory implements Factory<SkipTimesRepository> {
  private final Provider<OkHttpClient> clientProvider;

  private final Provider<Json> jsonProvider;

  private final Provider<AnimeEpisodeMapper> episodeMapperProvider;

  private SkipTimesRepository_Factory(Provider<OkHttpClient> clientProvider,
      Provider<Json> jsonProvider, Provider<AnimeEpisodeMapper> episodeMapperProvider) {
    this.clientProvider = clientProvider;
    this.jsonProvider = jsonProvider;
    this.episodeMapperProvider = episodeMapperProvider;
  }

  @Override
  public SkipTimesRepository get() {
    return newInstance(clientProvider.get(), jsonProvider.get(), episodeMapperProvider.get());
  }

  public static SkipTimesRepository_Factory create(Provider<OkHttpClient> clientProvider,
      Provider<Json> jsonProvider, Provider<AnimeEpisodeMapper> episodeMapperProvider) {
    return new SkipTimesRepository_Factory(clientProvider, jsonProvider, episodeMapperProvider);
  }

  public static SkipTimesRepository newInstance(OkHttpClient client, Json json,
      AnimeEpisodeMapper episodeMapper) {
    return new SkipTimesRepository(client, json, episodeMapper);
  }
}
