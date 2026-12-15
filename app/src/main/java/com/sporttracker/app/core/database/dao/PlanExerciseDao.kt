package com.sporttracker.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.sporttracker.app.core.database.entity.PlanExerciseEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PlanExerciseDao {

    @Transaction
    @Query("SELECT * FROM plan_exercises WHERE planId = :planId ORDER BY orderIndex ASC")
    fun observeByPlanId(planId: Long): Flow<List<PlanExerciseWithDefinition>>

    @Transaction
    @Query("SELECT * FROM plan_exercises WHERE planId = :planId ORDER BY orderIndex ASC")
    suspend fun getByPlanId(planId: Long): List<PlanExerciseWithDefinition>

    @Query("SELECT COALESCE(MAX(orderIndex) + 1, 0) FROM plan_exercises WHERE planId = :planId")
    suspend fun getNextOrderIndex(planId: Long): Int

    @Query("SELECT * FROM plan_exercises WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): PlanExerciseEntity?

    @Query("SELECT id FROM plan_exercises WHERE planId = :planId ORDER BY orderIndex ASC")
    suspend fun getOrderedIdsByPlanId(planId: Long): List<Long>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: PlanExerciseEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(entities: List<PlanExerciseEntity>): List<Long>

    @Update
    suspend fun update(entity: PlanExerciseEntity)

    @Query("UPDATE plan_exercises SET orderIndex = :orderIndex WHERE id = :id")
    suspend fun updateOrderIndex(id: Long, orderIndex: Int)

    @Query("DELETE FROM plan_exercises WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Transaction
    suspend fun updateOrder(orderedIds: List<Long>) {
        orderedIds.forEachIndexed { index, id ->
            updateOrderIndex(id = id, orderIndex = index)
        }
    }

    @Transaction
    suspend fun deleteAndReindex(id: Long, planId: Long) {
        deleteById(id)
        updateOrder(getOrderedIdsByPlanId(planId))
    }
}
