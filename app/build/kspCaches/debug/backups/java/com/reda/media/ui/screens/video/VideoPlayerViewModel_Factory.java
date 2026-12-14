package com.reda.media.ui.screens.video;

import androidx.lifecycle.SavedStateHandle;
import com.reda.media.domain.usecases.DeleteMediaUseCase;
import com.reda.media.domain.usecases.LoadVideoUseCase;
import com.reda.media.domain.usecases.ObservePlaybackPositionUseCase;
import com.reda.media.domain.usecases.ObserveVideoFavouritesUseCase;
import com.reda.media.domain.usecases.OrderedVideoIdsUseCase;
import com.reda.media.domain.usecases.SavePlaybackPositionUseCase;
import com.reda.media.domain.usecases.ToggleVideoFavouriteUseCase;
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
public final class VideoPlayerViewModel_Factory implements Factory<VideoPlayerViewModel> {
  private final Provider<SavedStateHandle> savedStateHandleProvider;

  private final Provider<LoadVideoUseCase> loadVideoProvider;

  private final Provider<OrderedVideoIdsUseCase> orderedVideoIdsProvider;

  private final Provider<ObservePlaybackPositionUseCase> observePositionProvider;

  private final Provider<SavePlaybackPositionUseCase> savePositionProvider;

  private final Provider<ToggleVideoFavouriteUseCase> toggleFavouriteProvider;

  private final Provider<ObserveVideoFavouritesUseCase> observeFavouritesProvider;

  private final Provider<DeleteMediaUseCase> deleteMediaProvider;

  private VideoPlayerViewModel_Factory(Provider<SavedStateHandle> savedStateHandleProvider,
      Provider<LoadVideoUseCase> loadVideoProvider,
      Provider<OrderedVideoIdsUseCase> orderedVideoIdsProvider,
      Provider<ObservePlaybackPositionUseCase> observePositionProvider,
      Provider<SavePlaybackPositionUseCase> savePositionProvider,
      Provider<ToggleVideoFavouriteUseCase> toggleFavouriteProvider,
      Provider<ObserveVideoFavouritesUseCase> observeFavouritesProvider,
      Provider<DeleteMediaUseCase> deleteMediaProvider) {
    this.savedStateHandleProvider = savedStateHandleProvider;
    this.loadVideoProvider = loadVideoProvider;
    this.orderedVideoIdsProvider = orderedVideoIdsProvider;
    this.observePositionProvider = observePositionProvider;
    this.savePositionProvider = savePositionProvider;
    this.toggleFavouriteProvider = toggleFavouriteProvider;
    this.observeFavouritesProvider = observeFavouritesProvider;
    this.deleteMediaProvider = deleteMediaProvider;
  }

  @Override
  public VideoPlayerViewModel get() {
    return newInstance(savedStateHandleProvider.get(), loadVideoProvider.get(), orderedVideoIdsProvider.get(), observePositionProvider.get(), savePositionProvider.get(), toggleFavouriteProvider.get(), observeFavouritesProvider.get(), deleteMediaProvider.get());
  }

  public static VideoPlayerViewModel_Factory create(
      Provider<SavedStateHandle> savedStateHandleProvider,
      Provider<LoadVideoUseCase> loadVideoProvider,
      Provider<OrderedVideoIdsUseCase> orderedVideoIdsProvider,
      Provider<ObservePlaybackPositionUseCase> observePositionProvider,
      Provider<SavePlaybackPositionUseCase> savePositionProvider,
      Provider<ToggleVideoFavouriteUseCase> toggleFavouriteProvider,
      Provider<ObserveVideoFavouritesUseCase> observeFavouritesProvider,
      Provider<DeleteMediaUseCase> deleteMediaProvider) {
    return new VideoPlayerViewModel_Factory(savedStateHandleProvider, loadVideoProvider, orderedVideoIdsProvider, observePositionProvider, savePositionProvider, toggleFavouriteProvider, observeFavouritesProvider, deleteMediaProvider);
  }

  public static VideoPlayerViewModel newInstance(SavedStateHandle savedStateHandle,
      LoadVideoUseCase loadVideo, OrderedVideoIdsUseCase orderedVideoIds,
      ObservePlaybackPositionUseCase observePosition, SavePlaybackPositionUseCase savePosition,
      ToggleVideoFavouriteUseCase toggleFavourite, ObserveVideoFavouritesUseCase observeFavourites,
      DeleteMediaUseCase deleteMedia) {
    return new VideoPlayerViewModel(savedStateHandle, loadVideo, orderedVideoIds, observePosition, savePosition, toggleFavourite, observeFavourites, deleteMedia);
  }
}
