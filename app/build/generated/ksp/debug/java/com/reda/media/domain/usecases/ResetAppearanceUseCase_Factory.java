package com.reda.media.domain.usecases;

import com.reda.media.domain.repositories.SettingsRepository;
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
public final class ResetAppearanceUseCase_Factory implements Factory<ResetAppearanceUseCase> {
  private final Provider<SettingsRepository> settingsProvider;

  private ResetAppearanceUseCase_Factory(Provider<SettingsRepository> settingsProvider) {
    this.settingsProvider = settingsProvider;
  }

  @Override
  public ResetAppearanceUseCase get() {
    return newInstance(settingsProvider.get());
  }

  public static ResetAppearanceUseCase_Factory create(
      Provider<SettingsRepository> settingsProvider) {
    return new ResetAppearanceUseCase_Factory(settingsProvider);
  }

  public static ResetAppearanceUseCase newInstance(SettingsRepository settings) {
    return new ResetAppearanceUseCase(settings);
  }
}
