package in.iambhvsh.haze.data.repository;

import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.local.dao.TitleRatingDao;
import in.iambhvsh.haze.data.settings.AppSettingsStore;
import javax.annotation.processing.Generated;

@ScopeMetadata("javax.inject.Singleton")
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
public final class TitleRatingRepository_Factory implements Factory<TitleRatingRepository> {
  private final Provider<TitleRatingDao> daoProvider;

  private final Provider<AppSettingsStore> settingsProvider;

  private TitleRatingRepository_Factory(Provider<TitleRatingDao> daoProvider,
      Provider<AppSettingsStore> settingsProvider) {
    this.daoProvider = daoProvider;
    this.settingsProvider = settingsProvider;
  }

  @Override
  public TitleRatingRepository get() {
    return newInstance(daoProvider.get(), settingsProvider.get());
  }

  public static TitleRatingRepository_Factory create(Provider<TitleRatingDao> daoProvider,
      Provider<AppSettingsStore> settingsProvider) {
    return new TitleRatingRepository_Factory(daoProvider, settingsProvider);
  }

  public static TitleRatingRepository newInstance(TitleRatingDao dao, AppSettingsStore settings) {
    return new TitleRatingRepository(dao, settings);
  }
}
