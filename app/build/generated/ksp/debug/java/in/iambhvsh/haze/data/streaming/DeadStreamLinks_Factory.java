package in.iambhvsh.haze.data.streaming;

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
public final class DeadStreamLinks_Factory implements Factory<DeadStreamLinks> {
  @Override
  public DeadStreamLinks get() {
    return newInstance();
  }

  public static DeadStreamLinks_Factory create() {
    return InstanceHolder.INSTANCE;
  }

  public static DeadStreamLinks newInstance() {
    return new DeadStreamLinks();
  }

  private static final class InstanceHolder {
    static final DeadStreamLinks_Factory INSTANCE = new DeadStreamLinks_Factory();
  }
}
