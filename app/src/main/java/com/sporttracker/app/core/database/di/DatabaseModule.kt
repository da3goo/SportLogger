package com.sporttracker.app.core.database.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.sporttracker.app.core.database.SportTrackerDatabase
import com.sporttracker.app.core.database.dao.ExerciseDao
import com.sporttracker.app.core.database.dao.PlanExerciseDao
import com.sporttracker.app.core.database.dao.ProgramDao
import com.sporttracker.app.core.database.dao.WorkoutSessionDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    private val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE workout_set_logs ADD COLUMN reps INTEGER")
        }
    }

    private val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE workout_set_logs ADD COLUMN distanceKm REAL")
        }
    }

    private val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE plan_exercises ADD COLUMN description TEXT")
            db.execSQL("ALTER TABLE workout_exercise_logs ADD COLUMN description TEXT")
        }
    }

    private val MIGRATION_4_5 = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE workout_sessions ADD COLUMN note TEXT")
        }
    }

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context,
    ): SportTrackerDatabase = Room.databaseBuilder(
        context,
        SportTrackerDatabase::class.java,
        SportTrackerDatabase.DATABASE_NAME,
    )
        .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
        .build()

    @Provides
    fun provideExerciseDao(database: SportTrackerDatabase): ExerciseDao = database.exerciseDao()

    @Provides
    fun provideProgramDao(database: SportTrackerDatabase): ProgramDao = database.programDao()

    @Provides
    fun providePlanExerciseDao(database: SportTrackerDatabase): PlanExerciseDao = database.planExerciseDao()

    @Provides
    fun provideWorkoutSessionDao(database: SportTrackerDatabase): WorkoutSessionDao = database.workoutSessionDao()
}
