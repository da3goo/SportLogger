package com.sporttracker.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.sporttracker.app.core.database.entity.ExerciseEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ExerciseDao {

    @Query("SELECT * FROM exercises ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises ORDER BY id ASC")
    suspend fun getAll(): List<ExerciseEntity>

    @Query("DELETE FROM exercises")
    suspend fun deleteAll()

    @Query("SELECT * FROM exercises WHERE normalizedName = :normalizedName LIMIT 1")
    suspend fun findByNormalizedName(normalizedName: String): ExerciseEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(entity: ExerciseEntity): Long

    @Transaction
    suspend fun getOrCreate(name: String, createdAtMillis: Long): ExerciseEntity {
        val trimmed = name.trim()
        require(trimmed.isNotEmpty()) { "Exercise name must not be blank" }
        val normalized = normalizeExerciseName(trimmed)

        findByNormalizedName(normalized)?.let { return it }
        getAll().firstOrNull { normalizeExerciseName(it.name) == normalized }?.let { return it }

        val insertedId = insertIgnore(
            ExerciseEntity(
                name = trimmed,
                normalizedName = normalized,
                createdAtMillis = createdAtMillis,
            ),
        )
        if (insertedId != -1L) {
            return ExerciseEntity(
                id = insertedId,
                name = trimmed,
                normalizedName = normalized,
                createdAtMillis = createdAtMillis,
            )
        }
        return checkNotNull(findByNormalizedName(normalized)) {
            "Failed to retrieve exercise after insert conflict for '$normalized'"
        }
    }
}

fun normalizeExerciseName(name: String): String =
    name.trim().lowercase().replace('ё', 'е')
