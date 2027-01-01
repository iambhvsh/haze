package in.iambhvsh.haze.data.streaming;

import androidx.media3.datasource.cache.Cache;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;

@ScopeMetadata("javax.inject.Singleton")
@QualifierMetadata("in.iambhvsh.haze.di.PlaybackBuffer")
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
public final class StreamCache_Factory implements Factory<StreamCache> {
  private final Provider<Cache> cacheProvider;

  private StreamCache_Factory(Provider<Cache> cacheProvider) {
    this.cacheProvider = cacheProvider;
  }

  @Override
  public StreamCache get() {
    return newInstance(cacheProvider.get());
  }

  public static StreamCache_Factory create(Provider<Cache> cacheProvider) {
    return new StreamCache_Factory(cacheProvider);
  }

  public static StreamCache newInstance(Cache cache) {
    return new StreamCache(cache);
  }
}
