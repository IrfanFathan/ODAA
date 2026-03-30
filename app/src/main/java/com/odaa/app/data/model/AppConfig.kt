package com.odaa.app.data.model

import kotlinx.serialization.Serializable

/**
 * Application configuration stored in DataStore.
 */
@Serializable
data class AppConfig(
    val confidenceThreshold: Float = 0.6f,
    val frameIntervalMs: Long = 300L,
    val showGridOverlay: Boolean = false,
    val showConfidenceValues: Boolean = true,
    val useFrontCamera: Boolean = false,
    val modelFilePath: String? = null,
    val labelsFilePath: String? = null,
    val modelName: String? = null,
    val nothingLabels: List<String> = listOf("nothing", "background", "empty"),
    val esp32Enabled: Boolean = false,
    val esp32IpAddress: String = "192.168.4.1",
    val esp32Port: Int = 8080
)
