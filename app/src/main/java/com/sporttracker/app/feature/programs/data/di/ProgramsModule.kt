package com.sporttracker.app.feature.programs.data.di

import com.sporttracker.app.feature.programs.data.repository.ProgramRepositoryImpl
import com.sporttracker.app.feature.programs.data.storage.ProgramFileStorage
import com.sporttracker.app.feature.programs.data.storage.SafProgramFileStorage
import com.sporttracker.app.feature.programs.domain.repository.ProgramRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class ProgramsModule {

    @Binds
    @Singleton
    abstract fun bindProgramRepository(
        impl: ProgramRepositoryImpl,
    ): ProgramRepository

    @Binds
    @Singleton
    abstract fun bindProgramFileStorage(
        impl: SafProgramFileStorage,
    ): ProgramFileStorage
}
