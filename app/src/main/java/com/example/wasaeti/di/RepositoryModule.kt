package com.example.wasaeti.di

import com.example.wasaeti.data.repositories.MediaRepositoryImpl
import com.example.wasaeti.data.repositories.SettingsRepositoryImpl
import com.example.wasaeti.domain.repositories.MediaRepository
import com.example.wasaeti.domain.repositories.SettingsRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindMediaRepository(impl: MediaRepositoryImpl): MediaRepository

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository
}
