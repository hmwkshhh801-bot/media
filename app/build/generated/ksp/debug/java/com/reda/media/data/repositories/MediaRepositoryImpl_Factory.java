package com.reda.media.data.repositories;

import androidx.datastore.core.DataStore;
import androidx.datastore.preferences.core.Preferences;
import com.reda.media.data.media.MediaStoreDataSource;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;

@ScopeMetadata("javax.inject.Singleton")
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
public final class MediaRepositoryImpl_Factory implements Factory<MediaRepositoryImpl> {
  private final Provider<MediaStoreDataSource> mediaStoreProvider;

  private final Provider<DataStore<Preferences>> dataStoreProvider;

  private MediaRepositoryImpl_Factory(Provider<MediaStoreDataSource> mediaStoreProvider,
      Provider<DataStore<Preferences>> dataStoreProvider) {
    this.mediaStoreProvider = mediaStoreProvider;
    this.dataStoreProvider = dataStoreProvider;
  }

  @Override
  public MediaRepositoryImpl get() {
    return newInstance(mediaStoreProvider.get(), dataStoreProvider.get());
  }

  public static MediaRepositoryImpl_Factory create(
      Provider<MediaStoreDataSource> mediaStoreProvider,
      Provider<DataStore<Preferences>> dataStoreProvider) {
    return new MediaRepositoryImpl_Factory(mediaStoreProvider, dataStoreProvider);
  }

  public static MediaRepositoryImpl newInstance(MediaStoreDataSource mediaStore,
      DataStore<Preferences> dataStore) {
    return new MediaRepositoryImpl(mediaStore, dataStore);
  }
}
