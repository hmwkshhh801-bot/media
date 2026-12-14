package com.reda.media.ui.screens.music;

import com.reda.media.data.media.MediaChangeNotifier;
import com.reda.media.data.media.MediaStoreDataSource;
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
public final class MusicViewModel_Factory implements Factory<MusicViewModel> {
  private final Provider<MediaStoreDataSource> dataSourceProvider;

  private final Provider<MediaChangeNotifier> mediaChangesProvider;

  private MusicViewModel_Factory(Provider<MediaStoreDataSource> dataSourceProvider,
      Provider<MediaChangeNotifier> mediaChangesProvider) {
    this.dataSourceProvider = dataSourceProvider;
    this.mediaChangesProvider = mediaChangesProvider;
  }

  @Override
  public MusicViewModel get() {
    return newInstance(dataSourceProvider.get(), mediaChangesProvider.get());
  }

  public static MusicViewModel_Factory create(Provider<MediaStoreDataSource> dataSourceProvider,
      Provider<MediaChangeNotifier> mediaChangesProvider) {
    return new MusicViewModel_Factory(dataSourceProvider, mediaChangesProvider);
  }

  public static MusicViewModel newInstance(MediaStoreDataSource dataSource,
      MediaChangeNotifier mediaChanges) {
    return new MusicViewModel(dataSource, mediaChanges);
  }
}
