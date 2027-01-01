package in.iambhvsh.haze.di;

import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Preconditions;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.local.AppDatabase;
import in.iambhvsh.haze.data.local.dao.TitleRatingDao;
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
public final class DatabaseModule_ProvideTitleRatingDaoFactory implements Factory<TitleRatingDao> {
  private final Provider<AppDatabase> databaseProvider;

  private DatabaseModule_ProvideTitleRatingDaoFactory(Provider<AppDatabase> databaseProvider) {
    this.databaseProvider = databaseProvider;
  }

  @Override
  public TitleRatingDao get() {
    return provideTitleRatingDao(databaseProvider.get());
  }

  public static DatabaseModule_ProvideTitleRatingDaoFactory create(
      Provider<AppDatabase> databaseProvider) {
    return new DatabaseModule_ProvideTitleRatingDaoFactory(databaseProvider);
  }

  public static TitleRatingDao provideTitleRatingDao(AppDatabase database) {
    return Preconditions.checkNotNullFromProvides(DatabaseModule.INSTANCE.provideTitleRatingDao(database));
  }
}
