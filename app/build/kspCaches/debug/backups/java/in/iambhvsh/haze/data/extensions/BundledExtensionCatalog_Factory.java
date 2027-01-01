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
public final class BundledExtensionCatalog_Factory implements Factory<BundledExtensionCatalog> {
  private final Provider<Context> contextProvider;

  private final Provider<ExtensionIndexParser> parserProvider;

  private BundledExtensionCatalog_Factory(Provider<Context> contextProvider,
      Provider<ExtensionIndexParser> parserProvider) {
    this.contextProvider = contextProvider;
    this.parserProvider = parserProvider;
  }

  @Override
  public BundledExtensionCatalog get() {
    return newInstance(contextProvider.get(), parserProvider.get());
  }

  public static BundledExtensionCatalog_Factory create(Provider<Context> contextProvider,
      Provider<ExtensionIndexParser> parserProvider) {
    return new BundledExtensionCatalog_Factory(contextProvider, parserProvider);
  }

  public static BundledExtensionCatalog newInstance(Context context, ExtensionIndexParser parser) {
    return new BundledExtensionCatalog(context, parser);
  }
}
