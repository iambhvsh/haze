package in.iambhvsh.haze.data.playback;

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
public final class DeviceDecoders_Factory implements Factory<DeviceDecoders> {
  @Override
  public DeviceDecoders get() {
    return newInstance();
  }

  public static DeviceDecoders_Factory create() {
    return InstanceHolder.INSTANCE;
  }

  public static DeviceDecoders newInstance() {
    return new DeviceDecoders();
  }

  private static final class InstanceHolder {
    static final DeviceDecoders_Factory INSTANCE = new DeviceDecoders_Factory();
  }
}
