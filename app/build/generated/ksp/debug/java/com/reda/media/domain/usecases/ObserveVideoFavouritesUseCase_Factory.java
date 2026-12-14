package com.reda.media.domain.usecases;

import com.reda.media.domain.repositories.MediaRepository;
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
public final class ObserveVideoFavouritesUseCase_Factory implements Factory<ObserveVideoFavouritesUseCase> {
  private final Provider<MediaRepository> repositoryProvider;

  private ObserveVideoFavouritesUseCase_Factory(Provider<MediaRepository> repositoryProvider) {
    this.repositoryProvider = repositoryProvider;
  }

  @Override
  public ObserveVideoFavouritesUseCase get() {
    return newInstance(repositoryProvider.get());
  }

  public static ObserveVideoFavouritesUseCase_Factory create(
      Provider<MediaRepository> repositoryProvider) {
    return new ObserveVideoFavouritesUseCase_Factory(repositoryProvider);
  }

  public static ObserveVideoFavouritesUseCase newInstance(MediaRepository repository) {
    return new ObserveVideoFavouritesUseCase(repository);
  }
}
