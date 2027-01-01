package in.iambhvsh.haze.data.cast;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.media3.datasource.cache.Cache;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.subtitles.SubtitleFetcher;
import javax.annotation.processing.Generated;

@ScopeMetadata("javax.inject.Singleton")
@QualifierMetadata("dagger.hilt.android.qualifiers.ApplicationContext")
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
public final class CastMediaProxy_Factory implements Factory<CastMediaProxy> {
  private final Provider<Context> contextProvider;

  private final Provider<Cache> cacheProvider;

  private final Provider<SharedPreferences> preferencesProvider;

  private final Provider<SubtitleFetcher> subtitleFetcherProvider;

  private CastMediaProxy_Factory(Provider<Context> contextProvider, Provider<Cache> cacheProvider,
      Provider<SharedPreferences> preferencesProvider,
      Provider<SubtitleFetcher> subtitleFetcherProvider) {
    this.contextProvider = contextProvider;
    this.cacheProvider = cacheProvider;
    this.preferencesProvider = preferencesProvider;
    this.subtitleFetcherProvider = subtitleFetcherProvider;
  }

  @Override
  public CastMediaProxy get() {
    return newInstance(contextProvider.get(), cacheProvider.get(), preferencesProvider.get(), subtitleFetcherProvider.get());
  }

  public static CastMediaProxy_Factory create(Provider<Context> contextProvider,
      Provider<Cache> cacheProvider, Provider<SharedPreferences> preferencesProvider,
      Provider<SubtitleFetcher> subtitleFetcherProvider) {
    return new CastMediaProxy_Factory(contextProvider, cacheProvider, preferencesProvider, subtitleFetcherProvider);
  }

  public static CastMediaProxy newInstance(Context context, Cache cache,
      SharedPreferences preferences, SubtitleFetcher subtitleFetcher) {
    return new CastMediaProxy(context, cache, preferences, subtitleFetcher);
  }
}
