package com.reda.media.ui.screens.common;

import android.content.Context;
import com.reda.media.domain.usecases.ObserveHomeSummaryUseCase;
import com.reda.media.domain.usecases.RefreshMediaCountsUseCase;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;

@ScopeMetadata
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
public final class MediaCountsViewModel_Factory implements Factory<MediaCountsViewModel> {
  private final Provider<Context> contextProvider;

  private final Provider<ObserveHomeSummaryUseCase> observeHomeSummaryProvider;

  private final Provider<RefreshMediaCountsUseCase> refreshMediaCountsProvider;

  private MediaCountsViewModel_Factory(Provider<Context> contextProvider,
      Provider<ObserveHomeSummaryUseCase> observeHomeSummaryProvider,
      Provider<RefreshMediaCountsUseCase> refreshMediaCountsProvider) {
    this.contextProvider = contextProvider;
    this.observeHomeSummaryProvider = observeHomeSummaryProvider;
    this.refreshMediaCountsProvider = refreshMediaCountsProvider;
  }

  @Override
  public MediaCountsViewModel get() {
    return newInstance(contextProvider.get(), observeHomeSummaryProvider.get(), refreshMediaCountsProvider.get());
  }

  public static MediaCountsViewModel_Factory create(Provider<Context> contextProvider,
      Provider<ObserveHomeSummaryUseCase> observeHomeSummaryProvider,
      Provider<RefreshMediaCountsUseCase> refreshMediaCountsProvider) {
    return new MediaCountsViewModel_Factory(contextProvider, observeHomeSummaryProvider, refreshMediaCountsProvider);
  }

  public static MediaCountsViewModel newInstance(Context context,
      ObserveHomeSummaryUseCase observeHomeSummary, RefreshMediaCountsUseCase refreshMediaCounts) {
    return new MediaCountsViewModel(context, observeHomeSummary, refreshMediaCounts);
  }
}
