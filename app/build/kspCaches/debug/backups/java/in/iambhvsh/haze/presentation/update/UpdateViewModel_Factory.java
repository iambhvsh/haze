package in.iambhvsh.haze.presentation.update;

import android.content.Context;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.remote.GithubApi;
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
public final class UpdateViewModel_Factory implements Factory<UpdateViewModel> {
  private final Provider<GithubApi> githubApiProvider;

  private final Provider<Context> contextProvider;

  private UpdateViewModel_Factory(Provider<GithubApi> githubApiProvider,
      Provider<Context> contextProvider) {
    this.githubApiProvider = githubApiProvider;
    this.contextProvider = contextProvider;
  }

  @Override
  public UpdateViewModel get() {
    return newInstance(githubApiProvider.get(), contextProvider.get());
  }

  public static UpdateViewModel_Factory create(Provider<GithubApi> githubApiProvider,
      Provider<Context> contextProvider) {
    return new UpdateViewModel_Factory(githubApiProvider, contextProvider);
  }

  public static UpdateViewModel newInstance(GithubApi githubApi, Context context) {
    return new UpdateViewModel(githubApi, context);
  }
}
