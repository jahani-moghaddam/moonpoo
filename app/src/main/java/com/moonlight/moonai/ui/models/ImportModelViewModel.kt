package com.moonlight.moonai.ui.models

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moonlight.moonai.data.Model
import com.moonlight.moonai.data.model.DownloadProgress
import com.moonlight.moonai.data.model.HuggingFaceDownloader
import com.moonlight.moonai.data.model.ModelFileManager
import com.moonlight.moonai.data.repository.ModelRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class ImportModelViewModel @Inject constructor(
    private val modelRepository: ModelRepository,
    private val modelFileManager: ModelFileManager,
    private val huggingFaceDownloader: HuggingFaceDownloader
) : ViewModel() {

    private val _importState = MutableStateFlow<ImportState>(ImportState.Idle)
    val importState: StateFlow<ImportState> = _importState.asStateFlow()

    private val _downloadProgress = MutableStateFlow<DownloadProgress?>(null)
    val downloadProgress: StateFlow<DownloadProgress?> = _downloadProgress.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun importFromFile(uri: Uri, fileName: String) {
        viewModelScope.launch {
            try {
                _importState.value = ImportState.Importing
                _error.value = null

                val result = modelFileManager.importModelFile(uri, fileName)
                
                result.onSuccess { filePath ->
                    val metadata = modelFileManager.extractModelMetadata(fileName)
                    val fileSize = modelFileManager.getFileSize(filePath)

                    val model = Model(
                        id = UUID.randomUUID().toString(),
                        name = metadata.name,
                        filePath = filePath,
                        sizeBytes = fileSize,
                        quantization = metadata.quantization,
                        description = metadata.description
                    )

                    modelRepository.addModel(model)
                    _importState.value = ImportState.Success
                }.onFailure { exception ->
                    _error.value = "Import failed: ${exception.message}"
                    _importState.value = ImportState.Idle
                }

            } catch (e: Exception) {
                _error.value = "Import failed: ${e.message}"
                _importState.value = ImportState.Idle
            }
        }
    }

    fun downloadFromHuggingFace(url: String) {
        viewModelScope.launch {
            try {
                _importState.value = ImportState.Downloading
                _error.value = null

                val hfModel = huggingFaceDownloader.parseHuggingFaceUrl(url)
                if (hfModel == null) {
                    _error.value = "Invalid Hugging Face URL"
                    _importState.value = ImportState.Idle
                    return@launch
                }

                huggingFaceDownloader.downloadModel(
                    url = hfModel.downloadUrl,
                    fileName = hfModel.fileName
                ).collect { progress ->
                    _downloadProgress.value = progress

                    when (progress) {
                        is DownloadProgress.Completed -> {
                            val metadata = modelFileManager.extractModelMetadata(hfModel.fileName)
                            val fileSize = modelFileManager.getFileSize(progress.filePath)

                            val model = Model(
                                id = UUID.randomUUID().toString(),
                                name = metadata.name,
                                filePath = progress.filePath,
                                sizeBytes = fileSize,
                                quantization = metadata.quantization,
                                description = "Downloaded from ${hfModel.repo}"
                            )

                            modelRepository.addModel(model)
                            _importState.value = ImportState.Success
                        }
                        is DownloadProgress.Failed -> {
                            _error.value = progress.error
                            _importState.value = ImportState.Idle
                        }
                        else -> {}
                    }
                }

            } catch (e: Exception) {
                _error.value = "Download failed: ${e.message}"
                _importState.value = ImportState.Idle
            }
        }
    }

    fun clearError() {
        _error.value = null
    }

    fun resetState() {
        _importState.value = ImportState.Idle
        _downloadProgress.value = null
    }
}

sealed class ImportState {
    data object Idle : ImportState()
    data object Importing : ImportState()
    data object Downloading : ImportState()
    data object Success : ImportState()
}
