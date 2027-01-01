package in.iambhvsh.haze.data.extensions;

import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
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
public final class ExtensionIndexParser_Factory implements Factory<ExtensionIndexParser> {
  @Override
  public ExtensionIndexParser get() {
    return newInstance();
  }

  public static ExtensionIndexParser_Factory create() {
    return InstanceHolder.INSTANCE;
  }

  public static ExtensionIndexParser newInstance() {
    return new ExtensionIndexParser();
  }

  private static final class InstanceHolder {
    static final ExtensionIndexParser_Factory INSTANCE = new ExtensionIndexParser_Factory();
  }
}
