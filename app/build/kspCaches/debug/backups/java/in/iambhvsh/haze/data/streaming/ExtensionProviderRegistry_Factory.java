package in.iambhvsh.haze.data.streaming;

import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.streaming.anime.AnimeEpisodeMapper;
import in.iambhvsh.haze.data.streaming.anime.CloudflareClearance;
import in.iambhvsh.haze.data.streaming.anime.MegaplayExtractor;
import in.iambhvsh.haze.data.streaming.hosters.HosterExtractors;
import in.iambhvsh.haze.data.streaming.providers.VidkingDirectApi;
import in.iambhvsh.haze.data.streaming.providers.WebEmbedResolver;
import in.iambhvsh.haze.domain.repository.ExtensionRepository;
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
public final class ExtensionProviderRegistry_Factory implements Factory<ExtensionProviderRegistry> {
  private final Provider<ExtensionRepository> extensionRepositoryProvider;

  private final Provider<VidkingDirectApi> vidkingApiProvider;

  private final Provider<WebEmbedResolver> webEmbedResolverProvider;

  private final Provider<AnimeEpisodeMapper> animeEpisodeMapperProvider;

  private final Provider<MegaplayExtractor> megaplayExtractorProvider;

  private final Provider<CloudflareClearance> cloudflareClearanceProvider;

  private final Provider<HosterExtractors> hosterExtractorsProvider;

  private final Provider<OkHttpClient> streamingClientProvider;

  private final Provider<Json> jsonProvider;

  private ExtensionProviderRegistry_Factory(
      Provider<ExtensionRepository> extensionRepositoryProvider,
      Provider<VidkingDirectApi> vidkingApiProvider,
      Provider<WebEmbedResolver> webEmbedResolverProvider,
      Provider<AnimeEpisodeMapper> animeEpisodeMapperProvider,
      Provider<MegaplayExtractor> megaplayExtractorProvider,
      Provider<CloudflareClearance> cloudflareClearanceProvider,
      Provider<HosterExtractors> hosterExtractorsProvider,
      Provider<OkHttpClient> streamingClientProvider, Provider<Json> jsonProvider) {
    this.extensionRepositoryProvider = extensionRepositoryProvider;
    this.vidkingApiProvider = vidkingApiProvider;
    this.webEmbedResolverProvider = webEmbedResolverProvider;
    this.animeEpisodeMapperProvider = animeEpisodeMapperProvider;
    this.megaplayExtractorProvider = megaplayExtractorProvider;
    this.cloudflareClearanceProvider = cloudflareClearanceProvider;
    this.hosterExtractorsProvider = hosterExtractorsProvider;
    this.streamingClientProvider = streamingClientProvider;
    this.jsonProvider = jsonProvider;
  }

  @Override
  public ExtensionProviderRegistry get() {
    return newInstance(extensionRepositoryProvider.get(), vidkingApiProvider.get(), webEmbedResolverProvider.get(), animeEpisodeMapperProvider.get(), megaplayExtractorProvider.get(), cloudflareClearanceProvider.get(), hosterExtractorsProvider.get(), streamingClientProvider.get(), jsonProvider.get());
  }

  public static ExtensionProviderRegistry_Factory create(
      Provider<ExtensionRepository> extensionRepositoryProvider,
      Provider<VidkingDirectApi> vidkingApiProvider,
      Provider<WebEmbedResolver> webEmbedResolverProvider,
      Provider<AnimeEpisodeMapper> animeEpisodeMapperProvider,
      Provider<MegaplayExtractor> megaplayExtractorProvider,
      Provider<CloudflareClearance> cloudflareClearanceProvider,
      Provider<HosterExtractors> hosterExtractorsProvider,
      Provider<OkHttpClient> streamingClientProvider, Provider<Json> jsonProvider) {
    return new ExtensionProviderRegistry_Factory(extensionRepositoryProvider, vidkingApiProvider, webEmbedResolverProvider, animeEpisodeMapperProvider, megaplayExtractorProvider, cloudflareClearanceProvider, hosterExtractorsProvider, streamingClientProvider, jsonProvider);
  }

  public static ExtensionProviderRegistry newInstance(ExtensionRepository extensionRepository,
      VidkingDirectApi vidkingApi, WebEmbedResolver webEmbedResolver,
      AnimeEpisodeMapper animeEpisodeMapper, MegaplayExtractor megaplayExtractor,
      CloudflareClearance cloudflareClearance, HosterExtractors hosterExtractors,
      OkHttpClient streamingClient, Json json) {
    return new ExtensionProviderRegistry(extensionRepository, vidkingApi, webEmbedResolver, animeEpisodeMapper, megaplayExtractor, cloudflareClearance, hosterExtractors, streamingClient, json);
  }
}
