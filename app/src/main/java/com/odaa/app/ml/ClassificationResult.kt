package com.odaa.app.ml

/**
 * Data class representing the result of a single classification inference.
 */
data class ClassificationResult(
    val label: String,
    val labelIndex: Int,
    val confidence: Float,
    val allProbabilities: FloatArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ClassificationResult) return false
        return label == other.label &&
                labelIndex == other.labelIndex &&
                confidence == other.confidence
    }

    override fun hashCode(): Int {
        var result = label.hashCode()
        result = 31 * result + labelIndex
        result = 31 * result + confidence.hashCode()
        return result
    }
}
