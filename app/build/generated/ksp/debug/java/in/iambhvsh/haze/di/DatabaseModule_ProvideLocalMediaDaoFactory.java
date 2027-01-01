package in.iambhvsh.haze.di;

import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Preconditions;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.local.AppDatabase;
import in.iambhvsh.haze.data.local.dao.LocalMediaDao;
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
public final class DatabaseModule_ProvideLocalMediaDaoFactory implements Factory<LocalMediaDao> {
  private final Provider<AppDatabase> databaseProvider;

  private DatabaseModule_ProvideLocalMediaDaoFactory(Provider<AppDatabase> databaseProvider) {
    this.databaseProvider = databaseProvider;
  }

  @Override
  public LocalMediaDao get() {
    return provideLocalMediaDao(databaseProvider.get());
  }

  public static DatabaseModule_ProvideLocalMediaDaoFactory create(
      Provider<AppDatabase> databaseProvider) {
    return new DatabaseModule_ProvideLocalMediaDaoFactory(databaseProvider);
  }

  public static LocalMediaDao provideLocalMediaDao(AppDatabase database) {
    return Preconditions.checkNotNullFromProvides(DatabaseModule.INSTANCE.provideLocalMediaDao(database));
  }
}
