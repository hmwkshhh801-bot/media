package com.reda.media.ui.screens.vault;

import androidx.lifecycle.SavedStateHandle;
import com.reda.media.data.vault.VaultPlaybackController;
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
public final class VaultPlayerViewModel_Factory implements Factory<VaultPlayerViewModel> {
  private final Provider<SavedStateHandle> savedStateHandleProvider;

  private final Provider<VaultRepository> repositoryProvider;

  private final Provider<VaultPlaybackController> controllerProvider;

  private VaultPlayerViewModel_Factory(Provider<SavedStateHandle> savedStateHandleProvider,
      Provider<VaultRepository> repositoryProvider,
      Provider<VaultPlaybackController> controllerProvider) {
    this.savedStateHandleProvider = savedStateHandleProvider;
    this.repositoryProvider = repositoryProvider;
    this.controllerProvider = controllerProvider;
  }

  @Override
  public VaultPlayerViewModel get() {
    return newInstance(savedStateHandleProvider.get(), repositoryProvider.get(), controllerProvider.get());
  }

  public static VaultPlayerViewModel_Factory create(
      Provider<SavedStateHandle> savedStateHandleProvider,
      Provider<VaultRepository> repositoryProvider,
      Provider<VaultPlaybackController> controllerProvider) {
    return new VaultPlayerViewModel_Factory(savedStateHandleProvider, repositoryProvider, controllerProvider);
  }

  public static VaultPlayerViewModel newInstance(SavedStateHandle savedStateHandle,
      VaultRepository repository, VaultPlaybackController controller) {
    return new VaultPlayerViewModel(savedStateHandle, repository, controller);
  }
}
