package com.odaa.app.camera

import android.util.Log
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.odaa.app.ml.ClassificationResult
import com.odaa.app.ml.ImageProcessor
import com.odaa.app.ml.TFLiteClassifier

/**
 * CameraX ImageAnalysis.Analyzer that processes camera frames for classification.
 * Implements frame throttling to avoid processing backlog.
 *
 * @param classifier The TFLite classifier to use for inference
 * @param frameIntervalMs Minimum time between processed frames (throttling)
 * @param onResult Callback invoked with classification results (or null on failure)
 */
class FrameAnalyzer(
    @Volatile private var classifier: TFLiteClassifier?,
    @Volatile private var frameIntervalMs: Long = 300L,
    private val onResult: (ClassificationResult?) -> Unit
) : ImageAnalysis.Analyzer {

    private var lastAnalysisTimestamp = 0L

    override fun analyze(imageProxy: ImageProxy) {
        val currentTimestamp = System.currentTimeMillis()

        // Frame throttling: skip if within interval
        if (currentTimestamp - lastAnalysisTimestamp < frameIntervalMs) {
            imageProxy.close()
            return
        }

        val currentClassifier = classifier
        if (currentClassifier == null) {
            imageProxy.close()
            onResult(null)
            return
        }

        lastAnalysisTimestamp = currentTimestamp

        try {
            val inputBuffer = ImageProcessor.imageProxyToByteBuffer(imageProxy)
            val result = currentClassifier.classify(inputBuffer)
            onResult(result)
        } catch (e: Exception) {
            Log.e(TAG, "Frame analysis failed", e)
            onResult(null)
        } finally {
            imageProxy.close()
        }
    }

    /**
     * Update the classifier (e.g., when user loads a new model).
     */
    fun updateClassifier(newClassifier: TFLiteClassifier?) {
        classifier = newClassifier
    }

    /**
     * Update the frame processing interval.
     */
    fun updateFrameInterval(intervalMs: Long) {
        frameIntervalMs = intervalMs
    }

    companion object {
        private const val TAG = "FrameAnalyzer"
    }
}
