package com.reda.media.data.vault;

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
public final class VaultPlaybackController_Factory implements Factory<VaultPlaybackController> {
  private final Provider<Context> contextProvider;

  private final Provider<VaultDataSource.Factory> factoryProvider;

  private VaultPlaybackController_Factory(Provider<Context> contextProvider,
      Provider<VaultDataSource.Factory> factoryProvider) {
    this.contextProvider = contextProvider;
    this.factoryProvider = factoryProvider;
  }

  @Override
  public VaultPlaybackController get() {
    return newInstance(contextProvider.get(), factoryProvider.get());
  }

  public static VaultPlaybackController_Factory create(Provider<Context> contextProvider,
      Provider<VaultDataSource.Factory> factoryProvider) {
    return new VaultPlaybackController_Factory(contextProvider, factoryProvider);
  }

  public static VaultPlaybackController newInstance(Context context,
      VaultDataSource.Factory factory) {
    return new VaultPlaybackController(context, factory);
  }
}
