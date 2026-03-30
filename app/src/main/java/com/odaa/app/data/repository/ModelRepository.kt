package com.odaa.app.data.repository

import android.content.Context
import android.net.Uri
import android.util.Log
import java.io.File
import java.io.FileOutputStream

/**
 * Repository for managing TFLite model files.
 * Handles copying files from URI to internal storage and validation.
 */
class ModelRepository(private val context: Context) {

    private val modelsDir: File
        get() = File(context.filesDir, "models").also { it.mkdirs() }

    /**
     * Copy a model file from a content URI to internal storage.
     *
     * @param uri Source URI (from file picker)
     * @param fileName Desired file name
     * @return The destination File, or null on failure
     */
    fun copyModelFile(uri: Uri, fileName: String): File? {
        return try {
            val destFile = File(modelsDir, fileName)
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            }
            if (destFile.exists() && destFile.length() > 0) {
                Log.d(TAG, "Model file copied: ${destFile.absolutePath} (${destFile.length()} bytes)")
                destFile
            } else {
                Log.e(TAG, "Copy failed: file is empty or doesn't exist")
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to copy model file", e)
            null
        }
    }

    /**
     * Copy a labels file from a content URI to internal storage.
     *
     * @param uri Source URI (from file picker)
     * @param fileName Desired file name
     * @return The destination File, or null on failure
     */
    fun copyLabelsFile(uri: Uri, fileName: String): File? {
        return try {
            val destFile = File(modelsDir, fileName)
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            }
            if (destFile.exists() && destFile.length() > 0) {
                Log.d(TAG, "Labels file copied: ${destFile.absolutePath}")
                destFile
            } else {
                Log.e(TAG, "Copy failed: file is empty or doesn't exist")
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to copy labels file", e)
            null
        }
    }

    /**
     * Get the model file from internal storage.
     */
    fun getModelFile(path: String): File? {
        val file = File(path)
        return if (file.exists()) file else null
    }

    /**
     * Get the labels file from internal storage.
     */
    fun getLabelsFile(path: String): File? {
        val file = File(path)
        return if (file.exists()) file else null
    }

    /**
     * Delete all stored model files.
     */
    fun clearModels() {
        modelsDir.listFiles()?.forEach { it.delete() }
    }

    /**
     * Validate that a model file appears to be a valid TFLite file.
     * Basic check: file exists, has content, and has .tflite extension.
     */
    fun validateModelFile(file: File): Boolean {
        return file.exists() && file.length() > 0 && file.extension == "tflite"
    }

    companion object {
        private const val TAG = "ModelRepository"
    }
}
