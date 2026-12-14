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
public final class SetBackgroundUseCase_Factory implements Factory<SetBackgroundUseCase> {
  private final Provider<SettingsRepository> settingsProvider;

  private SetBackgroundUseCase_Factory(Provider<SettingsRepository> settingsProvider) {
    this.settingsProvider = settingsProvider;
  }

  @Override
  public SetBackgroundUseCase get() {
    return newInstance(settingsProvider.get());
  }

  public static SetBackgroundUseCase_Factory create(Provider<SettingsRepository> settingsProvider) {
    return new SetBackgroundUseCase_Factory(settingsProvider);
  }

  public static SetBackgroundUseCase newInstance(SettingsRepository settings) {
    return new SetBackgroundUseCase(settings);
  }
}
