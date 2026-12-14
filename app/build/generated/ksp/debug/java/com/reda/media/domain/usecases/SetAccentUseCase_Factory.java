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
public final class SetAccentUseCase_Factory implements Factory<SetAccentUseCase> {
  private final Provider<SettingsRepository> settingsProvider;

  private SetAccentUseCase_Factory(Provider<SettingsRepository> settingsProvider) {
    this.settingsProvider = settingsProvider;
  }

  @Override
  public SetAccentUseCase get() {
    return newInstance(settingsProvider.get());
  }

  public static SetAccentUseCase_Factory create(Provider<SettingsRepository> settingsProvider) {
    return new SetAccentUseCase_Factory(settingsProvider);
  }

  public static SetAccentUseCase newInstance(SettingsRepository settings) {
    return new SetAccentUseCase(settings);
  }
}
