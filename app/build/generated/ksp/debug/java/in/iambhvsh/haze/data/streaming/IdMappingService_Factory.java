package in.iambhvsh.haze.data.streaming;

import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.local.dao.IdMappingDao;
import in.iambhvsh.haze.data.remote.TmdbApi;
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
public final class IdMappingService_Factory implements Factory<IdMappingService> {
  private final Provider<TmdbApi> tmdbApiProvider;

  private final Provider<IdMappingDao> mappingDaoProvider;

  private IdMappingService_Factory(Provider<TmdbApi> tmdbApiProvider,
      Provider<IdMappingDao> mappingDaoProvider) {
    this.tmdbApiProvider = tmdbApiProvider;
    this.mappingDaoProvider = mappingDaoProvider;
  }

  @Override
  public IdMappingService get() {
    return newInstance(tmdbApiProvider.get(), mappingDaoProvider.get());
  }

  public static IdMappingService_Factory create(Provider<TmdbApi> tmdbApiProvider,
      Provider<IdMappingDao> mappingDaoProvider) {
    return new IdMappingService_Factory(tmdbApiProvider, mappingDaoProvider);
  }

  public static IdMappingService newInstance(TmdbApi tmdbApi, IdMappingDao mappingDao) {
    return new IdMappingService(tmdbApi, mappingDao);
  }
}
