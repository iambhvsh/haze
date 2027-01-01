package in.iambhvsh.haze.presentation.lists;

import androidx.lifecycle.SavedStateHandle;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import in.iambhvsh.haze.data.repository.CustomListRepository;
import javax.annotation.processing.Generated;

@ScopeMetadata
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
public final class CustomListViewModel_Factory implements Factory<CustomListViewModel> {
  private final Provider<CustomListRepository> repositoryProvider;

  private final Provider<SavedStateHandle> savedStateHandleProvider;

  private CustomListViewModel_Factory(Provider<CustomListRepository> repositoryProvider,
      Provider<SavedStateHandle> savedStateHandleProvider) {
    this.repositoryProvider = repositoryProvider;
    this.savedStateHandleProvider = savedStateHandleProvider;
  }

  @Override
  public CustomListViewModel get() {
    return newInstance(repositoryProvider.get(), savedStateHandleProvider.get());
  }

  public static CustomListViewModel_Factory create(
      Provider<CustomListRepository> repositoryProvider,
      Provider<SavedStateHandle> savedStateHandleProvider) {
    return new CustomListViewModel_Factory(repositoryProvider, savedStateHandleProvider);
  }

  public static CustomListViewModel newInstance(CustomListRepository repository,
      SavedStateHandle savedStateHandle) {
    return new CustomListViewModel(repository, savedStateHandle);
  }
}
