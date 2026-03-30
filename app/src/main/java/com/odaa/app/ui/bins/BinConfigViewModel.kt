package com.odaa.app.ui.bins

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.odaa.app.data.model.AppConfig
import com.odaa.app.data.model.BinCategory
import com.odaa.app.data.repository.BinRepository
import com.odaa.app.data.repository.ConfigRepository
import com.odaa.app.util.LabelParser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

/**
 * ViewModel for the Bin Configuration screen.
 */
class BinConfigViewModel(application: Application) : AndroidViewModel(application) {

    private val binRepository = BinRepository(application)
    private val configRepository = ConfigRepository(application)

    val bins: StateFlow<List<BinCategory>> = binRepository.binsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val config: StateFlow<AppConfig> = configRepository.configFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppConfig())

    // Available labels from the loaded model
    private val _availableLabels = MutableStateFlow<List<String>>(emptyList())
    val availableLabels: StateFlow<List<String>> = _availableLabels.asStateFlow()

    // Dialog state
    private val _editingBin = MutableStateFlow<BinCategory?>(null)
    val editingBin: StateFlow<BinCategory?> = _editingBin.asStateFlow()

    private val _showAddDialog = MutableStateFlow(false)
    val showAddDialog: StateFlow<Boolean> = _showAddDialog.asStateFlow()

    init {
        // Load labels from the stored labels file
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

    fun showAddDialog() {
        _showAddDialog.value = true
    }

    fun hideAddDialog() {
        _showAddDialog.value = false
    }

    fun startEditing(bin: BinCategory) {
        _editingBin.value = bin
    }

    fun stopEditing() {
        _editingBin.value = null
    }

    /**
     * Add a new bin category.
     */
    fun addBin(name: String, emoji: String, colorHex: String) {
        viewModelScope.launch {
            val newBin = BinCategory(
                id = UUID.randomUUID().toString(),
                name = name,
                emoji = emoji,
                colorHex = colorHex,
                mappedLabels = emptyList()
            )
            binRepository.addBin(newBin, bins.value)
            _showAddDialog.value = false
        }
    }

    /**
     * Update an existing bin category.
     */
    fun updateBin(bin: BinCategory) {
        viewModelScope.launch {
            binRepository.updateBin(bin, bins.value)
            _editingBin.value = null
        }
    }

    /**
     * Remove a bin category.
     */
    fun removeBin(binId: String) {
        viewModelScope.launch {
            binRepository.removeBin(binId, bins.value)
        }
    }

    /**
     * Toggle a label mapping for a bin.
     * Performs a single atomic save: removes the label from any other bin,
     * adds/removes it from the target bin, and updates _editingBin so the
     * dialog UI stays in sync.
     */
    fun toggleLabelMapping(bin: BinCategory, label: String) {
        viewModelScope.launch {
            val currentBins = bins.value
            // Always read the latest version of this bin from the store
            val currentBin = currentBins.find { it.id == bin.id } ?: return@launch

            val newMappings = if (currentBin.mappedLabels.contains(label)) {
                currentBin.mappedLabels - label
            } else {
                currentBin.mappedLabels + label
            }

            val updatedBin = currentBin.copy(mappedLabels = newMappings)

            // Build the new full list in one pass:
            // - Replace the target bin with updatedBin
            // - Remove the label from any other bin that had it
            val updatedBins = currentBins.map { existingBin ->
                when {
                    existingBin.id == bin.id -> updatedBin
                    existingBin.mappedLabels.contains(label) ->
                        existingBin.copy(mappedLabels = existingBin.mappedLabels - label)
                    else -> existingBin
                }
            }

            // Single atomic save — no race condition
            binRepository.saveBins(updatedBins)

            // Keep the editing dialog in sync so checkboxes update immediately
            _editingBin.value = updatedBin
        }
    }
}
