package com.reda.media;

import android.app.Activity;
import android.app.Service;
import android.view.View;
import androidx.datastore.core.DataStore;
import androidx.datastore.preferences.core.Preferences;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.ViewModel;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
import com.reda.media.data.media.MediaChangeNotifier;
import com.reda.media.data.media.MediaStoreDataSource;
import com.reda.media.data.repositories.MediaRepositoryImpl;
import com.reda.media.data.repositories.SettingsRepositoryImpl;
import com.reda.media.data.vault.VaultDataSource;
import com.reda.media.data.vault.VaultPlaybackController;
import com.reda.media.data.vault.VaultRepository;
import com.reda.media.di.AppModule_ProvideMediaStoreDataSourceFactory;
import com.reda.media.di.AppModule_ProvideSettingsDataStoreFactory;
import com.reda.media.di.VaultModule_ProvideVaultDataSourceFactoryFactory;
import com.reda.media.di.VaultModule_ProvideVaultDirectoryFactory;
import com.reda.media.domain.usecases.DeleteMediaUseCase;
import com.reda.media.domain.usecases.LoadPhotoUseCase;
import com.reda.media.domain.usecases.LoadVideoUseCase;
import com.reda.media.domain.usecases.ObserveAlbumsUseCase;
import com.reda.media.domain.usecases.ObserveAppearanceUseCase;
import com.reda.media.domain.usecases.ObserveHomeSummaryUseCase;
import com.reda.media.domain.usecases.ObservePhotoFavouritesUseCase;
import com.reda.media.domain.usecases.ObservePhotosUseCase;
import com.reda.media.domain.usecases.ObservePlaybackPositionUseCase;
import com.reda.media.domain.usecases.ObserveVideoFavouritesUseCase;
import com.reda.media.domain.usecases.ObserveVideosUseCase;
import com.reda.media.domain.usecases.OrderedPhotoIdsUseCase;
import com.reda.media.domain.usecases.OrderedVideoIdsUseCase;
import com.reda.media.domain.usecases.RefreshMediaCountsUseCase;
import com.reda.media.domain.usecases.ResetAppearanceUseCase;
import com.reda.media.domain.usecases.SavePlaybackPositionUseCase;
import com.reda.media.domain.usecases.SetAccentUseCase;
import com.reda.media.domain.usecases.SetBackgroundUseCase;
import com.reda.media.domain.usecases.SetPaletteUseCase;
import com.reda.media.domain.usecases.SetThemeModeUseCase;
import com.reda.media.domain.usecases.TogglePhotoFavouriteUseCase;
import com.reda.media.domain.usecases.ToggleVideoFavouriteUseCase;
import com.reda.media.ui.app.AppViewModel;
import com.reda.media.ui.app.AppViewModel_HiltModules;
import com.reda.media.ui.app.AppViewModel_HiltModules_BindsModule_Binds_LazyMapKey;
import com.reda.media.ui.app.AppViewModel_HiltModules_KeyModule_Provide_LazyMapKey;
import com.reda.media.ui.screens.common.MediaCountsViewModel;
import com.reda.media.ui.screens.common.MediaCountsViewModel_HiltModules;
import com.reda.media.ui.screens.common.MediaCountsViewModel_HiltModules_BindsModule_Binds_LazyMapKey;
import com.reda.media.ui.screens.common.MediaCountsViewModel_HiltModules_KeyModule_Provide_LazyMapKey;
import com.reda.media.ui.screens.gallery.PhotoViewerViewModel;
import com.reda.media.ui.screens.gallery.PhotoViewerViewModel_HiltModules;
import com.reda.media.ui.screens.gallery.PhotoViewerViewModel_HiltModules_BindsModule_Binds_LazyMapKey;
import com.reda.media.ui.screens.gallery.PhotoViewerViewModel_HiltModules_KeyModule_Provide_LazyMapKey;
import com.reda.media.ui.screens.gallery.PhotosViewModel;
import com.reda.media.ui.screens.gallery.PhotosViewModel_HiltModules;
import com.reda.media.ui.screens.gallery.PhotosViewModel_HiltModules_BindsModule_Binds_LazyMapKey;
import com.reda.media.ui.screens.gallery.PhotosViewModel_HiltModules_KeyModule_Provide_LazyMapKey;
import com.reda.media.ui.screens.music.MusicViewModel;
import com.reda.media.ui.screens.music.MusicViewModel_HiltModules;
import com.reda.media.ui.screens.music.MusicViewModel_HiltModules_BindsModule_Binds_LazyMapKey;
import com.reda.media.ui.screens.music.MusicViewModel_HiltModules_KeyModule_Provide_LazyMapKey;
import com.reda.media.ui.screens.settings.SettingsViewModel;
import com.reda.media.ui.screens.settings.SettingsViewModel_HiltModules;
import com.reda.media.ui.screens.settings.SettingsViewModel_HiltModules_BindsModule_Binds_LazyMapKey;
import com.reda.media.ui.screens.settings.SettingsViewModel_HiltModules_KeyModule_Provide_LazyMapKey;
import com.reda.media.ui.screens.vault.VaultPhotoViewModel;
import com.reda.media.ui.screens.vault.VaultPhotoViewModel_HiltModules;
import com.reda.media.ui.screens.vault.VaultPhotoViewModel_HiltModules_BindsModule_Binds_LazyMapKey;
import com.reda.media.ui.screens.vault.VaultPhotoViewModel_HiltModules_KeyModule_Provide_LazyMapKey;
import com.reda.media.ui.screens.vault.VaultPlayerViewModel;
import com.reda.media.ui.screens.vault.VaultPlayerViewModel_HiltModules;
import com.reda.media.ui.screens.vault.VaultPlayerViewModel_HiltModules_BindsModule_Binds_LazyMapKey;
import com.reda.media.ui.screens.vault.VaultPlayerViewModel_HiltModules_KeyModule_Provide_LazyMapKey;
import com.reda.media.ui.screens.vault.VaultViewModel;
import com.reda.media.ui.screens.vault.VaultViewModel_HiltModules;
import com.reda.media.ui.screens.vault.VaultViewModel_HiltModules_BindsModule_Binds_LazyMapKey;
import com.reda.media.ui.screens.vault.VaultViewModel_HiltModules_KeyModule_Provide_LazyMapKey;
import com.reda.media.ui.screens.video.VideoPlayerViewModel;
import com.reda.media.ui.screens.video.VideoPlayerViewModel_HiltModules;
import com.reda.media.ui.screens.video.VideoPlayerViewModel_HiltModules_BindsModule_Binds_LazyMapKey;
import com.reda.media.ui.screens.video.VideoPlayerViewModel_HiltModules_KeyModule_Provide_LazyMapKey;
import com.reda.media.ui.screens.video.VideosViewModel;
import com.reda.media.ui.screens.video.VideosViewModel_HiltModules;
import com.reda.media.ui.screens.video.VideosViewModel_HiltModules_BindsModule_Binds_LazyMapKey;
import com.reda.media.ui.screens.video.VideosViewModel_HiltModules_KeyModule_Provide_LazyMapKey;
import dagger.hilt.android.ActivityRetainedLifecycle;
import dagger.hilt.android.ViewModelLifecycle;
import dagger.hilt.android.internal.builders.ActivityComponentBuilder;
import dagger.hilt.android.internal.builders.ActivityRetainedComponentBuilder;
import dagger.hilt.android.internal.builders.FragmentComponentBuilder;
import dagger.hilt.android.internal.builders.ServiceComponentBuilder;
import dagger.hilt.android.internal.builders.ViewComponentBuilder;
import dagger.hilt.android.internal.builders.ViewModelComponentBuilder;
import dagger.hilt.android.internal.builders.ViewWithFragmentComponentBuilder;
import dagger.hilt.android.internal.lifecycle.DefaultViewModelFactories;
import dagger.hilt.android.internal.lifecycle.DefaultViewModelFactories_InternalFactoryFactory_Factory;
import dagger.hilt.android.internal.managers.ActivityRetainedComponentManager_LifecycleModule_ProvideActivityRetainedLifecycleFactory;
import dagger.hilt.android.internal.managers.SavedStateHandleHolder;
import dagger.hilt.android.internal.modules.ApplicationContextModule;
import dagger.hilt.android.internal.modules.ApplicationContextModule_ProvideContextFactory;
import dagger.internal.DaggerGenerated;
import dagger.internal.DoubleCheck;
import dagger.internal.LazyClassKeyMap;
import dagger.internal.Preconditions;
import dagger.internal.Provider;
import java.io.File;
import java.util.Map;
import java.util.Set;
import javax.annotation.processing.Generated;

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
public final class DaggerMediaApplication_HiltComponents_SingletonC {
  private DaggerMediaApplication_HiltComponents_SingletonC() {
  }

  public static Builder builder() {
    return new Builder();
  }

  public static final class Builder {
    private ApplicationContextModule applicationContextModule;

    private Builder() {
    }

    public Builder applicationContextModule(ApplicationContextModule applicationContextModule) {
      this.applicationContextModule = Preconditions.checkNotNull(applicationContextModule);
      return this;
    }

    public MediaApplication_HiltComponents.SingletonC build() {
      Preconditions.checkBuilderRequirement(applicationContextModule, ApplicationContextModule.class);
      return new ComponentImpl(applicationContextModule);
    }
  }

  private static final class ActivityRetainedCBuilder implements MediaApplication_HiltComponents.ActivityRetainedC.Builder {
    private final ComponentImpl componentImpl;

    private SavedStateHandleHolder savedStateHandleHolder;

    private ActivityRetainedCBuilder(ComponentImpl componentImpl) {
      this.componentImpl = componentImpl;
    }

    @Override
    public ActivityRetainedCBuilder savedStateHandleHolder(
        SavedStateHandleHolder savedStateHandleHolder) {
      this.savedStateHandleHolder = Preconditions.checkNotNull(savedStateHandleHolder);
      return this;
    }

    @Override
    public MediaApplication_HiltComponents.ActivityRetainedC build() {
      Preconditions.checkBuilderRequirement(savedStateHandleHolder, SavedStateHandleHolder.class);
      return new ActivityRetainedCImpl(componentImpl, savedStateHandleHolder);
    }
  }

  private static final class ActivityCBuilder implements MediaApplication_HiltComponents.ActivityC.Builder {
    private final ComponentImpl componentImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private Activity activity;

    private ActivityCBuilder(ComponentImpl componentImpl,
        ActivityRetainedCImpl activityRetainedCImpl) {
      this.componentImpl = componentImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
    }

    @Override
    public ActivityCBuilder activity(Activity activity) {
      this.activity = Preconditions.checkNotNull(activity);
      return this;
    }

    @Override
    public MediaApplication_HiltComponents.ActivityC build() {
      Preconditions.checkBuilderRequirement(activity, Activity.class);
      return new ActivityCImpl(componentImpl, activityRetainedCImpl, activity);
    }
  }

  private static final class FragmentCBuilder implements MediaApplication_HiltComponents.FragmentC.Builder {
    private final ComponentImpl componentImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ActivityCImpl activityCImpl;

    private Fragment fragment;

    private FragmentCBuilder(ComponentImpl componentImpl,
        ActivityRetainedCImpl activityRetainedCImpl, ActivityCImpl activityCImpl) {
      this.componentImpl = componentImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
      this.activityCImpl = activityCImpl;
    }

    @Override
    public FragmentCBuilder fragment(Fragment fragment) {
      this.fragment = Preconditions.checkNotNull(fragment);
      return this;
    }

    @Override
    public MediaApplication_HiltComponents.FragmentC build() {
      Preconditions.checkBuilderRequirement(fragment, Fragment.class);
      return new FragmentCImpl(componentImpl, activityRetainedCImpl, activityCImpl, fragment);
    }
  }

  private static final class ViewWithFragmentCBuilder implements MediaApplication_HiltComponents.ViewWithFragmentC.Builder {
    private final ComponentImpl componentImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ActivityCImpl activityCImpl;

    private final FragmentCImpl fragmentCImpl;

    private View view;

    private ViewWithFragmentCBuilder(ComponentImpl componentImpl,
        ActivityRetainedCImpl activityRetainedCImpl, ActivityCImpl activityCImpl,
        FragmentCImpl fragmentCImpl) {
      this.componentImpl = componentImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
      this.activityCImpl = activityCImpl;
      this.fragmentCImpl = fragmentCImpl;
    }

    @Override
    public ViewWithFragmentCBuilder view(View view) {
      this.view = Preconditions.checkNotNull(view);
      return this;
    }

    @Override
    public MediaApplication_HiltComponents.ViewWithFragmentC build() {
      Preconditions.checkBuilderRequirement(view, View.class);
      return new ViewWithFragmentCImpl(componentImpl, activityRetainedCImpl, activityCImpl, fragmentCImpl, view);
    }
  }

  private static final class ViewCBuilder implements MediaApplication_HiltComponents.ViewC.Builder {
    private final ComponentImpl componentImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ActivityCImpl activityCImpl;

    private View view;

    private ViewCBuilder(ComponentImpl componentImpl, ActivityRetainedCImpl activityRetainedCImpl,
        ActivityCImpl activityCImpl) {
      this.componentImpl = componentImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
      this.activityCImpl = activityCImpl;
    }

    @Override
    public ViewCBuilder view(View view) {
      this.view = Preconditions.checkNotNull(view);
      return this;
    }

    @Override
    public MediaApplication_HiltComponents.ViewC build() {
      Preconditions.checkBuilderRequirement(view, View.class);
      return new ViewCImpl(componentImpl, activityRetainedCImpl, activityCImpl, view);
    }
  }

  private static final class ViewModelCBuilder implements MediaApplication_HiltComponents.ViewModelC.Builder {
    private final ComponentImpl componentImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private SavedStateHandle savedStateHandle;

    private ViewModelLifecycle viewModelLifecycle;

    private ViewModelCBuilder(ComponentImpl componentImpl,
        ActivityRetainedCImpl activityRetainedCImpl) {
      this.componentImpl = componentImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
    }

    @Override
    public ViewModelCBuilder savedStateHandle(SavedStateHandle handle) {
      this.savedStateHandle = Preconditions.checkNotNull(handle);
      return this;
    }

    @Override
    public ViewModelCBuilder viewModelLifecycle(ViewModelLifecycle viewModelLifecycle) {
      this.viewModelLifecycle = Preconditions.checkNotNull(viewModelLifecycle);
      return this;
    }

    @Override
    public MediaApplication_HiltComponents.ViewModelC build() {
      Preconditions.checkBuilderRequirement(savedStateHandle, SavedStateHandle.class);
      Preconditions.checkBuilderRequirement(viewModelLifecycle, ViewModelLifecycle.class);
      return new ViewModelCImpl(componentImpl, activityRetainedCImpl, savedStateHandle, viewModelLifecycle);
    }
  }

  private static final class ServiceCBuilder implements MediaApplication_HiltComponents.ServiceC.Builder {
    private final ComponentImpl componentImpl;

    private Service service;

    private ServiceCBuilder(ComponentImpl componentImpl) {
      this.componentImpl = componentImpl;
    }

    @Override
    public ServiceCBuilder service(Service service) {
      this.service = Preconditions.checkNotNull(service);
      return this;
    }

    @Override
    public MediaApplication_HiltComponents.ServiceC build() {
      Preconditions.checkBuilderRequirement(service, Service.class);
      return new ServiceCImpl(componentImpl, service);
    }
  }

  private static final class ViewWithFragmentCImpl extends MediaApplication_HiltComponents.ViewWithFragmentC {
    private final ComponentImpl componentImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ActivityCImpl activityCImpl;

    private final FragmentCImpl fragmentCImpl;

    private final ViewWithFragmentCImpl viewWithFragmentCImpl = this;

    ViewWithFragmentCImpl(ComponentImpl componentImpl, ActivityRetainedCImpl activityRetainedCImpl,
        ActivityCImpl activityCImpl, FragmentCImpl fragmentCImpl, View viewParam) {
      this.componentImpl = componentImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
      this.activityCImpl = activityCImpl;
      this.fragmentCImpl = fragmentCImpl;


    }
  }

  private static final class FragmentCImpl extends MediaApplication_HiltComponents.FragmentC {
    private final ComponentImpl componentImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ActivityCImpl activityCImpl;

    private final FragmentCImpl fragmentCImpl = this;

    FragmentCImpl(ComponentImpl componentImpl, ActivityRetainedCImpl activityRetainedCImpl,
        ActivityCImpl activityCImpl, Fragment fragmentParam) {
      this.componentImpl = componentImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
      this.activityCImpl = activityCImpl;


    }

    @Override
    public DefaultViewModelFactories.InternalFactoryFactory getHiltInternalFactoryFactory() {
      return activityCImpl.getHiltInternalFactoryFactory();
    }

    @Override
    public ViewWithFragmentComponentBuilder viewWithFragmentComponentBuilder() {
      return new ViewWithFragmentCBuilder(componentImpl, activityRetainedCImpl, activityCImpl, fragmentCImpl);
    }
  }

  private static final class ViewCImpl extends MediaApplication_HiltComponents.ViewC {
    private final ComponentImpl componentImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ActivityCImpl activityCImpl;

    private final ViewCImpl viewCImpl = this;

    ViewCImpl(ComponentImpl componentImpl, ActivityRetainedCImpl activityRetainedCImpl,
        ActivityCImpl activityCImpl, View viewParam) {
      this.componentImpl = componentImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
      this.activityCImpl = activityCImpl;


    }
  }

  private static final class ActivityCImpl extends MediaApplication_HiltComponents.ActivityC {
    private final ComponentImpl componentImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ActivityCImpl activityCImpl = this;

    ActivityCImpl(ComponentImpl componentImpl, ActivityRetainedCImpl activityRetainedCImpl,
        Activity activityParam) {
      this.componentImpl = componentImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;


    }

    ImmutableMap keySetMapOfClassOfObjectAndBooleanBuilder() {
      ImmutableMap.Builder mapBuilder = ImmutableMap.<String, Boolean>builderWithExpectedSize(11);
      mapBuilder.put(AppViewModel_HiltModules_KeyModule_Provide_LazyMapKey.lazyClassKeyName, AppViewModel_HiltModules.KeyModule.provide());
      mapBuilder.put(MediaCountsViewModel_HiltModules_KeyModule_Provide_LazyMapKey.lazyClassKeyName, MediaCountsViewModel_HiltModules.KeyModule.provide());
      mapBuilder.put(MusicViewModel_HiltModules_KeyModule_Provide_LazyMapKey.lazyClassKeyName, MusicViewModel_HiltModules.KeyModule.provide());
      mapBuilder.put(PhotoViewerViewModel_HiltModules_KeyModule_Provide_LazyMapKey.lazyClassKeyName, PhotoViewerViewModel_HiltModules.KeyModule.provide());
      mapBuilder.put(PhotosViewModel_HiltModules_KeyModule_Provide_LazyMapKey.lazyClassKeyName, PhotosViewModel_HiltModules.KeyModule.provide());
      mapBuilder.put(SettingsViewModel_HiltModules_KeyModule_Provide_LazyMapKey.lazyClassKeyName, SettingsViewModel_HiltModules.KeyModule.provide());
      mapBuilder.put(VaultPhotoViewModel_HiltModules_KeyModule_Provide_LazyMapKey.lazyClassKeyName, VaultPhotoViewModel_HiltModules.KeyModule.provide());
      mapBuilder.put(VaultPlayerViewModel_HiltModules_KeyModule_Provide_LazyMapKey.lazyClassKeyName, VaultPlayerViewModel_HiltModules.KeyModule.provide());
      mapBuilder.put(VaultViewModel_HiltModules_KeyModule_Provide_LazyMapKey.lazyClassKeyName, VaultViewModel_HiltModules.KeyModule.provide());
      mapBuilder.put(VideoPlayerViewModel_HiltModules_KeyModule_Provide_LazyMapKey.lazyClassKeyName, VideoPlayerViewModel_HiltModules.KeyModule.provide());
      mapBuilder.put(VideosViewModel_HiltModules_KeyModule_Provide_LazyMapKey.lazyClassKeyName, VideosViewModel_HiltModules.KeyModule.provide());
      return mapBuilder.build();
    }

    @Override
    public void injectMainActivity(MainActivity arg0) {
    }

    @Override
    public DefaultViewModelFactories.InternalFactoryFactory getHiltInternalFactoryFactory() {
      return DefaultViewModelFactories_InternalFactoryFactory_Factory.newInstance(getViewModelKeys(), new ViewModelCBuilder(componentImpl, activityRetainedCImpl));
    }

    @Override
    public Map<Class<?>, Boolean> getViewModelKeys() {
      return LazyClassKeyMap.<Boolean>of(keySetMapOfClassOfObjectAndBooleanBuilder());
    }

    @Override
    public ViewModelComponentBuilder getViewModelComponentBuilder() {
      return new ViewModelCBuilder(componentImpl, activityRetainedCImpl);
    }

    @Override
    public FragmentComponentBuilder fragmentComponentBuilder() {
      return new FragmentCBuilder(componentImpl, activityRetainedCImpl, activityCImpl);
    }

    @Override
    public ViewComponentBuilder viewComponentBuilder() {
      return new ViewCBuilder(componentImpl, activityRetainedCImpl, activityCImpl);
    }
  }

  private static final class ViewModelCImpl extends MediaApplication_HiltComponents.ViewModelC {
    private final SavedStateHandle savedStateHandle;

    private final ComponentImpl componentImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ViewModelCImpl viewModelCImpl = this;

    Provider<AppViewModel> appViewModelProvider;

    Provider<MediaCountsViewModel> mediaCountsViewModelProvider;

    Provider<MusicViewModel> musicViewModelProvider;

    Provider<PhotoViewerViewModel> photoViewerViewModelProvider;

    Provider<PhotosViewModel> photosViewModelProvider;

    Provider<SettingsViewModel> settingsViewModelProvider;

    Provider<VaultPhotoViewModel> vaultPhotoViewModelProvider;

    Provider<VaultPlayerViewModel> vaultPlayerViewModelProvider;

    Provider<VaultViewModel> vaultViewModelProvider;

    Provider<VideoPlayerViewModel> videoPlayerViewModelProvider;

    Provider<VideosViewModel> videosViewModelProvider;

    ViewModelCImpl(ComponentImpl componentImpl, ActivityRetainedCImpl activityRetainedCImpl,
        SavedStateHandle savedStateHandleParam, ViewModelLifecycle viewModelLifecycleParam) {
      this.componentImpl = componentImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
      this.savedStateHandle = savedStateHandleParam;
      initialize(savedStateHandleParam, viewModelLifecycleParam);

    }

    ObserveAppearanceUseCase observeAppearanceUseCase() {
      return new ObserveAppearanceUseCase(componentImpl.settingsRepositoryImplProvider.get());
    }

    ObserveHomeSummaryUseCase observeHomeSummaryUseCase() {
      return new ObserveHomeSummaryUseCase(componentImpl.mediaRepositoryImplProvider.get());
    }

    RefreshMediaCountsUseCase refreshMediaCountsUseCase() {
      return new RefreshMediaCountsUseCase(componentImpl.mediaRepositoryImplProvider.get());
    }

    LoadPhotoUseCase loadPhotoUseCase() {
      return new LoadPhotoUseCase(componentImpl.mediaRepositoryImplProvider.get());
    }

    OrderedPhotoIdsUseCase orderedPhotoIdsUseCase() {
      return new OrderedPhotoIdsUseCase(componentImpl.mediaRepositoryImplProvider.get());
    }

    TogglePhotoFavouriteUseCase togglePhotoFavouriteUseCase() {
      return new TogglePhotoFavouriteUseCase(componentImpl.mediaRepositoryImplProvider.get());
    }

    ObservePhotoFavouritesUseCase observePhotoFavouritesUseCase() {
      return new ObservePhotoFavouritesUseCase(componentImpl.mediaRepositoryImplProvider.get());
    }

    DeleteMediaUseCase deleteMediaUseCase() {
      return new DeleteMediaUseCase(componentImpl.mediaRepositoryImplProvider.get());
    }

    ObservePhotosUseCase observePhotosUseCase() {
      return new ObservePhotosUseCase(componentImpl.mediaRepositoryImplProvider.get());
    }

    ObserveAlbumsUseCase observeAlbumsUseCase() {
      return new ObserveAlbumsUseCase(componentImpl.mediaRepositoryImplProvider.get());
    }

    SetThemeModeUseCase setThemeModeUseCase() {
      return new SetThemeModeUseCase(componentImpl.settingsRepositoryImplProvider.get());
    }

    SetPaletteUseCase setPaletteUseCase() {
      return new SetPaletteUseCase(componentImpl.settingsRepositoryImplProvider.get());
    }

    SetAccentUseCase setAccentUseCase() {
      return new SetAccentUseCase(componentImpl.settingsRepositoryImplProvider.get());
    }

    SetBackgroundUseCase setBackgroundUseCase() {
      return new SetBackgroundUseCase(componentImpl.settingsRepositoryImplProvider.get());
    }

    ResetAppearanceUseCase resetAppearanceUseCase() {
      return new ResetAppearanceUseCase(componentImpl.settingsRepositoryImplProvider.get());
    }

    LoadVideoUseCase loadVideoUseCase() {
      return new LoadVideoUseCase(componentImpl.mediaRepositoryImplProvider.get());
    }

    OrderedVideoIdsUseCase orderedVideoIdsUseCase() {
      return new OrderedVideoIdsUseCase(componentImpl.mediaRepositoryImplProvider.get());
    }

    ObservePlaybackPositionUseCase observePlaybackPositionUseCase() {
      return new ObservePlaybackPositionUseCase(componentImpl.mediaRepositoryImplProvider.get());
    }

    SavePlaybackPositionUseCase savePlaybackPositionUseCase() {
      return new SavePlaybackPositionUseCase(componentImpl.mediaRepositoryImplProvider.get());
    }

    ToggleVideoFavouriteUseCase toggleVideoFavouriteUseCase() {
      return new ToggleVideoFavouriteUseCase(componentImpl.mediaRepositoryImplProvider.get());
    }

    ObserveVideoFavouritesUseCase observeVideoFavouritesUseCase() {
      return new ObserveVideoFavouritesUseCase(componentImpl.mediaRepositoryImplProvider.get());
    }

    ObserveVideosUseCase observeVideosUseCase() {
      return new ObserveVideosUseCase(componentImpl.mediaRepositoryImplProvider.get());
    }

    ImmutableMap hiltViewModelMapMapOfClassOfObjectAndProviderOfViewModelBuilder() {
      ImmutableMap.Builder mapBuilder = ImmutableMap.<String, javax.inject.Provider<ViewModel>>builderWithExpectedSize(11);
      mapBuilder.put(AppViewModel_HiltModules_BindsModule_Binds_LazyMapKey.lazyClassKeyName, ((Provider) (appViewModelProvider)));
      mapBuilder.put(MediaCountsViewModel_HiltModules_BindsModule_Binds_LazyMapKey.lazyClassKeyName, ((Provider) (mediaCountsViewModelProvider)));
      mapBuilder.put(MusicViewModel_HiltModules_BindsModule_Binds_LazyMapKey.lazyClassKeyName, ((Provider) (musicViewModelProvider)));
      mapBuilder.put(PhotoViewerViewModel_HiltModules_BindsModule_Binds_LazyMapKey.lazyClassKeyName, ((Provider) (photoViewerViewModelProvider)));
      mapBuilder.put(PhotosViewModel_HiltModules_BindsModule_Binds_LazyMapKey.lazyClassKeyName, ((Provider) (photosViewModelProvider)));
      mapBuilder.put(SettingsViewModel_HiltModules_BindsModule_Binds_LazyMapKey.lazyClassKeyName, ((Provider) (settingsViewModelProvider)));
      mapBuilder.put(VaultPhotoViewModel_HiltModules_BindsModule_Binds_LazyMapKey.lazyClassKeyName, ((Provider) (vaultPhotoViewModelProvider)));
      mapBuilder.put(VaultPlayerViewModel_HiltModules_BindsModule_Binds_LazyMapKey.lazyClassKeyName, ((Provider) (vaultPlayerViewModelProvider)));
      mapBuilder.put(VaultViewModel_HiltModules_BindsModule_Binds_LazyMapKey.lazyClassKeyName, ((Provider) (vaultViewModelProvider)));
      mapBuilder.put(VideoPlayerViewModel_HiltModules_BindsModule_Binds_LazyMapKey.lazyClassKeyName, ((Provider) (videoPlayerViewModelProvider)));
      mapBuilder.put(VideosViewModel_HiltModules_BindsModule_Binds_LazyMapKey.lazyClassKeyName, ((Provider) (videosViewModelProvider)));
      return mapBuilder.build();
    }

    @SuppressWarnings("unchecked")
    private void initialize(final SavedStateHandle savedStateHandleParam,
        final ViewModelLifecycle viewModelLifecycleParam) {
      this.appViewModelProvider = new SwitchingProvider<>(componentImpl, activityRetainedCImpl, viewModelCImpl, 0);
      this.mediaCountsViewModelProvider = new SwitchingProvider<>(componentImpl, activityRetainedCImpl, viewModelCImpl, 1);
      this.musicViewModelProvider = new SwitchingProvider<>(componentImpl, activityRetainedCImpl, viewModelCImpl, 2);
      this.photoViewerViewModelProvider = new SwitchingProvider<>(componentImpl, activityRetainedCImpl, viewModelCImpl, 3);
      this.photosViewModelProvider = new SwitchingProvider<>(componentImpl, activityRetainedCImpl, viewModelCImpl, 4);
      this.settingsViewModelProvider = new SwitchingProvider<>(componentImpl, activityRetainedCImpl, viewModelCImpl, 5);
      this.vaultPhotoViewModelProvider = new SwitchingProvider<>(componentImpl, activityRetainedCImpl, viewModelCImpl, 6);
      this.vaultPlayerViewModelProvider = new SwitchingProvider<>(componentImpl, activityRetainedCImpl, viewModelCImpl, 7);
      this.vaultViewModelProvider = new SwitchingProvider<>(componentImpl, activityRetainedCImpl, viewModelCImpl, 8);
      this.videoPlayerViewModelProvider = new SwitchingProvider<>(componentImpl, activityRetainedCImpl, viewModelCImpl, 9);
      this.videosViewModelProvider = new SwitchingProvider<>(componentImpl, activityRetainedCImpl, viewModelCImpl, 10);
    }

    @Override
    public Map<Class<?>, javax.inject.Provider<ViewModel>> getHiltViewModelMap() {
      return LazyClassKeyMap.<javax.inject.Provider<ViewModel>>of(hiltViewModelMapMapOfClassOfObjectAndProviderOfViewModelBuilder());
    }

    @Override
    public Map<Class<?>, Object> getHiltViewModelAssistedMap() {
      return ImmutableMap.<Class<?>, Object>of();
    }

    private static final class SwitchingProvider<T> implements Provider<T> {
      private final ComponentImpl componentImpl;

      private final ActivityRetainedCImpl activityRetainedCImpl;

      private final ViewModelCImpl viewModelCImpl;

      private final int id;

      SwitchingProvider(ComponentImpl componentImpl, ActivityRetainedCImpl activityRetainedCImpl,
          ViewModelCImpl viewModelCImpl, int id) {
        this.componentImpl = componentImpl;
        this.activityRetainedCImpl = activityRetainedCImpl;
        this.viewModelCImpl = viewModelCImpl;
        this.id = id;
      }

      @Override
      @SuppressWarnings("unchecked")
      public T get() {
        switch (id) {
          case 0: // com.reda.media.ui.app.AppViewModel
          return (T) new AppViewModel(viewModelCImpl.observeAppearanceUseCase());

          case 1: // com.reda.media.ui.screens.common.MediaCountsViewModel
          return (T) new MediaCountsViewModel(ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule), viewModelCImpl.observeHomeSummaryUseCase(), viewModelCImpl.refreshMediaCountsUseCase());

          case 2: // com.reda.media.ui.screens.music.MusicViewModel
          return (T) new MusicViewModel(componentImpl.provideMediaStoreDataSourceProvider.get(), componentImpl.mediaChangeNotifierProvider.get());

          case 3: // com.reda.media.ui.screens.gallery.PhotoViewerViewModel
          return (T) new PhotoViewerViewModel(viewModelCImpl.savedStateHandle, viewModelCImpl.loadPhotoUseCase(), viewModelCImpl.orderedPhotoIdsUseCase(), viewModelCImpl.togglePhotoFavouriteUseCase(), viewModelCImpl.observePhotoFavouritesUseCase(), viewModelCImpl.deleteMediaUseCase());

          case 4: // com.reda.media.ui.screens.gallery.PhotosViewModel
          return (T) new PhotosViewModel(viewModelCImpl.observePhotosUseCase(), viewModelCImpl.observeAlbumsUseCase(), viewModelCImpl.observePhotoFavouritesUseCase(), componentImpl.mediaChangeNotifierProvider.get());

          case 5: // com.reda.media.ui.screens.settings.SettingsViewModel
          return (T) new SettingsViewModel(viewModelCImpl.observeAppearanceUseCase(), viewModelCImpl.setThemeModeUseCase(), viewModelCImpl.setPaletteUseCase(), viewModelCImpl.setAccentUseCase(), viewModelCImpl.setBackgroundUseCase(), viewModelCImpl.resetAppearanceUseCase(), componentImpl.vaultRepositoryProvider.get());

          case 6: // com.reda.media.ui.screens.vault.VaultPhotoViewModel
          return (T) new VaultPhotoViewModel(viewModelCImpl.savedStateHandle, componentImpl.vaultRepositoryProvider.get());

          case 7: // com.reda.media.ui.screens.vault.VaultPlayerViewModel
          return (T) new VaultPlayerViewModel(viewModelCImpl.savedStateHandle, componentImpl.vaultRepositoryProvider.get(), componentImpl.vaultPlaybackControllerProvider.get());

          case 8: // com.reda.media.ui.screens.vault.VaultViewModel
          return (T) new VaultViewModel(componentImpl.vaultRepositoryProvider.get(), componentImpl.vaultPlaybackControllerProvider.get());

          case 9: // com.reda.media.ui.screens.video.VideoPlayerViewModel
          return (T) new VideoPlayerViewModel(viewModelCImpl.savedStateHandle, viewModelCImpl.loadVideoUseCase(), viewModelCImpl.orderedVideoIdsUseCase(), viewModelCImpl.observePlaybackPositionUseCase(), viewModelCImpl.savePlaybackPositionUseCase(), viewModelCImpl.toggleVideoFavouriteUseCase(), viewModelCImpl.observeVideoFavouritesUseCase(), viewModelCImpl.deleteMediaUseCase());

          case 10: // com.reda.media.ui.screens.video.VideosViewModel
          return (T) new VideosViewModel(viewModelCImpl.observeVideosUseCase(), viewModelCImpl.observeVideoFavouritesUseCase(), componentImpl.mediaChangeNotifierProvider.get());

          default: throw new AssertionError(id);
        }
      }
    }
  }

  private static final class ActivityRetainedCImpl extends MediaApplication_HiltComponents.ActivityRetainedC {
    private final ComponentImpl componentImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl = this;

    Provider<ActivityRetainedLifecycle> provideActivityRetainedLifecycleProvider;

    ActivityRetainedCImpl(ComponentImpl componentImpl,
        SavedStateHandleHolder savedStateHandleHolderParam) {
      this.componentImpl = componentImpl;

      initialize(savedStateHandleHolderParam);

    }

    @SuppressWarnings("unchecked")
    private void initialize(final SavedStateHandleHolder savedStateHandleHolderParam) {
      this.provideActivityRetainedLifecycleProvider = DoubleCheck.provider(new SwitchingProvider<ActivityRetainedLifecycle>(componentImpl, activityRetainedCImpl, 0));
    }

    @Override
    public ActivityComponentBuilder activityComponentBuilder() {
      return new ActivityCBuilder(componentImpl, activityRetainedCImpl);
    }

    @Override
    public ActivityRetainedLifecycle getActivityRetainedLifecycle() {
      return provideActivityRetainedLifecycleProvider.get();
    }

    private static final class SwitchingProvider<T> implements Provider<T> {
      private final ComponentImpl componentImpl;

      private final ActivityRetainedCImpl activityRetainedCImpl;

      private final int id;

      SwitchingProvider(ComponentImpl componentImpl, ActivityRetainedCImpl activityRetainedCImpl,
          int id) {
        this.componentImpl = componentImpl;
        this.activityRetainedCImpl = activityRetainedCImpl;
        this.id = id;
      }

      @Override
      @SuppressWarnings("unchecked")
      public T get() {
        switch (id) {
          case 0: // dagger.hilt.android.ActivityRetainedLifecycle
          return (T) ActivityRetainedComponentManager_LifecycleModule_ProvideActivityRetainedLifecycleFactory.provideActivityRetainedLifecycle();

          default: throw new AssertionError(id);
        }
      }
    }
  }

  private static final class ServiceCImpl extends MediaApplication_HiltComponents.ServiceC {
    private final ComponentImpl componentImpl;

    private final ServiceCImpl serviceCImpl = this;

    ServiceCImpl(ComponentImpl componentImpl, Service serviceParam) {
      this.componentImpl = componentImpl;


    }
  }

  private static final class ComponentImpl extends MediaApplication_HiltComponents.SingletonC {
    private final ApplicationContextModule applicationContextModule;

    private final ComponentImpl componentImpl = this;

    Provider<DataStore<Preferences>> provideSettingsDataStoreProvider;

    Provider<SettingsRepositoryImpl> settingsRepositoryImplProvider;

    Provider<MediaStoreDataSource> provideMediaStoreDataSourceProvider;

    Provider<MediaRepositoryImpl> mediaRepositoryImplProvider;

    Provider<MediaChangeNotifier> mediaChangeNotifierProvider;

    Provider<VaultRepository> vaultRepositoryProvider;

    Provider<File> provideVaultDirectoryProvider;

    Provider<VaultDataSource.Factory> provideVaultDataSourceFactoryProvider;

    Provider<VaultPlaybackController> vaultPlaybackControllerProvider;

    ComponentImpl(ApplicationContextModule applicationContextModuleParam) {
      this.applicationContextModule = applicationContextModuleParam;
      initialize(applicationContextModuleParam);

    }

    @SuppressWarnings("unchecked")
    private void initialize(final ApplicationContextModule applicationContextModuleParam) {
      this.provideSettingsDataStoreProvider = DoubleCheck.provider(new SwitchingProvider<DataStore<Preferences>>(componentImpl, 1));
      this.settingsRepositoryImplProvider = DoubleCheck.provider(new SwitchingProvider<SettingsRepositoryImpl>(componentImpl, 0));
      this.provideMediaStoreDataSourceProvider = DoubleCheck.provider(new SwitchingProvider<MediaStoreDataSource>(componentImpl, 3));
      this.mediaRepositoryImplProvider = DoubleCheck.provider(new SwitchingProvider<MediaRepositoryImpl>(componentImpl, 2));
      this.mediaChangeNotifierProvider = DoubleCheck.provider(new SwitchingProvider<MediaChangeNotifier>(componentImpl, 4));
      this.vaultRepositoryProvider = DoubleCheck.provider(new SwitchingProvider<VaultRepository>(componentImpl, 5));
      this.provideVaultDirectoryProvider = DoubleCheck.provider(new SwitchingProvider<File>(componentImpl, 8));
      this.provideVaultDataSourceFactoryProvider = DoubleCheck.provider(new SwitchingProvider<VaultDataSource.Factory>(componentImpl, 7));
      this.vaultPlaybackControllerProvider = DoubleCheck.provider(new SwitchingProvider<VaultPlaybackController>(componentImpl, 6));
    }

    @Override
    public void injectMediaApplication(MediaApplication mediaApplication) {
    }

    @Override
    public Set<Boolean> getDisableFragmentGetContextFix() {
      return ImmutableSet.<Boolean>of();
    }

    @Override
    public ActivityRetainedComponentBuilder retainedComponentBuilder() {
      return new ActivityRetainedCBuilder(componentImpl);
    }

    @Override
    public ServiceComponentBuilder serviceComponentBuilder() {
      return new ServiceCBuilder(componentImpl);
    }

    private static final class SwitchingProvider<T> implements Provider<T> {
      private final ComponentImpl componentImpl;

      private final int id;

      SwitchingProvider(ComponentImpl componentImpl, int id) {
        this.componentImpl = componentImpl;
        this.id = id;
      }

      @Override
      @SuppressWarnings("unchecked")
      public T get() {
        switch (id) {
          case 0: // com.reda.media.data.repositories.SettingsRepositoryImpl
          return (T) new SettingsRepositoryImpl(componentImpl.provideSettingsDataStoreProvider.get());

          case 1: // androidx.datastore.core.DataStore<androidx.datastore.preferences.core.Preferences>
          return (T) AppModule_ProvideSettingsDataStoreFactory.provideSettingsDataStore(ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule));

          case 2: // com.reda.media.data.repositories.MediaRepositoryImpl
          return (T) new MediaRepositoryImpl(componentImpl.provideMediaStoreDataSourceProvider.get(), componentImpl.provideSettingsDataStoreProvider.get());

          case 3: // com.reda.media.data.media.MediaStoreDataSource
          return (T) AppModule_ProvideMediaStoreDataSourceFactory.provideMediaStoreDataSource(ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule));

          case 4: // com.reda.media.data.media.MediaChangeNotifier
          return (T) new MediaChangeNotifier(ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule));

          case 5: // com.reda.media.data.vault.VaultRepository
          return (T) new VaultRepository(ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule), componentImpl.provideSettingsDataStoreProvider.get());

          case 6: // com.reda.media.data.vault.VaultPlaybackController
          return (T) new VaultPlaybackController(ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule), componentImpl.provideVaultDataSourceFactoryProvider.get());

          case 7: // com.reda.media.data.vault.VaultDataSource.Factory
          return (T) VaultModule_ProvideVaultDataSourceFactoryFactory.provideVaultDataSourceFactory(ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule), componentImpl.provideVaultDirectoryProvider.get());

          case 8: // java.io.File
          return (T) VaultModule_ProvideVaultDirectoryFactory.provideVaultDirectory(ApplicationContextModule_ProvideContextFactory.provideContext(componentImpl.applicationContextModule));

          default: throw new AssertionError(id);
        }
      }
    }
  }
}
