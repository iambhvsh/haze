package in.iambhvsh.haze.data.repository;

import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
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
public final class CombinedSubtitleRepository_Factory implements Factory<CombinedSubtitleRepository> {
  private final Provider<OpenSubtitlesRepository> openSubtitlesProvider;

  private final Provider<SubSourceRepository> subSourceProvider;

  private final Provider<AddonSubtitleRepository> addonsProvider;

  private CombinedSubtitleRepository_Factory(
      Provider<OpenSubtitlesRepository> openSubtitlesProvider,
      Provider<SubSourceRepository> subSourceProvider,
      Provider<AddonSubtitleRepository> addonsProvider) {
    this.openSubtitlesProvider = openSubtitlesProvider;
    this.subSourceProvider = subSourceProvider;
    this.addonsProvider = addonsProvider;
  }

  @Override
  public CombinedSubtitleRepository get() {
    return newInstance(openSubtitlesProvider.get(), subSourceProvider.get(), addonsProvider.get());
  }

  public static CombinedSubtitleRepository_Factory create(
      Provider<OpenSubtitlesRepository> openSubtitlesProvider,
      Provider<SubSourceRepository> subSourceProvider,
      Provider<AddonSubtitleRepository> addonsProvider) {
    return new CombinedSubtitleRepository_Factory(openSubtitlesProvider, subSourceProvider, addonsProvider);
  }

  public static CombinedSubtitleRepository newInstance(OpenSubtitlesRepository openSubtitles,
      SubSourceRepository subSource, AddonSubtitleRepository addons) {
    return new CombinedSubtitleRepository(openSubtitles, subSource, addons);
  }
}
