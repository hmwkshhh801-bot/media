package com.reda.media.ui.screens.video;

import com.reda.media.data.media.MediaChangeNotifier;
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

  private final Provider<MediaChangeNotifier> mediaChangesProvider;

  private VideosViewModel_Factory(Provider<ObserveVideosUseCase> observeVideosProvider,
      Provider<ObserveVideoFavouritesUseCase> observeFavouritesProvider,
      Provider<MediaChangeNotifier> mediaChangesProvider) {
    this.observeVideosProvider = observeVideosProvider;
    this.observeFavouritesProvider = observeFavouritesProvider;
    this.mediaChangesProvider = mediaChangesProvider;
  }

  @Override
  public VideosViewModel get() {
    return newInstance(observeVideosProvider.get(), observeFavouritesProvider.get(), mediaChangesProvider.get());
  }

  public static VideosViewModel_Factory create(Provider<ObserveVideosUseCase> observeVideosProvider,
      Provider<ObserveVideoFavouritesUseCase> observeFavouritesProvider,
      Provider<MediaChangeNotifier> mediaChangesProvider) {
    return new VideosViewModel_Factory(observeVideosProvider, observeFavouritesProvider, mediaChangesProvider);
  }

  public static VideosViewModel newInstance(ObserveVideosUseCase observeVideos,
      ObserveVideoFavouritesUseCase observeFavourites, MediaChangeNotifier mediaChanges) {
    return new VideosViewModel(observeVideos, observeFavourites, mediaChanges);
  }
}
