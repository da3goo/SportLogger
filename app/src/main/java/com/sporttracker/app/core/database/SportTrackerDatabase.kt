package com.sporttracker.app.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.sporttracker.app.core.database.converters.DatabaseConverters
import com.sporttracker.app.core.database.dao.ExerciseDao
import com.sporttracker.app.core.database.dao.PlanExerciseDao
import com.sporttracker.app.core.database.dao.ProgramDao
import com.sporttracker.app.core.database.dao.WorkoutSessionDao
import com.sporttracker.app.core.database.entity.ExerciseEntity
import com.sporttracker.app.core.database.entity.PlanExerciseEntity
import com.sporttracker.app.core.database.entity.ProgramEntity
import com.sporttracker.app.core.database.entity.WorkoutExerciseLogEntity
import com.sporttracker.app.core.database.entity.WorkoutPlanEntity
import com.sporttracker.app.core.database.entity.WorkoutSessionEntity
import com.sporttracker.app.core.database.entity.WorkoutSetLogEntity

@Database(
    entities = [
        ExerciseEntity::class,
        ProgramEntity::class,
        WorkoutPlanEntity::class,
        PlanExerciseEntity::class,
        WorkoutSessionEntity::class,
        WorkoutExerciseLogEntity::class,
        WorkoutSetLogEntity::class,
    ],
    version = 5,
    exportSchema = true,
)
@TypeConverters(DatabaseConverters::class)
abstract class SportTrackerDatabase : RoomDatabase() {
    abstract fun exerciseDao(): ExerciseDao
    abstract fun programDao(): ProgramDao
    abstract fun planExerciseDao(): PlanExerciseDao
    abstract fun workoutSessionDao(): WorkoutSessionDao

    companion object {
        const val DATABASE_NAME = "sport_tracker.db"
    }
}
