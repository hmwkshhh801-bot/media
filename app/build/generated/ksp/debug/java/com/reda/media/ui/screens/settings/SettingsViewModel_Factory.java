package com.reda.media.ui.screens.settings;

import com.reda.media.data.vault.VaultRepository;
import com.reda.media.domain.usecases.ObserveAppearanceUseCase;
import com.reda.media.domain.usecases.ResetAppearanceUseCase;
import com.reda.media.domain.usecases.SetAccentUseCase;
import com.reda.media.domain.usecases.SetBackgroundUseCase;
import com.reda.media.domain.usecases.SetPaletteUseCase;
import com.reda.media.domain.usecases.SetThemeModeUseCase;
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
public final class SettingsViewModel_Factory implements Factory<SettingsViewModel> {
  private final Provider<ObserveAppearanceUseCase> observeAppearanceProvider;

  private final Provider<SetThemeModeUseCase> setThemeModeProvider;

  private final Provider<SetPaletteUseCase> setPaletteProvider;

  private final Provider<SetAccentUseCase> setAccentProvider;

  private final Provider<SetBackgroundUseCase> setBackgroundProvider;

  private final Provider<ResetAppearanceUseCase> resetAppearanceProvider;

  private final Provider<VaultRepository> vaultRepositoryProvider;

  private SettingsViewModel_Factory(Provider<ObserveAppearanceUseCase> observeAppearanceProvider,
      Provider<SetThemeModeUseCase> setThemeModeProvider,
      Provider<SetPaletteUseCase> setPaletteProvider, Provider<SetAccentUseCase> setAccentProvider,
      Provider<SetBackgroundUseCase> setBackgroundProvider,
      Provider<ResetAppearanceUseCase> resetAppearanceProvider,
      Provider<VaultRepository> vaultRepositoryProvider) {
    this.observeAppearanceProvider = observeAppearanceProvider;
    this.setThemeModeProvider = setThemeModeProvider;
    this.setPaletteProvider = setPaletteProvider;
    this.setAccentProvider = setAccentProvider;
    this.setBackgroundProvider = setBackgroundProvider;
    this.resetAppearanceProvider = resetAppearanceProvider;
    this.vaultRepositoryProvider = vaultRepositoryProvider;
  }

  @Override
  public SettingsViewModel get() {
    return newInstance(observeAppearanceProvider.get(), setThemeModeProvider.get(), setPaletteProvider.get(), setAccentProvider.get(), setBackgroundProvider.get(), resetAppearanceProvider.get(), vaultRepositoryProvider.get());
  }

  public static SettingsViewModel_Factory create(
      Provider<ObserveAppearanceUseCase> observeAppearanceProvider,
      Provider<SetThemeModeUseCase> setThemeModeProvider,
      Provider<SetPaletteUseCase> setPaletteProvider, Provider<SetAccentUseCase> setAccentProvider,
      Provider<SetBackgroundUseCase> setBackgroundProvider,
      Provider<ResetAppearanceUseCase> resetAppearanceProvider,
      Provider<VaultRepository> vaultRepositoryProvider) {
    return new SettingsViewModel_Factory(observeAppearanceProvider, setThemeModeProvider, setPaletteProvider, setAccentProvider, setBackgroundProvider, resetAppearanceProvider, vaultRepositoryProvider);
  }

  public static SettingsViewModel newInstance(ObserveAppearanceUseCase observeAppearance,
      SetThemeModeUseCase setThemeMode, SetPaletteUseCase setPalette, SetAccentUseCase setAccent,
      SetBackgroundUseCase setBackground, ResetAppearanceUseCase resetAppearance,
      VaultRepository vaultRepository) {
    return new SettingsViewModel(observeAppearance, setThemeMode, setPalette, setAccent, setBackground, resetAppearance, vaultRepository);
  }
}
