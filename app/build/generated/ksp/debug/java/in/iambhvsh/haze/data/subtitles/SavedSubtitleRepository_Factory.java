package in.iambhvsh.haze.data.subtitles;

import android.content.Context;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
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
public final class SavedSubtitleRepository_Factory implements Factory<SavedSubtitleRepository> {
  private final Provider<Context> contextProvider;

  private final Provider<SubtitleFetcher> fetcherProvider;

  private final Provider<Json> jsonProvider;

  private SavedSubtitleRepository_Factory(Provider<Context> contextProvider,
      Provider<SubtitleFetcher> fetcherProvider, Provider<Json> jsonProvider) {
    this.contextProvider = contextProvider;
    this.fetcherProvider = fetcherProvider;
    this.jsonProvider = jsonProvider;
  }

  @Override
  public SavedSubtitleRepository get() {
    return newInstance(contextProvider.get(), fetcherProvider.get(), jsonProvider.get());
  }

  public static SavedSubtitleRepository_Factory create(Provider<Context> contextProvider,
      Provider<SubtitleFetcher> fetcherProvider, Provider<Json> jsonProvider) {
    return new SavedSubtitleRepository_Factory(contextProvider, fetcherProvider, jsonProvider);
  }

  public static SavedSubtitleRepository newInstance(Context context, SubtitleFetcher fetcher,
      Json json) {
    return new SavedSubtitleRepository(context, fetcher, json);
  }
}
