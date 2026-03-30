package com.odaa.app.util

import java.io.BufferedReader
import java.io.File
import java.io.InputStream
import java.io.InputStreamReader

/**
 * Utility for parsing label files from TFLite models.
 */
object LabelParser {

    /**
     * Parse labels from a File. Expects one label per line.
     * Trims whitespace and filters empty lines.
     * Handles labels with or without index prefixes (e.g., "0 cat" or just "cat").
     */
    fun parseLabelsFile(file: File): List<String> {
        return file.readLines()
            .map { line -> stripIndexPrefix(line.trim()) }
            .filter { it.isNotEmpty() }
    }

    /**
     * Parse labels from an InputStream. Expects one label per line.
     */
    fun parseLabelsStream(inputStream: InputStream): List<String> {
        return BufferedReader(InputStreamReader(inputStream)).use { reader ->
            reader.readLines()
                .map { line -> stripIndexPrefix(line.trim()) }
                .filter { it.isNotEmpty() }
        }
    }

    /**
     * Strip numeric index prefix if present.
     * E.g., "0 cardboard" → "cardboard", "cardboard" → "cardboard"
     */
    private fun stripIndexPrefix(line: String): String {
        val parts = line.split("\\s+".toRegex(), limit = 2)
        return if (parts.size == 2 && parts[0].all { it.isDigit() }) {
            parts[1]
        } else {
            line
        }
    }
}
