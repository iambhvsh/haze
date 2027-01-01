package in.iambhvsh.haze.data.repository;

import android.content.SharedPreferences;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.remote.TmdbApi;
import in.iambhvsh.haze.data.settings.AppSettingsStore;
import javax.annotation.processing.Generated;
import kotlinx.serialization.json.Json;

@ScopeMetadata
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
public final class AnimeRepositoryImpl_Factory implements Factory<AnimeRepositoryImpl> {
  private final Provider<TmdbApi> apiProvider;

  private final Provider<TmdbApi> freshApiProvider;

  private final Provider<SharedPreferences> sharedPreferencesProvider;

  private final Provider<Json> jsonProvider;

  private final Provider<KidsContentFilter> kidsProvider;

  private final Provider<AppSettingsStore> appSettingsProvider;

  private AnimeRepositoryImpl_Factory(Provider<TmdbApi> apiProvider,
      Provider<TmdbApi> freshApiProvider, Provider<SharedPreferences> sharedPreferencesProvider,
      Provider<Json> jsonProvider, Provider<KidsContentFilter> kidsProvider,
      Provider<AppSettingsStore> appSettingsProvider) {
    this.apiProvider = apiProvider;
    this.freshApiProvider = freshApiProvider;
    this.sharedPreferencesProvider = sharedPreferencesProvider;
    this.jsonProvider = jsonProvider;
    this.kidsProvider = kidsProvider;
    this.appSettingsProvider = appSettingsProvider;
  }

  @Override
  public AnimeRepositoryImpl get() {
    return newInstance(apiProvider.get(), freshApiProvider.get(), sharedPreferencesProvider.get(), jsonProvider.get(), kidsProvider.get(), appSettingsProvider.get());
  }

  public static AnimeRepositoryImpl_Factory create(Provider<TmdbApi> apiProvider,
      Provider<TmdbApi> freshApiProvider, Provider<SharedPreferences> sharedPreferencesProvider,
      Provider<Json> jsonProvider, Provider<KidsContentFilter> kidsProvider,
      Provider<AppSettingsStore> appSettingsProvider) {
    return new AnimeRepositoryImpl_Factory(apiProvider, freshApiProvider, sharedPreferencesProvider, jsonProvider, kidsProvider, appSettingsProvider);
  }

  public static AnimeRepositoryImpl newInstance(TmdbApi api, TmdbApi freshApi,
      SharedPreferences sharedPreferences, Json json, KidsContentFilter kids,
      AppSettingsStore appSettings) {
    return new AnimeRepositoryImpl(api, freshApi, sharedPreferences, json, kids, appSettings);
  }
}
