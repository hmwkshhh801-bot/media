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
public final class RefreshMediaCountsUseCase_Factory implements Factory<RefreshMediaCountsUseCase> {
  private final Provider<MediaRepository> repositoryProvider;

  private RefreshMediaCountsUseCase_Factory(Provider<MediaRepository> repositoryProvider) {
    this.repositoryProvider = repositoryProvider;
  }

  @Override
  public RefreshMediaCountsUseCase get() {
    return newInstance(repositoryProvider.get());
  }

  public static RefreshMediaCountsUseCase_Factory create(
      Provider<MediaRepository> repositoryProvider) {
    return new RefreshMediaCountsUseCase_Factory(repositoryProvider);
  }

  public static RefreshMediaCountsUseCase newInstance(MediaRepository repository) {
    return new RefreshMediaCountsUseCase(repository);
  }
}
