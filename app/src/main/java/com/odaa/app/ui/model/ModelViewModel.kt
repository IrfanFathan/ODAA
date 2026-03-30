package com.odaa.app.ui.model

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.odaa.app.data.model.AppConfig
import com.odaa.app.data.repository.ConfigRepository
import com.odaa.app.data.repository.ModelRepository
import com.odaa.app.util.LabelParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel for the Model Management screen.
 * Handles loading model and labels files independently, persisting each immediately.
 * The CameraViewModel auto-triggers classifier creation when both paths exist in config.
 */
class ModelViewModel(application: Application) : AndroidViewModel(application) {

    private val configRepository = ConfigRepository(application)
    private val modelRepository = ModelRepository(application)

    val config: StateFlow<AppConfig> = configRepository.configFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppConfig())

    private val _loadingState = MutableStateFlow<ModelLoadingState>(ModelLoadingState.Idle)
    val loadingState: StateFlow<ModelLoadingState> = _loadingState.asStateFlow()

    private val _modelLabels = MutableStateFlow<List<String>>(emptyList())
    val modelLabels: StateFlow<List<String>> = _modelLabels.asStateFlow()

    // Track loaded file paths independently in memory so they survive loading-state changes
    private var loadedModelPath: String? = null
    private var loadedLabelsPath: String? = null

    init {
        // Sync in-memory paths from persisted config on startup
        viewModelScope.launch {
            config.collect { cfg ->
                if (cfg.modelFilePath != null) loadedModelPath = cfg.modelFilePath
                if (cfg.labelsFilePath != null) loadedLabelsPath = cfg.labelsFilePath
                // Load labels for display if labels file exists
                if (cfg.labelsFilePath != null && _modelLabels.value.isEmpty()) {
                    val file = java.io.File(cfg.labelsFilePath)
                    if (file.exists()) {
                        _modelLabels.value = LabelParser.parseLabelsFile(file)
                    }
                }
            }
        }
    }

    /**
     * Load a TFLite model from a URI.
     * Persists the model path to DataStore immediately.
     */
    fun loadModelFromUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            _loadingState.value = ModelLoadingState.Loading("Copying model file...")
            try {
                val modelFile = modelRepository.copyModelFile(uri, "model.tflite")
                if (modelFile != null && modelRepository.validateModelFile(modelFile)) {
                    loadedModelPath = modelFile.absolutePath

                    // Persist immediately -- save whatever we have (model path + existing labels path)
                    val labelsPath = loadedLabelsPath
                    configRepository.updateModelPaths(
                        modelPath = modelFile.absolutePath,
                        labelsPath = labelsPath
                    )

                    // Determine the combined state
                    _loadingState.value = if (labelsPath != null) {
                        ModelLoadingState.Ready(
                            modelPath = modelFile.absolutePath,
                            labelsPath = labelsPath
                        )
                    } else {
                        ModelLoadingState.ModelLoaded(modelFile.absolutePath)
                    }

                    Log.d(TAG, "Model file loaded: ${modelFile.absolutePath}")
                } else {
                    _loadingState.value = ModelLoadingState.Error("Invalid model file. Please select a .tflite file.")
                }
            } catch (e: Exception) {
                _loadingState.value = ModelLoadingState.Error("Failed to load model: ${e.message}")
            }
        }
    }

    /**
     * Load labels from a URI.
     * Persists the labels path to DataStore immediately.
     */
    fun loadLabelsFromUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            _loadingState.value = ModelLoadingState.Loading("Copying labels file...")
            try {
                val labelsFile = modelRepository.copyLabelsFile(uri, "labels.txt")
                if (labelsFile != null) {
                    val labels = LabelParser.parseLabelsFile(labelsFile)
                    if (labels.isNotEmpty()) {
                        _modelLabels.value = labels
                        loadedLabelsPath = labelsFile.absolutePath

                        // Persist immediately -- save whatever we have (existing model path + labels path)
                        val modelPath = loadedModelPath
                        configRepository.updateModelPaths(
                            modelPath = modelPath,
                            labelsPath = labelsFile.absolutePath
                        )

                        // Determine the combined state
                        _loadingState.value = if (modelPath != null) {
                            ModelLoadingState.Ready(
                                modelPath = modelPath,
                                labelsPath = labelsFile.absolutePath
                            )
                        } else {
                            ModelLoadingState.LabelsLoaded(
                                labelsFile.absolutePath,
                                labels.size
                            )
                        }

                        Log.d(TAG, "Labels loaded: ${labels.size} labels")
                    } else {
                        _loadingState.value = ModelLoadingState.Error("Labels file is empty or could not be parsed")
                    }
                } else {
                    _loadingState.value = ModelLoadingState.Error("Failed to copy labels file")
                }
            } catch (e: Exception) {
                _loadingState.value = ModelLoadingState.Error("Failed to load labels: ${e.message}")
            }
        }
    }

    /**
     * Clear the loaded model and labels.
     */
    fun clearModel() {
        viewModelScope.launch(Dispatchers.IO) {
            modelRepository.clearModels()
            configRepository.clearModelInfo()
            loadedModelPath = null
            loadedLabelsPath = null
            _modelLabels.value = emptyList()
            _loadingState.value = ModelLoadingState.Idle
        }
    }

    companion object {
        private const val TAG = "ModelViewModel"
    }
}

/**
 * State representing model loading progress.
 */
sealed class ModelLoadingState {
    /** Nothing loaded yet. */
    data object Idle : ModelLoadingState()

    /** Currently copying/processing a file. */
    data class Loading(val message: String) : ModelLoadingState()

    /** Model file loaded successfully, but labels are still needed. */
    data class ModelLoaded(val path: String) : ModelLoadingState()

    /** Labels file loaded successfully, but model file is still needed. */
    data class LabelsLoaded(val path: String, val labelCount: Int) : ModelLoadingState()

    /** Both model and labels are loaded. Classifier is ready to be created. */
    data class Ready(val modelPath: String, val labelsPath: String) : ModelLoadingState()

    /** An error occurred during loading. */
    data class Error(val message: String) : ModelLoadingState()
}
