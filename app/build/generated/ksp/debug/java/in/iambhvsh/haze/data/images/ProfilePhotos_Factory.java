package in.iambhvsh.haze.data.images;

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
public final class ProfilePhotos_Factory implements Factory<ProfilePhotos> {
  private final Provider<Context> contextProvider;

  private ProfilePhotos_Factory(Provider<Context> contextProvider) {
    this.contextProvider = contextProvider;
  }

  @Override
  public ProfilePhotos get() {
    return newInstance(contextProvider.get());
  }

  public static ProfilePhotos_Factory create(Provider<Context> contextProvider) {
    return new ProfilePhotos_Factory(contextProvider);
  }

  public static ProfilePhotos newInstance(Context context) {
    return new ProfilePhotos(context);
  }
}
