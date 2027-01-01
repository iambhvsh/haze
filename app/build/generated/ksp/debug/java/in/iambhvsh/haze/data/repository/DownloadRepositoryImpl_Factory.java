package in.iambhvsh.haze.data.repository;

import android.content.Context;
import androidx.media3.exoplayer.offline.DownloadManager;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.downloads.DownloadStorageExporter;
import in.iambhvsh.haze.data.local.dao.DownloadDao;
import in.iambhvsh.haze.data.settings.AppSettingsStore;
import in.iambhvsh.haze.data.streaming.DownloadRequestHeaderStore;
import in.iambhvsh.haze.data.subtitles.DownloadSubtitleSaver;
import in.iambhvsh.haze.data.subtitles.SavedSubtitleRepository;
import in.iambhvsh.haze.domain.repository.StreamingRepository;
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
public final class DownloadRepositoryImpl_Factory implements Factory<DownloadRepositoryImpl> {
  private final Provider<Context> contextProvider;

  private final Provider<DownloadDao> daoProvider;

  private final Provider<DownloadManager> media3Provider;

  private final Provider<DownloadRequestHeaderStore> headerStoreProvider;

  private final Provider<StreamingRepository> streamingRepositoryProvider;

  private final Provider<OkHttpClient> clientProvider;

  private final Provider<Json> jsonProvider;

  private final Provider<AppSettingsStore> appSettingsProvider;

  private final Provider<SavedSubtitleRepository> savedSubtitlesProvider;

  private final Provider<DownloadSubtitleSaver> subtitleSaverProvider;

  private final Provider<DownloadStorageExporter> storageExporterProvider;

  private DownloadRepositoryImpl_Factory(Provider<Context> contextProvider,
      Provider<DownloadDao> daoProvider, Provider<DownloadManager> media3Provider,
      Provider<DownloadRequestHeaderStore> headerStoreProvider,
      Provider<StreamingRepository> streamingRepositoryProvider,
      Provider<OkHttpClient> clientProvider, Provider<Json> jsonProvider,
      Provider<AppSettingsStore> appSettingsProvider,
      Provider<SavedSubtitleRepository> savedSubtitlesProvider,
      Provider<DownloadSubtitleSaver> subtitleSaverProvider,
      Provider<DownloadStorageExporter> storageExporterProvider) {
    this.contextProvider = contextProvider;
    this.daoProvider = daoProvider;
    this.media3Provider = media3Provider;
    this.headerStoreProvider = headerStoreProvider;
    this.streamingRepositoryProvider = streamingRepositoryProvider;
    this.clientProvider = clientProvider;
    this.jsonProvider = jsonProvider;
    this.appSettingsProvider = appSettingsProvider;
    this.savedSubtitlesProvider = savedSubtitlesProvider;
    this.subtitleSaverProvider = subtitleSaverProvider;
    this.storageExporterProvider = storageExporterProvider;
  }

  @Override
  public DownloadRepositoryImpl get() {
    return newInstance(contextProvider.get(), daoProvider.get(), media3Provider.get(), headerStoreProvider.get(), streamingRepositoryProvider.get(), clientProvider.get(), jsonProvider.get(), appSettingsProvider.get(), savedSubtitlesProvider.get(), subtitleSaverProvider.get(), storageExporterProvider.get());
  }

  public static DownloadRepositoryImpl_Factory create(Provider<Context> contextProvider,
      Provider<DownloadDao> daoProvider, Provider<DownloadManager> media3Provider,
      Provider<DownloadRequestHeaderStore> headerStoreProvider,
      Provider<StreamingRepository> streamingRepositoryProvider,
      Provider<OkHttpClient> clientProvider, Provider<Json> jsonProvider,
      Provider<AppSettingsStore> appSettingsProvider,
      Provider<SavedSubtitleRepository> savedSubtitlesProvider,
      Provider<DownloadSubtitleSaver> subtitleSaverProvider,
      Provider<DownloadStorageExporter> storageExporterProvider) {
    return new DownloadRepositoryImpl_Factory(contextProvider, daoProvider, media3Provider, headerStoreProvider, streamingRepositoryProvider, clientProvider, jsonProvider, appSettingsProvider, savedSubtitlesProvider, subtitleSaverProvider, storageExporterProvider);
  }

  public static DownloadRepositoryImpl newInstance(Context context, DownloadDao dao,
      DownloadManager media3, DownloadRequestHeaderStore headerStore,
      StreamingRepository streamingRepository, OkHttpClient client, Json json,
      AppSettingsStore appSettings, SavedSubtitleRepository savedSubtitles,
      DownloadSubtitleSaver subtitleSaver, DownloadStorageExporter storageExporter) {
    return new DownloadRepositoryImpl(context, dao, media3, headerStore, streamingRepository, client, json, appSettings, savedSubtitles, subtitleSaver, storageExporter);
  }
}
