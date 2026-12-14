package com.reda.media.data.media;

import android.content.Context;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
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
public final class MediaChangeNotifier_Factory implements Factory<MediaChangeNotifier> {
  private final Provider<Context> contextProvider;

  private MediaChangeNotifier_Factory(Provider<Context> contextProvider) {
    this.contextProvider = contextProvider;
  }

  @Override
  public MediaChangeNotifier get() {
    return newInstance(contextProvider.get());
  }

  public static MediaChangeNotifier_Factory create(Provider<Context> contextProvider) {
    return new MediaChangeNotifier_Factory(contextProvider);
  }

  public static MediaChangeNotifier newInstance(Context context) {
    return new MediaChangeNotifier(context);
  }
}
