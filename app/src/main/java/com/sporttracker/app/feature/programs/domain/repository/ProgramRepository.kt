package com.sporttracker.app.feature.programs.domain.repository

import com.sporttracker.app.feature.programs.domain.model.CreateProgramRequest
import com.sporttracker.app.feature.programs.domain.model.Program
import com.sporttracker.app.feature.programs.domain.model.ProgramDurationUnit
import com.sporttracker.app.feature.programs.domain.model.SavePlanExerciseRequest
import kotlinx.coroutines.flow.Flow

interface ProgramRepository {
    fun observeNonArchivedPrograms(): Flow<List<Program>>
    fun observeArchivedPrograms(): Flow<List<Program>>
    fun observeProgram(programId: Long): Flow<Program?>
    fun observeKnownExerciseNames(): Flow<List<String>>

    suspend fun createProgram(request: CreateProgramRequest): Long
    suspend fun updateProgramDetails(
        programId: Long,
        name: String,
        durationValue: Int,
        durationUnit: ProgramDurationUnit,
    )

    suspend fun updatePlanName(planId: Long, name: String)
    suspend fun setActiveProgram(programId: Long)
    suspend fun archiveProgram(programId: Long)
    suspend fun unarchiveProgram(programId: Long)
    suspend fun deleteProgram(programId: Long)

    suspend fun savePlanExercise(request: SavePlanExerciseRequest): Long
    suspend fun deletePlanExercise(planExerciseId: Long, planId: Long)
    suspend fun movePlanExercise(planId: Long, fromIndex: Int, toIndex: Int)
}
