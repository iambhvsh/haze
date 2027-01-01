package in.iambhvsh.haze.data.notifications;

import android.content.Context;
import android.content.SharedPreferences;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.repository.ReminderRepository;
import in.iambhvsh.haze.data.settings.AppSettingsStore;
import in.iambhvsh.haze.domain.repository.AnimeRepository;
import in.iambhvsh.haze.domain.repository.WatchLaterRepository;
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
public final class EpisodeNotifier_Factory implements Factory<EpisodeNotifier> {
  private final Provider<Context> contextProvider;

  private final Provider<AnimeRepository> animeRepositoryProvider;

  private final Provider<WatchLaterRepository> watchLaterRepositoryProvider;

  private final Provider<WatchProgressRepository> watchProgressRepositoryProvider;

  private final Provider<AppSettingsStore> appSettingsStoreProvider;

  private final Provider<ReminderRepository> reminderRepositoryProvider;

  private final Provider<SharedPreferences> prefsProvider;

  private EpisodeNotifier_Factory(Provider<Context> contextProvider,
      Provider<AnimeRepository> animeRepositoryProvider,
      Provider<WatchLaterRepository> watchLaterRepositoryProvider,
      Provider<WatchProgressRepository> watchProgressRepositoryProvider,
      Provider<AppSettingsStore> appSettingsStoreProvider,
      Provider<ReminderRepository> reminderRepositoryProvider,
      Provider<SharedPreferences> prefsProvider) {
    this.contextProvider = contextProvider;
    this.animeRepositoryProvider = animeRepositoryProvider;
    this.watchLaterRepositoryProvider = watchLaterRepositoryProvider;
    this.watchProgressRepositoryProvider = watchProgressRepositoryProvider;
    this.appSettingsStoreProvider = appSettingsStoreProvider;
    this.reminderRepositoryProvider = reminderRepositoryProvider;
    this.prefsProvider = prefsProvider;
  }

  @Override
  public EpisodeNotifier get() {
    return newInstance(contextProvider.get(), animeRepositoryProvider.get(), watchLaterRepositoryProvider.get(), watchProgressRepositoryProvider.get(), appSettingsStoreProvider.get(), reminderRepositoryProvider.get(), prefsProvider.get());
  }

  public static EpisodeNotifier_Factory create(Provider<Context> contextProvider,
      Provider<AnimeRepository> animeRepositoryProvider,
      Provider<WatchLaterRepository> watchLaterRepositoryProvider,
      Provider<WatchProgressRepository> watchProgressRepositoryProvider,
      Provider<AppSettingsStore> appSettingsStoreProvider,
      Provider<ReminderRepository> reminderRepositoryProvider,
      Provider<SharedPreferences> prefsProvider) {
    return new EpisodeNotifier_Factory(contextProvider, animeRepositoryProvider, watchLaterRepositoryProvider, watchProgressRepositoryProvider, appSettingsStoreProvider, reminderRepositoryProvider, prefsProvider);
  }

  public static EpisodeNotifier newInstance(Context context, AnimeRepository animeRepository,
      WatchLaterRepository watchLaterRepository, WatchProgressRepository watchProgressRepository,
      AppSettingsStore appSettingsStore, ReminderRepository reminderRepository,
      SharedPreferences prefs) {
    return new EpisodeNotifier(context, animeRepository, watchLaterRepository, watchProgressRepository, appSettingsStore, reminderRepository, prefs);
  }
}
