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
public final class ObserveAlbumsUseCase_Factory implements Factory<ObserveAlbumsUseCase> {
  private final Provider<MediaRepository> repositoryProvider;

  private ObserveAlbumsUseCase_Factory(Provider<MediaRepository> repositoryProvider) {
    this.repositoryProvider = repositoryProvider;
  }

  @Override
  public ObserveAlbumsUseCase get() {
    return newInstance(repositoryProvider.get());
  }

  public static ObserveAlbumsUseCase_Factory create(Provider<MediaRepository> repositoryProvider) {
    return new ObserveAlbumsUseCase_Factory(repositoryProvider);
  }

  public static ObserveAlbumsUseCase newInstance(MediaRepository repository) {
    return new ObserveAlbumsUseCase(repository);
  }
}
