package com.sporttracker.app.feature.settings.data.di

import com.sporttracker.app.feature.settings.data.repository.BackupRepositoryImpl
import com.sporttracker.app.feature.settings.domain.repository.BackupRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class SettingsModule {

    @Binds
    @Singleton
    abstract fun bindBackupRepository(impl: BackupRepositoryImpl): BackupRepository
}
