package com.reda.media.ui.screens.vault;

import androidx.lifecycle.SavedStateHandle;
import com.reda.media.data.vault.VaultRepository;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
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
public final class VaultPhotoViewModel_Factory implements Factory<VaultPhotoViewModel> {
  private final Provider<SavedStateHandle> savedStateHandleProvider;

  private final Provider<VaultRepository> repositoryProvider;

  private VaultPhotoViewModel_Factory(Provider<SavedStateHandle> savedStateHandleProvider,
      Provider<VaultRepository> repositoryProvider) {
    this.savedStateHandleProvider = savedStateHandleProvider;
    this.repositoryProvider = repositoryProvider;
  }

  @Override
  public VaultPhotoViewModel get() {
    return newInstance(savedStateHandleProvider.get(), repositoryProvider.get());
  }

  public static VaultPhotoViewModel_Factory create(
      Provider<SavedStateHandle> savedStateHandleProvider,
      Provider<VaultRepository> repositoryProvider) {
    return new VaultPhotoViewModel_Factory(savedStateHandleProvider, repositoryProvider);
  }

  public static VaultPhotoViewModel newInstance(SavedStateHandle savedStateHandle,
      VaultRepository repository) {
    return new VaultPhotoViewModel(savedStateHandle, repository);
  }
}
