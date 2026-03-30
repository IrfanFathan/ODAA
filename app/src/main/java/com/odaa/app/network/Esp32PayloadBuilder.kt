package com.odaa.app.network

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Builds JSON payloads for ESP32 communication from detection results.
 */
object Esp32PayloadBuilder {

    private val json = Json { encodeDefaults = true }

    @Serializable
    private data class Esp32Payload(
        val modelType: String,
        val label: String,
        val binId: String,
        val binName: String,
        val x: Int,
        val y: Int,
        val confidence: Float
    )

    /**
     * Build a JSON string payload from detection data.
     *
     * @param modelName The model name (derived from .tflite filename)
     * @param label The detected waste label
     * @param binId The bin's unique ID string
     * @param binName The human-readable bin name
     * @param confidence Detection confidence float
     * @return JSON string ready to send over TCP
     */
    fun buildPayload(
        modelName: String,
        label: String,
        binId: String,
        binName: String,
        confidence: Float
    ): String {
        val payload = Esp32Payload(
            modelType = modelName,
            label = label,
            binId = binId,
            binName = binName,
            x = 112,  // Placeholder: center of 224x224 input frame
            y = 112,  // Real coordinates require object detection model
            confidence = confidence
        )
        return json.encodeToString(payload)
    }
}
