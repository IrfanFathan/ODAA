package com.odaa.app.ui.camera

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.odaa.app.data.model.AppConfig
import com.odaa.app.data.model.BinCategory
import com.odaa.app.data.model.DetectionState
import com.odaa.app.data.repository.BinRepository
import com.odaa.app.data.repository.ConfigRepository
import com.odaa.app.data.repository.ModelRepository
import com.odaa.app.ml.ClassificationResult
import com.odaa.app.ml.TFLiteClassifier
import com.odaa.app.network.Esp32Client
import com.odaa.app.network.Esp32PayloadBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

/**
 * ViewModel for the Camera screen.
 * Orchestrates model loading, inference result processing, and detection state management.
 */
class CameraViewModel(application: Application) : AndroidViewModel(application) {

    private val configRepository = ConfigRepository(application)
    private val binRepository = BinRepository(application)
    private val modelRepository = ModelRepository(application)

    // Current classifier instance — accessed from analysis thread and main thread
    @Volatile
    private var classifier: TFLiteClassifier? = null

    // ESP32 TCP client
    private val esp32Client = Esp32Client()
    val esp32ConnectionState: StateFlow<Esp32Client.ConnectionState> = esp32Client.connectionState

    // Detection state
    private val _detectionState = MutableStateFlow<DetectionState>(DetectionState.NoModel)
    val detectionState: StateFlow<DetectionState> = _detectionState.asStateFlow()

    // Model labels (available after model is loaded)
    private val _modelLabels = MutableStateFlow<List<String>>(emptyList())
    val modelLabels: StateFlow<List<String>> = _modelLabels.asStateFlow()

    // Config
    val config: StateFlow<AppConfig> = configRepository.configFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppConfig())

    // Bins
    val bins: StateFlow<List<BinCategory>> = binRepository.binsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Combined state: is the model loaded and ready?
    val isModelReady: StateFlow<Boolean> = combine(config, _modelLabels) { cfg, labels ->
        cfg.modelFilePath != null && labels.isNotEmpty()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    init {
        // Auto-load model when config changes
        viewModelScope.launch {
            config.collect { cfg ->
                if (cfg.modelFilePath != null && cfg.labelsFilePath != null) {
                    loadModel(cfg.modelFilePath, cfg.labelsFilePath)
                } else {
                    _detectionState.value = DetectionState.NoModel
                }
            }
        }

        // Manage ESP32 connection based on config changes
        viewModelScope.launch {
            config.map { Triple(it.esp32Enabled, it.esp32IpAddress, it.esp32Port) }
                .distinctUntilChanged()
                .collect { (enabled, ip, port) ->
                    if (enabled) {
                        esp32Client.connect(ip, port)
                    } else {
                        esp32Client.disconnect()
                    }
                }
        }

        // Auto-send detection data to ESP32 when a waste item is detected
        viewModelScope.launch {
            detectionState.collect { state ->
                if (state is DetectionState.Detected && config.value.esp32Enabled) {
                    val modelName = config.value.modelName ?: "unknown"
                    val payload = Esp32PayloadBuilder.buildPayload(
                        modelName = modelName,
                        label = state.label,
                        binId = state.bin.id,
                        binName = state.bin.name,
                        confidence = state.confidence
                    )
                    esp32Client.send(payload)
                }
            }
        }
    }

    /**
     * Load a TFLite model from internal storage.
     */
    private fun loadModel(modelPath: String, labelsPath: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val modelFile = modelRepository.getModelFile(modelPath)
            val labelsFile = modelRepository.getLabelsFile(labelsPath)

            if (modelFile == null || labelsFile == null) {
                _detectionState.value = DetectionState.NoModel
                return@launch
            }

            // Close previous classifier
            classifier?.close()

            val newClassifier = TFLiteClassifier.create(modelFile, labelsFile)
            if (newClassifier != null) {
                classifier = newClassifier
                _modelLabels.value = newClassifier.getLabels()
                _detectionState.value = DetectionState.Waiting
                Log.d(TAG, "Model loaded successfully with ${newClassifier.getLabels().size} labels")
            } else {
                _detectionState.value = DetectionState.Error("Failed to load model")
            }
        }
    }

    /**
     * Get the current classifier (for FrameAnalyzer).
     */
    fun getClassifier(): TFLiteClassifier? = classifier

    /**
     * Process a classification result from the FrameAnalyzer.
     * Applies threshold filtering, nothing-label filtering, and bin mapping.
     */
    fun onClassificationResult(result: ClassificationResult?) {
        val currentConfig = config.value
        val currentBins = bins.value

        if (result == null) {
            _detectionState.value = if (classifier == null) {
                DetectionState.NoModel
            } else {
                DetectionState.Waiting
            }
            return
        }

        // Check confidence threshold
        if (result.confidence < currentConfig.confidenceThreshold) {
            _detectionState.value = DetectionState.Waiting
            return
        }

        // Check if label is a "nothing" label
        val labelLower = result.label.lowercase()
        if (currentConfig.nothingLabels.any { it.lowercase() == labelLower }) {
            _detectionState.value = DetectionState.Waiting
            return
        }

        // Try to map label to a bin
        val matchedBin = binRepository.findBinForLabel(result.label, currentBins)

        _detectionState.value = if (matchedBin != null) {
            DetectionState.Detected(
                label = result.label,
                bin = matchedBin,
                confidence = result.confidence
            )
        } else {
            DetectionState.Unmapped(
                label = result.label,
                confidence = result.confidence
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        classifier?.close()
        esp32Client.close()
    }

    companion object {
        private const val TAG = "CameraViewModel"
    }
}
