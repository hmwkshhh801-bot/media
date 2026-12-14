package com.reda.media.ui.screens.gallery;

import androidx.lifecycle.SavedStateHandle;
import com.reda.media.domain.usecases.DeleteMediaUseCase;
import com.reda.media.domain.usecases.LoadPhotoUseCase;
import com.reda.media.domain.usecases.ObservePhotoFavouritesUseCase;
import com.reda.media.domain.usecases.OrderedPhotoIdsUseCase;
import com.reda.media.domain.usecases.TogglePhotoFavouriteUseCase;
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
public final class PhotoViewerViewModel_Factory implements Factory<PhotoViewerViewModel> {
  private final Provider<SavedStateHandle> savedStateHandleProvider;

  private final Provider<LoadPhotoUseCase> loadPhotoProvider;

  private final Provider<OrderedPhotoIdsUseCase> orderedPhotoIdsProvider;

  private final Provider<TogglePhotoFavouriteUseCase> toggleFavouriteProvider;

  private final Provider<ObservePhotoFavouritesUseCase> observeFavouritesProvider;

  private final Provider<DeleteMediaUseCase> deleteMediaProvider;

  private PhotoViewerViewModel_Factory(Provider<SavedStateHandle> savedStateHandleProvider,
      Provider<LoadPhotoUseCase> loadPhotoProvider,
      Provider<OrderedPhotoIdsUseCase> orderedPhotoIdsProvider,
      Provider<TogglePhotoFavouriteUseCase> toggleFavouriteProvider,
      Provider<ObservePhotoFavouritesUseCase> observeFavouritesProvider,
      Provider<DeleteMediaUseCase> deleteMediaProvider) {
    this.savedStateHandleProvider = savedStateHandleProvider;
    this.loadPhotoProvider = loadPhotoProvider;
    this.orderedPhotoIdsProvider = orderedPhotoIdsProvider;
    this.toggleFavouriteProvider = toggleFavouriteProvider;
    this.observeFavouritesProvider = observeFavouritesProvider;
    this.deleteMediaProvider = deleteMediaProvider;
  }

  @Override
  public PhotoViewerViewModel get() {
    return newInstance(savedStateHandleProvider.get(), loadPhotoProvider.get(), orderedPhotoIdsProvider.get(), toggleFavouriteProvider.get(), observeFavouritesProvider.get(), deleteMediaProvider.get());
  }

  public static PhotoViewerViewModel_Factory create(
      Provider<SavedStateHandle> savedStateHandleProvider,
      Provider<LoadPhotoUseCase> loadPhotoProvider,
      Provider<OrderedPhotoIdsUseCase> orderedPhotoIdsProvider,
      Provider<TogglePhotoFavouriteUseCase> toggleFavouriteProvider,
      Provider<ObservePhotoFavouritesUseCase> observeFavouritesProvider,
      Provider<DeleteMediaUseCase> deleteMediaProvider) {
    return new PhotoViewerViewModel_Factory(savedStateHandleProvider, loadPhotoProvider, orderedPhotoIdsProvider, toggleFavouriteProvider, observeFavouritesProvider, deleteMediaProvider);
  }

  public static PhotoViewerViewModel newInstance(SavedStateHandle savedStateHandle,
      LoadPhotoUseCase loadPhoto, OrderedPhotoIdsUseCase orderedPhotoIds,
      TogglePhotoFavouriteUseCase toggleFavourite, ObservePhotoFavouritesUseCase observeFavourites,
      DeleteMediaUseCase deleteMedia) {
    return new PhotoViewerViewModel(savedStateHandle, loadPhoto, orderedPhotoIds, toggleFavourite, observeFavourites, deleteMedia);
  }
}
