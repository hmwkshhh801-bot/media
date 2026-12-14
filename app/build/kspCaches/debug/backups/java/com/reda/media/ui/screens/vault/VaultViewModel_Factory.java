package com.reda.media.ui.screens.vault;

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
public final class VaultViewModel_Factory implements Factory<VaultViewModel> {
  private final Provider<VaultRepository> repositoryProvider;

  private final Provider<VaultPlaybackController> playbackControllerProvider;

  private VaultViewModel_Factory(Provider<VaultRepository> repositoryProvider,
      Provider<VaultPlaybackController> playbackControllerProvider) {
    this.repositoryProvider = repositoryProvider;
    this.playbackControllerProvider = playbackControllerProvider;
  }

  @Override
  public VaultViewModel get() {
    return newInstance(repositoryProvider.get(), playbackControllerProvider.get());
  }

  public static VaultViewModel_Factory create(Provider<VaultRepository> repositoryProvider,
      Provider<VaultPlaybackController> playbackControllerProvider) {
    return new VaultViewModel_Factory(repositoryProvider, playbackControllerProvider);
  }

  public static VaultViewModel newInstance(VaultRepository repository,
      VaultPlaybackController playbackController) {
    return new VaultViewModel(repository, playbackController);
  }
}
