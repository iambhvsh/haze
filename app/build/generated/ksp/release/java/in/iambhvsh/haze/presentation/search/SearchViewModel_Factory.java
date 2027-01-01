package in.iambhvsh.haze.presentation.search;

import android.content.Context;
import android.content.SharedPreferences;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.settings.AppSettingsStore;
import in.iambhvsh.haze.domain.repository.AnimeRepository;
import javax.annotation.processing.Generated;
import kotlinx.serialization.json.Json;

@ScopeMetadata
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
public final class SearchViewModel_Factory implements Factory<SearchViewModel> {
  private final Provider<AnimeRepository> repositoryProvider;

  private final Provider<SharedPreferences> sharedPreferencesProvider;

  private final Provider<Json> jsonProvider;

  private final Provider<AppSettingsStore> settingsProvider;

  private final Provider<Context> contextProvider;

  private SearchViewModel_Factory(Provider<AnimeRepository> repositoryProvider,
      Provider<SharedPreferences> sharedPreferencesProvider, Provider<Json> jsonProvider,
      Provider<AppSettingsStore> settingsProvider, Provider<Context> contextProvider) {
    this.repositoryProvider = repositoryProvider;
    this.sharedPreferencesProvider = sharedPreferencesProvider;
    this.jsonProvider = jsonProvider;
    this.settingsProvider = settingsProvider;
    this.contextProvider = contextProvider;
  }

  @Override
  public SearchViewModel get() {
    return newInstance(repositoryProvider.get(), sharedPreferencesProvider.get(), jsonProvider.get(), settingsProvider.get(), contextProvider.get());
  }

  public static SearchViewModel_Factory create(Provider<AnimeRepository> repositoryProvider,
      Provider<SharedPreferences> sharedPreferencesProvider, Provider<Json> jsonProvider,
      Provider<AppSettingsStore> settingsProvider, Provider<Context> contextProvider) {
    return new SearchViewModel_Factory(repositoryProvider, sharedPreferencesProvider, jsonProvider, settingsProvider, contextProvider);
  }

  public static SearchViewModel newInstance(AnimeRepository repository,
      SharedPreferences sharedPreferences, Json json, AppSettingsStore settings, Context context) {
    return new SearchViewModel(repository, sharedPreferences, json, settings, context);
  }
}
