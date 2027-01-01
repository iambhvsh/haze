package in.iambhvsh.haze.presentation.widget;

import android.content.Context;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.local.dao.WatchProgressDao;
import in.iambhvsh.haze.data.repository.ProfileRepository;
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
public final class ContinueWatchingWidgetUpdater_Factory implements Factory<ContinueWatchingWidgetUpdater> {
  private final Provider<Context> contextProvider;

  private final Provider<WatchProgressDao> progressDaoProvider;

  private final Provider<ProfileRepository> profileRepositoryProvider;

  private ContinueWatchingWidgetUpdater_Factory(Provider<Context> contextProvider,
      Provider<WatchProgressDao> progressDaoProvider,
      Provider<ProfileRepository> profileRepositoryProvider) {
    this.contextProvider = contextProvider;
    this.progressDaoProvider = progressDaoProvider;
    this.profileRepositoryProvider = profileRepositoryProvider;
  }

  @Override
  public ContinueWatchingWidgetUpdater get() {
    return newInstance(contextProvider.get(), progressDaoProvider.get(), profileRepositoryProvider.get());
  }

  public static ContinueWatchingWidgetUpdater_Factory create(Provider<Context> contextProvider,
      Provider<WatchProgressDao> progressDaoProvider,
      Provider<ProfileRepository> profileRepositoryProvider) {
    return new ContinueWatchingWidgetUpdater_Factory(contextProvider, progressDaoProvider, profileRepositoryProvider);
  }

  public static ContinueWatchingWidgetUpdater newInstance(Context context,
      WatchProgressDao progressDao, ProfileRepository profileRepository) {
    return new ContinueWatchingWidgetUpdater(context, progressDao, profileRepository);
  }
}
