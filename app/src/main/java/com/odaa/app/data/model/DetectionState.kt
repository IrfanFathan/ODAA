package com.odaa.app.data.model

/**
 * Sealed class representing the current detection state.
 */
sealed class DetectionState {

    /** No object detected or confidence below threshold. */
    data object Waiting : DetectionState()

    /** Model is not loaded yet. */
    data object NoModel : DetectionState()

    /** Object detected and mapped to a bin. */
    data class Detected(
        val label: String,
        val bin: BinCategory,
        val confidence: Float
    ) : DetectionState()

    /** Object detected but label is not mapped to any bin. */
    data class Unmapped(
        val label: String,
        val confidence: Float
    ) : DetectionState()

    /** An error occurred during inference. */
    data class Error(val message: String) : DetectionState()
}
