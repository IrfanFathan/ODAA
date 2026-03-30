package com.odaa.app.ml

import android.util.Log
import com.odaa.app.util.LabelParser
import org.tensorflow.lite.Interpreter
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * TensorFlow Lite classifier wrapper.
 * Handles model loading, inference, and result extraction.
 */
class TFLiteClassifier private constructor(
    private val interpreter: Interpreter,
    private val labels: List<String>
) {
    private val outputSize = labels.size

    /**
     * Run inference on a preprocessed ByteBuffer.
     *
     * @param inputBuffer Normalized float ByteBuffer of shape [1, 224, 224, 3]
     * @return ClassificationResult with the top prediction, or null if inference fails
     */
    fun classify(inputBuffer: ByteBuffer): ClassificationResult? {
        return try {
            inputBuffer.rewind()
            val outputBuffer = ByteBuffer.allocateDirect(outputSize * 4)
            outputBuffer.order(ByteOrder.nativeOrder())
            outputBuffer.rewind()

            interpreter.run(inputBuffer, outputBuffer)

            outputBuffer.rewind()
            val probabilities = FloatArray(outputSize)
            for (i in 0 until outputSize) {
                probabilities[i] = outputBuffer.getFloat()
            }

            // Find the class with highest probability
            var maxIndex = 0
            var maxConfidence = probabilities[0]
            for (i in 1 until outputSize) {
                if (probabilities[i] > maxConfidence) {
                    maxConfidence = probabilities[i]
                    maxIndex = i
                }
            }

            ClassificationResult(
                label = labels[maxIndex],
                labelIndex = maxIndex,
                confidence = maxConfidence,
                allProbabilities = probabilities
            )
        } catch (e: Exception) {
            Log.e(TAG, "Inference failed", e)
            null
        }
    }

    /**
     * Get all available labels from the model.
     */
    fun getLabels(): List<String> = labels

    /**
     * Release resources held by the interpreter.
     */
    fun close() {
        try {
            interpreter.close()
        } catch (e: Exception) {
            Log.e(TAG, "Error closing interpreter", e)
        }
    }

    companion object {
        private const val TAG = "TFLiteClassifier"
        private const val NUM_THREADS = 4
        private const val EXPECTED_INPUT_SIZE = 224
        private const val EXPECTED_CHANNELS = 3

        /**
         * Create a classifier from file paths.
         *
         * Uses [LabelParser] to parse labels so index prefixes (e.g., "0 cardboard")
         * are stripped consistently, matching the labels used elsewhere in the app.
         *
         * Validates:
         * - Model input shape matches [1, 224, 224, 3]
         * - Output tensor size matches the number of parsed labels
         *
         * @param modelFile The .tflite model file
         * @param labelsFile The labels.txt file (one label per line)
         * @return TFLiteClassifier instance, or null if loading/validation fails
         */
        fun create(modelFile: File, labelsFile: File): TFLiteClassifier? {
            return try {
                if (!modelFile.exists()) {
                    Log.e(TAG, "Model file does not exist: ${modelFile.absolutePath}")
                    return null
                }
                if (!labelsFile.exists()) {
                    Log.e(TAG, "Labels file does not exist: ${labelsFile.absolutePath}")
                    return null
                }

                // Use LabelParser for consistent index-prefix stripping
                val labels = LabelParser.parseLabelsFile(labelsFile)

                if (labels.isEmpty()) {
                    Log.e(TAG, "Labels file is empty")
                    return null
                }

                val options = Interpreter.Options().apply {
                    setNumThreads(NUM_THREADS)
                }

                val interpreter = Interpreter(modelFile, options)

                // Validate input shape: expect [1, 224, 224, 3]
                val inputShape = interpreter.getInputTensor(0).shape()
                Log.d(TAG, "Model input shape: ${inputShape.contentToString()}")
                if (inputShape.size != 4 ||
                    inputShape[1] != EXPECTED_INPUT_SIZE ||
                    inputShape[2] != EXPECTED_INPUT_SIZE ||
                    inputShape[3] != EXPECTED_CHANNELS
                ) {
                    Log.e(
                        TAG,
                        "Unexpected input shape: ${inputShape.contentToString()}. " +
                                "Expected [1, $EXPECTED_INPUT_SIZE, $EXPECTED_INPUT_SIZE, $EXPECTED_CHANNELS]"
                    )
                    interpreter.close()
                    return null
                }

                // Validate output tensor size matches labels count
                val outputShape = interpreter.getOutputTensor(0).shape()
                val outputSize = outputShape.last()
                Log.d(TAG, "Model output shape: ${outputShape.contentToString()}")
                if (outputSize != labels.size) {
                    Log.e(
                        TAG,
                        "Output tensor size ($outputSize) does not match labels count (${labels.size}). " +
                                "Check your labels.txt file."
                    )
                    interpreter.close()
                    return null
                }

                Log.d(TAG, "Loaded ${labels.size} labels: $labels")

                TFLiteClassifier(interpreter, labels)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to create classifier", e)
                null
            }
        }
    }
}
