package com.odaa.app.data.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import com.odaa.app.data.datastore.PreferenceKeys
import com.odaa.app.data.datastore.appDataStore
import com.odaa.app.data.model.BinCategory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Repository for managing user-defined bin categories via DataStore.
 */
class BinRepository(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    /**
     * Observe bin categories as a Flow.
     */
    val binsFlow: Flow<List<BinCategory>> = context.appDataStore.data.map { prefs ->
        val jsonString = prefs[PreferenceKeys.BIN_CATEGORIES_JSON]
        if (jsonString != null) {
            try {
                json.decodeFromString<List<BinCategory>>(jsonString)
            } catch (e: Exception) {
                emptyList()
            }
        } else {
            emptyList()
        }
    }

    /**
     * Save the entire list of bin categories.
     */
    suspend fun saveBins(bins: List<BinCategory>) {
        context.appDataStore.edit { prefs ->
            prefs[PreferenceKeys.BIN_CATEGORIES_JSON] = json.encodeToString(bins)
        }
    }

    /**
     * Add a new bin category.
     */
    suspend fun addBin(bin: BinCategory, currentBins: List<BinCategory>) {
        val updated = currentBins + bin
        saveBins(updated)
    }

    /**
     * Update an existing bin category by ID.
     */
    suspend fun updateBin(updatedBin: BinCategory, currentBins: List<BinCategory>) {
        val updated = currentBins.map { if (it.id == updatedBin.id) updatedBin else it }
        saveBins(updated)
    }

    /**
     * Remove a bin category by ID.
     */
    suspend fun removeBin(binId: String, currentBins: List<BinCategory>) {
        val updated = currentBins.filter { it.id != binId }
        saveBins(updated)
    }

    /**
     * Find the bin category that a given label is mapped to.
     *
     * @param label The model label to look up
     * @param bins Current list of bins
     * @return The BinCategory this label is mapped to, or null if unmapped
     */
    fun findBinForLabel(label: String, bins: List<BinCategory>): BinCategory? {
        return bins.find { bin ->
            bin.mappedLabels.any { it.equals(label, ignoreCase = true) }
        }
    }
}
