package in.iambhvsh.haze.presentation.person;

import android.content.Context;
import androidx.lifecycle.SavedStateHandle;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.remote.TmdbApi;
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
public final class PersonViewModel_Factory implements Factory<PersonViewModel> {
  private final Provider<TmdbApi> tmdbApiProvider;

  private final Provider<Context> contextProvider;

  private final Provider<SavedStateHandle> savedStateHandleProvider;

  private PersonViewModel_Factory(Provider<TmdbApi> tmdbApiProvider,
      Provider<Context> contextProvider, Provider<SavedStateHandle> savedStateHandleProvider) {
    this.tmdbApiProvider = tmdbApiProvider;
    this.contextProvider = contextProvider;
    this.savedStateHandleProvider = savedStateHandleProvider;
  }

  @Override
  public PersonViewModel get() {
    return newInstance(tmdbApiProvider.get(), contextProvider.get(), savedStateHandleProvider.get());
  }

  public static PersonViewModel_Factory create(Provider<TmdbApi> tmdbApiProvider,
      Provider<Context> contextProvider, Provider<SavedStateHandle> savedStateHandleProvider) {
    return new PersonViewModel_Factory(tmdbApiProvider, contextProvider, savedStateHandleProvider);
  }

  public static PersonViewModel newInstance(TmdbApi tmdbApi, Context context,
      SavedStateHandle savedStateHandle) {
    return new PersonViewModel(tmdbApi, context, savedStateHandle);
  }
}
