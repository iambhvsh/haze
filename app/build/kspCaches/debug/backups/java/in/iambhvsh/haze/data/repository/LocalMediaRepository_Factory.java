package in.iambhvsh.haze.data.repository;

import android.content.Context;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.local.dao.LocalMediaDao;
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
public final class LocalMediaRepository_Factory implements Factory<LocalMediaRepository> {
  private final Provider<Context> contextProvider;

  private final Provider<LocalMediaDao> daoProvider;

  private LocalMediaRepository_Factory(Provider<Context> contextProvider,
      Provider<LocalMediaDao> daoProvider) {
    this.contextProvider = contextProvider;
    this.daoProvider = daoProvider;
  }

  @Override
  public LocalMediaRepository get() {
    return newInstance(contextProvider.get(), daoProvider.get());
  }

  public static LocalMediaRepository_Factory create(Provider<Context> contextProvider,
      Provider<LocalMediaDao> daoProvider) {
    return new LocalMediaRepository_Factory(contextProvider, daoProvider);
  }

  public static LocalMediaRepository newInstance(Context context, LocalMediaDao dao) {
    return new LocalMediaRepository(context, dao);
  }
}
