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
public final class ExtensionCacheStore_Factory implements Factory<ExtensionCacheStore> {
  private final Provider<Context> contextProvider;

  private final Provider<ExtensionIndexParser> parserProvider;

  private ExtensionCacheStore_Factory(Provider<Context> contextProvider,
      Provider<ExtensionIndexParser> parserProvider) {
    this.contextProvider = contextProvider;
    this.parserProvider = parserProvider;
  }

  @Override
  public ExtensionCacheStore get() {
    return newInstance(contextProvider.get(), parserProvider.get());
  }

  public static ExtensionCacheStore_Factory create(Provider<Context> contextProvider,
      Provider<ExtensionIndexParser> parserProvider) {
    return new ExtensionCacheStore_Factory(contextProvider, parserProvider);
  }

  public static ExtensionCacheStore newInstance(Context context, ExtensionIndexParser parser) {
    return new ExtensionCacheStore(context, parser);
  }
}
