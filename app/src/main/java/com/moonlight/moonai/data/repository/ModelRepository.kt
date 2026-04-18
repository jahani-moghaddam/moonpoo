package com.moonlight.moonai.data.repository

import com.moonlight.moonai.data.Model
import kotlinx.coroutines.flow.Flow

interface ModelRepository {
    suspend fun addModel(model: Model)
    suspend fun deleteModel(modelId: String)
    suspend fun getModel(modelId: String): Model?
    fun getAllModels(): Flow<List<Model>>
    suspend fun setActiveModel(modelId: String)
    suspend fun getActiveModel(): Model?
}
