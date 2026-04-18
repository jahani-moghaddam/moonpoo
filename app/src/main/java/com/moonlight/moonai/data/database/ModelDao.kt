package com.moonlight.moonai.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Delete
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ModelDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(model: ModelEntity)

    @Update
    suspend fun update(model: ModelEntity)

    @Delete
    suspend fun delete(model: ModelEntity)

    @Query("SELECT * FROM models ORDER BY addedAt DESC")
    fun getAllModels(): Flow<List<ModelEntity>>

    @Query("SELECT * FROM models ORDER BY addedAt DESC")
    suspend fun getAllModelsSync(): List<ModelEntity>

    @Query("SELECT * FROM models WHERE id = :modelId")
    suspend fun getModelById(modelId: String): ModelEntity?

    @Query("SELECT * FROM models WHERE isActive = 1 LIMIT 1")
    suspend fun getActiveModel(): ModelEntity?

    @Query("UPDATE models SET isActive = 0")
    suspend fun deactivateAllModels()

    @Query("UPDATE models SET isActive = 1 WHERE id = :modelId")
    suspend fun setActiveModel(modelId: String)

    @Query("DELETE FROM models WHERE id = :modelId")
    suspend fun deleteById(modelId: String)
}
