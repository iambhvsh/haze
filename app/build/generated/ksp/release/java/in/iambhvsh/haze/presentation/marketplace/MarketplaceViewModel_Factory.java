package in.iambhvsh.haze.presentation.marketplace;

import android.content.Context;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.settings.AppSettingsStore;
import in.iambhvsh.haze.domain.repository.ExtensionRepository;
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
public final class MarketplaceViewModel_Factory implements Factory<MarketplaceViewModel> {
  private final Provider<ExtensionRepository> repositoryProvider;

  private final Provider<AppSettingsStore> appSettingsProvider;

  private final Provider<Context> contextProvider;

  private MarketplaceViewModel_Factory(Provider<ExtensionRepository> repositoryProvider,
      Provider<AppSettingsStore> appSettingsProvider, Provider<Context> contextProvider) {
    this.repositoryProvider = repositoryProvider;
    this.appSettingsProvider = appSettingsProvider;
    this.contextProvider = contextProvider;
  }

  @Override
  public MarketplaceViewModel get() {
    return newInstance(repositoryProvider.get(), appSettingsProvider.get(), contextProvider.get());
  }

  public static MarketplaceViewModel_Factory create(
      Provider<ExtensionRepository> repositoryProvider,
      Provider<AppSettingsStore> appSettingsProvider, Provider<Context> contextProvider) {
    return new MarketplaceViewModel_Factory(repositoryProvider, appSettingsProvider, contextProvider);
  }

  public static MarketplaceViewModel newInstance(ExtensionRepository repository,
      AppSettingsStore appSettings, Context context) {
    return new MarketplaceViewModel(repository, appSettings, context);
  }
}
