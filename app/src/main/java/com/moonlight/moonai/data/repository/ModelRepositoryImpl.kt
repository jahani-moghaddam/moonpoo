package com.moonlight.moonai.data.repository

import com.moonlight.moonai.data.Model
import com.moonlight.moonai.data.database.ModelDao
import com.moonlight.moonai.data.database.ModelEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ModelRepositoryImpl @Inject constructor(
    private val modelDao: ModelDao
) : ModelRepository {

    override suspend fun addModel(model: Model) {
        modelDao.insert(model.toEntity())
    }

    override suspend fun deleteModel(modelId: String) {
        val model = modelDao.getModelById(modelId)
        if (model != null) {
            // Delete the physical file
            try {
                File(model.filePath).delete()
            } catch (e: Exception) {
                // Log error but continue with database deletion
            }
            modelDao.deleteById(modelId)
        }
    }

    override suspend fun getModel(modelId: String): Model? {
        return modelDao.getModelById(modelId)?.toModel()
    }

    override fun getAllModels(): Flow<List<Model>> {
        return modelDao.getAllModels().map { entities ->
            entities.map { it.toModel() }
        }
    }

    override suspend fun setActiveModel(modelId: String) {
        modelDao.deactivateAllModels()
        modelDao.setActiveModel(modelId)
    }

    override suspend fun getActiveModel(): Model? {
        return modelDao.getActiveModel()?.toModel()
    }

    private fun Model.toEntity() = ModelEntity(
        id = id,
        name = name,
        filePath = filePath,
        sizeBytes = sizeBytes,
        quantization = quantization,
        description = description,
        addedAt = addedAt,
        isActive = isActive
    )

    private fun ModelEntity.toModel() = Model(
        id = id,
        name = name,
        filePath = filePath,
        sizeBytes = sizeBytes,
        quantization = quantization,
        description = description,
        addedAt = addedAt,
        isActive = isActive
    )
}
