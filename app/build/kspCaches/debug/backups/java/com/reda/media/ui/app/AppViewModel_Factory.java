package com.reda.media.ui.app;

import com.reda.media.domain.usecases.ObserveAppearanceUseCase;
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
public final class AppViewModel_Factory implements Factory<AppViewModel> {
  private final Provider<ObserveAppearanceUseCase> observeAppearanceProvider;

  private AppViewModel_Factory(Provider<ObserveAppearanceUseCase> observeAppearanceProvider) {
    this.observeAppearanceProvider = observeAppearanceProvider;
  }

  @Override
  public AppViewModel get() {
    return newInstance(observeAppearanceProvider.get());
  }

  public static AppViewModel_Factory create(
      Provider<ObserveAppearanceUseCase> observeAppearanceProvider) {
    return new AppViewModel_Factory(observeAppearanceProvider);
  }

  public static AppViewModel newInstance(ObserveAppearanceUseCase observeAppearance) {
    return new AppViewModel(observeAppearance);
  }
}
