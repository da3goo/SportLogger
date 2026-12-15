package com.sporttracker.app.feature.workout.data.di

import com.sporttracker.app.feature.workout.data.repository.WorkoutRepositoryImpl
import com.sporttracker.app.feature.workout.domain.repository.WorkoutRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class WorkoutModule {

    @Binds
    @Singleton
    abstract fun bindWorkoutRepository(
        impl: WorkoutRepositoryImpl,
    ): WorkoutRepository
}
