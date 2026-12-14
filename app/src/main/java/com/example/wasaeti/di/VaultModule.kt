package com.example.wasaeti.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.example.wasaeti.data.vault.VaultDataSource
import com.example.wasaeti.data.vault.VaultRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import javax.inject.Singleton

/** The vault needs its directory and a data source factory for playback. */
@Module
@InstallIn(SingletonComponent::class)
object VaultModule {

    @Provides
    @Singleton
    fun provideVaultDirectory(@ApplicationContext context: Context): File =
        File(context.filesDir, "vault").apply { mkdirs() }

    @Provides
    @Singleton
    fun provideVaultDataSourceFactory(
        @ApplicationContext context: Context,
        vaultDir: File,
    ): VaultDataSource.Factory = VaultDataSource.Factory(vaultDir, context)
}
