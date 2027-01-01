package in.iambhvsh.haze.data.extensions;

import android.content.Context;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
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
public final class ExtensionRepositoryImpl_Factory implements Factory<ExtensionRepositoryImpl> {
  private final Provider<ExtensionRepoClient> clientProvider;

  private final Provider<ExtensionIndexParser> parserProvider;

  private final Provider<ExtensionCacheStore> cacheProvider;

  private final Provider<ExtensionStateStore> storeProvider;

  private final Provider<BundledExtensionCatalog> bundledProvider;

  private final Provider<Context> contextProvider;

  private ExtensionRepositoryImpl_Factory(Provider<ExtensionRepoClient> clientProvider,
      Provider<ExtensionIndexParser> parserProvider, Provider<ExtensionCacheStore> cacheProvider,
      Provider<ExtensionStateStore> storeProvider,
      Provider<BundledExtensionCatalog> bundledProvider, Provider<Context> contextProvider) {
    this.clientProvider = clientProvider;
    this.parserProvider = parserProvider;
    this.cacheProvider = cacheProvider;
    this.storeProvider = storeProvider;
    this.bundledProvider = bundledProvider;
    this.contextProvider = contextProvider;
  }

  @Override
  public ExtensionRepositoryImpl get() {
    return newInstance(clientProvider.get(), parserProvider.get(), cacheProvider.get(), storeProvider.get(), bundledProvider.get(), contextProvider.get());
  }

  public static ExtensionRepositoryImpl_Factory create(Provider<ExtensionRepoClient> clientProvider,
      Provider<ExtensionIndexParser> parserProvider, Provider<ExtensionCacheStore> cacheProvider,
      Provider<ExtensionStateStore> storeProvider,
      Provider<BundledExtensionCatalog> bundledProvider, Provider<Context> contextProvider) {
    return new ExtensionRepositoryImpl_Factory(clientProvider, parserProvider, cacheProvider, storeProvider, bundledProvider, contextProvider);
  }

  public static ExtensionRepositoryImpl newInstance(ExtensionRepoClient client,
      ExtensionIndexParser parser, ExtensionCacheStore cache, ExtensionStateStore store,
      BundledExtensionCatalog bundled, Context context) {
    return new ExtensionRepositoryImpl(client, parser, cache, store, bundled, context);
  }
}
