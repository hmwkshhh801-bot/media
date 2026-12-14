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
public final class TogglePhotoFavouriteUseCase_Factory implements Factory<TogglePhotoFavouriteUseCase> {
  private final Provider<MediaRepository> repositoryProvider;

  private TogglePhotoFavouriteUseCase_Factory(Provider<MediaRepository> repositoryProvider) {
    this.repositoryProvider = repositoryProvider;
  }

  @Override
  public TogglePhotoFavouriteUseCase get() {
    return newInstance(repositoryProvider.get());
  }

  public static TogglePhotoFavouriteUseCase_Factory create(
      Provider<MediaRepository> repositoryProvider) {
    return new TogglePhotoFavouriteUseCase_Factory(repositoryProvider);
  }

  public static TogglePhotoFavouriteUseCase newInstance(MediaRepository repository) {
    return new TogglePhotoFavouriteUseCase(repository);
  }
}
