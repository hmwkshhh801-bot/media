package com.reda.media.di;

import android.content.Context;
import com.reda.media.data.vault.VaultDataSource;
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
public final class VaultModule_ProvideVaultDataSourceFactoryFactory implements Factory<VaultDataSource.Factory> {
  private final Provider<Context> contextProvider;

  private final Provider<File> vaultDirProvider;

  private VaultModule_ProvideVaultDataSourceFactoryFactory(Provider<Context> contextProvider,
      Provider<File> vaultDirProvider) {
    this.contextProvider = contextProvider;
    this.vaultDirProvider = vaultDirProvider;
  }

  @Override
  public VaultDataSource.Factory get() {
    return provideVaultDataSourceFactory(contextProvider.get(), vaultDirProvider.get());
  }

  public static VaultModule_ProvideVaultDataSourceFactoryFactory create(
      Provider<Context> contextProvider, Provider<File> vaultDirProvider) {
    return new VaultModule_ProvideVaultDataSourceFactoryFactory(contextProvider, vaultDirProvider);
  }

  public static VaultDataSource.Factory provideVaultDataSourceFactory(Context context,
      File vaultDir) {
    return Preconditions.checkNotNullFromProvides(VaultModule.INSTANCE.provideVaultDataSourceFactory(context, vaultDir));
  }
}
