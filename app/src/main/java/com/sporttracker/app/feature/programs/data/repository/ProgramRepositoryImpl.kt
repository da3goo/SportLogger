package com.sporttracker.app.feature.programs.data.repository

import androidx.room.withTransaction
import com.sporttracker.app.core.database.SportTrackerDatabase
import com.sporttracker.app.core.database.dao.ExerciseDao
import com.sporttracker.app.core.database.dao.PlanExerciseDao
import com.sporttracker.app.core.database.dao.ProgramDao
import com.sporttracker.app.core.database.entity.PlanExerciseEntity
import com.sporttracker.app.core.database.entity.ProgramEntity
import com.sporttracker.app.core.database.entity.WorkoutPlanEntity
import com.sporttracker.app.feature.programs.data.mapper.buildDefaultPlansForSchedule
import com.sporttracker.app.feature.programs.data.mapper.toDomain
import com.sporttracker.app.feature.programs.data.mapper.toEntity
import com.sporttracker.app.feature.programs.data.mapper.weeklyDaysForPreset
import com.sporttracker.app.feature.programs.domain.model.CreateProgramRequest
import com.sporttracker.app.feature.programs.domain.model.Program
import com.sporttracker.app.feature.programs.domain.model.ProgramDurationUnit
import com.sporttracker.app.feature.programs.domain.model.ProgramExerciseType
import com.sporttracker.app.feature.programs.domain.model.ProgramScheduleType
import com.sporttracker.app.feature.programs.domain.model.SavePlanExerciseRequest
import com.sporttracker.app.feature.programs.domain.repository.ProgramRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProgramRepositoryImpl @Inject constructor(
    private val database: SportTrackerDatabase,
    private val programDao: ProgramDao,
    private val planExerciseDao: PlanExerciseDao,
    private val exerciseDao: ExerciseDao,
) : ProgramRepository {

    override fun observeNonArchivedPrograms(): Flow<List<Program>> =
        programDao.observeNonArchivedPrograms().map { list -> list.map { it.toDomain() } }

    override fun observeArchivedPrograms(): Flow<List<Program>> =
        programDao.observeArchivedPrograms().map { list -> list.map { it.toDomain() } }

    override fun observeProgram(programId: Long): Flow<Program?> =
        programDao.observeProgramWithPlansById(programId).map { it?.toDomain() }

    override fun observeKnownExerciseNames(): Flow<List<String>> =
        exerciseDao.observeAll().map { list -> list.map { it.name } }

    override suspend fun createProgram(request: CreateProgramRequest): Long {
        val cleanName = request.name.trim()
        require(cleanName.isNotEmpty()) { "Название программы не может быть пустым." }
        if (request.durationUnit != ProgramDurationUnit.UNSPECIFIED) {
            require(request.durationValue > 0) { "Длительность программы должна быть больше 0." }
        }
        val normalizedDurationValue = if (request.durationUnit == ProgramDurationUnit.UNSPECIFIED) {
            0
        } else {
            request.durationValue
        }
        if (request.scheduleType == ProgramScheduleType.WEEKLY_THREE) {
            requireNotNull(request.weeklyPreset) { "Выберите дни недели для программы." }
        }

        val now = System.currentTimeMillis()
        val preset = if (request.scheduleType == ProgramScheduleType.WEEKLY_THREE) {
            request.weeklyPreset
        } else {
            null
        }
        val program = ProgramEntity(
            name = cleanName,
            scheduleType = request.scheduleType.toEntity(),
            weeklyPreset = preset?.toEntity(),
            durationValue = normalizedDurationValue,
            durationUnit = request.durationUnit.toEntity(),
            isActive = request.makeActive,
            isArchived = false,
            nextPlanOrderIndex = 0,
            createdAtMillis = now,
            startedAtMillis = if (request.makeActive) now else null,
        )
        val plans = buildDefaultPlansForSchedule(
            scheduleType = request.scheduleType,
            weeklyPreset = preset,
        )
        return programDao.insertProgramWithPlans(program, plans)
    }

    override suspend fun updateProgramDetails(
        programId: Long,
        name: String,
        durationValue: Int,
        durationUnit: ProgramDurationUnit,
    ) {
        val cleanName = name.trim()
        require(cleanName.isNotEmpty()) { "Название программы не может быть пустым." }
        if (durationUnit != ProgramDurationUnit.UNSPECIFIED) {
            require(durationValue > 0) { "Длительность программы должна быть больше 0." }
        }
        val normalizedDurationValue = if (durationUnit == ProgramDurationUnit.UNSPECIFIED) {
            0
        } else {
            durationValue
        }
        programDao.updateProgramDetails(
            programId = programId,
            name = cleanName,
            durationValue = normalizedDurationValue,
            durationUnit = durationUnit.toEntity(),
        )
    }

    override suspend fun updatePlanName(planId: Long, name: String) {
        val cleanName = name.trim()
        require(cleanName.isNotEmpty()) { "Название плана не может быть пустым." }
        programDao.updatePlanName(planId, cleanName)
    }

    override suspend fun setActiveProgram(programId: Long) {
        programDao.setActiveProgram(
            programId = programId,
            startedAtMillis = System.currentTimeMillis(),
        )
    }

    override suspend fun archiveProgram(programId: Long) {
        programDao.archiveProgram(
            programId = programId,
            archivedAtMillis = System.currentTimeMillis(),
        )
    }

    override suspend fun unarchiveProgram(programId: Long) {
        programDao.unarchiveProgram(programId)
    }

    override suspend fun deleteProgram(programId: Long) {
        programDao.deleteProgramById(programId)
    }

    override suspend fun savePlanExercise(request: SavePlanExerciseRequest): Long {
        val cleanName = request.name.trim()
        require(cleanName.isNotEmpty()) { "Название упражнения обязательно." }
        require(request.targetSets in 1..5) { "Количество подходов должно быть от 1 до 5." }
        require(request.restSeconds >= 0) { "Время отдыха не может быть отрицательным." }

        val targetDuration = if (request.exerciseType == ProgramExerciseType.TIMER) {
            request.targetDurationSeconds?.takeIf { it > 0 }
        } else {
            null
        }
        val cleanDescription = request.description?.trim()?.takeIf { it.isNotEmpty() }
        val now = System.currentTimeMillis()

        return database.withTransaction {
            val exercise = exerciseDao.getOrCreate(cleanName, now)
            val existingId = request.planExerciseId
            if (existingId == null) {
                val nextOrder = planExerciseDao.getNextOrderIndex(request.planId)
                planExerciseDao.insert(
                    PlanExerciseEntity(
                        planId = request.planId,
                        exerciseId = exercise.id,
                        orderIndex = nextOrder,
                        targetSets = request.targetSets,
                        exerciseType = request.exerciseType.toEntity(),
                        targetDurationSeconds = targetDuration,
                        restSeconds = request.restSeconds,
                        description = cleanDescription,
                    ),
                )
            } else {
                val current = checkNotNull(planExerciseDao.getById(existingId)) {
                    "Упражнение с id=$existingId не найдено."
                }
                planExerciseDao.update(
                    current.copy(
                        exerciseId = exercise.id,
                        targetSets = request.targetSets,
                        exerciseType = request.exerciseType.toEntity(),
                        targetDurationSeconds = targetDuration,
                        restSeconds = request.restSeconds,
                        description = cleanDescription,
                    ),
                )
                existingId
            }
        }
    }

    override suspend fun deletePlanExercise(planExerciseId: Long, planId: Long) {
        planExerciseDao.deleteAndReindex(id = planExerciseId, planId = planId)
    }

    override suspend fun movePlanExercise(planId: Long, fromIndex: Int, toIndex: Int) {
        if (fromIndex == toIndex) return
        database.withTransaction {
            val orderedIds = planExerciseDao.getOrderedIdsByPlanId(planId).toMutableList()
            if (fromIndex !in orderedIds.indices || toIndex !in orderedIds.indices) return@withTransaction
            val movedId = orderedIds.removeAt(fromIndex)
            orderedIds.add(toIndex, movedId)
            planExerciseDao.updateOrder(orderedIds)
        }
    }
}
