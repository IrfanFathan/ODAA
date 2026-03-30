package com.odaa.app.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore

/**
 * DataStore instance and key definitions for the app.
 */
val Context.appDataStore: DataStore<Preferences> by preferencesDataStore(name = "odaa_settings")

object PreferenceKeys {
    // App configuration
    val CONFIDENCE_THRESHOLD = floatPreferencesKey("confidence_threshold")
    val FRAME_INTERVAL_MS = longPreferencesKey("frame_interval_ms")
    val SHOW_GRID_OVERLAY = booleanPreferencesKey("show_grid_overlay")
    val SHOW_CONFIDENCE_VALUES = booleanPreferencesKey("show_confidence_values")
    val USE_FRONT_CAMERA = booleanPreferencesKey("use_front_camera")

    // Model configuration
    val MODEL_FILE_PATH = stringPreferencesKey("model_file_path")
    val LABELS_FILE_PATH = stringPreferencesKey("labels_file_path")
    val MODEL_NAME = stringPreferencesKey("model_name")

    // Bin configuration (stored as JSON string)
    val BIN_CATEGORIES_JSON = stringPreferencesKey("bin_categories_json")

    // Nothing labels (stored as JSON string)
    val NOTHING_LABELS_JSON = stringPreferencesKey("nothing_labels_json")

    // ESP32 connection configuration
    val ESP32_ENABLED = booleanPreferencesKey("esp32_enabled")
    val ESP32_IP_ADDRESS = stringPreferencesKey("esp32_ip_address")
    val ESP32_PORT = intPreferencesKey("esp32_port")
}
