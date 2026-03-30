package com.odaa.app.data.model

import kotlinx.serialization.Serializable

/**
 * Represents a user-defined waste bin category.
 *
 * @param id Unique identifier for the bin
 * @param name Display name (e.g., "Recyclable", "Organic")
 * @param emoji Emoji icon for the bin (e.g., "♻️", "🍃")
 * @param colorHex Hex color string (e.g., "#4CAF50")
 * @param mappedLabels List of model label indices mapped to this bin
 */
@Serializable
data class BinCategory(
    val id: String,
    val name: String,
    val emoji: String = "",
    val colorHex: String = "#4CAF50",
    val mappedLabels: List<String> = emptyList()
)
