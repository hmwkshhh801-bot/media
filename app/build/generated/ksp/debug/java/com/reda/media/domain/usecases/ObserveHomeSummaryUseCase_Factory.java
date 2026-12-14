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
public final class ObserveHomeSummaryUseCase_Factory implements Factory<ObserveHomeSummaryUseCase> {
  private final Provider<MediaRepository> mediaRepositoryProvider;

  private ObserveHomeSummaryUseCase_Factory(Provider<MediaRepository> mediaRepositoryProvider) {
    this.mediaRepositoryProvider = mediaRepositoryProvider;
  }

  @Override
  public ObserveHomeSummaryUseCase get() {
    return newInstance(mediaRepositoryProvider.get());
  }

  public static ObserveHomeSummaryUseCase_Factory create(
      Provider<MediaRepository> mediaRepositoryProvider) {
    return new ObserveHomeSummaryUseCase_Factory(mediaRepositoryProvider);
  }

  public static ObserveHomeSummaryUseCase newInstance(MediaRepository mediaRepository) {
    return new ObserveHomeSummaryUseCase(mediaRepository);
  }
}
