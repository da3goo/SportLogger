package com.sporttracker.app.core.database.dao

import androidx.room.Embedded
import androidx.room.Relation
import com.sporttracker.app.core.database.entity.ExerciseEntity
import com.sporttracker.app.core.database.entity.PlanExerciseEntity
import com.sporttracker.app.core.database.entity.ProgramEntity
import com.sporttracker.app.core.database.entity.WorkoutExerciseLogEntity
import com.sporttracker.app.core.database.entity.WorkoutPlanEntity
import com.sporttracker.app.core.database.entity.WorkoutSessionEntity
import com.sporttracker.app.core.database.entity.WorkoutSetLogEntity

data class PlanExerciseWithDefinition(
    @Embedded val planExercise: PlanExerciseEntity,
    @Relation(
        parentColumn = "exerciseId",
        entityColumn = "id",
    )
    val exercise: ExerciseEntity,
)

data class WorkoutPlanWithExercises(
    @Embedded val plan: WorkoutPlanEntity,
    @Relation(
        entity = PlanExerciseEntity::class,
        parentColumn = "id",
        entityColumn = "planId",
    )
    val exercises: List<PlanExerciseWithDefinition>,
)

data class ProgramWithPlans(
    @Embedded val program: ProgramEntity,
    @Relation(
        entity = WorkoutPlanEntity::class,
        parentColumn = "id",
        entityColumn = "programId",
    )
    val plans: List<WorkoutPlanWithExercises>,
)

data class WorkoutExerciseLogWithSets(
    @Embedded val exerciseLog: WorkoutExerciseLogEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "exerciseLogId",
    )
    val sets: List<WorkoutSetLogEntity>,
)

data class WorkoutSessionWithDetails(
    @Embedded val session: WorkoutSessionEntity,
    @Relation(
        entity = WorkoutExerciseLogEntity::class,
        parentColumn = "id",
        entityColumn = "sessionId",
    )
    val exerciseLogs: List<WorkoutExerciseLogWithSets>,
)
