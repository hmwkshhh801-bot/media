package com.reda.media.di;

import android.content.Context;
import com.reda.media.data.media.MediaStoreDataSource;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Preconditions;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;

@ScopeMetadata("javax.inject.Singleton")
@QualifierMetadata("dagger.hilt.android.qualifiers.ApplicationContext")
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
public final class AppModule_ProvideMediaStoreDataSourceFactory implements Factory<MediaStoreDataSource> {
  private final Provider<Context> contextProvider;

  private AppModule_ProvideMediaStoreDataSourceFactory(Provider<Context> contextProvider) {
    this.contextProvider = contextProvider;
  }

  @Override
  public MediaStoreDataSource get() {
    return provideMediaStoreDataSource(contextProvider.get());
  }

  public static AppModule_ProvideMediaStoreDataSourceFactory create(
      Provider<Context> contextProvider) {
    return new AppModule_ProvideMediaStoreDataSourceFactory(contextProvider);
  }

  public static MediaStoreDataSource provideMediaStoreDataSource(Context context) {
    return Preconditions.checkNotNullFromProvides(AppModule.INSTANCE.provideMediaStoreDataSource(context));
  }
}
