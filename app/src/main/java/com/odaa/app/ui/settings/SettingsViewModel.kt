package com.odaa.app.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.odaa.app.data.model.AppConfig
import com.odaa.app.data.repository.ConfigRepository
import com.odaa.app.util.LabelParser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

/**
 * ViewModel for the Settings screen.
 */
class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val configRepository = ConfigRepository(application)

    val config: StateFlow<AppConfig> = configRepository.configFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppConfig())

    // Available labels from the loaded model (for the ignore-labels checkbox UI)
    private val _availableLabels = MutableStateFlow<List<String>>(emptyList())
    val availableLabels: StateFlow<List<String>> = _availableLabels.asStateFlow()

    init {
        // Load labels from the stored labels file whenever config changes
        viewModelScope.launch {
            config.collect { cfg ->
                cfg.labelsFilePath?.let { path ->
                    val file = File(path)
                    if (file.exists()) {
                        _availableLabels.value = LabelParser.parseLabelsFile(file)
                    }
                }
            }
        }
    }

    fun updateConfidenceThreshold(threshold: Float) {
        viewModelScope.launch {
            configRepository.updateConfidenceThreshold(threshold)
        }
    }

    fun updateFrameInterval(intervalMs: Long) {
        viewModelScope.launch {
            configRepository.updateFrameInterval(intervalMs)
        }
    }

    fun updateShowGridOverlay(show: Boolean) {
        viewModelScope.launch {
            configRepository.updateShowGridOverlay(show)
        }
    }

    fun updateShowConfidenceValues(show: Boolean) {
        viewModelScope.launch {
            configRepository.updateShowConfidenceValues(show)
        }
    }

    fun updateUseFrontCamera(useFront: Boolean) {
        viewModelScope.launch {
            configRepository.updateUseFrontCamera(useFront)
        }
    }

    /**
     * Toggle a single label in/out of the ignore list.
     */
    fun toggleIgnoreLabel(label: String) {
        viewModelScope.launch {
            val current = config.value.nothingLabels
            val updated = if (current.any { it.equals(label, ignoreCase = true) }) {
                current.filter { !it.equals(label, ignoreCase = true) }
            } else {
                current + label
            }
            configRepository.updateNothingLabels(updated)
        }
    }

    fun updateNothingLabels(labels: List<String>) {
        viewModelScope.launch {
            configRepository.updateNothingLabels(labels)
        }
    }

    fun updateEsp32Enabled(enabled: Boolean) {
        viewModelScope.launch {
            configRepository.updateEsp32Enabled(enabled)
        }
    }

    fun updateEsp32IpAddress(ip: String) {
        viewModelScope.launch {
            configRepository.updateEsp32IpAddress(ip)
        }
    }

    fun updateEsp32Port(port: Int) {
        viewModelScope.launch {
            configRepository.updateEsp32Port(port)
        }
    }
}
