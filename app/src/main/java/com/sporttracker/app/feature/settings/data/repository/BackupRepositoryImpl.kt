package com.sporttracker.app.feature.settings.data.repository

import androidx.room.withTransaction
import com.sporttracker.app.core.database.SportTrackerDatabase
import com.sporttracker.app.core.database.dao.ExerciseDao
import com.sporttracker.app.core.database.dao.PlanExerciseDao
import com.sporttracker.app.core.database.dao.ProgramDao
import com.sporttracker.app.core.database.dao.WorkoutSessionDao
import com.sporttracker.app.core.database.entity.DurationUnit
import com.sporttracker.app.core.database.entity.PlanExerciseEntity
import com.sporttracker.app.core.database.entity.ProgramEntity
import com.sporttracker.app.core.database.entity.WorkoutExerciseLogEntity
import com.sporttracker.app.core.database.entity.WorkoutPlanEntity
import com.sporttracker.app.core.database.entity.WorkoutSessionEntity
import com.sporttracker.app.core.database.entity.WorkoutSetLogEntity
import com.sporttracker.app.feature.settings.data.serialization.BackupJsonCodec
import com.sporttracker.app.feature.settings.data.serialization.ExerciseBackupDto
import com.sporttracker.app.feature.settings.data.serialization.FullBackupEnvelope
import com.sporttracker.app.feature.settings.data.serialization.PlanExerciseBackupDto
import com.sporttracker.app.feature.settings.data.serialization.ProgramBackupDto
import com.sporttracker.app.feature.settings.data.serialization.WorkoutExerciseLogBackupDto
import com.sporttracker.app.feature.settings.data.serialization.WorkoutPlanBackupDto
import com.sporttracker.app.feature.settings.data.serialization.WorkoutSessionBackupDto
import com.sporttracker.app.feature.settings.data.serialization.WorkoutSetLogBackupDto
import com.sporttracker.app.feature.settings.domain.repository.BackupRepository
import com.sporttracker.app.feature.settings.domain.repository.BackupRestoreSummary
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BackupRepositoryImpl @Inject constructor(
    private val database: SportTrackerDatabase,
    private val exerciseDao: ExerciseDao,
    private val programDao: ProgramDao,
    private val planExerciseDao: PlanExerciseDao,
    private val workoutSessionDao: WorkoutSessionDao,
    private val backupJsonCodec: BackupJsonCodec,
) : BackupRepository {

    override suspend fun exportFullBackupToJson(): String {
        val exercises = exerciseDao.getAll()
        val programs = programDao.getAllProgramsWithPlans()
        val sessions = workoutSessionDao.getAllSessionsWithDetails()

        val envelope = FullBackupEnvelope(
            schemaVersion = BackupJsonCodec.CURRENT_SCHEMA_VERSION,
            exportedAtMillis = System.currentTimeMillis(),
            exercises = exercises.map { ex ->
                ExerciseBackupDto(
                    id = ex.id,
                    name = ex.name,
                    normalizedName = ex.normalizedName,
                    createdAtMillis = ex.createdAtMillis,
                )
            },
            programs = programs.map { programWithPlans ->
                val p = programWithPlans.program
                ProgramBackupDto(
                    id = p.id,
                    name = p.name,
                    scheduleType = p.scheduleType,
                    weeklyPreset = p.weeklyPreset,
                    durationValue = p.durationValue,
                    durationUnit = p.durationUnit,
                    isActive = p.isActive,
                    isArchived = p.isArchived,
                    nextPlanOrderIndex = p.nextPlanOrderIndex,
                    createdAtMillis = p.createdAtMillis,
                    startedAtMillis = p.startedAtMillis,
                    archivedAtMillis = p.archivedAtMillis,
                    plans = programWithPlans.plans
                        .sortedBy { it.plan.orderIndex }
                        .map { planWithEx ->
                            val plan = planWithEx.plan
                            WorkoutPlanBackupDto(
                                id = plan.id,
                                name = plan.name,
                                orderIndex = plan.orderIndex,
                                dayOfWeek = plan.dayOfWeek,
                                exercises = planWithEx.exercises
                                    .sortedBy { it.planExercise.orderIndex }
                                    .map { item ->
                                        PlanExerciseBackupDto(
                                            exerciseId = item.planExercise.exerciseId,
                                            orderIndex = item.planExercise.orderIndex,
                                            targetSets = item.planExercise.targetSets,
                                            exerciseType = item.planExercise.exerciseType,
                                            targetDurationSeconds = item.planExercise.targetDurationSeconds,
                                            restSeconds = item.planExercise.restSeconds,
                                            description = item.planExercise.description,
                                        )
                                    },
                            )
                        },
                )
            },
            sessions = sessions.map { sessionWithDetails ->
                val s = sessionWithDetails.session
                WorkoutSessionBackupDto(
                    programId = s.programId,
                    planId = s.planId,
                    programNameSnapshot = s.programNameSnapshot,
                    planNameSnapshot = s.planNameSnapshot,
                    startedAtMillis = s.startedAtMillis,
                    finishedAtMillis = s.finishedAtMillis,
                    totalDurationSeconds = s.totalDurationSeconds,
                    workoutDate = s.workoutDate,
                    status = s.status,
                    note = s.note,
                    exerciseLogs = sessionWithDetails.exerciseLogs
                        .sortedBy { it.exerciseLog.orderIndex }
                        .map { logWithSets ->
                            val log = logWithSets.exerciseLog
                            WorkoutExerciseLogBackupDto(
                                exerciseId = log.exerciseId,
                                exerciseNameSnapshot = log.exerciseNameSnapshot,
                                exerciseTypeSnapshot = log.exerciseTypeSnapshot,
                                orderIndex = log.orderIndex,
                                targetSetsSnapshot = log.targetSetsSnapshot,
                                targetDurationSecondsSnapshot = log.targetDurationSecondsSnapshot,
                                restSecondsSnapshot = log.restSecondsSnapshot,
                                description = log.description,
                                sets = logWithSets.sets
                                    .sortedBy { it.setNumber }
                                    .map { set ->
                                        WorkoutSetLogBackupDto(
                                            setNumber = set.setNumber,
                                            weightKg = set.weightKg,
                                            reps = set.reps,
                                            durationSeconds = set.durationSeconds,
                                            distanceKm = set.distanceKm,
                                            completedAtMillis = set.completedAtMillis,
                                            isCompleted = set.isCompleted,
                                        )
                                    },
                            )
                        },
                )
            },
        )
        return backupJsonCodec.encode(envelope)
    }

    override suspend fun importFullBackupFromJson(jsonText: String): BackupRestoreSummary {
        val envelope = backupJsonCodec.decodeAndValidate(jsonText)

        return database.withTransaction {
            workoutSessionDao.deleteAllSessions()
            programDao.deleteAllPrograms()
            exerciseDao.deleteAll()

            val exerciseIdMap = HashMap<Long, Long>(envelope.exercises.size)
            for (exDto in envelope.exercises) {
                val created = exerciseDao.getOrCreate(
                    name = exDto.name,
                    createdAtMillis = exDto.createdAtMillis,
                )
                exerciseIdMap[exDto.id] = created.id
            }

            val programIdMap = HashMap<Long, Long>(envelope.programs.size)
            val planIdMap = HashMap<Long, Long>()
            var activeAssigned = false

            for (programDto in envelope.programs) {
                val shouldBeActive = programDto.isActive && !programDto.isArchived && !activeAssigned
                if (shouldBeActive) {
                    activeAssigned = true
                }
                val newProgramId = programDao.insertProgram(
                    ProgramEntity(
                        name = programDto.name.trim(),
                        scheduleType = programDto.scheduleType,
                        weeklyPreset = programDto.weeklyPreset,
                        durationValue = if (programDto.durationUnit == DurationUnit.UNSPECIFIED) {
                            0
                        } else {
                            programDto.durationValue
                        },
                        durationUnit = programDto.durationUnit,
                        isActive = shouldBeActive,
                        isArchived = programDto.isArchived,
                        nextPlanOrderIndex = programDto.nextPlanOrderIndex,
                        createdAtMillis = programDto.createdAtMillis,
                        startedAtMillis = programDto.startedAtMillis,
                        archivedAtMillis = programDto.archivedAtMillis,
                    ),
                )
                programIdMap[programDto.id] = newProgramId

                val sortedPlans = programDto.plans.sortedBy { it.orderIndex }
                val planEntities = sortedPlans.map { planDto ->
                    WorkoutPlanEntity(
                        programId = newProgramId,
                        name = planDto.name.trim(),
                        orderIndex = planDto.orderIndex,
                        dayOfWeek = planDto.dayOfWeek,
                    )
                }
                val insertedPlanIds = programDao.insertPlans(planEntities)

                val planExerciseEntities = buildList {
                    sortedPlans.zip(insertedPlanIds).forEach { (planDto, newPlanId) ->
                        planIdMap[planDto.id] = newPlanId
                        planDto.exercises
                            .sortedBy { it.orderIndex }
                            .forEach { exDto ->
                                val mappedExerciseId = exerciseIdMap[exDto.exerciseId] ?: return@forEach
                                add(
                                    PlanExerciseEntity(
                                        planId = newPlanId,
                                        exerciseId = mappedExerciseId,
                                        orderIndex = exDto.orderIndex,
                                        targetSets = exDto.targetSets,
                                        exerciseType = exDto.exerciseType,
                                        targetDurationSeconds = exDto.targetDurationSeconds,
                                        restSeconds = exDto.restSeconds,
                                        description = exDto.description?.trim()?.takeIf { it.isNotEmpty() },
                                    ),
                                )
                            }
                    }
                }
                if (planExerciseEntities.isNotEmpty()) {
                    planExerciseDao.insertAll(planExerciseEntities)
                }
            }

            for (sessionDto in envelope.sessions) {
                val newSessionId = workoutSessionDao.insertSession(
                    WorkoutSessionEntity(
                        programId = sessionDto.programId?.let(programIdMap::get),
                        planId = sessionDto.planId?.let(planIdMap::get),
                        programNameSnapshot = sessionDto.programNameSnapshot,
                        planNameSnapshot = sessionDto.planNameSnapshot,
                        startedAtMillis = sessionDto.startedAtMillis,
                        finishedAtMillis = sessionDto.finishedAtMillis,
                        totalDurationSeconds = sessionDto.totalDurationSeconds,
                        workoutDate = sessionDto.workoutDate,
                        status = sessionDto.status,
                        note = sessionDto.note?.trim()?.takeIf { it.isNotEmpty() },
                    ),
                )

                val sortedLogs = sessionDto.exerciseLogs.sortedBy { it.orderIndex }
                val logEntities = sortedLogs.map { logDto ->
                    WorkoutExerciseLogEntity(
                        sessionId = newSessionId,
                        exerciseId = logDto.exerciseId?.let(exerciseIdMap::get),
                        exerciseNameSnapshot = logDto.exerciseNameSnapshot,
                        exerciseTypeSnapshot = logDto.exerciseTypeSnapshot,
                        orderIndex = logDto.orderIndex,
                        targetSetsSnapshot = logDto.targetSetsSnapshot,
                        targetDurationSecondsSnapshot = logDto.targetDurationSecondsSnapshot,
                        restSecondsSnapshot = logDto.restSecondsSnapshot,
                        description = logDto.description?.trim()?.takeIf { it.isNotEmpty() },
                    )
                }
                val insertedLogIds = workoutSessionDao.insertExerciseLogs(logEntities)

                val setEntities = buildList {
                    sortedLogs.zip(insertedLogIds).forEach { (logDto, newLogId) ->
                        logDto.sets
                            .sortedBy { it.setNumber }
                            .forEach { setDto ->
                                add(
                                    WorkoutSetLogEntity(
                                        exerciseLogId = newLogId,
                                        setNumber = setDto.setNumber,
                                        weightKg = setDto.weightKg,
                                        reps = setDto.reps,
                                        durationSeconds = setDto.durationSeconds,
                                        distanceKm = setDto.distanceKm,
                                        completedAtMillis = setDto.completedAtMillis,
                                        isCompleted = setDto.isCompleted,
                                    ),
                                )
                            }
                    }
                }
                if (setEntities.isNotEmpty()) {
                    workoutSessionDao.insertSetLogs(setEntities)
                }
            }

            BackupRestoreSummary(
                programsCount = envelope.programs.count { !it.isArchived },
                archivedProgramsCount = envelope.programs.count { it.isArchived },
                exercisesCount = exerciseIdMap.size,
                sessionsCount = envelope.sessions.size,
            )
        }
    }
}
