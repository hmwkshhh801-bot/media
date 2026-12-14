package com.reda.media.di;

import android.content.Context;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Preconditions;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import java.io.File;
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
public final class VaultModule_ProvideVaultDirectoryFactory implements Factory<File> {
  private final Provider<Context> contextProvider;

  private VaultModule_ProvideVaultDirectoryFactory(Provider<Context> contextProvider) {
    this.contextProvider = contextProvider;
  }

  @Override
  public File get() {
    return provideVaultDirectory(contextProvider.get());
  }

  public static VaultModule_ProvideVaultDirectoryFactory create(Provider<Context> contextProvider) {
    return new VaultModule_ProvideVaultDirectoryFactory(contextProvider);
  }

  public static File provideVaultDirectory(Context context) {
    return Preconditions.checkNotNullFromProvides(VaultModule.INSTANCE.provideVaultDirectory(context));
  }
}
