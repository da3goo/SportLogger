package com.sporttracker.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.sporttracker.app.core.database.entity.DurationUnit
import com.sporttracker.app.core.database.entity.ProgramEntity
import com.sporttracker.app.core.database.entity.WorkoutPlanEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProgramDao {

    @Transaction
    @Query("SELECT * FROM programs ORDER BY createdAtMillis ASC")
    suspend fun getAllProgramsWithPlans(): List<ProgramWithPlans>

    @Query("DELETE FROM programs")
    suspend fun deleteAllPrograms()

    @Transaction
    @Query("SELECT * FROM programs WHERE isArchived = 0 ORDER BY isActive DESC, createdAtMillis DESC")
    fun observeNonArchivedPrograms(): Flow<List<ProgramWithPlans>>

    @Transaction
    @Query("SELECT * FROM programs WHERE isArchived = 1 ORDER BY archivedAtMillis DESC")
    fun observeArchivedPrograms(): Flow<List<ProgramWithPlans>>

    @Transaction
    @Query("SELECT * FROM programs WHERE isActive = 1 AND isArchived = 0 LIMIT 1")
    fun observeActiveProgram(): Flow<ProgramWithPlans?>

    @Transaction
    @Query("SELECT * FROM programs WHERE isActive = 1 AND isArchived = 0 LIMIT 1")
    suspend fun getActiveProgram(): ProgramWithPlans?

    @Query("SELECT * FROM programs WHERE id = :programId LIMIT 1")
    suspend fun getProgramById(programId: Long): ProgramEntity?

    @Transaction
    @Query("SELECT * FROM programs WHERE id = :programId LIMIT 1")
    suspend fun getProgramWithPlansById(programId: Long): ProgramWithPlans?

    @Transaction
    @Query("SELECT * FROM programs WHERE id = :programId LIMIT 1")
    fun observeProgramWithPlansById(programId: Long): Flow<ProgramWithPlans?>

    @Query(
        """
        UPDATE programs
        SET name = :name,
            durationValue = :durationValue,
            durationUnit = :durationUnit
        WHERE id = :programId
        """,
    )
    suspend fun updateProgramDetails(
        programId: Long,
        name: String,
        durationValue: Int,
        durationUnit: DurationUnit,
    )

    @Query("UPDATE workout_plans SET name = :name WHERE id = :planId")
    suspend fun updatePlanName(planId: Long, name: String)

    @Query(
        """
        UPDATE programs
        SET isArchived = 0,
            archivedAtMillis = NULL
        WHERE id = :programId
        """,
    )
    suspend fun unarchiveProgram(programId: Long)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertProgram(program: ProgramEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPlans(plans: List<WorkoutPlanEntity>): List<Long>

    @Query("UPDATE programs SET isActive = 0 WHERE isActive = 1")
    suspend fun clearActiveProgramFlag()

    @Query(
        """
        UPDATE programs
        SET isActive = 1,
            startedAtMillis = COALESCE(startedAtMillis, :startedAtMillis)
        WHERE id = :programId AND isArchived = 0
        """,
    )
    suspend fun activateProgramById(programId: Long, startedAtMillis: Long)

    @Query(
        """
        UPDATE programs
        SET isArchived = 1,
            isActive = 0,
            archivedAtMillis = :archivedAtMillis
        WHERE id = :programId
        """,
    )
    suspend fun archiveProgram(programId: Long, archivedAtMillis: Long)

    @Query("UPDATE programs SET nextPlanOrderIndex = :nextIndex WHERE id = :programId")
    suspend fun updateNextPlanOrderIndex(programId: Long, nextIndex: Int)

    @Query("DELETE FROM programs WHERE id = :programId")
    suspend fun deleteProgramById(programId: Long)

    @Transaction
    suspend fun insertProgramWithPlans(
        program: ProgramEntity,
        plans: List<WorkoutPlanEntity>,
    ): Long {
        if (program.isActive && !program.isArchived) {
            clearActiveProgramFlag()
        }
        val programId = insertProgram(program)
        if (plans.isNotEmpty()) {
            insertPlans(plans.map { it.copy(programId = programId) })
        }
        return programId
    }

    @Transaction
    suspend fun setActiveProgram(programId: Long, startedAtMillis: Long) {
        val target = getProgramById(programId) ?: return
        if (target.isArchived) return
        clearActiveProgramFlag()
        activateProgramById(programId, startedAtMillis)
    }
}
