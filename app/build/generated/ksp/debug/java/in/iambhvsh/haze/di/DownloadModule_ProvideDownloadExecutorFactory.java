package in.iambhvsh.haze.di;

import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Preconditions;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import java.util.concurrent.Executor;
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
public final class DownloadModule_ProvideDownloadExecutorFactory implements Factory<Executor> {
  @Override
  public Executor get() {
    return provideDownloadExecutor();
  }

  public static DownloadModule_ProvideDownloadExecutorFactory create() {
    return InstanceHolder.INSTANCE;
  }

  public static Executor provideDownloadExecutor() {
    return Preconditions.checkNotNullFromProvides(DownloadModule.INSTANCE.provideDownloadExecutor());
  }

  private static final class InstanceHolder {
    static final DownloadModule_ProvideDownloadExecutorFactory INSTANCE = new DownloadModule_ProvideDownloadExecutorFactory();
  }
}
