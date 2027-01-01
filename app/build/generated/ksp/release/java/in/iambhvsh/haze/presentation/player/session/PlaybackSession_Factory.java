package in.iambhvsh.haze.presentation.player.session;

import android.content.Context;
import androidx.media3.datasource.cache.Cache;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.cast.CastMediaProxy;
import in.iambhvsh.haze.data.playback.DeviceDecoders;
import in.iambhvsh.haze.data.playback.StreamDataGuard;
import in.iambhvsh.haze.data.settings.AppSettingsStore;
import in.iambhvsh.haze.data.streaming.DownloadRequestHeaderStore;
import in.iambhvsh.haze.data.streaming.StreamCache;
import in.iambhvsh.haze.domain.repository.WatchProgressRepository;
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
public final class PlaybackSession_Factory implements Factory<PlaybackSession> {
  private final Provider<Context> contextProvider;

  private final Provider<Cache> cacheProvider;

  private final Provider<WatchProgressRepository> watchProgressRepositoryProvider;

  private final Provider<CastMediaProxy> castProxyProvider;

  private final Provider<StreamCache> streamCacheProvider;

  private final Provider<DownloadRequestHeaderStore> downloadHeadersProvider;

  private final Provider<DeviceDecoders> deviceDecodersProvider;

  private final Provider<StreamDataGuard> streamDataGuardProvider;

  private final Provider<AppSettingsStore> appSettingsStoreProvider;

  private PlaybackSession_Factory(Provider<Context> contextProvider, Provider<Cache> cacheProvider,
      Provider<WatchProgressRepository> watchProgressRepositoryProvider,
      Provider<CastMediaProxy> castProxyProvider, Provider<StreamCache> streamCacheProvider,
      Provider<DownloadRequestHeaderStore> downloadHeadersProvider,
      Provider<DeviceDecoders> deviceDecodersProvider,
      Provider<StreamDataGuard> streamDataGuardProvider,
      Provider<AppSettingsStore> appSettingsStoreProvider) {
    this.contextProvider = contextProvider;
    this.cacheProvider = cacheProvider;
    this.watchProgressRepositoryProvider = watchProgressRepositoryProvider;
    this.castProxyProvider = castProxyProvider;
    this.streamCacheProvider = streamCacheProvider;
    this.downloadHeadersProvider = downloadHeadersProvider;
    this.deviceDecodersProvider = deviceDecodersProvider;
    this.streamDataGuardProvider = streamDataGuardProvider;
    this.appSettingsStoreProvider = appSettingsStoreProvider;
  }

  @Override
  public PlaybackSession get() {
    return newInstance(contextProvider.get(), cacheProvider.get(), watchProgressRepositoryProvider.get(), castProxyProvider.get(), streamCacheProvider.get(), downloadHeadersProvider.get(), deviceDecodersProvider.get(), streamDataGuardProvider.get(), appSettingsStoreProvider.get());
  }

  public static PlaybackSession_Factory create(Provider<Context> contextProvider,
      Provider<Cache> cacheProvider,
      Provider<WatchProgressRepository> watchProgressRepositoryProvider,
      Provider<CastMediaProxy> castProxyProvider, Provider<StreamCache> streamCacheProvider,
      Provider<DownloadRequestHeaderStore> downloadHeadersProvider,
      Provider<DeviceDecoders> deviceDecodersProvider,
      Provider<StreamDataGuard> streamDataGuardProvider,
      Provider<AppSettingsStore> appSettingsStoreProvider) {
    return new PlaybackSession_Factory(contextProvider, cacheProvider, watchProgressRepositoryProvider, castProxyProvider, streamCacheProvider, downloadHeadersProvider, deviceDecodersProvider, streamDataGuardProvider, appSettingsStoreProvider);
  }

  public static PlaybackSession newInstance(Context context, Cache cache,
      WatchProgressRepository watchProgressRepository, CastMediaProxy castProxy,
      StreamCache streamCache, DownloadRequestHeaderStore downloadHeaders,
      DeviceDecoders deviceDecoders, StreamDataGuard streamDataGuard,
      AppSettingsStore appSettingsStore) {
    return new PlaybackSession(context, cache, watchProgressRepository, castProxy, streamCache, downloadHeaders, deviceDecoders, streamDataGuard, appSettingsStore);
  }
}
