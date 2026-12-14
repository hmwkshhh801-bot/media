package com.reda.media.ui.screens.gallery;

import com.reda.media.data.media.MediaChangeNotifier;
import com.reda.media.domain.usecases.ObserveAlbumsUseCase;
import com.reda.media.domain.usecases.ObservePhotoFavouritesUseCase;
import com.reda.media.domain.usecases.ObservePhotosUseCase;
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
public final class PhotosViewModel_Factory implements Factory<PhotosViewModel> {
  private final Provider<ObservePhotosUseCase> observePhotosProvider;

  private final Provider<ObserveAlbumsUseCase> observeAlbumsProvider;

  private final Provider<ObservePhotoFavouritesUseCase> observeFavouritesProvider;

  private final Provider<MediaChangeNotifier> mediaChangesProvider;

  private PhotosViewModel_Factory(Provider<ObservePhotosUseCase> observePhotosProvider,
      Provider<ObserveAlbumsUseCase> observeAlbumsProvider,
      Provider<ObservePhotoFavouritesUseCase> observeFavouritesProvider,
      Provider<MediaChangeNotifier> mediaChangesProvider) {
    this.observePhotosProvider = observePhotosProvider;
    this.observeAlbumsProvider = observeAlbumsProvider;
    this.observeFavouritesProvider = observeFavouritesProvider;
    this.mediaChangesProvider = mediaChangesProvider;
  }

  @Override
  public PhotosViewModel get() {
    return newInstance(observePhotosProvider.get(), observeAlbumsProvider.get(), observeFavouritesProvider.get(), mediaChangesProvider.get());
  }

  public static PhotosViewModel_Factory create(Provider<ObservePhotosUseCase> observePhotosProvider,
      Provider<ObserveAlbumsUseCase> observeAlbumsProvider,
      Provider<ObservePhotoFavouritesUseCase> observeFavouritesProvider,
      Provider<MediaChangeNotifier> mediaChangesProvider) {
    return new PhotosViewModel_Factory(observePhotosProvider, observeAlbumsProvider, observeFavouritesProvider, mediaChangesProvider);
  }

  public static PhotosViewModel newInstance(ObservePhotosUseCase observePhotos,
      ObserveAlbumsUseCase observeAlbums, ObservePhotoFavouritesUseCase observeFavourites,
      MediaChangeNotifier mediaChanges) {
    return new PhotosViewModel(observePhotos, observeAlbums, observeFavourites, mediaChanges);
  }
}
