package com.moonlight.moonai.ui.models

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moonlight.moonai.data.Model
import com.moonlight.moonai.data.repository.ModelRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ModelLibraryViewModel @Inject constructor(
    private val modelRepository: ModelRepository
) : ViewModel() {

    private val _models = MutableStateFlow<List<Model>>(emptyList())
    val models: StateFlow<List<Model>> = _models.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    init {
        loadModels()
    }

    private fun loadModels() {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                modelRepository.getAllModels().collect { modelList ->
                    _models.value = modelList
                }
            } catch (e: Exception) {
                _error.value = "Failed to load models: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun deleteModel(modelId: String) {
        viewModelScope.launch {
            try {
                modelRepository.deleteModel(modelId)
            } catch (e: Exception) {
                _error.value = "Failed to delete model: ${e.message}"
            }
        }
    }

    fun setActiveModel(modelId: String) {
        viewModelScope.launch {
            try {
                modelRepository.setActiveModel(modelId)
            } catch (e: Exception) {
                _error.value = "Failed to set active model: ${e.message}"
            }
        }
    }

    fun clearError() {
        _error.value = null
    }
}
