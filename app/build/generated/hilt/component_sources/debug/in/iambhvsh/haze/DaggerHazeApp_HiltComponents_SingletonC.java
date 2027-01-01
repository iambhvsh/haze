package in.iambhvsh.haze;

import android.app.Activity;
import android.app.Service;
import android.content.SharedPreferences;
import android.view.View;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.ViewModel;
import androidx.media3.database.DatabaseProvider;
import androidx.media3.datasource.DataSource;
import androidx.media3.datasource.cache.Cache;
import androidx.media3.exoplayer.offline.DownloadManager;
import androidx.media3.exoplayer.offline.DownloadNotificationHelper;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
import com.google.errorprone.annotations.CanIgnoreReturnValue;
import dagger.hilt.android.ActivityRetainedLifecycle;
import dagger.hilt.android.ViewModelLifecycle;
import dagger.hilt.android.internal.builders.ActivityComponentBuilder;
import dagger.hilt.android.internal.builders.ActivityRetainedComponentBuilder;
import dagger.hilt.android.internal.builders.FragmentComponentBuilder;
import dagger.hilt.android.internal.builders.ServiceComponentBuilder;
import dagger.hilt.android.internal.builders.ViewComponentBuilder;
import dagger.hilt.android.internal.builders.ViewModelComponentBuilder;
import dagger.hilt.android.internal.builders.ViewWithFragmentComponentBuilder;
import dagger.hilt.android.internal.lifecycle.DefaultViewModelFactories;
import dagger.hilt.android.internal.lifecycle.DefaultViewModelFactories_InternalFactoryFactory_Factory;
import dagger.hilt.android.internal.managers.ActivityRetainedComponentManager_LifecycleModule_ProvideActivityRetainedLifecycleFactory;
import dagger.hilt.android.internal.managers.SavedStateHandleHolder;
import dagger.hilt.android.internal.modules.ApplicationContextModule;
import dagger.hilt.android.internal.modules.ApplicationContextModule_ProvideContextFactory;
import dagger.internal.DaggerGenerated;
import dagger.internal.DoubleCheck;
import dagger.internal.LazyClassKeyMap;
import dagger.internal.Preconditions;
import dagger.internal.Provider;
import in.iambhvsh.haze.data.backup.LibraryBackup;
import in.iambhvsh.haze.data.cache.AppCaches;
import in.iambhvsh.haze.data.cast.CastMediaProxy;
import in.iambhvsh.haze.data.diagnostics.Diagnostics;
import in.iambhvsh.haze.data.downloads.DownloadStorage;
import in.iambhvsh.haze.data.downloads.DownloadStorageExporter;
import in.iambhvsh.haze.data.downloads.SmartDownloads;
import in.iambhvsh.haze.data.downloads.WatchedDownloadCleaner;
import in.iambhvsh.haze.data.extensions.BundledExtensionCatalog;
import in.iambhvsh.haze.data.extensions.ExtensionCacheStore;
import in.iambhvsh.haze.data.extensions.ExtensionIndexParser;
import in.iambhvsh.haze.data.extensions.ExtensionRepoClient;
import in.iambhvsh.haze.data.extensions.ExtensionRepositoryImpl;
import in.iambhvsh.haze.data.extensions.ExtensionStateStore;
import in.iambhvsh.haze.data.images.ArtworkPrefetcher;
import in.iambhvsh.haze.data.images.ProfilePhotos;
import in.iambhvsh.haze.data.local.AppDatabase;
import in.iambhvsh.haze.data.local.dao.CustomListDao;
import in.iambhvsh.haze.data.local.dao.DownloadDao;
import in.iambhvsh.haze.data.local.dao.HiddenTitleDao;
import in.iambhvsh.haze.data.local.dao.IdMappingDao;
import in.iambhvsh.haze.data.local.dao.LocalMediaDao;
import in.iambhvsh.haze.data.local.dao.ProfileDao;
import in.iambhvsh.haze.data.local.dao.ReminderDao;
import in.iambhvsh.haze.data.local.dao.TitleRatingDao;
import in.iambhvsh.haze.data.local.dao.WatchLaterDao;
import in.iambhvsh.haze.data.local.dao.WatchProgressDao;
import in.iambhvsh.haze.data.network.NetworkMonitor;
import in.iambhvsh.haze.data.notifications.BootReceiver;
import in.iambhvsh.haze.data.notifications.BootReceiver_MembersInjector;
import in.iambhvsh.haze.data.notifications.EpisodeCheckReceiver;
import in.iambhvsh.haze.data.notifications.EpisodeCheckReceiver_MembersInjector;
import in.iambhvsh.haze.data.notifications.EpisodeNotifier;
import in.iambhvsh.haze.data.playback.DeviceDecoders;
import in.iambhvsh.haze.data.playback.StreamDataGuard;
import in.iambhvsh.haze.data.remote.GithubApi;
import in.iambhvsh.haze.data.remote.TmdbApi;
import in.iambhvsh.haze.data.repository.AddonSubtitleRepository;
import in.iambhvsh.haze.data.repository.AnimeRepositoryImpl;
import in.iambhvsh.haze.data.repository.CombinedSubtitleRepository;
import in.iambhvsh.haze.data.repository.CustomListRepository;
import in.iambhvsh.haze.data.repository.DownloadRepositoryImpl;
import in.iambhvsh.haze.data.repository.HiddenTitlesRepository;
import in.iambhvsh.haze.data.repository.KidsContentFilter;
import in.iambhvsh.haze.data.repository.LocalMediaRepository;
import in.iambhvsh.haze.data.repository.OpenSubtitlesRepository;
import in.iambhvsh.haze.data.repository.ProfileRepository;
import in.iambhvsh.haze.data.repository.ReminderRepository;
import in.iambhvsh.haze.data.repository.SkipTimesRepository;
import in.iambhvsh.haze.data.repository.SubSourceRepository;
import in.iambhvsh.haze.data.repository.TitleArtRepository;
import in.iambhvsh.haze.data.repository.TitleRatingRepository;
import in.iambhvsh.haze.data.repository.UpcomingRepository;
import in.iambhvsh.haze.data.repository.WatchLaterRepositoryImpl;
import in.iambhvsh.haze.data.repository.WatchProgressRepositoryImpl;
import in.iambhvsh.haze.data.service.DownloadBackgroundGate;
import in.iambhvsh.haze.data.service.HlsDownloadService;
import in.iambhvsh.haze.data.service.HlsDownloadService_MembersInjector;
import in.iambhvsh.haze.data.settings.AppDns;
import in.iambhvsh.haze.data.settings.AppSettingsStore;
import in.iambhvsh.haze.data.settings.PlayerPreferences;
import in.iambhvsh.haze.data.streaming.DeadStreamLinks;
import in.iambhvsh.haze.data.streaming.DownloadRequestHeaderStore;
import in.iambhvsh.haze.data.streaming.ExtensionProviderRegistry;
import in.iambhvsh.haze.data.streaming.IdMappingService;
import in.iambhvsh.haze.data.streaming.ResolvedStreamCache;
import in.iambhvsh.haze.data.streaming.StreamCache;
import in.iambhvsh.haze.data.streaming.StreamProbe;
import in.iambhvsh.haze.data.streaming.StreamingRepositoryImpl;
import in.iambhvsh.haze.data.streaming.anime.AnimeEpisodeMapper;
import in.iambhvsh.haze.data.streaming.anime.CloudflareClearance;
import in.iambhvsh.haze.data.streaming.anime.MegaplayExtractor;
import in.iambhvsh.haze.data.streaming.hosters.HosterExtractors;
import in.iambhvsh.haze.data.streaming.providers.VidkingDirectApi;
import in.iambhvsh.haze.data.streaming.providers.WebEmbedResolver;
import in.iambhvsh.haze.data.subtitles.DownloadSubtitleSaver;
import in.iambhvsh.haze.data.subtitles.SavedSubtitleRepository;
import in.iambhvsh.haze.data.subtitles.SubtitleFetcher;
import in.iambhvsh.haze.di.AppModule_ProvideSharedPreferencesFactory;
import in.iambhvsh.haze.di.DatabaseModule_ProvideAppDatabaseFactory;
import in.iambhvsh.haze.di.DatabaseModule_ProvideCustomListDaoFactory;
import in.iambhvsh.haze.di.DatabaseModule_ProvideDownloadDaoFactory;
import in.iambhvsh.haze.di.DatabaseModule_ProvideHiddenTitleDaoFactory;
import in.iambhvsh.haze.di.DatabaseModule_ProvideIdMappingDaoFactory;
import in.iambhvsh.haze.di.DatabaseModule_ProvideLocalMediaDaoFactory;
import in.iambhvsh.haze.di.DatabaseModule_ProvideProfileDaoFactory;
import in.iambhvsh.haze.di.DatabaseModule_ProvideReminderDaoFactory;
import in.iambhvsh.haze.di.DatabaseModule_ProvideTitleRatingDaoFactory;
import in.iambhvsh.haze.di.DatabaseModule_ProvideWatchLaterDaoFactory;
import in.iambhvsh.haze.di.DatabaseModule_ProvideWatchProgressDaoFactory;
import in.iambhvsh.haze.di.DownloadModule_ProvideDataSourceFactoryFactory;
import in.iambhvsh.haze.di.DownloadModule_ProvideDatabaseProviderFactory;
import in.iambhvsh.haze.di.DownloadModule_ProvideDownloadCacheFactory;
import in.iambhvsh.haze.di.DownloadModule_ProvideDownloadExecutorFactory;
import in.iambhvsh.haze.di.DownloadModule_ProvideDownloadNotificationHelperFactory;
import in.iambhvsh.haze.di.DownloadModule_ProvideMedia3DownloadManagerFactory;
import in.iambhvsh.haze.di.DownloadModule_ProvidePlaybackBufferFactory;
import in.iambhvsh.haze.di.NetworkModule_ProvideAuthInterceptorFactory;
import in.iambhvsh.haze.di.NetworkModule_ProvideFreshTmdbApiFactory;
import in.iambhvsh.haze.di.NetworkModule_ProvideGithubApiFactory;
import in.iambhvsh.haze.di.NetworkModule_ProvideJsonFactory;
import in.iambhvsh.haze.di.NetworkModule_ProvideMetadataCacheFactory;
import in.iambhvsh.haze.di.NetworkModule_ProvideOkHttpClientFactory;
import in.iambhvsh.haze.di.NetworkModule_ProvideStreamingOkHttpClientFactory;
import in.iambhvsh.haze.di.NetworkModule_ProvideTmdbApiFactory;
import in.iambhvsh.haze.di.NetworkModule_ProvideTmdbRetrofitFactory;
import in.iambhvsh.haze.presentation.calendar.CalendarViewModel;
import in.iambhvsh.haze.presentation.calendar.CalendarViewModel_HiltModules;
import in.iambhvsh.haze.presentation.calendar.CalendarViewModel_HiltModules_BindsModule_Binds_LazyMapKey;
import in.iambhvsh.haze.presentation.calendar.CalendarViewModel_HiltModules_KeyModule_Provide_LazyMapKey;
import in.iambhvsh.haze.presentation.details.DetailsViewModel;
import in.iambhvsh.haze.presentation.details.DetailsViewModel_HiltModules;
import in.iambhvsh.haze.presentation.details.DetailsViewModel_HiltModules_BindsModule_Binds_LazyMapKey;
import in.iambhvsh.haze.presentation.details.DetailsViewModel_HiltModules_KeyModule_Provide_LazyMapKey;
import in.iambhvsh.haze.presentation.downloads.DownloadSubtitlesViewModel;
import in.iambhvsh.haze.presentation.downloads.DownloadSubtitlesViewModel_HiltModules;
import in.iambhvsh.haze.presentation.downloads.DownloadSubtitlesViewModel_HiltModules_BindsModule_Binds_LazyMapKey;
import in.iambhvsh.haze.presentation.downloads.DownloadSubtitlesViewModel_HiltModules_KeyModule_Provide_LazyMapKey;
import in.iambhvsh.haze.presentation.downloads.DownloadViewModel;
import in.iambhvsh.haze.presentation.downloads.DownloadViewModel_HiltModules;
import in.iambhvsh.haze.presentation.downloads.DownloadViewModel_HiltModules_BindsModule_Binds_LazyMapKey;
import in.iambhvsh.haze.presentation.downloads.DownloadViewModel_HiltModules_KeyModule_Provide_LazyMapKey;
import in.iambhvsh.haze.presentation.home.HomeViewModel;
import in.iambhvsh.haze.presentation.home.HomeViewModel_HiltModules;
import in.iambhvsh.haze.presentation.home.HomeViewModel_HiltModules_BindsModule_Binds_LazyMapKey;
import in.iambhvsh.haze.presentation.home.HomeViewModel_HiltModules_KeyModule_Provide_LazyMapKey;
import in.iambhvsh.haze.presentation.home.TimeToSpareViewModel;
import in.iambhvsh.haze.presentation.home.TimeToSpareViewModel_HiltModules;
import in.iambhvsh.haze.presentation.home.TimeToSpareViewModel_HiltModules_BindsModule_Binds_LazyMapKey;
import in.iambhvsh.haze.presentation.home.TimeToSpareViewModel_HiltModules_KeyModule_Provide_LazyMapKey;
import in.iambhvsh.haze.presentation.lists.CustomListViewModel;
import in.iambhvsh.haze.presentation.lists.CustomListViewModel_HiltModules;
import in.iambhvsh.haze.presentation.lists.CustomListViewModel_HiltModules_BindsModule_Binds_LazyMapKey;
import in.iambhvsh.haze.presentation.lists.CustomListViewModel_HiltModules_KeyModule_Provide_LazyMapKey;
import in.iambhvsh.haze.presentation.marketplace.MarketplaceViewModel;
import in.iambhvsh.haze.presentation.marketplace.MarketplaceViewModel_HiltModules;
import in.iambhvsh.haze.presentation.marketplace.MarketplaceViewModel_HiltModules_BindsModule_Binds_LazyMapKey;
import in.iambhvsh.haze.presentation.marketplace.MarketplaceViewModel_HiltModules_KeyModule_Provide_LazyMapKey;
import in.iambhvsh.haze.presentation.navigation.AppViewModel;
import in.iambhvsh.haze.presentation.navigation.AppViewModel_HiltModules;
import in.iambhvsh.haze.presentation.navigation.AppViewModel_HiltModules_BindsModule_Binds_LazyMapKey;
import in.iambhvsh.haze.presentation.navigation.AppViewModel_HiltModules_KeyModule_Provide_LazyMapKey;
import in.iambhvsh.haze.presentation.person.PersonViewModel;
import in.iambhvsh.haze.presentation.person.PersonViewModel_HiltModules;
import in.iambhvsh.haze.presentation.person.PersonViewModel_HiltModules_BindsModule_Binds_LazyMapKey;
import in.iambhvsh.haze.presentation.person.PersonViewModel_HiltModules_KeyModule_Provide_LazyMapKey;
import in.iambhvsh.haze.presentation.player.PlaybackService;
import in.iambhvsh.haze.presentation.player.PlaybackService_MembersInjector;
import in.iambhvsh.haze.presentation.player.PlayerViewModel;
import in.iambhvsh.haze.presentation.player.PlayerViewModel_HiltModules;
import in.iambhvsh.haze.presentation.player.PlayerViewModel_HiltModules_BindsModule_Binds_LazyMapKey;
import in.iambhvsh.haze.presentation.player.PlayerViewModel_HiltModules_KeyModule_Provide_LazyMapKey;
import in.iambhvsh.haze.presentation.player.session.MiniPlayerViewModel;
import in.iambhvsh.haze.presentation.player.session.MiniPlayerViewModel_HiltModules;
import in.iambhvsh.haze.presentation.player.session.MiniPlayerViewModel_HiltModules_BindsModule_Binds_LazyMapKey;
import in.iambhvsh.haze.presentation.player.session.MiniPlayerViewModel_HiltModules_KeyModule_Provide_LazyMapKey;
import in.iambhvsh.haze.presentation.player.session.PlaybackHandoff;
import in.iambhvsh.haze.presentation.player.session.PlaybackSession;
import in.iambhvsh.haze.presentation.profiles.ProfilesViewModel;
import in.iambhvsh.haze.presentation.profiles.ProfilesViewModel_HiltModules;
import in.iambhvsh.haze.presentation.profiles.ProfilesViewModel_HiltModules_BindsModule_Binds_LazyMapKey;
import in.iambhvsh.haze.presentation.profiles.ProfilesViewModel_HiltModules_KeyModule_Provide_LazyMapKey;
import in.iambhvsh.haze.presentation.search.SearchViewModel;
import in.iambhvsh.haze.presentation.search.SearchViewModel_HiltModules;
import in.iambhvsh.haze.presentation.search.SearchViewModel_HiltModules_BindsModule_Binds_LazyMapKey;
import in.iambhvsh.haze.presentation.search.SearchViewModel_HiltModules_KeyModule_Provide_LazyMapKey;
import in.iambhvsh.haze.presentation.settings.SettingsViewModel;
import in.iambhvsh.haze.presentation.settings.SettingsViewModel_HiltModules;
import in.iambhvsh.haze.presentation.settings.SettingsViewModel_HiltModules_BindsModule_Binds_LazyMapKey;
import in.iambhvsh.haze.presentation.settings.SettingsViewModel_HiltModules_KeyModule_Provide_LazyMapKey;
import in.iambhvsh.haze.presentation.stats.StatsViewModel;
import in.iambhvsh.haze.presentation.stats.StatsViewModel_HiltModules;
import in.iambhvsh.haze.presentation.stats.StatsViewModel_HiltModules_BindsModule_Binds_LazyMapKey;
import in.iambhvsh.haze.presentation.stats.StatsViewModel_HiltModules_KeyModule_Provide_LazyMapKey;
import in.iambhvsh.haze.presentation.update.UpdateViewModel;
import in.iambhvsh.haze.presentation.update.UpdateViewModel_HiltModules;
import in.iambhvsh.haze.presentation.update.UpdateViewModel_HiltModules_BindsModule_Binds_LazyMapKey;
import in.iambhvsh.haze.presentation.update.UpdateViewModel_HiltModules_KeyModule_Provide_LazyMapKey;
import in.iambhvsh.haze.presentation.watch_history.WatchHistoryViewModel;
import in.iambhvsh.haze.presentation.watch_history.WatchHistoryViewModel_HiltModules;
import in.iambhvsh.haze.presentation.watch_history.WatchHistoryViewModel_HiltModules_BindsModule_Binds_LazyMapKey;
import in.iambhvsh.haze.presentation.watch_history.WatchHistoryViewModel_HiltModules_KeyModule_Provide_LazyMapKey;
import in.iambhvsh.haze.presentation.watch_later.WatchLaterViewModel;
import in.iambhvsh.haze.presentation.watch_later.WatchLaterViewModel_HiltModules;
import in.iambhvsh.haze.presentation.watch_later.WatchLaterViewModel_HiltModules_BindsModule_Binds_LazyMapKey;
import in.iambhvsh.haze.presentation.watch_later.WatchLaterViewModel_HiltModules_KeyModule_Provide_LazyMapKey;
import in.iambhvsh.haze.presentation.welcome.WelcomeViewModel;
import in.iambhvsh.haze.presentation.welcome.WelcomeViewModel_HiltModules;
import in.iambhvsh.haze.presentation.welcome.WelcomeViewModel_HiltModules_BindsModule_Binds_LazyMapKey;
import in.iambhvsh.haze.presentation.welcome.WelcomeViewModel_HiltModules_KeyModule_Provide_LazyMapKey;
import in.iambhvsh.haze.presentation.widget.ContinueWatchingWidget;
import in.iambhvsh.haze.presentation.widget.ContinueWatchingWidgetUpdater;
import in.iambhvsh.haze.presentation.widget.ContinueWatchingWidget_MembersInjector;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executor;
import javax.annotation.processing.Generated;
import kotlinx.serialization.json.Json;
import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import retrofit2.Retrofit;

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
public final class DaggerHazeApp_HiltComponents_SingletonC {
  private DaggerHazeApp_HiltComponents_SingletonC() {
  }

  public static Builder builder() {
    return new Builder();
  }

  public static final class Builder {
    private ApplicationContextModule applicationContextModule;

    private Builder() {
    }

    public Builder applicationContextModule(ApplicationContextModule applicationContextModule) {
      this.applicationContextModule = Preconditions.checkNotNull(applicationContextModule);
      return this;
    }

    public HazeApp_HiltComponents.SingletonC build() {
      Preconditions.checkBuilderRequirement(applicationContextModule, ApplicationContextModule.class);
      return new ComponentImpl(applicationContextModule);
    }
  }

  private static final class ActivityRetainedCBuilder implements HazeApp_HiltComponents.ActivityRetainedC.Builder {
    private final ComponentImpl componentImpl;

    private SavedStateHandleHolder savedStateHandleHolder;

    private ActivityRetainedCBuilder(ComponentImpl componentImpl) {
      this.componentImpl = componentImpl;
    }

    @Override
    public ActivityRetainedCBuilder savedStateHandleHolder(
        SavedStateHandleHolder savedStateHandleHolder) {
      this.savedStateHandleHolder = Preconditions.checkNotNull(savedStateHandleHolder);
      return this;
    }

    @Override
    public HazeApp_HiltComponents.ActivityRetainedC build() {
      Preconditions.checkBuilderRequirement(savedStateHandleHolder, SavedStateHandleHolder.class);
      return new ActivityRetainedCImpl(componentImpl, savedStateHandleHolder);
    }
  }

  private static final class ActivityCBuilder implements HazeApp_HiltComponents.ActivityC.Builder {
    private final ComponentImpl componentImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private Activity activity;

    private ActivityCBuilder(ComponentImpl componentImpl,
        ActivityRetainedCImpl activityRetainedCImpl) {
      this.componentImpl = componentImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
    }

    @Override
    public ActivityCBuilder activity(Activity activity) {
      this.activity = Preconditions.checkNotNull(activity);
      return this;
    }

    @Override
    public HazeApp_HiltComponents.ActivityC build() {
      Preconditions.checkBuilderRequirement(activity, Activity.class);
      return new ActivityCImpl(componentImpl, activityRetainedCImpl, activity);
    }
  }

  private static final class FragmentCBuilder implements HazeApp_HiltComponents.FragmentC.Builder {
    private final ComponentImpl componentImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ActivityCImpl activityCImpl;

    private Fragment fragment;

    private FragmentCBuilder(ComponentImpl componentImpl,
        ActivityRetainedCImpl activityRetainedCImpl, ActivityCImpl activityCImpl) {
      this.componentImpl = componentImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
      this.activityCImpl = activityCImpl;
    }

    @Override
    public FragmentCBuilder fragment(Fragment fragment) {
      this.fragment = Preconditions.checkNotNull(fragment);
      return this;
    }

    @Override
    public HazeApp_HiltComponents.FragmentC build() {
      Preconditions.checkBuilderRequirement(fragment, Fragment.class);
      return new FragmentCImpl(componentImpl, activityRetainedCImpl, activityCImpl, fragment);
    }
  }

  private static final class ViewWithFragmentCBuilder implements HazeApp_HiltComponents.ViewWithFragmentC.Builder {
    private final ComponentImpl componentImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ActivityCImpl activityCImpl;

    private final FragmentCImpl fragmentCImpl;

    private View view;

    private ViewWithFragmentCBuilder(ComponentImpl componentImpl,
        ActivityRetainedCImpl activityRetainedCImpl, ActivityCImpl activityCImpl,
        FragmentCImpl fragmentCImpl) {
      this.componentImpl = componentImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
      this.activityCImpl = activityCImpl;
      this.fragmentCImpl = fragmentCImpl;
    }

    @Override
    public ViewWithFragmentCBuilder view(View view) {
      this.view = Preconditions.checkNotNull(view);
      return this;
    }

    @Override
    public HazeApp_HiltComponents.ViewWithFragmentC build() {
      Preconditions.checkBuilderRequirement(view, View.class);
      return new ViewWithFragmentCImpl(componentImpl, activityRetainedCImpl, activityCImpl, fragmentCImpl, view);
    }
  }

  private static final class ViewCBuilder implements HazeApp_HiltComponents.ViewC.Builder {
    private final ComponentImpl componentImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ActivityCImpl activityCImpl;

    private View view;

    private ViewCBuilder(ComponentImpl componentImpl, ActivityRetainedCImpl activityRetainedCImpl,
        ActivityCImpl activityCImpl) {
      this.componentImpl = componentImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
      this.activityCImpl = activityCImpl;
    }

    @Override
    public ViewCBuilder view(View view) {
      this.view = Preconditions.checkNotNull(view);
      return this;
    }

    @Override
    public HazeApp_HiltComponents.ViewC build() {
      Preconditions.checkBuilderRequirement(view, View.class);
      return new ViewCImpl(componentImpl, activityRetainedCImpl, activityCImpl, view);
    }
  }

  private static final class ViewModelCBuilder implements HazeApp_HiltComponents.ViewModelC.Builder {
    private final ComponentImpl componentImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private SavedStateHandle savedStateHandle;

    private ViewModelLifecycle viewModelLifecycle;

    private ViewModelCBuilder(ComponentImpl componentImpl,
        ActivityRetainedCImpl activityRetainedCImpl) {
      this.componentImpl = componentImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
    }

    @Override
    public ViewModelCBuilder savedStateHandle(SavedStateHandle handle) {
      this.savedStateHandle = Preconditions.checkNotNull(handle);
      return this;
    }

    @Override
    public ViewModelCBuilder viewModelLifecycle(ViewModelLifecycle viewModelLifecycle) {
      this.viewModelLifecycle = Preconditions.checkNotNull(viewModelLifecycle);
      return this;
    }

    @Override
    public HazeApp_HiltComponents.ViewModelC build() {
      Preconditions.checkBuilderRequirement(savedStateHandle, SavedStateHandle.class);
      Preconditions.checkBuilderRequirement(viewModelLifecycle, ViewModelLifecycle.class);
      return new ViewModelCImpl(componentImpl, activityRetainedCImpl, savedStateHandle, viewModelLifecycle);
    }
  }

  private static final class ServiceCBuilder implements HazeApp_HiltComponents.ServiceC.Builder {
    private final ComponentImpl componentImpl;

    private Service service;

    private ServiceCBuilder(ComponentImpl componentImpl) {
      this.componentImpl = componentImpl;
    }

    @Override
    public ServiceCBuilder service(Service service) {
      this.service = Preconditions.checkNotNull(service);
      return this;
    }

    @Override
    public HazeApp_HiltComponents.ServiceC build() {
      Preconditions.checkBuilderRequirement(service, Service.class);
      return new ServiceCImpl(componentImpl, service);
    }
  }

  private static final class ViewWithFragmentCImpl extends HazeApp_HiltComponents.ViewWithFragmentC {
    private final ComponentImpl componentImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ActivityCImpl activityCImpl;

    private final FragmentCImpl fragmentCImpl;

    private final ViewWithFragmentCImpl viewWithFragmentCImpl = this;

    ViewWithFragmentCImpl(ComponentImpl componentImpl, ActivityRetainedCImpl activityRetainedCImpl,
        ActivityCImpl activityCImpl, FragmentCImpl fragmentCImpl, View viewParam) {
      this.componentImpl = componentImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
      this.activityCImpl = activityCImpl;
      this.fragmentCImpl = fragmentCImpl;


    }
  }

  private static final class FragmentCImpl extends HazeApp_HiltComponents.FragmentC {
    private final ComponentImpl componentImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ActivityCImpl activityCImpl;

    private final FragmentCImpl fragmentCImpl = this;

    FragmentCImpl(ComponentImpl componentImpl, ActivityRetainedCImpl activityRetainedCImpl,
        ActivityCImpl activityCImpl, Fragment fragmentParam) {
      this.componentImpl = componentImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
      this.activityCImpl = activityCImpl;


    }

    @Override
    public DefaultViewModelFactories.InternalFactoryFactory getHiltInternalFactoryFactory() {
      return activityCImpl.getHiltInternalFactoryFactory();
    }

    @Override
    public ViewWithFragmentComponentBuilder viewWithFragmentComponentBuilder() {
      return new ViewWithFragmentCBuilder(componentImpl, activityRetainedCImpl, activityCImpl, fragmentCImpl);
    }
  }

  private static final class ViewCImpl extends HazeApp_HiltComponents.ViewC {
    private final ComponentImpl componentImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ActivityCImpl activityCImpl;

    private final ViewCImpl viewCImpl = this;

    ViewCImpl(ComponentImpl componentImpl, ActivityRetainedCImpl activityRetainedCImpl,
        ActivityCImpl activityCImpl, View viewParam) {
      this.componentImpl = componentImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
      this.activityCImpl = activityCImpl;


    }
  }

  private static final class ActivityCImpl extends HazeApp_HiltComponents.ActivityC {
    private final ComponentImpl componentImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ActivityCImpl activityCImpl = this;

    ActivityCImpl(ComponentImpl componentImpl, ActivityRetainedCImpl activityRetainedCImpl,
        Activity activityParam) {
      this.componentImpl = componentImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;


    }

    ImmutableMap keySetMapOfClassOfObjectAndBooleanBuilder() {
      ImmutableMap.Builder mapBuilder = ImmutableMap.<String, Boolean>builderWithExpectedSize(20);
      mapBuilder.put(AppViewModel_HiltModules_KeyModule_Provide_LazyMapKey.lazyClassKeyName, AppViewModel_HiltModules.KeyModule.provide());
      mapBuilder.put(CalendarViewModel_HiltModules_KeyModule_Provide_LazyMapKey.lazyClassKeyName, CalendarViewModel_HiltModules.KeyModule.provide());
      mapBuilder.put(CustomListViewModel_HiltModules_KeyModule_Provide_LazyMapKey.lazyClassKeyName, CustomListViewModel_HiltModules.KeyModule.provide());
      mapBuilder.put(DetailsViewModel_HiltModules_KeyModule_Provide_LazyMapKey.lazyClassKeyName, DetailsViewModel_HiltModules.KeyModule.provide());
      mapBuilder.put(DownloadSubtitlesViewModel_HiltModules_KeyModule_Provide_LazyMapKey.lazyClassKeyName, DownloadSubtitlesViewModel_HiltModules.KeyModule.provide());
      mapBuilder.put(DownloadViewModel_HiltModules_KeyModule_Provide_LazyMapKey.lazyClassKeyName, DownloadViewModel_HiltModules.KeyModule.provide());
      mapBuilder.put(HomeViewModel_HiltModules_KeyModule_Provide_LazyMapKey.lazyClassKeyName, HomeViewModel_HiltModules.KeyModule.provide());
      mapBuilder.put(MarketplaceViewModel_HiltModules_KeyModule_Provide_LazyMapKey.lazyClassKeyName, MarketplaceViewModel_HiltModules.KeyModule.provide());
      mapBuilder.put(MiniPlayerViewModel_HiltModules_KeyModule_Provide_LazyMapKey.lazyClassKeyName, MiniPlayerViewModel_HiltModules.KeyModule.provide());
      mapBuilder.put(PersonViewModel_HiltModules_KeyModule_Provide_LazyMapKey.lazyClassKeyName, PersonViewModel_HiltModules.KeyModule.provide());
      mapBuilder.put(PlayerViewModel_HiltModules_KeyModule_Provide_LazyMapKey.lazyClassKeyName, PlayerViewModel_HiltModules.KeyModule.provide());
      mapBuilder.put(ProfilesViewModel_HiltModules_KeyModule_Provide_LazyMapKey.lazyClassKeyName, ProfilesViewModel_HiltModules.KeyModule.provide());
      mapBuilder.put(SearchViewModel_HiltModules_KeyModule_Provide_LazyMapKey.lazyClassKeyName, SearchViewModel_HiltModules.KeyModule.provide());
      mapBuilder.put(SettingsViewModel_HiltModules_KeyModule_Provide_LazyMapKey.lazyClassKeyName, SettingsViewModel_HiltModules.KeyModule.provide());
      mapBuilder.put(StatsViewModel_HiltModules_KeyModule_Provide_LazyMapKey.lazyClassKeyName, StatsViewModel_HiltModules.KeyModule.provide());
      mapBuilder.put(TimeToSpareViewModel_HiltModules_KeyModule_Provide_LazyMapKey.lazyClassKeyName, TimeToSpareViewModel_HiltModules.KeyModule.provide());
      mapBuilder.put(UpdateViewModel_HiltModules_KeyModule_Provide_LazyMapKey.lazyClassKeyName, UpdateViewModel_HiltModules.KeyModule.provide());
      mapBuilder.put(WatchHistoryViewModel_HiltModules_KeyModule_Provide_LazyMapKey.lazyClassKeyName, WatchHistoryViewModel_HiltModules.KeyModule.provide());
      mapBuilder.put(WatchLaterViewModel_HiltModules_KeyModule_Provide_LazyMapKey.lazyClassKeyName, WatchLaterViewModel_HiltModules.KeyModule.provide());
      mapBuilder.put(WelcomeViewModel_HiltModules_KeyModule_Provide_LazyMapKey.lazyClassKeyName, WelcomeViewModel_HiltModules.KeyModule.provide());
      return mapBuilder.build();
    }

    @Override
    public DefaultViewModelFactories.InternalFactoryFactory getHiltInternalFactoryFactory() {
      return DefaultViewModelFactories_InternalFactoryFactory_Factory.newInstance(getViewModelKeys(), new ViewModelCBuilder(componentImpl, activityRetainedCImpl));
    }

    @Override
    public Map<Class<?>, Boolean> getViewModelKeys() {
      return LazyClassKeyMap.<Boolean>of(keySetMapOfClassOfObjectAndBooleanBuilder());
    }

    @Override
    public ViewModelComponentBuilder getViewModelComponentBuilder() {
      return new ViewModelCBuilder(componentImpl, activityRetainedCImpl);
    }

    @Override
    public FragmentComponentBuilder fragmentComponentBuilder() {
      return new FragmentCBuilder(componentImpl, activityRetainedCImpl, activityCImpl);
    }

    @Override
    public ViewComponentBuilder viewComponentBuilder() {
      return new ViewCBuilder(componentImpl, activityRetainedCImpl, activityCImpl);
    }

    @Override
    public void injectMainActivity(MainActivity mainActivity) {
      injectMainActivity2(mainActivity);
    }

    @CanIgnoreReturnValue
    private MainActivity injectMainActivity2(MainActivity instance) {
      MainActivity_MembersInjector.injectAppSettings(instance, componentImpl.appSettingsStoreProvider.get());
      MainActivity_MembersInjector.injectPlaybackSession(instance, componentImpl.playbackSessionProvider.get());
      return instance;
    }
  }

  private static final class ViewModelCImpl extends HazeApp_HiltComponents.ViewModelC {
    private final SavedStateHandle savedStateHandle;

    private final ComponentImpl componentImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ViewModelCImpl viewModelCImpl = this;

    Provider<AppViewModel> appViewModelProvider;

    Provider<CalendarViewModel> calendarViewModelProvider;

    Provider<CustomListViewModel> customListViewModelProvider;

    Provider<DetailsViewModel> detailsViewModelProvider;

    Provider<DownloadSubtitlesViewModel> downloadSubtitlesViewModelProvider;

    Provider<DownloadViewModel> downloadViewModelProvider;

    Provider<HomeViewModel> homeViewModelProvider;

    Provider<MarketplaceViewModel> marketplaceViewModelProvider;

    Provider<MiniPlayerViewModel> miniPlayerViewModelProvider;

    Provider<PersonViewModel> personViewModelProvider;

    Provider<PlayerViewModel> playerViewModelProvider;

    Provider<ProfilesViewModel> profilesViewModelProvider;

    Provider<SearchViewModel> searchViewModelProvider;

    Provider<SettingsViewModel> settingsViewModelProvider;

    Provider<StatsViewModel> statsViewModelProvider;

    Provider<TimeToSpareViewModel> timeToSpareViewModelProvider;

    Provider<UpdateViewModel> updateViewModelProvider;

    Provider<WatchHistoryViewModel> watchHistoryViewModelProvider;

    Provider<WatchLaterViewModel> watchLaterViewModelProvider;

    Provider<WelcomeViewModel> welcomeViewModelProvider;

    ViewModelCImpl(ComponentImpl componentImpl, ActivityRetainedCImpl activityRetainedCImpl,
        SavedStateHandle savedStateHandleParam, ViewModelLifecycle viewModelLifecycleParam) {
      this.componentImpl = componentImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
      this.savedStateHandle = savedStateHandleParam;
      initialize(savedStateHandleParam, viewModelLifecycleParam);

    }

    ImmutableMap hiltViewModelMapMapOfClassOfObjectAndProviderOfViewModelBuilder() {
      ImmutableMap.Builder mapBuilder = ImmutableMap.<String, javax.inject.Provider<ViewModel>>builderWithExpectedSize(20);
      mapBuilder.put(AppViewModel_HiltModules_BindsModule_Binds_LazyMapKey.lazyClassKeyName, ((Provider) (appViewModelProvider)));
      mapBuilder.put(CalendarViewModel_HiltModules_BindsModule_Binds_LazyMapKey.lazyClassKeyName, ((Provider) (calendarViewModelProvider)));
      mapBuilder.put(CustomListViewModel_HiltModules_BindsModule_Binds_LazyMapKey.lazyClassKeyName, ((Provider) (customListViewModelProvider)));
      mapBuilder.put(DetailsViewModel_HiltModules_BindsModule_Binds_LazyMapKey.lazyClassKeyName, ((Provider) (detailsViewModelProvider)));
      mapBuilder.put(DownloadSubtitlesViewModel_HiltModules_BindsModule_Binds_LazyMapKey.lazyClassKeyName, ((Provider) (downloadSubtitlesViewModelProvider)));
      mapBuilder.put(DownloadViewModel_HiltModules_BindsModule_Binds_LazyMapKey.lazyClassKeyName, ((Provider) (downloadViewModelProvider)));
      mapBuilder.put(HomeViewModel_HiltModules_BindsModule_Binds_LazyMapKey.lazyClassKeyName, ((Provider) (homeViewModelProvider)));
      mapBuilder.put(MarketplaceViewModel_HiltModules_BindsModule_Binds_LazyMapKey.lazyClassKeyName, ((Provider) (marketplaceViewModelProvider)));
      mapBuilder.put(MiniPlayerViewModel_HiltModules_BindsModule_Binds_LazyMapKey.lazyClassKeyName, ((Provider) (miniPlayerViewModelProvider)));
      mapBuilder.put(PersonViewModel_HiltModules_BindsModule_Binds_LazyMapKey.lazyClassKeyName, ((Provider) (personViewModelProvider)));
      mapBuilder.put(PlayerViewModel_HiltModules_BindsModule_Binds_LazyMapKey.lazyClassKeyName, ((Provider) (playerViewModelProvider)));
      mapBuilder.put(ProfilesViewModel_HiltModules_BindsModule_Binds_LazyMapKey.lazyClassKeyName, ((Provider) (profilesViewModelProvider)));
      mapBuilder.put(SearchViewModel_HiltModules_BindsModule_Binds_LazyMapKey.lazyClassKeyName, ((Provider) (searchViewModelProvider)));
      mapBuilder.put(SettingsViewModel_HiltModules_BindsModule_Binds_LazyMapKey.lazyClassKeyName, ((Provider) (settingsViewModelProvider)));
      mapBuilder.put(StatsViewModel_HiltModules_BindsModule_Binds_LazyMapKey.lazyClassKeyName, ((Provider) (statsViewModelProvider)));
      mapBuilder.put(TimeToSpareViewModel_HiltModules_BindsModule_Binds_LazyMapKey.lazyClassKeyName, ((Provider) (timeToSpareViewModelProvider)));
      mapBuilder.put(UpdateViewModel_HiltModules_BindsModule_Binds_LazyMapKey.lazyClassKeyName, ((Provider) (updateViewModelProvider)));
      mapBuilder.put(WatchHistoryViewModel_HiltModules_BindsModule_Binds_LazyMapKey.lazyClassKeyName, ((Provider) (watchHistoryViewModelProvider)));
      mapBuilder.put(WatchLaterViewModel_HiltModules_BindsModule_Binds_LazyMapKey.lazyClassKeyName, ((Provider) (watchLaterViewModelProvider)));
      mapBuilder.put(WelcomeViewModel_HiltModules_BindsModule_Binds_LazyMapKey.lazyClassKeyName, ((Provider) (welcomeViewModelProvider)));
      return mapBuilder.build();
    }

    @SuppressWarnings("unchecked")
    private void initialize(final SavedStateHandle savedStateHandleParam,
        final ViewModelLifecycle viewModelLifecycleParam) {
      this.appViewModelProvider = new SwitchingProvider<>(componentImpl, activityRetainedCImpl, viewModelCImpl, 0);
      this.calendarViewModelProvider = new SwitchingProvider<>(componentImpl, activityRetainedCImpl, viewModelCImpl, 1);
      this.customListViewModelProvider = new SwitchingProvider<>(componentImpl, activityRetainedCImpl, viewModelCImpl, 2);
      this.detailsViewModelProvider = new SwitchingProvider<>(componentImpl, activityRetainedCImpl, viewModelCImpl, 3);
      this.downloadSubtitlesViewModelProvider = new SwitchingProvider<>(componentImpl, activityRetainedCImpl, viewModelCImpl, 4);
      this.downloadViewModelProvider = new SwitchingProvider<>(componentImpl, activityRetainedCImpl, viewModelCImpl, 5);
      this.homeViewModelProvider = new SwitchingProvider<>(componentImpl, activityRetainedCImpl, viewModelCImpl, 6);
      this.marketplaceViewModelProvider = new SwitchingProvider<>(componentImpl, activityRetainedCImpl, viewModelCImpl, 7);
      this.miniPlayerViewModelProvider = new SwitchingProvider<>(componentImpl, activityRetainedCImpl, viewModelCImpl, 8);
      this.personViewModelProvider = new SwitchingProvider<>(componentImpl, activityRetainedCImpl, viewModelCImpl, 9);
      this.playerViewModelProvider = new SwitchingProvider<>(componentImpl, activityRetainedCImpl, viewModelCImpl, 10);
      this.profilesViewModelProvider = new SwitchingProvider<>(componentImpl, activityRetainedCImpl, viewModelCImpl, 11);
      this.searchViewModelProvider = new SwitchingProvider<>(componentImpl, activityRetainedCImpl, viewModelCImpl, 12);
      this.settingsViewModelProvider = new SwitchingProvider<>(componentImpl, activityRetainedCImpl, viewModelCImpl, 13);
      this.statsViewModelProvider = new SwitchingProvider<>(componentImpl, activityRetainedCImpl, viewModelCImpl, 14);
      this.timeToSpareViewModelProvider = new SwitchingProvider<>(componentImpl, activityRetainedCImpl, viewModelCImpl, 15);
      this.updateViewModelProvider = new SwitchingProvider<>(componentImpl, activityRetainedCImpl, viewModelCImpl, 16);
      this.watchHistoryViewModelProvider = new SwitchingProvider<>(componentImpl, activityRetainedCImpl, viewModelCImpl, 17);
      this.watchLaterViewModelProvider = new SwitchingProvider<>(componentImpl, activityRetainedCImpl, viewModelCImpl, 18);
      this.welcomeViewModelProvider = new SwitchingProvider<>(componentImpl, activityRetainedCImpl, viewModelCImpl, 19);
    }

    @Override
    public Map<Class<?>, javax.inject.Provider<ViewModel>> getHiltViewModelMap() {
      return LazyClassKeyMap.<javax.inject.Provider<ViewModel>>of(hiltViewModelMapMapOfClassOfObjectAndProviderOfViewModelBuilder());
    }

    @Override
    public Map<Class<?>, Object> getHiltViewModelAssistedMap() {
      return ImmutableMap.<Class<?>, Object>of();
    }

    private static final class SwitchingProvider<T> implements Provider<T> {
      private final ComponentImpl componentImpl;

      private final ActivityRetainedCImpl activityRetainedCImpl;

      private final ViewModelCImpl viewModelCImpl;

      private final int id;

      SwitchingProvider(ComponentImpl componentImpl, ActivityRetainedCImpl activityRetainedCImpl,
          ViewModelCImpl viewModelCImpl, int id) {
        this.componentImpl = componentImpl;
        this.activityRetainedCImpl = activityRetainedCImpl;
        this.viewModelCImpl = viewModelCImpl;
        this.id = id;
      }

      @Override
      @SuppressWarnings("unchecked")
      public T get() {
        switch (id) {
          case 0: // in.iambhvsh.haze.presentation.navigation.AppViewModel
          return (T) new AppViewModel(componentImpl.networkMonitorProvider.get(), componentImpl.appSettingsStoreProvider.get(), componentImpl.watchProgressRepositoryImplProvider.get());

          case 1: // in.iambhvsh.haze.presentation.calendar.CalendarViewModel
          return (T) new CalendarViewModel(componentImpl.upcomingRepositoryProvider.get(), componentImpl.animeRepositoryImpl(), componentImpl.reminderRepositoryProvider.get(), componentImpl.appSettingsStoreProvider.get());

          case 2: // in.iambhvsh.haze.presentation.lists.CustomListViewModel
          return (T) new CustomListViewModel(componentImpl.customListRepositoryProvider.get(), viewModelCImpl.savedStateHandle);

          case 3: // in.iambhvsh.haze.presentation.details.DetailsViewModel
          return (T) new DetailsViewModel(componentImpl.animeRepositoryImpl(), componentImpl.watchLaterRepositoryImpl(), componentImpl.downloadRepositoryImplProvider.get(), componentImpl.streamingRepositoryImplProvider.get(), componentImpl.watchProgressRepositoryImplProvider.get(), componentImpl.customListRepositoryProvider.get(), componentImpl.reminderRepositoryProvider.get(), componentImpl.titleRatingRepositoryProvider.get(), componentImpl.appSettingsStoreProvider.get(), componentImpl.artworkPrefetcherProvider.get(), componentImpl.playbackSessionProvider.get(), componentImpl.titleArtRepositoryProvider.get(), ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule), viewModelCImpl.savedStateHandle);

          case 4: // in.iambhvsh.haze.presentation.downloads.DownloadSubtitlesViewModel
          return (T) new DownloadSubtitlesViewModel(componentImpl.combinedSubtitleRepositoryProvider.get(), componentImpl.savedSubtitleRepositoryProvider.get(), componentImpl.streamingRepositoryImplProvider.get(), ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule));

          case 5: // in.iambhvsh.haze.presentation.downloads.DownloadViewModel
          return (T) new DownloadViewModel(ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule), componentImpl.downloadRepositoryImplProvider.get(), componentImpl.localMediaRepositoryProvider.get(), componentImpl.downloadStorageExporterProvider.get(), componentImpl.downloadStorageProvider.get(), componentImpl.savedSubtitleRepositoryProvider.get(), componentImpl.watchProgressRepositoryImplProvider.get());

          case 6: // in.iambhvsh.haze.presentation.home.HomeViewModel
          return (T) new HomeViewModel(componentImpl.animeRepositoryImpl(), componentImpl.watchProgressRepositoryImplProvider.get(), componentImpl.hiddenTitlesRepositoryProvider.get(), componentImpl.profileRepositoryProvider.get(), componentImpl.titleRatingRepositoryProvider.get(), componentImpl.customListRepositoryProvider.get(), componentImpl.watchLaterRepositoryImpl(), componentImpl.artworkPrefetcherProvider.get(), componentImpl.appSettingsStoreProvider.get(), componentImpl.titleArtRepositoryProvider.get(), ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule));

          case 7: // in.iambhvsh.haze.presentation.marketplace.MarketplaceViewModel
          return (T) new MarketplaceViewModel(componentImpl.extensionRepositoryImplProvider.get(), componentImpl.appSettingsStoreProvider.get(), ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule));

          case 8: // in.iambhvsh.haze.presentation.player.session.MiniPlayerViewModel
          return (T) new MiniPlayerViewModel(componentImpl.playbackSessionProvider.get(), componentImpl.playbackHandoffProvider.get());

          case 9: // in.iambhvsh.haze.presentation.person.PersonViewModel
          return (T) new PersonViewModel(componentImpl.provideTmdbApiProvider.get(), ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule), viewModelCImpl.savedStateHandle);

          case 10: // in.iambhvsh.haze.presentation.player.PlayerViewModel
          return (T) new PlayerViewModel(componentImpl.provideTmdbApiProvider.get(), componentImpl.combinedSubtitleRepositoryProvider.get(), componentImpl.animeRepositoryImpl(), componentImpl.streamingRepositoryImplProvider.get(), componentImpl.downloadRepositoryImplProvider.get(), componentImpl.watchProgressRepositoryImplProvider.get(), componentImpl.watchLaterRepositoryImpl(), componentImpl.customListRepositoryProvider.get(), componentImpl.provideSharedPreferencesProvider.get(), componentImpl.playerPreferencesProvider.get(), componentImpl.provideJsonProvider.get(), componentImpl.playbackSessionProvider.get(), componentImpl.appSettingsStoreProvider.get(), componentImpl.skipTimesRepositoryProvider.get(), componentImpl.subtitleFetcherProvider.get(), componentImpl.savedSubtitleRepositoryProvider.get(), componentImpl.artworkPrefetcherProvider.get(), ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule), componentImpl.streamDataGuardProvider.get(), componentImpl.localMediaRepositoryProvider.get(), componentImpl.streamProbeProvider.get(), componentImpl.deadStreamLinksProvider.get(), componentImpl.playbackHandoffProvider.get());

          case 11: // in.iambhvsh.haze.presentation.profiles.ProfilesViewModel
          return (T) new ProfilesViewModel(componentImpl.profileRepositoryProvider.get(), componentImpl.playbackSessionProvider.get(), componentImpl.appSettingsStoreProvider.get(), componentImpl.profilePhotosProvider.get(), ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule));

          case 12: // in.iambhvsh.haze.presentation.search.SearchViewModel
          return (T) new SearchViewModel(componentImpl.animeRepositoryImpl(), componentImpl.provideSharedPreferencesProvider.get(), componentImpl.provideJsonProvider.get(), componentImpl.appSettingsStoreProvider.get(), ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule));

          case 13: // in.iambhvsh.haze.presentation.settings.SettingsViewModel
          return (T) new SettingsViewModel(ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule), componentImpl.extensionRepositoryImplProvider.get(), componentImpl.appSettingsStoreProvider.get(), componentImpl.provideMedia3DownloadManagerProvider.get(), componentImpl.playbackSessionProvider.get(), componentImpl.watchProgressRepositoryImplProvider.get(), componentImpl.hiddenTitlesRepositoryProvider.get(), componentImpl.libraryBackupProvider.get(), componentImpl.diagnosticsProvider.get(), componentImpl.smartDownloadsProvider.get(), componentImpl.appCachesProvider.get(), componentImpl.streamDataGuardProvider.get(), componentImpl.playerPreferencesProvider.get(), componentImpl.downloadStorageProvider.get(), componentImpl.profileRepositoryProvider.get());

          case 14: // in.iambhvsh.haze.presentation.stats.StatsViewModel
          return (T) new StatsViewModel(componentImpl.watchProgressRepositoryImplProvider.get(), componentImpl.animeRepositoryImpl());

          case 15: // in.iambhvsh.haze.presentation.home.TimeToSpareViewModel
          return (T) new TimeToSpareViewModel(componentImpl.animeRepositoryImpl(), componentImpl.watchProgressRepositoryImplProvider.get(), componentImpl.hiddenTitlesRepositoryProvider.get());

          case 16: // in.iambhvsh.haze.presentation.update.UpdateViewModel
          return (T) new UpdateViewModel(componentImpl.provideGithubApiProvider.get(), ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule));

          case 17: // in.iambhvsh.haze.presentation.watch_history.WatchHistoryViewModel
          return (T) new WatchHistoryViewModel(componentImpl.watchProgressRepositoryImplProvider.get(), ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule));

          case 18: // in.iambhvsh.haze.presentation.watch_later.WatchLaterViewModel
          return (T) new WatchLaterViewModel(componentImpl.watchLaterRepositoryImpl(), componentImpl.watchProgressRepositoryImplProvider.get(), componentImpl.customListRepositoryProvider.get());

          case 19: // in.iambhvsh.haze.presentation.welcome.WelcomeViewModel
          return (T) new WelcomeViewModel(ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule), componentImpl.profileRepositoryProvider.get(), componentImpl.profilePhotosProvider.get(), componentImpl.appSettingsStoreProvider.get());

          default: throw new AssertionError(id);
        }
      }
    }
  }

  private static final class ActivityRetainedCImpl extends HazeApp_HiltComponents.ActivityRetainedC {
    private final ComponentImpl componentImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl = this;

    Provider<ActivityRetainedLifecycle> provideActivityRetainedLifecycleProvider;

    ActivityRetainedCImpl(ComponentImpl componentImpl,
        SavedStateHandleHolder savedStateHandleHolderParam) {
      this.componentImpl = componentImpl;

      initialize(savedStateHandleHolderParam);

    }

    @SuppressWarnings("unchecked")
    private void initialize(final SavedStateHandleHolder savedStateHandleHolderParam) {
      this.provideActivityRetainedLifecycleProvider = DoubleCheck.provider(new SwitchingProvider<ActivityRetainedLifecycle>(componentImpl, activityRetainedCImpl, 0));
    }

    @Override
    public ActivityComponentBuilder activityComponentBuilder() {
      return new ActivityCBuilder(componentImpl, activityRetainedCImpl);
    }

    @Override
    public ActivityRetainedLifecycle getActivityRetainedLifecycle() {
      return provideActivityRetainedLifecycleProvider.get();
    }

    private static final class SwitchingProvider<T> implements Provider<T> {
      private final ComponentImpl componentImpl;

      private final ActivityRetainedCImpl activityRetainedCImpl;

      private final int id;

      SwitchingProvider(ComponentImpl componentImpl, ActivityRetainedCImpl activityRetainedCImpl,
          int id) {
        this.componentImpl = componentImpl;
        this.activityRetainedCImpl = activityRetainedCImpl;
        this.id = id;
      }

      @Override
      @SuppressWarnings("unchecked")
      public T get() {
        switch (id) {
          case 0: // dagger.hilt.android.ActivityRetainedLifecycle
          return (T) ActivityRetainedComponentManager_LifecycleModule_ProvideActivityRetainedLifecycleFactory.provideActivityRetainedLifecycle();

          default: throw new AssertionError(id);
        }
      }
    }
  }

  private static final class ServiceCImpl extends HazeApp_HiltComponents.ServiceC {
    private final ComponentImpl componentImpl;

    private final ServiceCImpl serviceCImpl = this;

    ServiceCImpl(ComponentImpl componentImpl, Service serviceParam) {
      this.componentImpl = componentImpl;


    }

    @Override
    public void injectHlsDownloadService(HlsDownloadService hlsDownloadService) {
      injectHlsDownloadService2(hlsDownloadService);
    }

    @Override
    public void injectPlaybackService(PlaybackService playbackService) {
      injectPlaybackService2(playbackService);
    }

    @CanIgnoreReturnValue
    private HlsDownloadService injectHlsDownloadService2(HlsDownloadService instance) {
      HlsDownloadService_MembersInjector.injectMedia3DownloadManager(instance, componentImpl.provideMedia3DownloadManagerProvider.get());
      HlsDownloadService_MembersInjector.injectNotificationHelper(instance, componentImpl.provideDownloadNotificationHelperProvider.get());
      HlsDownloadService_MembersInjector.injectBackgroundGate(instance, componentImpl.downloadBackgroundGateProvider.get());
      return instance;
    }

    @CanIgnoreReturnValue
    private PlaybackService injectPlaybackService2(PlaybackService instance2) {
      PlaybackService_MembersInjector.injectPlaybackSession(instance2, componentImpl.playbackSessionProvider.get());
      return instance2;
    }
  }

  private static final class ComponentImpl extends HazeApp_HiltComponents.SingletonC {
    private final ApplicationContextModule applicationContextModule;

    private final ComponentImpl componentImpl = this;

    Provider<SharedPreferences> provideSharedPreferencesProvider;

    Provider<AppSettingsStore> appSettingsStoreProvider;

    Provider<AppDns> appDnsProvider;

    Provider<AppDatabase> provideAppDatabaseProvider;

    Provider<WatchProgressRepositoryImpl> watchProgressRepositoryImplProvider;

    Provider<DatabaseProvider> provideDatabaseProvider;

    Provider<DownloadStorage> downloadStorageProvider;

    Provider<Cache> provideDownloadCacheProvider;

    Provider<Json> provideJsonProvider;

    Provider<DownloadRequestHeaderStore> downloadRequestHeaderStoreProvider;

    Provider<DataSource.Factory> provideDataSourceFactoryProvider;

    Provider<Executor> provideDownloadExecutorProvider;

    Provider<DownloadManager> provideMedia3DownloadManagerProvider;

    Provider<OkHttpClient> provideStreamingOkHttpClientProvider;

    Provider<ExtensionIndexParser> extensionIndexParserProvider;

    Provider<ExtensionRepoClient> extensionRepoClientProvider;

    Provider<ExtensionCacheStore> extensionCacheStoreProvider;

    Provider<ExtensionStateStore> extensionStateStoreProvider;

    Provider<BundledExtensionCatalog> bundledExtensionCatalogProvider;

    Provider<ExtensionRepositoryImpl> extensionRepositoryImplProvider;

    Provider<VidkingDirectApi> vidkingDirectApiProvider;

    Provider<HosterExtractors> hosterExtractorsProvider;

    Provider<WebEmbedResolver> webEmbedResolverProvider;

    Provider<Interceptor> provideAuthInterceptorProvider;

    Provider<okhttp3.Cache> provideMetadataCacheProvider;

    Provider<OkHttpClient> provideOkHttpClientProvider;

    Provider<Retrofit> provideTmdbRetrofitProvider;

    Provider<TmdbApi> provideTmdbApiProvider;

    Provider<AnimeEpisodeMapper> animeEpisodeMapperProvider;

    Provider<MegaplayExtractor> megaplayExtractorProvider;

    Provider<CloudflareClearance> cloudflareClearanceProvider;

    Provider<ExtensionProviderRegistry> extensionProviderRegistryProvider;

    Provider<IdMappingService> idMappingServiceProvider;

    Provider<ResolvedStreamCache> resolvedStreamCacheProvider;

    Provider<StreamDataGuard> streamDataGuardProvider;

    Provider<StreamingRepositoryImpl> streamingRepositoryImplProvider;

    Provider<SubtitleFetcher> subtitleFetcherProvider;

    Provider<SavedSubtitleRepository> savedSubtitleRepositoryProvider;

    Provider<OpenSubtitlesRepository> openSubtitlesRepositoryProvider;

    Provider<SubSourceRepository> subSourceRepositoryProvider;

    Provider<AddonSubtitleRepository> addonSubtitleRepositoryProvider;

    Provider<CombinedSubtitleRepository> combinedSubtitleRepositoryProvider;

    Provider<DownloadSubtitleSaver> downloadSubtitleSaverProvider;

    Provider<DownloadStorageExporter> downloadStorageExporterProvider;

    Provider<DownloadRepositoryImpl> downloadRepositoryImplProvider;

    Provider<TmdbApi> provideFreshTmdbApiProvider;

    Provider<ProfilePhotos> profilePhotosProvider;

    Provider<ProfileRepository> profileRepositoryProvider;

    Provider<KidsContentFilter> kidsContentFilterProvider;

    Provider<SmartDownloads> smartDownloadsProvider;

    Provider<WatchedDownloadCleaner> watchedDownloadCleanerProvider;

    Provider<ContinueWatchingWidgetUpdater> continueWatchingWidgetUpdaterProvider;

    Provider<ReminderRepository> reminderRepositoryProvider;

    Provider<EpisodeNotifier> episodeNotifierProvider;

    Provider<CastMediaProxy> castMediaProxyProvider;

    Provider<Cache> providePlaybackBufferProvider;

    Provider<StreamCache> streamCacheProvider;

    Provider<DeviceDecoders> deviceDecodersProvider;

    Provider<PlaybackSession> playbackSessionProvider;

    Provider<NetworkMonitor> networkMonitorProvider;

    Provider<UpcomingRepository> upcomingRepositoryProvider;

    Provider<CustomListRepository> customListRepositoryProvider;

    Provider<TitleRatingRepository> titleRatingRepositoryProvider;

    Provider<ArtworkPrefetcher> artworkPrefetcherProvider;

    Provider<TitleArtRepository> titleArtRepositoryProvider;

    Provider<LocalMediaRepository> localMediaRepositoryProvider;

    Provider<HiddenTitlesRepository> hiddenTitlesRepositoryProvider;

    Provider<StreamProbe> streamProbeProvider;

    Provider<DeadStreamLinks> deadStreamLinksProvider;

    Provider<PlaybackHandoff> playbackHandoffProvider;

    Provider<PlayerPreferences> playerPreferencesProvider;

    Provider<SkipTimesRepository> skipTimesRepositoryProvider;

    Provider<LibraryBackup> libraryBackupProvider;

    Provider<Diagnostics> diagnosticsProvider;

    Provider<AppCaches> appCachesProvider;

    Provider<GithubApi> provideGithubApiProvider;

    Provider<DownloadNotificationHelper> provideDownloadNotificationHelperProvider;

    Provider<DownloadBackgroundGate> downloadBackgroundGateProvider;

    ComponentImpl(ApplicationContextModule applicationContextModuleParam) {
      this.applicationContextModule = applicationContextModuleParam;
      initialize(applicationContextModuleParam);
      initialize2(applicationContextModuleParam);
      initialize3(applicationContextModuleParam);
      initialize4(applicationContextModuleParam);

    }

    WatchProgressDao watchProgressDao() {
      return DatabaseModule_ProvideWatchProgressDaoFactory.provideWatchProgressDao(provideAppDatabaseProvider.get());
    }

    DownloadDao downloadDao() {
      return DatabaseModule_ProvideDownloadDaoFactory.provideDownloadDao(provideAppDatabaseProvider.get());
    }

    IdMappingDao idMappingDao() {
      return DatabaseModule_ProvideIdMappingDaoFactory.provideIdMappingDao(provideAppDatabaseProvider.get());
    }

    ProfileDao profileDao() {
      return DatabaseModule_ProvideProfileDaoFactory.provideProfileDao(provideAppDatabaseProvider.get());
    }

    AnimeRepositoryImpl animeRepositoryImpl() {
      return new AnimeRepositoryImpl(provideTmdbApiProvider.get(), provideFreshTmdbApiProvider.get(), provideSharedPreferencesProvider.get(), provideJsonProvider.get(), kidsContentFilterProvider.get(), appSettingsStoreProvider.get());
    }

    WatchLaterDao watchLaterDao() {
      return DatabaseModule_ProvideWatchLaterDaoFactory.provideWatchLaterDao(provideAppDatabaseProvider.get());
    }

    WatchLaterRepositoryImpl watchLaterRepositoryImpl() {
      return new WatchLaterRepositoryImpl(watchLaterDao(), appSettingsStoreProvider.get());
    }

    ReminderDao reminderDao() {
      return DatabaseModule_ProvideReminderDaoFactory.provideReminderDao(provideAppDatabaseProvider.get());
    }

    CustomListDao customListDao() {
      return DatabaseModule_ProvideCustomListDaoFactory.provideCustomListDao(provideAppDatabaseProvider.get());
    }

    TitleRatingDao titleRatingDao() {
      return DatabaseModule_ProvideTitleRatingDaoFactory.provideTitleRatingDao(provideAppDatabaseProvider.get());
    }

    LocalMediaDao localMediaDao() {
      return DatabaseModule_ProvideLocalMediaDaoFactory.provideLocalMediaDao(provideAppDatabaseProvider.get());
    }

    HiddenTitleDao hiddenTitleDao() {
      return DatabaseModule_ProvideHiddenTitleDaoFactory.provideHiddenTitleDao(provideAppDatabaseProvider.get());
    }

    @SuppressWarnings("unchecked")
    private void initialize(final ApplicationContextModule applicationContextModuleParam) {
      this.provideSharedPreferencesProvider = DoubleCheck.provider(new SwitchingProvider<SharedPreferences>(componentImpl, 2));
      this.appSettingsStoreProvider = DoubleCheck.provider(new SwitchingProvider<AppSettingsStore>(componentImpl, 1));
      this.appDnsProvider = DoubleCheck.provider(new SwitchingProvider<AppDns>(componentImpl, 0));
      this.provideAppDatabaseProvider = DoubleCheck.provider(new SwitchingProvider<AppDatabase>(componentImpl, 5));
      this.watchProgressRepositoryImplProvider = DoubleCheck.provider(new SwitchingProvider<WatchProgressRepositoryImpl>(componentImpl, 4));
      this.provideDatabaseProvider = DoubleCheck.provider(new SwitchingProvider<DatabaseProvider>(componentImpl, 8));
      this.downloadStorageProvider = DoubleCheck.provider(new SwitchingProvider<DownloadStorage>(componentImpl, 10));
      this.provideDownloadCacheProvider = DoubleCheck.provider(new SwitchingProvider<Cache>(componentImpl, 9));
      this.provideJsonProvider = DoubleCheck.provider(new SwitchingProvider<Json>(componentImpl, 13));
      this.downloadRequestHeaderStoreProvider = DoubleCheck.provider(new SwitchingProvider<DownloadRequestHeaderStore>(componentImpl, 12));
      this.provideDataSourceFactoryProvider = DoubleCheck.provider(new SwitchingProvider<DataSource.Factory>(componentImpl, 11));
      this.provideDownloadExecutorProvider = DoubleCheck.provider(new SwitchingProvider<Executor>(componentImpl, 14));
      this.provideMedia3DownloadManagerProvider = DoubleCheck.provider(new SwitchingProvider<DownloadManager>(componentImpl, 7));
      this.provideStreamingOkHttpClientProvider = DoubleCheck.provider(new SwitchingProvider<OkHttpClient>(componentImpl, 19));
      this.extensionIndexParserProvider = DoubleCheck.provider(new SwitchingProvider<ExtensionIndexParser>(componentImpl, 20));
      this.extensionRepoClientProvider = DoubleCheck.provider(new SwitchingProvider<ExtensionRepoClient>(componentImpl, 18));
      this.extensionCacheStoreProvider = DoubleCheck.provider(new SwitchingProvider<ExtensionCacheStore>(componentImpl, 21));
      this.extensionStateStoreProvider = DoubleCheck.provider(new SwitchingProvider<ExtensionStateStore>(componentImpl, 22));
      this.bundledExtensionCatalogProvider = DoubleCheck.provider(new SwitchingProvider<BundledExtensionCatalog>(componentImpl, 23));
      this.extensionRepositoryImplProvider = DoubleCheck.provider(new SwitchingProvider<ExtensionRepositoryImpl>(componentImpl, 17));
      this.vidkingDirectApiProvider = DoubleCheck.provider(new SwitchingProvider<VidkingDirectApi>(componentImpl, 24));
      this.hosterExtractorsProvider = DoubleCheck.provider(new SwitchingProvider<HosterExtractors>(componentImpl, 26));
      this.webEmbedResolverProvider = DoubleCheck.provider(new SwitchingProvider<WebEmbedResolver>(componentImpl, 25));
      this.provideAuthInterceptorProvider = DoubleCheck.provider(new SwitchingProvider<Interceptor>(componentImpl, 31));
      this.provideMetadataCacheProvider = DoubleCheck.provider(new SwitchingProvider<okhttp3.Cache>(componentImpl, 32));
    }

    @SuppressWarnings("unchecked")
    private void initialize2(final ApplicationContextModule applicationContextModuleParam) {
      this.provideOkHttpClientProvider = DoubleCheck.provider(new SwitchingProvider<OkHttpClient>(componentImpl, 30));
      this.provideTmdbRetrofitProvider = DoubleCheck.provider(new SwitchingProvider<Retrofit>(componentImpl, 29));
      this.provideTmdbApiProvider = DoubleCheck.provider(new SwitchingProvider<TmdbApi>(componentImpl, 28));
      this.animeEpisodeMapperProvider = DoubleCheck.provider(new SwitchingProvider<AnimeEpisodeMapper>(componentImpl, 27));
      this.megaplayExtractorProvider = DoubleCheck.provider(new SwitchingProvider<MegaplayExtractor>(componentImpl, 33));
      this.cloudflareClearanceProvider = DoubleCheck.provider(new SwitchingProvider<CloudflareClearance>(componentImpl, 34));
      this.extensionProviderRegistryProvider = DoubleCheck.provider(new SwitchingProvider<ExtensionProviderRegistry>(componentImpl, 16));
      this.idMappingServiceProvider = DoubleCheck.provider(new SwitchingProvider<IdMappingService>(componentImpl, 35));
      this.resolvedStreamCacheProvider = DoubleCheck.provider(new SwitchingProvider<ResolvedStreamCache>(componentImpl, 36));
      this.streamDataGuardProvider = DoubleCheck.provider(new SwitchingProvider<StreamDataGuard>(componentImpl, 37));
      this.streamingRepositoryImplProvider = DoubleCheck.provider(new SwitchingProvider<StreamingRepositoryImpl>(componentImpl, 15));
      this.subtitleFetcherProvider = DoubleCheck.provider(new SwitchingProvider<SubtitleFetcher>(componentImpl, 39));
      this.savedSubtitleRepositoryProvider = DoubleCheck.provider(new SwitchingProvider<SavedSubtitleRepository>(componentImpl, 38));
      this.openSubtitlesRepositoryProvider = DoubleCheck.provider(new SwitchingProvider<OpenSubtitlesRepository>(componentImpl, 42));
      this.subSourceRepositoryProvider = DoubleCheck.provider(new SwitchingProvider<SubSourceRepository>(componentImpl, 43));
      this.addonSubtitleRepositoryProvider = DoubleCheck.provider(new SwitchingProvider<AddonSubtitleRepository>(componentImpl, 44));
      this.combinedSubtitleRepositoryProvider = DoubleCheck.provider(new SwitchingProvider<CombinedSubtitleRepository>(componentImpl, 41));
      this.downloadSubtitleSaverProvider = DoubleCheck.provider(new SwitchingProvider<DownloadSubtitleSaver>(componentImpl, 40));
      this.downloadStorageExporterProvider = DoubleCheck.provider(new SwitchingProvider<DownloadStorageExporter>(componentImpl, 45));
      this.downloadRepositoryImplProvider = DoubleCheck.provider(new SwitchingProvider<DownloadRepositoryImpl>(componentImpl, 6));
      this.provideFreshTmdbApiProvider = DoubleCheck.provider(new SwitchingProvider<TmdbApi>(componentImpl, 46));
      this.profilePhotosProvider = DoubleCheck.provider(new SwitchingProvider<ProfilePhotos>(componentImpl, 49));
      this.profileRepositoryProvider = DoubleCheck.provider(new SwitchingProvider<ProfileRepository>(componentImpl, 48));
      this.kidsContentFilterProvider = DoubleCheck.provider(new SwitchingProvider<KidsContentFilter>(componentImpl, 47));
      this.smartDownloadsProvider = DoubleCheck.provider(new SwitchingProvider<SmartDownloads>(componentImpl, 3));
    }

    @SuppressWarnings("unchecked")
    private void initialize3(final ApplicationContextModule applicationContextModuleParam) {
      this.watchedDownloadCleanerProvider = DoubleCheck.provider(new SwitchingProvider<WatchedDownloadCleaner>(componentImpl, 50));
      this.continueWatchingWidgetUpdaterProvider = DoubleCheck.provider(new SwitchingProvider<ContinueWatchingWidgetUpdater>(componentImpl, 51));
      this.reminderRepositoryProvider = DoubleCheck.provider(new SwitchingProvider<ReminderRepository>(componentImpl, 53));
      this.episodeNotifierProvider = DoubleCheck.provider(new SwitchingProvider<EpisodeNotifier>(componentImpl, 52));
      this.castMediaProxyProvider = DoubleCheck.provider(new SwitchingProvider<CastMediaProxy>(componentImpl, 55));
      this.providePlaybackBufferProvider = DoubleCheck.provider(new SwitchingProvider<Cache>(componentImpl, 57));
      this.streamCacheProvider = DoubleCheck.provider(new SwitchingProvider<StreamCache>(componentImpl, 56));
      this.deviceDecodersProvider = DoubleCheck.provider(new SwitchingProvider<DeviceDecoders>(componentImpl, 58));
      this.playbackSessionProvider = DoubleCheck.provider(new SwitchingProvider<PlaybackSession>(componentImpl, 54));
      this.networkMonitorProvider = DoubleCheck.provider(new SwitchingProvider<NetworkMonitor>(componentImpl, 59));
      this.upcomingRepositoryProvider = DoubleCheck.provider(new SwitchingProvider<UpcomingRepository>(componentImpl, 60));
      this.customListRepositoryProvider = DoubleCheck.provider(new SwitchingProvider<CustomListRepository>(componentImpl, 61));
      this.titleRatingRepositoryProvider = DoubleCheck.provider(new SwitchingProvider<TitleRatingRepository>(componentImpl, 62));
      this.artworkPrefetcherProvider = DoubleCheck.provider(new SwitchingProvider<ArtworkPrefetcher>(componentImpl, 63));
      this.titleArtRepositoryProvider = DoubleCheck.provider(new SwitchingProvider<TitleArtRepository>(componentImpl, 64));
      this.localMediaRepositoryProvider = DoubleCheck.provider(new SwitchingProvider<LocalMediaRepository>(componentImpl, 65));
      this.hiddenTitlesRepositoryProvider = DoubleCheck.provider(new SwitchingProvider<HiddenTitlesRepository>(componentImpl, 66));
      this.streamProbeProvider = DoubleCheck.provider(new SwitchingProvider<StreamProbe>(componentImpl, 68));
      this.deadStreamLinksProvider = DoubleCheck.provider(new SwitchingProvider<DeadStreamLinks>(componentImpl, 69));
      this.playbackHandoffProvider = DoubleCheck.provider(new SwitchingProvider<PlaybackHandoff>(componentImpl, 67));
      this.playerPreferencesProvider = DoubleCheck.provider(new SwitchingProvider<PlayerPreferences>(componentImpl, 70));
      this.skipTimesRepositoryProvider = DoubleCheck.provider(new SwitchingProvider<SkipTimesRepository>(componentImpl, 71));
      this.libraryBackupProvider = DoubleCheck.provider(new SwitchingProvider<LibraryBackup>(componentImpl, 72));
      this.diagnosticsProvider = DoubleCheck.provider(new SwitchingProvider<Diagnostics>(componentImpl, 73));
      this.appCachesProvider = DoubleCheck.provider(new SwitchingProvider<AppCaches>(componentImpl, 74));
    }

    @SuppressWarnings("unchecked")
    private void initialize4(final ApplicationContextModule applicationContextModuleParam) {
      this.provideGithubApiProvider = DoubleCheck.provider(new SwitchingProvider<GithubApi>(componentImpl, 75));
      this.provideDownloadNotificationHelperProvider = DoubleCheck.provider(new SwitchingProvider<DownloadNotificationHelper>(componentImpl, 76));
      this.downloadBackgroundGateProvider = DoubleCheck.provider(new SwitchingProvider<DownloadBackgroundGate>(componentImpl, 77));
    }

    @Override
    public Set<Boolean> getDisableFragmentGetContextFix() {
      return ImmutableSet.<Boolean>of();
    }

    @Override
    public ActivityRetainedComponentBuilder retainedComponentBuilder() {
      return new ActivityRetainedCBuilder(componentImpl);
    }

    @Override
    public ServiceComponentBuilder serviceComponentBuilder() {
      return new ServiceCBuilder(componentImpl);
    }

    @Override
    public void injectHazeApp(HazeApp hazeApp) {
      injectHazeApp2(hazeApp);
    }

    @Override
    public void injectBootReceiver(BootReceiver bootReceiver) {
      injectBootReceiver2(bootReceiver);
    }

    @Override
    public void injectEpisodeCheckReceiver(EpisodeCheckReceiver episodeCheckReceiver) {
      injectEpisodeCheckReceiver2(episodeCheckReceiver);
    }

    @Override
    public void injectContinueWatchingWidget(ContinueWatchingWidget continueWatchingWidget) {
      injectContinueWatchingWidget2(continueWatchingWidget);
    }

    @CanIgnoreReturnValue
    private HazeApp injectHazeApp2(HazeApp instance) {
      HazeApp_MembersInjector.injectAppDns(instance, appDnsProvider.get());
      HazeApp_MembersInjector.injectAppSettingsStore(instance, appSettingsStoreProvider.get());
      HazeApp_MembersInjector.injectSmartDownloads(instance, smartDownloadsProvider.get());
      HazeApp_MembersInjector.injectWatchedDownloadCleaner(instance, watchedDownloadCleanerProvider.get());
      HazeApp_MembersInjector.injectContinueWatchingWidget(instance, continueWatchingWidgetUpdaterProvider.get());
      return instance;
    }

    @CanIgnoreReturnValue
    private BootReceiver injectBootReceiver2(BootReceiver instance2) {
      BootReceiver_MembersInjector.injectSettings(instance2, appSettingsStoreProvider.get());
      return instance2;
    }

    @CanIgnoreReturnValue
    private EpisodeCheckReceiver injectEpisodeCheckReceiver2(EpisodeCheckReceiver instance3) {
      EpisodeCheckReceiver_MembersInjector.injectNotifier(instance3, episodeNotifierProvider.get());
      return instance3;
    }

    @CanIgnoreReturnValue
    private ContinueWatchingWidget injectContinueWatchingWidget2(ContinueWatchingWidget instance4) {
      ContinueWatchingWidget_MembersInjector.injectUpdater(instance4, continueWatchingWidgetUpdaterProvider.get());
      return instance4;
    }

    private static final class SwitchingProvider<T> implements Provider<T> {
      private final ComponentImpl componentImpl;

      private final int id;

      SwitchingProvider(ComponentImpl componentImpl, int id) {
        this.componentImpl = componentImpl;
        this.id = id;
      }

      @Override
      @SuppressWarnings("unchecked")
      public T get() {
        switch (id) {
          case 0: // in.iambhvsh.haze.data.settings.AppDns
          return (T) new AppDns(componentImpl.appSettingsStoreProvider.get());

          case 1: // in.iambhvsh.haze.data.settings.AppSettingsStore
          return (T) new AppSettingsStore(componentImpl.provideSharedPreferencesProvider.get());

          case 2: // android.content.SharedPreferences
          return (T) AppModule_ProvideSharedPreferencesFactory.provideSharedPreferences(ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule));

          case 3: // in.iambhvsh.haze.data.downloads.SmartDownloads
          return (T) new SmartDownloads(componentImpl.appSettingsStoreProvider.get(), componentImpl.watchProgressRepositoryImplProvider.get(), componentImpl.downloadRepositoryImplProvider.get(), componentImpl.animeRepositoryImpl(), ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule));

          case 4: // in.iambhvsh.haze.data.repository.WatchProgressRepositoryImpl
          return (T) new WatchProgressRepositoryImpl(componentImpl.watchProgressDao(), componentImpl.appSettingsStoreProvider.get());

          case 5: // in.iambhvsh.haze.data.local.AppDatabase
          return (T) DatabaseModule_ProvideAppDatabaseFactory.provideAppDatabase(ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule));

          case 6: // in.iambhvsh.haze.data.repository.DownloadRepositoryImpl
          return (T) new DownloadRepositoryImpl(ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule), componentImpl.downloadDao(), componentImpl.provideMedia3DownloadManagerProvider.get(), componentImpl.downloadRequestHeaderStoreProvider.get(), componentImpl.streamingRepositoryImplProvider.get(), componentImpl.provideStreamingOkHttpClientProvider.get(), componentImpl.provideJsonProvider.get(), componentImpl.appSettingsStoreProvider.get(), componentImpl.savedSubtitleRepositoryProvider.get(), componentImpl.downloadSubtitleSaverProvider.get(), componentImpl.downloadStorageExporterProvider.get());

          case 7: // androidx.media3.exoplayer.offline.DownloadManager
          return (T) DownloadModule_ProvideMedia3DownloadManagerFactory.provideMedia3DownloadManager(ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule), componentImpl.provideDatabaseProvider.get(), componentImpl.provideDownloadCacheProvider.get(), componentImpl.provideDataSourceFactoryProvider.get(), componentImpl.provideDownloadExecutorProvider.get(), componentImpl.appSettingsStoreProvider.get());

          case 8: // androidx.media3.database.DatabaseProvider
          return (T) DownloadModule_ProvideDatabaseProviderFactory.provideDatabaseProvider(ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule));

          case 9: // androidx.media3.datasource.cache.Cache
          return (T) DownloadModule_ProvideDownloadCacheFactory.provideDownloadCache(componentImpl.downloadStorageProvider.get(), componentImpl.provideDatabaseProvider.get());

          case 10: // in.iambhvsh.haze.data.downloads.DownloadStorage
          return (T) new DownloadStorage(ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule), componentImpl.provideSharedPreferencesProvider.get());

          case 11: // androidx.media3.datasource.DataSource.Factory
          return (T) DownloadModule_ProvideDataSourceFactoryFactory.provideDataSourceFactory(componentImpl.downloadRequestHeaderStoreProvider.get());

          case 12: // in.iambhvsh.haze.data.streaming.DownloadRequestHeaderStore
          return (T) new DownloadRequestHeaderStore(componentImpl.provideSharedPreferencesProvider.get(), componentImpl.provideJsonProvider.get());

          case 13: // kotlinx.serialization.json.Json
          return (T) NetworkModule_ProvideJsonFactory.provideJson();

          case 14: // java.util.concurrent.Executor
          return (T) DownloadModule_ProvideDownloadExecutorFactory.provideDownloadExecutor();

          case 15: // in.iambhvsh.haze.data.streaming.StreamingRepositoryImpl
          return (T) new StreamingRepositoryImpl(componentImpl.extensionProviderRegistryProvider.get(), componentImpl.idMappingServiceProvider.get(), componentImpl.provideStreamingOkHttpClientProvider.get(), componentImpl.provideSharedPreferencesProvider.get(), componentImpl.appSettingsStoreProvider.get(), componentImpl.resolvedStreamCacheProvider.get(), componentImpl.streamDataGuardProvider.get());

          case 16: // in.iambhvsh.haze.data.streaming.ExtensionProviderRegistry
          return (T) new ExtensionProviderRegistry(componentImpl.extensionRepositoryImplProvider.get(), componentImpl.vidkingDirectApiProvider.get(), componentImpl.webEmbedResolverProvider.get(), componentImpl.animeEpisodeMapperProvider.get(), componentImpl.megaplayExtractorProvider.get(), componentImpl.cloudflareClearanceProvider.get(), componentImpl.hosterExtractorsProvider.get(), componentImpl.provideStreamingOkHttpClientProvider.get(), componentImpl.provideJsonProvider.get());

          case 17: // in.iambhvsh.haze.data.extensions.ExtensionRepositoryImpl
          return (T) new ExtensionRepositoryImpl(componentImpl.extensionRepoClientProvider.get(), componentImpl.extensionIndexParserProvider.get(), componentImpl.extensionCacheStoreProvider.get(), componentImpl.extensionStateStoreProvider.get(), componentImpl.bundledExtensionCatalogProvider.get(), ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule));

          case 18: // in.iambhvsh.haze.data.extensions.ExtensionRepoClient
          return (T) new ExtensionRepoClient(componentImpl.provideStreamingOkHttpClientProvider.get(), componentImpl.extensionIndexParserProvider.get(), ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule));

          case 19: // @javax.inject.Named("StreamingClient") okhttp3.OkHttpClient
          return (T) NetworkModule_ProvideStreamingOkHttpClientFactory.provideStreamingOkHttpClient(componentImpl.appDnsProvider.get());

          case 20: // in.iambhvsh.haze.data.extensions.ExtensionIndexParser
          return (T) new ExtensionIndexParser();

          case 21: // in.iambhvsh.haze.data.extensions.ExtensionCacheStore
          return (T) new ExtensionCacheStore(ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule), componentImpl.extensionIndexParserProvider.get());

          case 22: // in.iambhvsh.haze.data.extensions.ExtensionStateStore
          return (T) new ExtensionStateStore(componentImpl.provideSharedPreferencesProvider.get());

          case 23: // in.iambhvsh.haze.data.extensions.BundledExtensionCatalog
          return (T) new BundledExtensionCatalog(ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule), componentImpl.extensionIndexParserProvider.get());

          case 24: // in.iambhvsh.haze.data.streaming.providers.VidkingDirectApi
          return (T) new VidkingDirectApi(componentImpl.provideStreamingOkHttpClientProvider.get(), componentImpl.provideJsonProvider.get());

          case 25: // in.iambhvsh.haze.data.streaming.providers.WebEmbedResolver
          return (T) new WebEmbedResolver(ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule), componentImpl.provideJsonProvider.get(), componentImpl.hosterExtractorsProvider.get(), componentImpl.provideStreamingOkHttpClientProvider.get());

          case 26: // in.iambhvsh.haze.data.streaming.hosters.HosterExtractors
          return (T) new HosterExtractors(componentImpl.provideStreamingOkHttpClientProvider.get(), componentImpl.provideJsonProvider.get());

          case 27: // in.iambhvsh.haze.data.streaming.anime.AnimeEpisodeMapper
          return (T) new AnimeEpisodeMapper(componentImpl.provideStreamingOkHttpClientProvider.get(), componentImpl.provideTmdbApiProvider.get(), componentImpl.provideJsonProvider.get());

          case 28: // in.iambhvsh.haze.data.remote.TmdbApi
          return (T) NetworkModule_ProvideTmdbApiFactory.provideTmdbApi(componentImpl.provideTmdbRetrofitProvider.get());

          case 29: // @javax.inject.Named("Tmdb") retrofit2.Retrofit
          return (T) NetworkModule_ProvideTmdbRetrofitFactory.provideTmdbRetrofit(componentImpl.provideOkHttpClientProvider.get(), componentImpl.provideJsonProvider.get());

          case 30: // okhttp3.OkHttpClient
          return (T) NetworkModule_ProvideOkHttpClientFactory.provideOkHttpClient(componentImpl.provideAuthInterceptorProvider.get(), componentImpl.appDnsProvider.get(), componentImpl.provideMetadataCacheProvider.get());

          case 31: // okhttp3.Interceptor
          return (T) NetworkModule_ProvideAuthInterceptorFactory.provideAuthInterceptor();

          case 32: // okhttp3.Cache
          return (T) NetworkModule_ProvideMetadataCacheFactory.provideMetadataCache(ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule), componentImpl.appSettingsStoreProvider.get());

          case 33: // in.iambhvsh.haze.data.streaming.anime.MegaplayExtractor
          return (T) new MegaplayExtractor(componentImpl.provideStreamingOkHttpClientProvider.get(), componentImpl.provideJsonProvider.get());

          case 34: // in.iambhvsh.haze.data.streaming.anime.CloudflareClearance
          return (T) new CloudflareClearance(ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule), componentImpl.provideStreamingOkHttpClientProvider.get());

          case 35: // in.iambhvsh.haze.data.streaming.IdMappingService
          return (T) new IdMappingService(componentImpl.provideTmdbApiProvider.get(), componentImpl.idMappingDao());

          case 36: // in.iambhvsh.haze.data.streaming.ResolvedStreamCache
          return (T) new ResolvedStreamCache();

          case 37: // in.iambhvsh.haze.data.playback.StreamDataGuard
          return (T) new StreamDataGuard(ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule));

          case 38: // in.iambhvsh.haze.data.subtitles.SavedSubtitleRepository
          return (T) new SavedSubtitleRepository(ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule), componentImpl.subtitleFetcherProvider.get(), componentImpl.provideJsonProvider.get());

          case 39: // in.iambhvsh.haze.data.subtitles.SubtitleFetcher
          return (T) new SubtitleFetcher(ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule), componentImpl.provideStreamingOkHttpClientProvider.get());

          case 40: // in.iambhvsh.haze.data.subtitles.DownloadSubtitleSaver
          return (T) new DownloadSubtitleSaver(componentImpl.savedSubtitleRepositoryProvider.get(), componentImpl.combinedSubtitleRepositoryProvider.get(), componentImpl.appSettingsStoreProvider.get(), componentImpl.downloadDao());

          case 41: // in.iambhvsh.haze.data.repository.CombinedSubtitleRepository
          return (T) new CombinedSubtitleRepository(componentImpl.openSubtitlesRepositoryProvider.get(), componentImpl.subSourceRepositoryProvider.get(), componentImpl.addonSubtitleRepositoryProvider.get());

          case 42: // in.iambhvsh.haze.data.repository.OpenSubtitlesRepository
          return (T) new OpenSubtitlesRepository(componentImpl.idMappingServiceProvider.get(), componentImpl.provideStreamingOkHttpClientProvider.get(), componentImpl.provideJsonProvider.get());

          case 43: // in.iambhvsh.haze.data.repository.SubSourceRepository
          return (T) new SubSourceRepository(componentImpl.idMappingServiceProvider.get(), componentImpl.provideStreamingOkHttpClientProvider.get(), componentImpl.provideJsonProvider.get());

          case 44: // in.iambhvsh.haze.data.repository.AddonSubtitleRepository
          return (T) new AddonSubtitleRepository(componentImpl.extensionRepositoryImplProvider.get(), componentImpl.idMappingServiceProvider.get(), componentImpl.provideStreamingOkHttpClientProvider.get(), componentImpl.provideJsonProvider.get());

          case 45: // in.iambhvsh.haze.data.downloads.DownloadStorageExporter
          return (T) new DownloadStorageExporter(ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule), componentImpl.provideDownloadCacheProvider.get(), componentImpl.provideJsonProvider.get(), componentImpl.savedSubtitleRepositoryProvider.get());

          case 46: // @javax.inject.Named("TmdbFresh") in.iambhvsh.haze.data.remote.TmdbApi
          return (T) NetworkModule_ProvideFreshTmdbApiFactory.provideFreshTmdbApi(componentImpl.provideTmdbRetrofitProvider.get(), componentImpl.provideOkHttpClientProvider.get());

          case 47: // in.iambhvsh.haze.data.repository.KidsContentFilter
          return (T) new KidsContentFilter(componentImpl.provideTmdbApiProvider.get(), componentImpl.profileRepositoryProvider.get());

          case 48: // in.iambhvsh.haze.data.repository.ProfileRepository
          return (T) new ProfileRepository(componentImpl.profileDao(), componentImpl.appSettingsStoreProvider.get(), componentImpl.profilePhotosProvider.get());

          case 49: // in.iambhvsh.haze.data.images.ProfilePhotos
          return (T) new ProfilePhotos(ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule));

          case 50: // in.iambhvsh.haze.data.downloads.WatchedDownloadCleaner
          return (T) new WatchedDownloadCleaner(componentImpl.appSettingsStoreProvider.get(), componentImpl.watchProgressRepositoryImplProvider.get(), componentImpl.downloadRepositoryImplProvider.get());

          case 51: // in.iambhvsh.haze.presentation.widget.ContinueWatchingWidgetUpdater
          return (T) new ContinueWatchingWidgetUpdater(ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule), componentImpl.watchProgressDao(), componentImpl.profileRepositoryProvider.get());

          case 52: // in.iambhvsh.haze.data.notifications.EpisodeNotifier
          return (T) new EpisodeNotifier(ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule), componentImpl.animeRepositoryImpl(), componentImpl.watchLaterRepositoryImpl(), componentImpl.watchProgressRepositoryImplProvider.get(), componentImpl.appSettingsStoreProvider.get(), componentImpl.reminderRepositoryProvider.get(), componentImpl.provideSharedPreferencesProvider.get());

          case 53: // in.iambhvsh.haze.data.repository.ReminderRepository
          return (T) new ReminderRepository(componentImpl.reminderDao(), componentImpl.appSettingsStoreProvider.get());

          case 54: // in.iambhvsh.haze.presentation.player.session.PlaybackSession
          return (T) new PlaybackSession(ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule), componentImpl.provideDownloadCacheProvider.get(), componentImpl.watchProgressRepositoryImplProvider.get(), componentImpl.castMediaProxyProvider.get(), componentImpl.streamCacheProvider.get(), componentImpl.downloadRequestHeaderStoreProvider.get(), componentImpl.deviceDecodersProvider.get(), componentImpl.streamDataGuardProvider.get(), componentImpl.appSettingsStoreProvider.get());

          case 55: // in.iambhvsh.haze.data.cast.CastMediaProxy
          return (T) new CastMediaProxy(ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule), componentImpl.provideDownloadCacheProvider.get(), componentImpl.provideSharedPreferencesProvider.get(), componentImpl.subtitleFetcherProvider.get());

          case 56: // in.iambhvsh.haze.data.streaming.StreamCache
          return (T) new StreamCache(componentImpl.providePlaybackBufferProvider.get());

          case 57: // @in.iambhvsh.haze.di.PlaybackBuffer androidx.media3.datasource.cache.Cache
          return (T) DownloadModule_ProvidePlaybackBufferFactory.providePlaybackBuffer(ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule), componentImpl.provideDatabaseProvider.get(), componentImpl.appSettingsStoreProvider.get());

          case 58: // in.iambhvsh.haze.data.playback.DeviceDecoders
          return (T) new DeviceDecoders();

          case 59: // in.iambhvsh.haze.data.network.NetworkMonitor
          return (T) new NetworkMonitor(ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule));

          case 60: // in.iambhvsh.haze.data.repository.UpcomingRepository
          return (T) new UpcomingRepository(componentImpl.animeRepositoryImpl(), componentImpl.watchLaterRepositoryImpl(), componentImpl.watchProgressRepositoryImplProvider.get());

          case 61: // in.iambhvsh.haze.data.repository.CustomListRepository
          return (T) new CustomListRepository(componentImpl.customListDao(), componentImpl.appSettingsStoreProvider.get());

          case 62: // in.iambhvsh.haze.data.repository.TitleRatingRepository
          return (T) new TitleRatingRepository(componentImpl.titleRatingDao(), componentImpl.appSettingsStoreProvider.get());

          case 63: // in.iambhvsh.haze.data.images.ArtworkPrefetcher
          return (T) new ArtworkPrefetcher(ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule), componentImpl.appSettingsStoreProvider.get());

          case 64: // in.iambhvsh.haze.data.repository.TitleArtRepository
          return (T) new TitleArtRepository(componentImpl.provideTmdbApiProvider.get());

          case 65: // in.iambhvsh.haze.data.repository.LocalMediaRepository
          return (T) new LocalMediaRepository(ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule), componentImpl.localMediaDao());

          case 66: // in.iambhvsh.haze.data.repository.HiddenTitlesRepository
          return (T) new HiddenTitlesRepository(componentImpl.hiddenTitleDao(), componentImpl.appSettingsStoreProvider.get());

          case 67: // in.iambhvsh.haze.presentation.player.session.PlaybackHandoff
          return (T) new PlaybackHandoff(componentImpl.playbackSessionProvider.get(), componentImpl.streamingRepositoryImplProvider.get(), componentImpl.streamProbeProvider.get(), componentImpl.deadStreamLinksProvider.get());

          case 68: // in.iambhvsh.haze.data.streaming.StreamProbe
          return (T) new StreamProbe(componentImpl.provideStreamingOkHttpClientProvider.get());

          case 69: // in.iambhvsh.haze.data.streaming.DeadStreamLinks
          return (T) new DeadStreamLinks();

          case 70: // in.iambhvsh.haze.data.settings.PlayerPreferences
          return (T) new PlayerPreferences(componentImpl.provideSharedPreferencesProvider.get(), componentImpl.provideJsonProvider.get());

          case 71: // in.iambhvsh.haze.data.repository.SkipTimesRepository
          return (T) new SkipTimesRepository(componentImpl.provideStreamingOkHttpClientProvider.get(), componentImpl.provideJsonProvider.get(), componentImpl.animeEpisodeMapperProvider.get());

          case 72: // in.iambhvsh.haze.data.backup.LibraryBackup
          return (T) new LibraryBackup(componentImpl.watchLaterDao(), componentImpl.watchProgressDao(), componentImpl.hiddenTitleDao(), componentImpl.customListDao(), componentImpl.profileRepositoryProvider.get(), componentImpl.appSettingsStoreProvider.get());

          case 73: // in.iambhvsh.haze.data.diagnostics.Diagnostics
          return (T) new Diagnostics(ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule), componentImpl.appSettingsStoreProvider.get());

          case 74: // in.iambhvsh.haze.data.cache.AppCaches
          return (T) new AppCaches(ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule), componentImpl.provideMetadataCacheProvider.get(), componentImpl.providePlaybackBufferProvider.get(), componentImpl.animeRepositoryImpl(), componentImpl.streamingRepositoryImplProvider.get(), componentImpl.idMappingServiceProvider.get());

          case 75: // in.iambhvsh.haze.data.remote.GithubApi
          return (T) NetworkModule_ProvideGithubApiFactory.provideGithubApi(componentImpl.provideJsonProvider.get(), componentImpl.appDnsProvider.get());

          case 76: // androidx.media3.exoplayer.offline.DownloadNotificationHelper
          return (T) DownloadModule_ProvideDownloadNotificationHelperFactory.provideDownloadNotificationHelper(ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule));

          case 77: // in.iambhvsh.haze.data.service.DownloadBackgroundGate
          return (T) new DownloadBackgroundGate(componentImpl.provideMedia3DownloadManagerProvider.get());

          default: throw new AssertionError(id);
        }
      }
    }
  }
}
