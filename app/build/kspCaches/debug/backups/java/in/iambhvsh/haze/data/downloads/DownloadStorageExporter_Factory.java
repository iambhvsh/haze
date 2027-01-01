package in.iambhvsh.haze.data.downloads;

import android.content.Context;
import androidx.media3.datasource.cache.Cache;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.subtitles.SavedSubtitleRepository;
import javax.annotation.processing.Generated;
import kotlinx.serialization.json.Json;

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
public final class DownloadStorageExporter_Factory implements Factory<DownloadStorageExporter> {
  private final Provider<Context> contextProvider;

  private final Provider<Cache> cacheProvider;

  private final Provider<Json> jsonProvider;

  private final Provider<SavedSubtitleRepository> savedSubtitlesProvider;

  private DownloadStorageExporter_Factory(Provider<Context> contextProvider,
      Provider<Cache> cacheProvider, Provider<Json> jsonProvider,
      Provider<SavedSubtitleRepository> savedSubtitlesProvider) {
    this.contextProvider = contextProvider;
    this.cacheProvider = cacheProvider;
    this.jsonProvider = jsonProvider;
    this.savedSubtitlesProvider = savedSubtitlesProvider;
  }

  @Override
  public DownloadStorageExporter get() {
    return newInstance(contextProvider.get(), cacheProvider.get(), jsonProvider.get(), savedSubtitlesProvider.get());
  }

  public static DownloadStorageExporter_Factory create(Provider<Context> contextProvider,
      Provider<Cache> cacheProvider, Provider<Json> jsonProvider,
      Provider<SavedSubtitleRepository> savedSubtitlesProvider) {
    return new DownloadStorageExporter_Factory(contextProvider, cacheProvider, jsonProvider, savedSubtitlesProvider);
  }

  public static DownloadStorageExporter newInstance(Context context, Cache cache, Json json,
      SavedSubtitleRepository savedSubtitles) {
    return new DownloadStorageExporter(context, cache, json, savedSubtitles);
  }
}
