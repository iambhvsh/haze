package in.iambhvsh.haze.di;

import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Preconditions;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.local.AppDatabase;
import in.iambhvsh.haze.data.local.dao.CustomListDao;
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
public final class DatabaseModule_ProvideCustomListDaoFactory implements Factory<CustomListDao> {
  private final Provider<AppDatabase> databaseProvider;

  private DatabaseModule_ProvideCustomListDaoFactory(Provider<AppDatabase> databaseProvider) {
    this.databaseProvider = databaseProvider;
  }

  @Override
  public CustomListDao get() {
    return provideCustomListDao(databaseProvider.get());
  }

  public static DatabaseModule_ProvideCustomListDaoFactory create(
      Provider<AppDatabase> databaseProvider) {
    return new DatabaseModule_ProvideCustomListDaoFactory(databaseProvider);
  }

  public static CustomListDao provideCustomListDao(AppDatabase database) {
    return Preconditions.checkNotNullFromProvides(DatabaseModule.INSTANCE.provideCustomListDao(database));
  }
}
