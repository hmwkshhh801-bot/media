package com.reda.media.ui.screens.video;

import com.reda.media.domain.usecases.ObserveVideoFavouritesUseCase;
import com.reda.media.domain.usecases.ObserveVideosUseCase;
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
public final class VideosViewModel_Factory implements Factory<VideosViewModel> {
  private final Provider<ObserveVideosUseCase> observeVideosProvider;

  private final Provider<ObserveVideoFavouritesUseCase> observeFavouritesProvider;

  private VideosViewModel_Factory(Provider<ObserveVideosUseCase> observeVideosProvider,
      Provider<ObserveVideoFavouritesUseCase> observeFavouritesProvider) {
    this.observeVideosProvider = observeVideosProvider;
    this.observeFavouritesProvider = observeFavouritesProvider;
  }

  @Override
  public VideosViewModel get() {
    return newInstance(observeVideosProvider.get(), observeFavouritesProvider.get());
  }

  public static VideosViewModel_Factory create(Provider<ObserveVideosUseCase> observeVideosProvider,
      Provider<ObserveVideoFavouritesUseCase> observeFavouritesProvider) {
    return new VideosViewModel_Factory(observeVideosProvider, observeFavouritesProvider);
  }

  public static VideosViewModel newInstance(ObserveVideosUseCase observeVideos,
      ObserveVideoFavouritesUseCase observeFavourites) {
    return new VideosViewModel(observeVideos, observeFavourites);
  }
}
