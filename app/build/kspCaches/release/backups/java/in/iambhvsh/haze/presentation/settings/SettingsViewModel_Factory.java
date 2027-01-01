package in.iambhvsh.haze.presentation.settings;

import android.content.Context;
import androidx.media3.exoplayer.offline.DownloadManager;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.backup.LibraryBackup;
import in.iambhvsh.haze.data.cache.AppCaches;
import in.iambhvsh.haze.data.diagnostics.Diagnostics;
import in.iambhvsh.haze.data.downloads.DownloadStorage;
import in.iambhvsh.haze.data.downloads.SmartDownloads;
import in.iambhvsh.haze.data.playback.StreamDataGuard;
import in.iambhvsh.haze.data.repository.HiddenTitlesRepository;
import in.iambhvsh.haze.data.repository.ProfileRepository;
import in.iambhvsh.haze.data.settings.AppSettingsStore;
import in.iambhvsh.haze.data.settings.PlayerPreferences;
import in.iambhvsh.haze.domain.repository.ExtensionRepository;
import in.iambhvsh.haze.domain.repository.WatchProgressRepository;
import in.iambhvsh.haze.presentation.player.session.PlaybackSession;
import javax.annotation.processing.Generated;

@ScopeMetadata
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
public final class SettingsViewModel_Factory implements Factory<SettingsViewModel> {
  private final Provider<Context> contextProvider;

  private final Provider<ExtensionRepository> extensionRepositoryProvider;

  private final Provider<AppSettingsStore> appSettingsStoreProvider;

  private final Provider<DownloadManager> downloadManagerProvider;

  private final Provider<PlaybackSession> playbackSessionProvider;

  private final Provider<WatchProgressRepository> watchProgressRepositoryProvider;

  private final Provider<HiddenTitlesRepository> hiddenTitlesRepositoryProvider;

  private final Provider<LibraryBackup> libraryBackupProvider;

  private final Provider<Diagnostics> diagnosticsProvider;

  private final Provider<SmartDownloads> smartDownloadsProvider;

  private final Provider<AppCaches> appCachesProvider;

  private final Provider<StreamDataGuard> streamDataGuardProvider;

  private final Provider<PlayerPreferences> playerPreferencesProvider;

  private final Provider<DownloadStorage> downloadStorageProvider;

  private final Provider<ProfileRepository> profileRepositoryProvider;

  private SettingsViewModel_Factory(Provider<Context> contextProvider,
      Provider<ExtensionRepository> extensionRepositoryProvider,
      Provider<AppSettingsStore> appSettingsStoreProvider,
      Provider<DownloadManager> downloadManagerProvider,
      Provider<PlaybackSession> playbackSessionProvider,
      Provider<WatchProgressRepository> watchProgressRepositoryProvider,
      Provider<HiddenTitlesRepository> hiddenTitlesRepositoryProvider,
      Provider<LibraryBackup> libraryBackupProvider, Provider<Diagnostics> diagnosticsProvider,
      Provider<SmartDownloads> smartDownloadsProvider, Provider<AppCaches> appCachesProvider,
      Provider<StreamDataGuard> streamDataGuardProvider,
      Provider<PlayerPreferences> playerPreferencesProvider,
      Provider<DownloadStorage> downloadStorageProvider,
      Provider<ProfileRepository> profileRepositoryProvider) {
    this.contextProvider = contextProvider;
    this.extensionRepositoryProvider = extensionRepositoryProvider;
    this.appSettingsStoreProvider = appSettingsStoreProvider;
    this.downloadManagerProvider = downloadManagerProvider;
    this.playbackSessionProvider = playbackSessionProvider;
    this.watchProgressRepositoryProvider = watchProgressRepositoryProvider;
    this.hiddenTitlesRepositoryProvider = hiddenTitlesRepositoryProvider;
    this.libraryBackupProvider = libraryBackupProvider;
    this.diagnosticsProvider = diagnosticsProvider;
    this.smartDownloadsProvider = smartDownloadsProvider;
    this.appCachesProvider = appCachesProvider;
    this.streamDataGuardProvider = streamDataGuardProvider;
    this.playerPreferencesProvider = playerPreferencesProvider;
    this.downloadStorageProvider = downloadStorageProvider;
    this.profileRepositoryProvider = profileRepositoryProvider;
  }

  @Override
  public SettingsViewModel get() {
    return newInstance(contextProvider.get(), extensionRepositoryProvider.get(), appSettingsStoreProvider.get(), downloadManagerProvider.get(), playbackSessionProvider.get(), watchProgressRepositoryProvider.get(), hiddenTitlesRepositoryProvider.get(), libraryBackupProvider.get(), diagnosticsProvider.get(), smartDownloadsProvider.get(), appCachesProvider.get(), streamDataGuardProvider.get(), playerPreferencesProvider.get(), downloadStorageProvider.get(), profileRepositoryProvider.get());
  }

  public static SettingsViewModel_Factory create(Provider<Context> contextProvider,
      Provider<ExtensionRepository> extensionRepositoryProvider,
      Provider<AppSettingsStore> appSettingsStoreProvider,
      Provider<DownloadManager> downloadManagerProvider,
      Provider<PlaybackSession> playbackSessionProvider,
      Provider<WatchProgressRepository> watchProgressRepositoryProvider,
      Provider<HiddenTitlesRepository> hiddenTitlesRepositoryProvider,
      Provider<LibraryBackup> libraryBackupProvider, Provider<Diagnostics> diagnosticsProvider,
      Provider<SmartDownloads> smartDownloadsProvider, Provider<AppCaches> appCachesProvider,
      Provider<StreamDataGuard> streamDataGuardProvider,
      Provider<PlayerPreferences> playerPreferencesProvider,
      Provider<DownloadStorage> downloadStorageProvider,
      Provider<ProfileRepository> profileRepositoryProvider) {
    return new SettingsViewModel_Factory(contextProvider, extensionRepositoryProvider, appSettingsStoreProvider, downloadManagerProvider, playbackSessionProvider, watchProgressRepositoryProvider, hiddenTitlesRepositoryProvider, libraryBackupProvider, diagnosticsProvider, smartDownloadsProvider, appCachesProvider, streamDataGuardProvider, playerPreferencesProvider, downloadStorageProvider, profileRepositoryProvider);
  }

  public static SettingsViewModel newInstance(Context context,
      ExtensionRepository extensionRepository, AppSettingsStore appSettingsStore,
      DownloadManager downloadManager, PlaybackSession playbackSession,
      WatchProgressRepository watchProgressRepository,
      HiddenTitlesRepository hiddenTitlesRepository, LibraryBackup libraryBackup,
      Diagnostics diagnostics, SmartDownloads smartDownloads, AppCaches appCaches,
      StreamDataGuard streamDataGuard, PlayerPreferences playerPreferences,
      DownloadStorage downloadStorage, ProfileRepository profileRepository) {
    return new SettingsViewModel(context, extensionRepository, appSettingsStore, downloadManager, playbackSession, watchProgressRepository, hiddenTitlesRepository, libraryBackup, diagnostics, smartDownloads, appCaches, streamDataGuard, playerPreferences, downloadStorage, profileRepository);
  }
}
