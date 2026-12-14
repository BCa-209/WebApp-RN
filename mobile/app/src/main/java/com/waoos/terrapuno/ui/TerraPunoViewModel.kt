package com.waoos.terrapuno.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.waoos.terrapuno.data.model.ExampleImageItem
import com.waoos.terrapuno.data.model.ModelInfoResponse
import com.waoos.terrapuno.data.model.PredictionResponse
import com.waoos.terrapuno.data.remote.RetrofitClient
import com.waoos.terrapuno.data.repository.ApiResult
import com.waoos.terrapuno.data.repository.SelectedImageMeta
import com.waoos.terrapuno.data.repository.TerraPunoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ServiceStatus {
    CHECKING,
    AVAILABLE,
    UNAVAILABLE
}

data class TerraPunoUiState(
    val serviceStatus: ServiceStatus = ServiceStatus.CHECKING,
    val serviceMessage: String = "Verificando API...",
    val selectedImage: SelectedImageMeta? = null,
    val selectedExampleKey: String? = null,
    val isClassifying: Boolean = false,
    val prediction: PredictionResponse? = null,
    val errorMessage: String? = null,
    val showModelInfoDialog: Boolean = false,
    val isLoadingModelInfo: Boolean = false,
    val modelInfo: ModelInfoResponse? = null,
    val modelInfoError: String? = null
)

class TerraPunoViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = TerraPunoRepository(
        apiService = RetrofitClient.createService(),
        contentResolver = application.contentResolver,
        assetManager = application.assets
    )

    private val _uiState = MutableStateFlow(TerraPunoUiState())
    val uiState: StateFlow<TerraPunoUiState> = _uiState.asStateFlow()

    init {
        refreshHealth()
    }

    fun refreshHealth() {
        _uiState.update {
            it.copy(serviceStatus = ServiceStatus.CHECKING, serviceMessage = "Verificando API...")
        }
        viewModelScope.launch {
            when (val res = repository.checkHealth()) {
                is ApiResult.Success -> {
                    val loaded = res.data.modelLoaded
                    _uiState.update {
                        it.copy(
                            serviceStatus = if (loaded) ServiceStatus.AVAILABLE else ServiceStatus.UNAVAILABLE,
                            serviceMessage = if (loaded) "API activa · Modelo listo" else "API activa · Modelo no cargado"
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            serviceStatus = ServiceStatus.UNAVAILABLE,
                            serviceMessage = "API no disponible"
                        )
                    }
                }
            }
        }
    }

    fun onImageSelected(uri: Uri) {
        val result = repository.inspectAndValidateUri(uri)
        result.fold(
            onSuccess = { meta ->
                _uiState.update {
                    it.copy(
                        selectedImage = meta,
                        selectedExampleKey = null,
                        prediction = null,
                        errorMessage = null
                    )
                }
            },
            onFailure = { error ->
                _uiState.update {
                    it.copy(
                        errorMessage = error.message ?: "No se pudo seleccionar la imagen."
                    )
                }
            }
        )
    }

    fun onExampleSelected(example: ExampleImageItem) {
        if (_uiState.value.isClassifying) return
        val result = repository.buildExampleSelection(example)
        result.fold(
            onSuccess = { meta ->
                _uiState.update {
                    it.copy(
                        selectedImage = meta,
                        selectedExampleKey = example.classKey,
                        prediction = null,
                        errorMessage = null
                    )
                }
            },
            onFailure = { error ->
                _uiState.update {
                    it.copy(
                        errorMessage = error.message ?: "No se pudo cargar la imagen de ejemplo."
                    )
                }
            }
        )
    }

    fun classifySelectedImage() {
        val current = _uiState.value
        val selected = current.selectedImage ?: return
        if (current.isClassifying) return

        _uiState.update { it.copy(isClassifying = true, errorMessage = null) }
        viewModelScope.launch {
            when (val res = repository.predictImage(selected)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isClassifying = false,
                            prediction = res.data,
                            errorMessage = null
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isClassifying = false,
                            errorMessage = res.message
                        )
                    }
                }
            }
        }
    }

    fun clearSelection() {
        if (_uiState.value.isClassifying) return
        _uiState.update {
            it.copy(
                selectedImage = null,
                selectedExampleKey = null,
                prediction = null,
                errorMessage = null
            )
        }
    }

    fun openModelInfo() {
        _uiState.update {
            it.copy(
                showModelInfoDialog = true,
                isLoadingModelInfo = true,
                modelInfoError = null
            )
        }
        viewModelScope.launch {
            when (val res = repository.getModelInfo()) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoadingModelInfo = false,
                            modelInfo = res.data,
                            modelInfoError = null
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoadingModelInfo = false,
                            modelInfoError = res.message
                        )
                    }
                }
            }
        }
    }

    fun dismissModelInfo() {
        _uiState.update { it.copy(showModelInfoDialog = false) }
    }
}
