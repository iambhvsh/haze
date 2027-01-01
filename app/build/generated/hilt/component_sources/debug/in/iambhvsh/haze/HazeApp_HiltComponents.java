package in.iambhvsh.haze;

import dagger.Binds;
import dagger.Component;
import dagger.Module;
import dagger.Subcomponent;
import dagger.hilt.android.components.ActivityComponent;
import dagger.hilt.android.components.ActivityRetainedComponent;
import dagger.hilt.android.components.FragmentComponent;
import dagger.hilt.android.components.ServiceComponent;
import dagger.hilt.android.components.ViewComponent;
import dagger.hilt.android.components.ViewModelComponent;
import dagger.hilt.android.components.ViewWithFragmentComponent;
import dagger.hilt.android.flags.FragmentGetContextFix;
import dagger.hilt.android.flags.HiltWrapper_FragmentGetContextFix_FragmentGetContextFixModule;
import dagger.hilt.android.internal.builders.ActivityComponentBuilder;
import dagger.hilt.android.internal.builders.ActivityRetainedComponentBuilder;
import dagger.hilt.android.internal.builders.FragmentComponentBuilder;
import dagger.hilt.android.internal.builders.ServiceComponentBuilder;
import dagger.hilt.android.internal.builders.ViewComponentBuilder;
import dagger.hilt.android.internal.builders.ViewModelComponentBuilder;
import dagger.hilt.android.internal.builders.ViewWithFragmentComponentBuilder;
import dagger.hilt.android.internal.lifecycle.DefaultViewModelFactories;
import dagger.hilt.android.internal.lifecycle.HiltViewModelFactory;
import dagger.hilt.android.internal.lifecycle.HiltWrapper_DefaultViewModelFactories_RetainedActivityModule;
import dagger.hilt.android.internal.lifecycle.HiltWrapper_HiltViewModelFactory_ActivityCreatorEntryPoint;
import dagger.hilt.android.internal.lifecycle.HiltWrapper_HiltViewModelFactory_ViewModelModule;
import dagger.hilt.android.internal.managers.ActivityComponentManager;
import dagger.hilt.android.internal.managers.FragmentComponentManager;
import dagger.hilt.android.internal.managers.HiltWrapper_ActivityRetainedComponentManager_ActivityRetainedComponentBuilderEntryPoint;
import dagger.hilt.android.internal.managers.HiltWrapper_ActivityRetainedComponentManager_ActivityRetainedLifecycleEntryPoint;
import dagger.hilt.android.internal.managers.HiltWrapper_ActivityRetainedComponentManager_LifecycleModule;
import dagger.hilt.android.internal.managers.HiltWrapper_ActivitySavedStateHandleModule;
import dagger.hilt.android.internal.managers.ServiceComponentManager;
import dagger.hilt.android.internal.managers.ViewComponentManager;
import dagger.hilt.android.internal.modules.ApplicationContextModule;
import dagger.hilt.android.internal.modules.HiltWrapper_ActivityModule;
import dagger.hilt.android.scopes.ActivityRetainedScoped;
import dagger.hilt.android.scopes.ActivityScoped;
import dagger.hilt.android.scopes.FragmentScoped;
import dagger.hilt.android.scopes.ServiceScoped;
import dagger.hilt.android.scopes.ViewModelScoped;
import dagger.hilt.android.scopes.ViewScoped;
import dagger.hilt.components.SingletonComponent;
import dagger.hilt.internal.GeneratedComponent;
import dagger.hilt.migration.DisableInstallInCheck;
import in.iambhvsh.haze.data.notifications.BootReceiver_GeneratedInjector;
import in.iambhvsh.haze.data.notifications.EpisodeCheckReceiver_GeneratedInjector;
import in.iambhvsh.haze.data.service.HlsDownloadService_GeneratedInjector;
import in.iambhvsh.haze.di.AppModule;
import in.iambhvsh.haze.di.DatabaseModule;
import in.iambhvsh.haze.di.DownloadModule;
import in.iambhvsh.haze.di.NetworkModule;
import in.iambhvsh.haze.di.RepositoryModule;
import in.iambhvsh.haze.di.StreamingBindingsModule;
import in.iambhvsh.haze.presentation.calendar.CalendarViewModel_HiltModules;
import in.iambhvsh.haze.presentation.details.DetailsViewModel_HiltModules;
import in.iambhvsh.haze.presentation.downloads.DownloadSubtitlesViewModel_HiltModules;
import in.iambhvsh.haze.presentation.downloads.DownloadViewModel_HiltModules;
import in.iambhvsh.haze.presentation.home.HomeViewModel_HiltModules;
import in.iambhvsh.haze.presentation.home.TimeToSpareViewModel_HiltModules;
import in.iambhvsh.haze.presentation.lists.CustomListViewModel_HiltModules;
import in.iambhvsh.haze.presentation.marketplace.MarketplaceViewModel_HiltModules;
import in.iambhvsh.haze.presentation.navigation.AppViewModel_HiltModules;
import in.iambhvsh.haze.presentation.person.PersonViewModel_HiltModules;
import in.iambhvsh.haze.presentation.player.PlaybackService_GeneratedInjector;
import in.iambhvsh.haze.presentation.player.PlayerViewModel_HiltModules;
import in.iambhvsh.haze.presentation.player.session.MiniPlayerViewModel_HiltModules;
import in.iambhvsh.haze.presentation.profiles.ProfilesViewModel_HiltModules;
import in.iambhvsh.haze.presentation.search.SearchViewModel_HiltModules;
import in.iambhvsh.haze.presentation.settings.SettingsViewModel_HiltModules;
import in.iambhvsh.haze.presentation.stats.StatsViewModel_HiltModules;
import in.iambhvsh.haze.presentation.update.UpdateViewModel_HiltModules;
import in.iambhvsh.haze.presentation.watch_history.WatchHistoryViewModel_HiltModules;
import in.iambhvsh.haze.presentation.watch_later.WatchLaterViewModel_HiltModules;
import in.iambhvsh.haze.presentation.welcome.WelcomeViewModel_HiltModules;
import in.iambhvsh.haze.presentation.widget.ContinueWatchingWidget_GeneratedInjector;
import javax.annotation.processing.Generated;
import javax.inject.Singleton;

@Generated("dagger.hilt.processor.internal.root.RootProcessor")
public final class HazeApp_HiltComponents {
  private HazeApp_HiltComponents() {
  }

  @Module(
      subcomponents = ServiceC.class
  )
  @DisableInstallInCheck
  @Generated("dagger.hilt.processor.internal.root.RootProcessor")
  abstract interface ServiceCBuilderModule {
    @Binds
    ServiceComponentBuilder bind(ServiceC.Builder builder);
  }

  @Module(
      subcomponents = ActivityRetainedC.class
  )
  @DisableInstallInCheck
  @Generated("dagger.hilt.processor.internal.root.RootProcessor")
  abstract interface ActivityRetainedCBuilderModule {
    @Binds
    ActivityRetainedComponentBuilder bind(ActivityRetainedC.Builder builder);
  }

  @Module(
      subcomponents = ActivityC.class
  )
  @DisableInstallInCheck
  @Generated("dagger.hilt.processor.internal.root.RootProcessor")
  abstract interface ActivityCBuilderModule {
    @Binds
    ActivityComponentBuilder bind(ActivityC.Builder builder);
  }

  @Module(
      subcomponents = ViewModelC.class
  )
  @DisableInstallInCheck
  @Generated("dagger.hilt.processor.internal.root.RootProcessor")
  abstract interface ViewModelCBuilderModule {
    @Binds
    ViewModelComponentBuilder bind(ViewModelC.Builder builder);
  }

  @Module(
      subcomponents = ViewC.class
  )
  @DisableInstallInCheck
  @Generated("dagger.hilt.processor.internal.root.RootProcessor")
  abstract interface ViewCBuilderModule {
    @Binds
    ViewComponentBuilder bind(ViewC.Builder builder);
  }

  @Module(
      subcomponents = FragmentC.class
  )
  @DisableInstallInCheck
  @Generated("dagger.hilt.processor.internal.root.RootProcessor")
  abstract interface FragmentCBuilderModule {
    @Binds
    FragmentComponentBuilder bind(FragmentC.Builder builder);
  }

  @Module(
      subcomponents = ViewWithFragmentC.class
  )
  @DisableInstallInCheck
  @Generated("dagger.hilt.processor.internal.root.RootProcessor")
  abstract interface ViewWithFragmentCBuilderModule {
    @Binds
    ViewWithFragmentComponentBuilder bind(ViewWithFragmentC.Builder builder);
  }

  @Component(
      modules = {
          AppModule.class,
          ApplicationContextModule.class,
          DatabaseModule.class,
          DownloadModule.class,
          ActivityRetainedCBuilderModule.class,
          ServiceCBuilderModule.class,
          HiltWrapper_FragmentGetContextFix_FragmentGetContextFixModule.class,
          NetworkModule.class,
          RepositoryModule.class,
          StreamingBindingsModule.class
      }
  )
  @Singleton
  @jakarta.inject.Singleton
  public abstract static class SingletonC implements FragmentGetContextFix.FragmentGetContextFixEntryPoint,
      HiltWrapper_ActivityRetainedComponentManager_ActivityRetainedComponentBuilderEntryPoint,
      ServiceComponentManager.ServiceComponentBuilderEntryPoint,
      SingletonComponent,
      GeneratedComponent,
      HazeApp_GeneratedInjector,
      BootReceiver_GeneratedInjector,
      EpisodeCheckReceiver_GeneratedInjector,
      ContinueWatchingWidget_GeneratedInjector {
  }

  @Subcomponent
  @ServiceScoped
  public abstract static class ServiceC implements ServiceComponent,
      GeneratedComponent,
      HlsDownloadService_GeneratedInjector,
      PlaybackService_GeneratedInjector {
    @Subcomponent.Builder
    abstract interface Builder extends ServiceComponentBuilder {
    }
  }

  @Subcomponent(
      modules = {
          AppViewModel_HiltModules.KeyModule.class,
          CalendarViewModel_HiltModules.KeyModule.class,
          CustomListViewModel_HiltModules.KeyModule.class,
          DetailsViewModel_HiltModules.KeyModule.class,
          DownloadSubtitlesViewModel_HiltModules.KeyModule.class,
          DownloadViewModel_HiltModules.KeyModule.class,
          ActivityCBuilderModule.class,
          ViewModelCBuilderModule.class,
          HiltWrapper_ActivityRetainedComponentManager_LifecycleModule.class,
          HiltWrapper_ActivitySavedStateHandleModule.class,
          HiltWrapper_DefaultViewModelFactories_RetainedActivityModule.class,
          HomeViewModel_HiltModules.KeyModule.class,
          MarketplaceViewModel_HiltModules.KeyModule.class,
          MiniPlayerViewModel_HiltModules.KeyModule.class,
          PersonViewModel_HiltModules.KeyModule.class,
          PlayerViewModel_HiltModules.KeyModule.class,
          ProfilesViewModel_HiltModules.KeyModule.class,
          SearchViewModel_HiltModules.KeyModule.class,
          SettingsViewModel_HiltModules.KeyModule.class,
          StatsViewModel_HiltModules.KeyModule.class,
          TimeToSpareViewModel_HiltModules.KeyModule.class,
          UpdateViewModel_HiltModules.KeyModule.class,
          WatchHistoryViewModel_HiltModules.KeyModule.class,
          WatchLaterViewModel_HiltModules.KeyModule.class,
          WelcomeViewModel_HiltModules.KeyModule.class
      }
  )
  @ActivityRetainedScoped
  public abstract static class ActivityRetainedC implements ActivityRetainedComponent,
      ActivityComponentManager.ActivityComponentBuilderEntryPoint,
      HiltWrapper_ActivityRetainedComponentManager_ActivityRetainedLifecycleEntryPoint,
      GeneratedComponent {
    @Subcomponent.Builder
    abstract interface Builder extends ActivityRetainedComponentBuilder {
    }
  }

  @Subcomponent(
      modules = {
          FragmentCBuilderModule.class,
          ViewCBuilderModule.class,
          HiltWrapper_ActivityModule.class
      }
  )
  @ActivityScoped
  public abstract static class ActivityC implements ActivityComponent,
      DefaultViewModelFactories.ActivityEntryPoint,
      HiltWrapper_HiltViewModelFactory_ActivityCreatorEntryPoint,
      FragmentComponentManager.FragmentComponentBuilderEntryPoint,
      ViewComponentManager.ViewComponentBuilderEntryPoint,
      GeneratedComponent,
      MainActivity_GeneratedInjector {
    @Subcomponent.Builder
    abstract interface Builder extends ActivityComponentBuilder {
    }
  }

  @Subcomponent(
      modules = {
          AppViewModel_HiltModules.BindsModule.class,
          CalendarViewModel_HiltModules.BindsModule.class,
          CustomListViewModel_HiltModules.BindsModule.class,
          DetailsViewModel_HiltModules.BindsModule.class,
          DownloadSubtitlesViewModel_HiltModules.BindsModule.class,
          DownloadViewModel_HiltModules.BindsModule.class,
          HiltWrapper_HiltViewModelFactory_ViewModelModule.class,
          HomeViewModel_HiltModules.BindsModule.class,
          MarketplaceViewModel_HiltModules.BindsModule.class,
          MiniPlayerViewModel_HiltModules.BindsModule.class,
          PersonViewModel_HiltModules.BindsModule.class,
          PlayerViewModel_HiltModules.BindsModule.class,
          ProfilesViewModel_HiltModules.BindsModule.class,
          SearchViewModel_HiltModules.BindsModule.class,
          SettingsViewModel_HiltModules.BindsModule.class,
          StatsViewModel_HiltModules.BindsModule.class,
          TimeToSpareViewModel_HiltModules.BindsModule.class,
          UpdateViewModel_HiltModules.BindsModule.class,
          WatchHistoryViewModel_HiltModules.BindsModule.class,
          WatchLaterViewModel_HiltModules.BindsModule.class,
          WelcomeViewModel_HiltModules.BindsModule.class
      }
  )
  @ViewModelScoped
  public abstract static class ViewModelC implements ViewModelComponent,
      HiltViewModelFactory.ViewModelFactoriesEntryPoint,
      GeneratedComponent {
    @Subcomponent.Builder
    abstract interface Builder extends ViewModelComponentBuilder {
    }
  }

  @Subcomponent
  @ViewScoped
  public abstract static class ViewC implements ViewComponent,
      GeneratedComponent {
    @Subcomponent.Builder
    abstract interface Builder extends ViewComponentBuilder {
    }
  }

  @Subcomponent(
      modules = ViewWithFragmentCBuilderModule.class
  )
  @FragmentScoped
  public abstract static class FragmentC implements FragmentComponent,
      DefaultViewModelFactories.FragmentEntryPoint,
      ViewComponentManager.ViewWithFragmentComponentBuilderEntryPoint,
      GeneratedComponent {
    @Subcomponent.Builder
    abstract interface Builder extends FragmentComponentBuilder {
    }
  }

  @Subcomponent
  @ViewScoped
  public abstract static class ViewWithFragmentC implements ViewWithFragmentComponent,
      GeneratedComponent {
    @Subcomponent.Builder
    abstract interface Builder extends ViewWithFragmentComponentBuilder {
    }
  }
}
