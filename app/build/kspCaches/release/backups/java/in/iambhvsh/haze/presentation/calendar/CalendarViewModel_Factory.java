package in.iambhvsh.haze.presentation.calendar;

import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.repository.ReminderRepository;
import in.iambhvsh.haze.data.repository.UpcomingRepository;
import in.iambhvsh.haze.data.settings.AppSettingsStore;
import in.iambhvsh.haze.domain.repository.AnimeRepository;
import javax.annotation.processing.Generated;

@ScopeMetadata
@QualifierMetadata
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
public final class CalendarViewModel_Factory implements Factory<CalendarViewModel> {
  private final Provider<UpcomingRepository> upcomingRepositoryProvider;

  private final Provider<AnimeRepository> animeRepositoryProvider;

  private final Provider<ReminderRepository> reminderRepositoryProvider;

  private final Provider<AppSettingsStore> settingsProvider;

  private CalendarViewModel_Factory(Provider<UpcomingRepository> upcomingRepositoryProvider,
      Provider<AnimeRepository> animeRepositoryProvider,
      Provider<ReminderRepository> reminderRepositoryProvider,
      Provider<AppSettingsStore> settingsProvider) {
    this.upcomingRepositoryProvider = upcomingRepositoryProvider;
    this.animeRepositoryProvider = animeRepositoryProvider;
    this.reminderRepositoryProvider = reminderRepositoryProvider;
    this.settingsProvider = settingsProvider;
  }

  @Override
  public CalendarViewModel get() {
    return newInstance(upcomingRepositoryProvider.get(), animeRepositoryProvider.get(), reminderRepositoryProvider.get(), settingsProvider.get());
  }

  public static CalendarViewModel_Factory create(
      Provider<UpcomingRepository> upcomingRepositoryProvider,
      Provider<AnimeRepository> animeRepositoryProvider,
      Provider<ReminderRepository> reminderRepositoryProvider,
      Provider<AppSettingsStore> settingsProvider) {
    return new CalendarViewModel_Factory(upcomingRepositoryProvider, animeRepositoryProvider, reminderRepositoryProvider, settingsProvider);
  }

  public static CalendarViewModel newInstance(UpcomingRepository upcomingRepository,
      AnimeRepository animeRepository, ReminderRepository reminderRepository,
      AppSettingsStore settings) {
    return new CalendarViewModel(upcomingRepository, animeRepository, reminderRepository, settings);
  }
}
