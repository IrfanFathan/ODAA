package com.odaa.app.data.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import com.odaa.app.data.datastore.PreferenceKeys
import com.odaa.app.data.datastore.appDataStore
import com.odaa.app.data.model.AppConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Repository for managing application configuration via DataStore.
 */
class ConfigRepository(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    /**
     * Observe the current app configuration as a Flow.
     */
    val configFlow: Flow<AppConfig> = context.appDataStore.data.map { prefs ->
        AppConfig(
            confidenceThreshold = prefs[PreferenceKeys.CONFIDENCE_THRESHOLD] ?: 0.6f,
            frameIntervalMs = prefs[PreferenceKeys.FRAME_INTERVAL_MS] ?: 300L,
            showGridOverlay = prefs[PreferenceKeys.SHOW_GRID_OVERLAY] ?: false,
            showConfidenceValues = prefs[PreferenceKeys.SHOW_CONFIDENCE_VALUES] ?: true,
            useFrontCamera = prefs[PreferenceKeys.USE_FRONT_CAMERA] ?: false,
            modelFilePath = prefs[PreferenceKeys.MODEL_FILE_PATH],
            labelsFilePath = prefs[PreferenceKeys.LABELS_FILE_PATH],
            modelName = prefs[PreferenceKeys.MODEL_NAME],
            nothingLabels = prefs[PreferenceKeys.NOTHING_LABELS_JSON]?.let {
                try {
                    json.decodeFromString<List<String>>(it)
                } catch (e: Exception) {
                    listOf("nothing", "background", "empty")
                }
            } ?: listOf("nothing", "background", "empty"),
            esp32Enabled = prefs[PreferenceKeys.ESP32_ENABLED] ?: false,
            esp32IpAddress = prefs[PreferenceKeys.ESP32_IP_ADDRESS] ?: "192.168.4.1",
            esp32Port = prefs[PreferenceKeys.ESP32_PORT] ?: 8080
        )
    }

    /**
     * Update the confidence threshold.
     */
    suspend fun updateConfidenceThreshold(threshold: Float) {
        context.appDataStore.edit { prefs ->
            prefs[PreferenceKeys.CONFIDENCE_THRESHOLD] = threshold.coerceIn(0.1f, 1.0f)
        }
    }

    /**
     * Update the frame processing interval.
     */
    suspend fun updateFrameInterval(intervalMs: Long) {
        context.appDataStore.edit { prefs ->
            prefs[PreferenceKeys.FRAME_INTERVAL_MS] = intervalMs.coerceIn(100L, 2000L)
        }
    }

    /**
     * Toggle grid overlay visibility.
     */
    suspend fun updateShowGridOverlay(show: Boolean) {
        context.appDataStore.edit { prefs ->
            prefs[PreferenceKeys.SHOW_GRID_OVERLAY] = show
        }
    }

    /**
     * Toggle confidence value display.
     */
    suspend fun updateShowConfidenceValues(show: Boolean) {
        context.appDataStore.edit { prefs ->
            prefs[PreferenceKeys.SHOW_CONFIDENCE_VALUES] = show
        }
    }

    /**
     * Switch between front and back camera.
     */
    suspend fun updateUseFrontCamera(useFront: Boolean) {
        context.appDataStore.edit { prefs ->
            prefs[PreferenceKeys.USE_FRONT_CAMERA] = useFront
        }
    }

    /**
     * Save model file paths and name.
     */
    suspend fun updateModelInfo(modelPath: String, labelsPath: String, modelName: String) {
        context.appDataStore.edit { prefs ->
            prefs[PreferenceKeys.MODEL_FILE_PATH] = modelPath
            prefs[PreferenceKeys.LABELS_FILE_PATH] = labelsPath
            prefs[PreferenceKeys.MODEL_NAME] = modelName
        }
    }

    /**
     * Save model and/or labels paths independently.
     * Only sets each key if the value is non-null, leaving the other unchanged.
     * Also derives a modelName from the model path if provided.
     */
    suspend fun updateModelPaths(modelPath: String?, labelsPath: String?) {
        context.appDataStore.edit { prefs ->
            if (modelPath != null) {
                prefs[PreferenceKeys.MODEL_FILE_PATH] = modelPath
                // Derive a display name from the file path
                val name = modelPath.substringAfterLast("/").removeSuffix(".tflite")
                prefs[PreferenceKeys.MODEL_NAME] = name
            }
            if (labelsPath != null) {
                prefs[PreferenceKeys.LABELS_FILE_PATH] = labelsPath
            }
        }
    }

    /**
     * Clear the loaded model info.
     */
    suspend fun clearModelInfo() {
        context.appDataStore.edit { prefs ->
            prefs.remove(PreferenceKeys.MODEL_FILE_PATH)
            prefs.remove(PreferenceKeys.LABELS_FILE_PATH)
            prefs.remove(PreferenceKeys.MODEL_NAME)
        }
    }

    /**
     * Update the "nothing" labels list.
     */
    suspend fun updateNothingLabels(labels: List<String>) {
        context.appDataStore.edit { prefs ->
            prefs[PreferenceKeys.NOTHING_LABELS_JSON] = json.encodeToString(labels)
        }
    }

    /**
     * Enable or disable ESP32 connection.
     */
    suspend fun updateEsp32Enabled(enabled: Boolean) {
        context.appDataStore.edit { prefs ->
            prefs[PreferenceKeys.ESP32_ENABLED] = enabled
        }
    }

    /**
     * Update ESP32 IP address.
     */
    suspend fun updateEsp32IpAddress(ip: String) {
        context.appDataStore.edit { prefs ->
            prefs[PreferenceKeys.ESP32_IP_ADDRESS] = ip
        }
    }

    /**
     * Update ESP32 port number.
     */
    suspend fun updateEsp32Port(port: Int) {
        context.appDataStore.edit { prefs ->
            prefs[PreferenceKeys.ESP32_PORT] = port.coerceIn(1, 65535)
        }
    }
}
